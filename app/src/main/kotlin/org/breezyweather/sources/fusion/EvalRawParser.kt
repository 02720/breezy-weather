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

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.doubleOrNull
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

/**
 * Tolerant, whitelist-based parser for `weather-api-eval/reports/eval_all.json`.
 *
 * Design constraints:
 * - Never deserialize the whole document into a strict DTO. Upstream adds and
 *   renames display/scoring fields frequently.
 * - Only physical raw metrics are read (`rmse`, `mae`, `mbe`, contingency
 *   counts/scores, `amt_mae`, `amt_bias`, `n`, `n_eff`, `qualified`).
 * - Composite scores (`score`, `temp_score`, `precip_score`, `rk`, `amt_skill`,
 *   `ord_skill`, `grade_ets`, ...) are intentionally ignored. They change often
 *   and are not the error moments needed for minimum-variance fusion.
 * - Any malformed value only removes that single field/cell; it never fails the
 *   whole snapshot unless no usable raw evidence remains.
 */
internal class EvalRawParser {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        explicitNulls = false
    }

    private val boardKeyRegex = Regex("^(hourly|daily):(\\d+)d$")

    fun parse(
        raw: String,
        fetchedAtMillis: Long,
        sourceUrl: String?
    ): EvalSnapshot? {
        return runCatching {
            parseInternal(raw, fetchedAtMillis, sourceUrl)
        }.getOrNull()
    }

    private fun parseInternal(
        raw: String,
        fetchedAtMillis: Long,
        sourceUrl: String?
    ): EvalSnapshot? {
        val root = json.parseToJsonElement(raw) as? JsonObject ?: return null
        val report = root.obj("report") ?: root
        val metaObj = report.obj("meta") ?: root.obj("meta")

        val hourly = linkedMapOf<Int, MutableMap<String, EvalMetricCell>>()
        val daily = linkedMapOf<Int, MutableMap<String, EvalMetricCell>>()

        val leaderboards = report.obj("leaderboards") ?: root.obj("leaderboards")
        if (leaderboards != null) {
            for ((key, value) in leaderboards) {
                val match = boardKeyRegex.matchEntire(key) ?: continue
                val lead = match.groupValues[2].toIntOrNull()?.takeIf { it in 1..16 } ?: continue
                val target = if (match.groupValues[1] == "hourly") hourly else daily
                val bucket = linkedMapOf<String, EvalMetricCell>()

                fun addRow(model: String?, row: JsonObject) {
                    val id = model?.trim()?.takeIf { it.isNotEmpty() } ?: return
                    val cell = parseMetricCell(row)
                    if (cell.hasAnyMetric) {
                        // Later duplicate rows intentionally overwrite earlier
                        // ones; the evaluator already resolves model lineage.
                        bucket[id] = cell
                    }
                }

                when (value) {
                    is JsonArray -> {
                        for (rowElement in value) {
                            val row = rowElement as? JsonObject ?: continue
                            addRow(row.string("model"), row)
                        }
                    }
                    is JsonObject -> {
                        // Tolerate a future map-shaped board: { "model": { metrics } }.
                        for ((model, rowElement) in value) {
                            val row = rowElement as? JsonObject ?: continue
                            addRow(model, row)
                        }
                    }
                    // JsonPrimitive/JsonNull and any future JsonElement subtype:
                    // an unsupported board shape contributes no evidence.
                    else -> Unit
                }
                if (bucket.isNotEmpty()) target[lead] = bucket
            }
        }

        val scorecard = linkedMapOf<String, Map<String, EvalMetricCell>>()
        (report.obj("scorecard") ?: root.obj("scorecard"))?.forEach { (model, bucketsElement) ->
            val buckets = bucketsElement as? JsonObject ?: return@forEach
            val parsed = linkedMapOf<String, EvalMetricCell>()
            for ((bucketName, metricsElement) in buckets) {
                val metrics = metricsElement as? JsonObject ?: continue
                val cell = parseMetricCell(metrics)
                if (cell.hasAnyMetric) parsed[bucketName] = cell
            }
            if (parsed.isNotEmpty()) scorecard[model] = parsed
        }

        val perStation = linkedMapOf<String, Map<String, StationEvalMetrics>>()
        (report.obj("per_station") ?: root.obj("per_station"))?.forEach { (station, modelsElement) ->
            val models = modelsElement as? JsonObject ?: return@forEach
            val parsed = linkedMapOf<String, StationEvalMetrics>()
            for ((model, metricsElement) in models) {
                val metrics = metricsElement as? JsonObject ?: continue
                val temp = (metrics["temp"] as? JsonObject)?.let { parseMetricCell(it) }
                val precip = (metrics["precip"] as? JsonObject)?.let { parseMetricCell(it) }
                if (temp?.hasAnyMetric == true || precip?.hasAnyMetric == true) {
                    parsed[model] = StationEvalMetrics(temp = temp, precip = precip)
                }
            }
            if (parsed.isNotEmpty()) perStation[station] = parsed
        }

        val correlation = parseCorrelation(metaObj?.obj("diagnostics")?.obj("source_correlation"))
        val schema = root.string("schema")
        val exportedAt = root.string("exported_at") ?: metaObj?.string("exported_at")
        val evidenceKind = when {
            hourly.isNotEmpty() || daily.isNotEmpty() -> EvidenceKind.LEADERBOARDS
            scorecard.isNotEmpty() -> EvidenceKind.SCORECARD
            perStation.isNotEmpty() -> EvidenceKind.PER_STATION
            else -> EvidenceKind.NONE
        }

        val warnings = mutableListOf<String>()
        if (schema != null && schema != EXPECTED_SCHEMA) {
            warnings += "unknown_schema:$schema"
        }
        if (evidenceKind != EvidenceKind.LEADERBOARDS) {
            warnings += "leaderboards_missing_or_empty"
        }

        return EvalSnapshot(
            schema = schema,
            exportedAt = exportedAt,
            exportedAtMillis = parseExportedAtMillis(exportedAt),
            fetchedAtMillis = fetchedAtMillis,
            sourceUrl = sourceUrl,
            meta = parseMeta(metaObj),
            hourly = hourly,
            daily = daily,
            scorecard = scorecard,
            perStation = perStation,
            correlation = correlation,
            evidenceKind = evidenceKind,
            warnings = warnings
        )
    }

    private fun parseMeta(metaObj: JsonObject?): EvalMeta {
        if (metaObj == null) return EvalMeta()
        return EvalMeta(
            models = metaObj.stringList("models"),
            stations = metaObj.stringList("stations"),
            hourlyLeadDays = metaObj.finiteDouble("hourly_lead_days")
                ?.toInt()?.coerceIn(1, 16) ?: 16,
            dailyMaxOffsetDays = metaObj.finiteDouble("daily_max_offset_days")
                ?.toInt()?.coerceIn(1, 16) ?: 16,
            rainHourlyThresholdMm = metaObj.finiteDouble("rain_hourly_threshold_mm")
                ?.takeIf { it > 0.0 } ?: 1.0,
            rainDailyThresholdMm = metaObj.finiteDouble("rain_daily_threshold_mm")
                ?.takeIf { it > 0.0 } ?: 1.0,
            effectiveDays = metaObj.finiteDouble("effective_days")?.takeIf { it >= 0.0 },
            minSample = metaObj.finiteDouble("min_sample")?.takeIf { it >= 0.0 },
            scoreScheme = metaObj.string("score_scheme")
        )
    }

    private fun parseMetricCell(obj: JsonObject): EvalMetricCell {
        // Contingency metrics may be published as percentages (0..100) or
        // fractions (0..1). Decide the scale once per row so pod/far/accr stay
        // mutually consistent.
        val rawPod = obj.finiteDouble("pod")
        val rawFar = obj.finiteDouble("far")
        val rawAccr = obj.finiteDouble("accr") ?: obj.finiteDouble("acc")
        val divideByHundred = listOfNotNull(rawPod, rawFar, rawAccr).any { it > 1.5 }
        val pod = normalizeProbability(rawPod, divideByHundred)
        val far = normalizeProbability(rawFar, divideByHundred)
        val accr = normalizeProbability(rawAccr, divideByHundred)

        val halves = obj.obj("temp_halves")
        val halvesN = halves?.finiteDouble("n")
        val halfMax = (halves?.obj("max"))?.let { half ->
            parseMetricCell(half).let { cell ->
                if (cell.n == null && halvesN != null) cell.copy(n = halvesN) else cell
            }
        }
        val halfMin = (halves?.obj("min"))?.let { half ->
            parseMetricCell(half).let { cell ->
                if (cell.n == null && halvesN != null) cell.copy(n = halvesN) else cell
            }
        }

        return EvalMetricCell(
            rmse = obj.finiteDouble("rmse")?.takeIf { it >= 0.0 }?.coerceAtMost(100.0),
            mae = obj.finiteDouble("mae")?.takeIf { it >= 0.0 }?.coerceAtMost(100.0),
            mbe = obj.finiteDouble("mbe")?.takeIf { it in -100.0..100.0 },
            slope = obj.finiteDouble("slope")?.takeIf { it in -10.0..10.0 },
            acc2 = obj.finiteDouble("acc2")?.takeIf { it in -100.0..100.0 },
            r = obj.finiteDouble("r")?.takeIf { it in -1.0..1.0 },
            ets = obj.finiteDouble("ets")?.coerceIn(-1.0, 1.0),
            ts = obj.finiteDouble("ts")?.coerceIn(-1.0, 1.0),
            pod = pod,
            far = far,
            accr = accr,
            bias = obj.finiteDouble("bias")?.takeIf { it >= 0.0 }?.coerceAtMost(50.0),
            amtMae = obj.finiteDouble("amt_mae")?.takeIf { it >= 0.0 }?.coerceAtMost(100.0),
            amtBias = obj.finiteDouble("amt_bias")?.takeIf { it >= 0.0 }?.coerceAtMost(50.0),
            n = (obj.finiteDouble("n") ?: obj.finiteDouble("n_precip"))?.takeIf { it >= 0.0 },
            nEff = obj.finiteDouble("n_eff")?.takeIf { it >= 0.0 },
            qualified = obj.bool("qualified"),
            halfMax = halfMax?.takeIf { it.hasAnyMetric },
            halfMin = halfMin?.takeIf { it.hasAnyMetric }
        )
    }

    private fun normalizeProbability(value: Double?, divideByHundred: Boolean): Double? {
        if (value == null || !value.isFinite()) return null
        val normalized = if (divideByHundred) value / 100.0 else value
        return normalized.coerceIn(0.0, 1.0)
    }

    private fun parseCorrelation(obj: JsonObject?): CorrelationMatrix? {
        if (obj == null) return null
        if (obj.bool("available") == false) return null
        val names = obj.stringList("names")
        val matrixArray = obj["matrix"] as? JsonArray ?: return null
        if (names.isEmpty() || matrixArray.size != names.size) return null

        val matrix = Array(names.size) { DoubleArray(names.size) }
        for (i in names.indices) {
            val rowArray = matrixArray.getOrNull(i) as? JsonArray ?: return null
            if (rowArray.size != names.size) return null
            for (j in names.indices) {
                matrix[i][j] = jsonDouble(rowArray.getOrNull(j)) ?: Double.NaN
            }
        }
        return CorrelationMatrix(names, matrix)
    }

    private fun jsonDouble(element: JsonElement?): Double? {
        if (element == null || element is JsonNull) return null
        val primitive = element as? JsonPrimitive ?: return null
        val value = if (primitive.isString) {
            primitive.content.trim().toDoubleOrNull()
        } else {
            primitive.doubleOrNull
        }
        return value?.takeIf { it.isFinite() }
    }

    private fun parseExportedAtMillis(value: String?): Long? {
        if (value.isNullOrBlank()) return null
        val text = value.trim()
        return runCatching {
            val parser = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US)
            parser.timeZone = if (text.endsWith("Z")) {
                TimeZone.getTimeZone("UTC")
            } else {
                TimeZone.getTimeZone("Asia/Shanghai")
            }
            parser.parse(text.take(19))?.time
        }.getOrNull()
    }

    private fun JsonObject.obj(key: String): JsonObject? = this[key] as? JsonObject

    private fun JsonObject.string(key: String): String? {
        val element = this[key] ?: return null
        if (element is JsonNull) return null
        val primitive = element as? JsonPrimitive ?: return null
        return primitive.content.takeIf { it.isNotEmpty() }
    }

    private fun JsonObject.stringList(key: String): List<String> {
        val array = this[key] as? JsonArray ?: return emptyList()
        return array.mapNotNull { element ->
            if (element is JsonNull) return@mapNotNull null
            (element as? JsonPrimitive)?.content?.takeIf { it.isNotBlank() }
        }
    }

    private fun JsonObject.bool(key: String): Boolean? {
        val element = this[key] ?: return null
        if (element is JsonNull) return null
        val primitive = element as? JsonPrimitive ?: return null
        return primitive.booleanOrNull ?: when (primitive.content.trim().lowercase(Locale.US)) {
            "true", "1", "yes" -> true
            "false", "0", "no" -> false
            else -> null
        }
    }

    private fun JsonObject.finiteDouble(key: String): Double? {
        val element = this[key] ?: return null
        if (element is JsonNull) return null
        val primitive = element as? JsonPrimitive ?: return null
        val value = if (primitive.isString) {
            primitive.content.trim().toDoubleOrNull()
        } else {
            primitive.doubleOrNull
        }
        return value?.takeIf { it.isFinite() }
    }

    private companion object {
        const val EXPECTED_SCHEMA = "weather-eval/export@v2"
    }
}
