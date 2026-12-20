/*
 * This file is part of Breezy Weather.
 *
 * Breezy Weather is free software: you can redistribute it and/or modify it
 * under the terms of the GNU Lesser General Public License as published by the
 * Free Software Foundation, version 3 of the License.
 *
 * Breezy Weather is distributed in the hope that it will be useful, but
 * WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY
 * or FITNESS FOR A PARTICULAR PURPOSE. See the GNU Lesser General Public
 * License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public License
 * along with Breezy Weather. If not, see <https://www.gnu.org/licenses/>.
 */

package org.breezyweather.sources.fusion

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.breezyweather.common.extensions.isOnline
import java.io.File

/**
 * Fetches `reports/eval_all.json` dynamically from weather-api-eval, with
 * adaptive endpoint failover, conditional GET, memory + disk cache and a
 * graceful equal-prior fallback when no evaluation data is reachable.
 *
 * The evaluation snapshot is always fetched over HTTPS. The repository never
 * throws to the caller: an empty/degraded snapshot simply makes the weight
 * engine fall back to its structural family prior.
 */
internal class EvalReportRepository(
    private val context: Context,
    baseClient: OkHttpClient
) {
    private val client: OkHttpClient = FusionNetwork.newClient(
        base = baseClient,
        readTimeoutSeconds = 8L,
        callTimeoutSeconds = 12L
    )
    private val parser = EvalRawParser()
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val mutex = Mutex()

    @Volatile
    private var memorySnapshot: EvalSnapshot? = null

    @Volatile
    private var lastNetworkCheckMillis: Long = 0L

    private val defaultEndpoints = listOf(
        "https://02720.github.io/weather-api-eval/eval_all.json",
        "https://gitee.com/hyx2230/weather-api-eval/raw/main/reports/eval_all.json",
        "https://raw.githubusercontent.com/02720/weather-api-eval/main/reports/eval_all.json"
    )

    suspend fun getSnapshot(): EvalSnapshot {
        return mutex.withLock {
            withContext(Dispatchers.IO) {
                getSnapshotInternal()
            }
        }
    }

    private fun getSnapshotInternal(): EvalSnapshot {
        val now = System.currentTimeMillis()
        val cached = memorySnapshot ?: loadDiskSnapshot(now)?.also { memorySnapshot = it }

        if (cached != null && !cached.isEmpty && !cached.stale) {
            val age = now - cached.fetchedAtMillis
            if (age >= 0L && age < TTL_MILLIS) return cached
        }

        // Cooldown after a failed refresh: keep serving the last usable snapshot
        // instead of hammering three mirrors on every widget/location refresh.
        if (cached != null) {
            val sinceCheck = now - lastNetworkCheckMillis
            if (sinceCheck >= 0L && sinceCheck < TTL_MILLIS) return cached
        }

        // Avoid burning timeouts when the device is explicitly offline.
        val online = runCatching { context.isOnline() }.getOrDefault(true)
        if (!online) {
            return cached?.copy(
                stale = true,
                warnings = (cached.warnings + "offline_using_cache").distinct()
            ) ?: EvalSnapshot(
                fetchedAtMillis = 0L,
                evidenceKind = EvidenceKind.NONE,
                stale = true,
                warnings = listOf("offline_no_eval_cache")
            )
        }

        val fresh = fetchFromEndpoints(now, cached)
        lastNetworkCheckMillis = now
        if (fresh != null) {
            memorySnapshot = fresh
            return fresh
        }

        if (cached != null) {
            val stale = cached.copy(
                stale = true,
                warnings = (cached.warnings + "eval_refresh_failed_using_cache").distinct()
            )
            memorySnapshot = stale
            return stale
        }

        return EvalSnapshot(
            fetchedAtMillis = 0L,
            evidenceKind = EvidenceKind.NONE,
            stale = true,
            warnings = listOf("eval_unavailable_using_structural_prior")
        )
    }

    private fun fetchFromEndpoints(now: Long, cached: EvalSnapshot?): EvalSnapshot? {
        val preferred = prefs.getString(KEY_PREFERRED_URL, null)
        val endpoints = (listOfNotNull(preferred) + defaultEndpoints)
            .distinct()
            .filter { it.startsWith("https://") }

        val cachedUrl = prefs.getString(KEY_SOURCE_URL, null)
        val cachedEtag = prefs.getString(KEY_ETAG, null)
        val cachedLastModified = prefs.getString(KEY_LAST_MODIFIED, null)

        for (endpoint in endpoints) {
            val requestBuilder = Request.Builder()
                .url(endpoint)
                .get()
                .header("Accept", "application/json")
            FusionNetwork.userAgentOrNull()?.let { requestBuilder.header("User-Agent", it) }
            if (cached != null && endpoint == cachedUrl) {
                cachedEtag?.let { requestBuilder.header("If-None-Match", it) }
                cachedLastModified?.let { requestBuilder.header("If-Modified-Since", it) }
            }

            val result = runCatching {
                client.newCall(requestBuilder.build()).execute().use { response ->
                    if (response.code == 304 && cached != null && endpoint == cachedUrl) {
                        val refreshed = cached.copy(fetchedAtMillis = now, stale = false)
                        prefs.edit().putLong(KEY_LAST_FETCH_AT, now).apply()
                        return@use refreshed
                    }
                    if (!response.isSuccessful) return@use null
                    // Reject an HTTPS → HTTP redirect downgrade.
                    if (!response.request.url.isHttps) return@use null

                    val bodyText = FusionNetwork.readBodyLimited(response.body, MAX_BYTES)
                        ?: return@use null
                    val parsed = parser.parse(bodyText, now, endpoint)
                    if (parsed == null || parsed.isEmpty) return@use null

                    saveCache(
                        rawJson = bodyText,
                        snapshot = parsed,
                        endpoint = endpoint,
                        etag = response.header("ETag"),
                        lastModified = response.header("Last-Modified"),
                        fetchedAt = now
                    )
                    parsed
                }
            }.getOrNull()

            if (result != null && !result.isEmpty) {
                return result
            }
        }
        return null
    }

    private fun loadDiskSnapshot(now: Long): EvalSnapshot? {
        val file = cacheFile() ?: return null
        if (!file.exists() || !file.isFile) return null
        if (file.length() > MAX_BYTES) return null
        val raw = runCatching { file.readText(Charsets.UTF_8) }.getOrNull() ?: return null
        val fetchedAt = prefs.getLong(KEY_LAST_FETCH_AT, file.lastModified())
        val sourceUrl = prefs.getString(KEY_SOURCE_URL, null)
        val snapshot = parser.parse(raw, fetchedAt, sourceUrl) ?: return null
        if (snapshot.isEmpty) return null

        val referenceTime = snapshot.exportedAtMillis ?: fetchedAt
        val stale = referenceTime <= 0L || now - referenceTime > STALE_AFTER_MILLIS
        return snapshot.copy(stale = stale)
    }

    private fun saveCache(
        rawJson: String,
        snapshot: EvalSnapshot,
        endpoint: String,
        etag: String?,
        lastModified: String?,
        fetchedAt: Long
    ) {
        runCatching {
            val dir = File(context.filesDir, CACHE_DIR).apply { mkdirs() }
            val target = File(dir, CACHE_FILE)
            val tmp = File(dir, "$CACHE_FILE.tmp")
            tmp.writeText(rawJson, Charsets.UTF_8)
            if (target.exists()) target.delete()
            if (!tmp.renameTo(target)) {
                target.writeText(rawJson, Charsets.UTF_8)
                tmp.delete()
            }
        }

        prefs.edit()
            .putString(KEY_ETAG, etag)
            .putString(KEY_LAST_MODIFIED, lastModified)
            .putString(KEY_SOURCE_URL, endpoint)
            .putString(KEY_PREFERRED_URL, endpoint)
            .putLong(KEY_LAST_FETCH_AT, fetchedAt)
            .putString(KEY_SCHEMA, snapshot.schema)
            .putString(KEY_EXPORTED_AT, snapshot.exportedAt)
            .apply()
    }

    private fun cacheFile(): File? {
        return runCatching {
            File(File(context.filesDir, CACHE_DIR), CACHE_FILE)
        }.getOrNull()
    }

    private companion object {
        const val PREFS_NAME = "fusion_eval_cache"
        const val CACHE_DIR = "fusion"
        const val CACHE_FILE = "eval_all.json"
        const val KEY_ETAG = "etag"
        const val KEY_LAST_MODIFIED = "last_modified"
        const val KEY_SOURCE_URL = "source_url"
        const val KEY_PREFERRED_URL = "preferred_url"
        const val KEY_LAST_FETCH_AT = "last_fetch_at"
        const val KEY_SCHEMA = "schema"
        const val KEY_EXPORTED_AT = "exported_at"
        const val TTL_MILLIS = 3L * 60L * 60L * 1000L
        const val STALE_AFTER_MILLIS = 24L * 60L * 60L * 1000L
        const val MAX_BYTES = 16L * 1024L * 1024L
    }
}
