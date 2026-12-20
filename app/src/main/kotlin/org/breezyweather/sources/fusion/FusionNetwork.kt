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

import okhttp3.OkHttpClient
import okhttp3.ResponseBody
import org.breezyweather.BreezyWeather
import java.io.ByteArrayOutputStream
import java.util.concurrent.TimeUnit

internal object FusionNetwork {

    private const val CONNECT_TIMEOUT_SECONDS = 5L

    /**
     * Builds a dedicated HTTP client from the shared one, so the fusion source
     * never ties up the 30s/50MB global client while refreshing evaluation data
     * or fetching many member forecasts.
     */
    fun newClient(
        base: OkHttpClient,
        readTimeoutSeconds: Long = 15L,
        callTimeoutSeconds: Long = 25L
    ): OkHttpClient {
        return base.newBuilder()
            .connectTimeout(CONNECT_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .readTimeout(readTimeoutSeconds, TimeUnit.SECONDS)
            .callTimeout(callTimeoutSeconds, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    /**
     * Returns Breezy's configured User-Agent when available. The evaluation
     * endpoints are public and do not receive any API key or location data.
     */
    fun userAgentOrNull(): String? {
        return runCatching { BreezyWeather.instance.userAgent }
            .getOrNull()
            ?.takeIf { it.isNotBlank() }
    }

    /**
     * Reads a response body with a hard size limit. Returns null if the body is
     * larger than [maxBytes] or cannot be decoded as UTF-8.
     */
    fun readBodyLimited(body: ResponseBody, maxBytes: Long): String? {
        val declaredLength = body.contentLength()
        if (declaredLength > maxBytes) return null
        return runCatching {
            val stream = body.byteStream()
            val out = ByteArrayOutputStream()
            val buffer = ByteArray(16 * 1024)
            var total = 0L
            while (true) {
                val read = stream.read(buffer)
                if (read < 0) break
                total += read
                if (total > maxBytes) return null
                out.write(buffer, 0, read)
            }
            out.toString(Charsets.UTF_8.name())
        }.getOrNull()
    }
}
