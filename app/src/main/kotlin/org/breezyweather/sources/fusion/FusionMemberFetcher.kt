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
import breezyweather.domain.location.model.Location
import breezyweather.domain.source.SourceFeature
import breezyweather.domain.weather.reference.WeatherCode
import breezyweather.domain.weather.wrappers.WeatherWrapper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.rx3.awaitFirstOrElse
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.breezyweather.BuildConfig
import org.breezyweather.common.exceptions.WeatherException
import org.breezyweather.common.source.ConfigurableSource
import org.breezyweather.common.source.NonFreeNetSource
import org.breezyweather.common.source.RemovedSource
import org.breezyweather.common.source.WeatherSource
import org.breezyweather.domain.settings.SourceConfigStore
import org.breezyweather.sources.accu.AccuService
import org.breezyweather.sources.caiyun.CaiyunService
import org.breezyweather.sources.cma.CmaService
import org.breezyweather.sources.ew4all.Ew4allService
import org.breezyweather.sources.fengwu.FengwuService
import org.breezyweather.sources.fuxi.FuxiService
import org.breezyweather.sources.geovis.GeovisService
import org.breezyweather.sources.moji.MojiService
import org.breezyweather.sources.msn.MsnService
import org.breezyweather.sources.openmeteo.OpenMeteoService
import org.breezyweather.sources.qweather.QWeatherService
import org.breezyweather.sources.tjweather.TJWeatherService
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.CopyOnWriteArrayList

/**
 * Fetches the member forecasts that feed the fusion engine.
 *
 * The Open-Meteo backbone is fetched with one multi-model request, giving all
 * 14 evaluated Open-Meteo model rows in a single HTTP call. Additional Breezy
 * sources (MSN, FuXi, FengWu, TianJi, EW4ALL, Moji, CMA GOWFS, AccuWeather,
 * QWeather, Caiyun, Geovis) are fetched through their existing WeatherSource
 * implementations so their authentication, units and parsing logic stay in
 * one place.
 */
internal class FusionMemberFetcher(
    private val context: Context,
    baseClient: OkHttpClient,
    private val openMeteoService: OpenMeteoService,
    private val msnService: MsnService,
    private val fuxiService: FuxiService,
    private val fengwuService: FengwuService,
    private val tjWeatherService: TJWeatherService,
    private val ew4allService: Ew4allService,
    private val mojiService: MojiService,
    private val cmaService: CmaService,
    private val accuService: AccuService,
    private val qweatherService: QWeatherService,
    private val caiyunService: CaiyunService,
    private val geovisService: GeovisService
) {
    private val client: OkHttpClient = FusionNetwork.newClient(
        base = baseClient,
        readTimeoutSeconds = 30L,
        callTimeoutSeconds = 45L
    )
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        explicitNulls = false
    }

    private data class BreezyMemberRequest(
        val spec: MemberSpec,
        val service: WeatherSource,
        val parameterOverrides: Map<String, String>? = null
    )

    suspend fun fetchAll(location: Location): MemberFetchOutcome {
        val failures = CopyOnWriteArrayList<String>()
        val semaphore = Semaphore(MAX_CONCURRENT_BREEZY)
        val requests = buildBreezyRequests()

        return coroutineScope {
            // Run the one-shot Open-Meteo multi-model request in parallel with
            // the Breezy source requests instead of adding their latencies.
            val openMeteoDeferred = async {
                runCatching {
                    fetchOpenMeteoMultiModel(location, failures)
                }.getOrElse { error ->
                    failures += "openmeteo_multi_error:${error.javaClass.simpleName}:" +
                        (error.message ?: "")
                    emptyList()
                }
            }
            val breezyDeferred = requests.map { request ->
                async {
                    semaphore.withPermit {
                        runCatching {
                            fetchBreezyMember(request, location, failures)
                        }.getOrNull()
                    }
                }
            }

            val openMeteoMembers = withTimeoutOrNull(OPEN_METEO_OVERALL_TIMEOUT_MILLIS) {
                openMeteoDeferred.await()
            } ?: run {
                failures += "openmeteo_overall_timeout"
                openMeteoDeferred.cancel()
                emptyList()
            }
            val fallbackDeferred = if (openMeteoMembers.isEmpty()) {
                async {
                    runCatching {
                        fetchOpenMeteoBestMatchFallback(location, failures)
                    }.getOrElse { error ->
                        failures += "openmeteo_fallback_error:${error.javaClass.simpleName}:" +
                            (error.message ?: "")
                        emptyList()
                    }
                }
            } else {
                null
            }
            // Optional Breezy sources must never be able to block a refresh
            // forever. Open-Meteo is already available at this point, so if
            // some member source hangs we simply proceed with the members we
            // have instead of failing the whole forecast.
            val breezyResult = withTimeoutOrNull(BREEZY_OVERALL_TIMEOUT_MILLIS) {
                breezyDeferred.awaitAll()
            }
            if (breezyResult == null) {
                failures += "breezy_overall_timeout"
                // coroutineScope waits for all children before returning, so
                // explicitly cancel the optional requests that outlived the
                // deadline instead of blocking the refresh on them.
                breezyDeferred.forEach { it.cancel() }
            }
            val breezyMembers = breezyResult?.filterNotNull().orEmpty()
            val fallbackBestMatch = fallbackDeferred?.let { deferred ->
                withTimeoutOrNull(OPEN_METEO_FALLBACK_TIMEOUT_MILLIS) {
                    deferred.await()
                } ?: run {
                    failures += "openmeteo_fallback_timeout"
                    deferred.cancel()
                    emptyList()
                }
            }.orEmpty()

            val combined = (openMeteoMembers + fallbackBestMatch + breezyMembers)
                .distinctBy { it.evalModelId }

            MemberFetchOutcome(
                members = combined,
                failures = failures.toList()
            )
        }
    }

    private suspend fun fetchOpenMeteoMultiModel(
        location: Location,
        failures: MutableList<String>
    ): List<MemberForecast> {
        return fetchOpenMeteoModels(
            location = location,
            models = FusionMapping.openMeteoModels,
            hourlyVariables = OPEN_METEO_HOURLY_VARIABLES,
            failures = failures
        )
    }

    /**
     * Open-Meteo computes every requested model in one response. Asking for all
     * 14 evaluated models in a single call routinely takes 16-25 s, which
     * exceeds the old 20 s call timeout on many networks. Splitting the models
     * into small chunks makes each response fast (roughly 2-6 s in practice)
     * and lets the chunks run concurrently.
     */
    private suspend fun fetchOpenMeteoModels(
        location: Location,
        models: List<String>,
        hourlyVariables: List<String>,
        failures: MutableList<String>,
        perRequestTimeoutMillis: Long = OPEN_METEO_CHUNK_TIMEOUT_MILLIS
    ): List<MemberForecast> {
        if (models.isEmpty()) return emptyList()

        return coroutineScope {
            models.chunked(OPEN_METEO_MODELS_PER_REQUEST).map { chunk ->
                async(Dispatchers.IO) {
                    withTimeoutOrNull(perRequestTimeoutMillis) {
                        fetchOpenMeteoChunk(
                            location = location,
                            models = chunk,
                            hourlyVariables = hourlyVariables,
                            failures = failures
                        )
                    } ?: run {
                        failures += "openmeteo_chunk_timeout_${chunk.size}m"
                        emptyList()
                    }
                }
            }.awaitAll()
                .flatten()
                .distinctBy { it.evalModelId }
        }
    }

    private fun fetchOpenMeteoChunk(
        location: Location,
        models: List<String>,
        hourlyVariables: List<String>,
        failures: MutableList<String>
    ): List<MemberForecast> {
        return runCatching {
            val configuredBase = SourceConfigStore(context, "openmeteo")
                .getString("forecast_instance", null)
                ?.takeIf { it.startsWith("https://") }
                ?: DEFAULT_OPEN_METEO_BASE
            val base = if (configuredBase.endsWith("/")) configuredBase else "$configuredBase/"
            val forecastUrl = "${base}v1/forecast"

            val url = forecastUrl.toHttpUrl().newBuilder()
                .addQueryParameter("latitude", formatCoordinate(location.latitude))
                .addQueryParameter("longitude", formatCoordinate(location.longitude))
                .addQueryParameter("models", models.joinToString(","))
                .addQueryParameter("hourly", hourlyVariables.joinToString(","))
                .addQueryParameter("forecast_days", "16")
                .addQueryParameter("timezone", "auto")
                .addQueryParameter("timeformat", "unixtime")
                .addQueryParameter("temperature_unit", "celsius")
                .addQueryParameter("precipitation_unit", "mm")
                .addQueryParameter("wind_speed_unit", "ms")
                .build()

            val requestBuilder = Request.Builder()
                .url(url)
                .get()
                .header("Accept", "application/json")
            FusionNetwork.userAgentOrNull()?.let { requestBuilder.header("User-Agent", it) }

            var parsed: List<MemberForecast> = emptyList()
            client.newCall(requestBuilder.build()).execute().use { response ->
                if (!response.isSuccessful) {
                    failures += "openmeteo_http_${response.code}_${models.size}m"
                    return@use
                }
                val body = FusionNetwork.readBodyLimited(response.body, OPEN_METEO_MAX_BYTES)
                if (body == null) {
                    failures += "openmeteo_body_unavailable_${models.size}m"
                    return@use
                }
                parsed = parseOpenMeteoMultiModel(
                    body = body,
                    timeZone = location.timeZone,
                    models = models
                )
                if (parsed.isEmpty()) {
                    failures += "openmeteo_no_models_parsed_${models.size}m"
                }
            }
            parsed
        }.getOrElse { error ->
            failures += "openmeteo_error_${error.javaClass.simpleName}_${models.size}m:" +
                (error.message ?: "")
            emptyList()
        }
    }

    private suspend fun fetchOpenMeteoBestMatchFallback(
        location: Location,
        failures: MutableList<String>
    ): List<MemberForecast> {
        // First try a lightweight direct request. This is deliberately much
        // smaller than OpenMeteoService's full forecast request: it only needs
        // the fields the fusion engine consumes and usually returns in 1-3 s.
        val direct = fetchOpenMeteoModels(
            location = location,
            models = listOf("best_match"),
            hourlyVariables = OPEN_METEO_LIGHTWEIGHT_HOURLY_VARIABLES,
            failures = failures,
            perRequestTimeoutMillis = OPEN_METEO_FALLBACK_TIMEOUT_MILLIS
        )
        if (direct.isNotEmpty()) return direct

        val spec = MemberSpec(
            evalModelId = "best_match",
            displayName = "Open-Meteo Best match",
            family = FusionMapping.familyOf("best_match"),
            sourceId = "openmeteo"
        )
        val request = BreezyMemberRequest(
            spec = spec,
            service = openMeteoService,
            parameterOverrides = mapOf("weatherModels" to "best_match")
        )
        return listOfNotNull(fetchBreezyMember(request, location, failures))
    }

    private fun parseOpenMeteoMultiModel(
        body: String,
        timeZone: TimeZone,
        models: List<String> = FusionMapping.openMeteoModels
    ): List<MemberForecast> {
        val root = runCatching { json.parseToJsonElement(body) as? JsonObject }.getOrNull()
            ?: return emptyList()
        val hourly = root["hourly"] as? JsonObject ?: return emptyList()
        val timeArray = hourly["time"] as? JsonArray ?: return emptyList()

        val times = LongArray(timeArray.size) { index ->
            jsonNumber(timeArray.getOrNull(index))
                ?.toLong()
                ?.let { raw ->
                    val millis = if (raw in -100_000_000_000L..100_000_000_000L) raw * 1000L else raw
                    floorToLocalHour(millis, timeZone)
                }
                ?: Long.MIN_VALUE
        }
        if (times.none { it != Long.MIN_VALUE }) return emptyList()

        fun readArray(key: String): DoubleArray? {
            val array = hourly[key] as? JsonArray ?: return null
            return DoubleArray(times.size) { index ->
                jsonNumber(array.getOrNull(index)) ?: Double.NaN
            }
        }

        // Open-Meteo only suffixes hourly keys with the model id when more than
        // one model is requested. With a single model it returns bare keys such
        // as `temperature_2m`. Supporting both shapes keeps the emergency
        // single-model fallback working.
        fun readModelArray(variable: String, model: String): DoubleArray? {
            return readArray("${variable}_$model") ?: readArray(variable)
        }

        val result = mutableListOf<MemberForecast>()
        for (model in models) {
            val temperature = readModelArray("temperature_2m", model)
            val precipitation = readModelArray("precipitation", model)
            if (temperature == null && precipitation == null) continue

            val humidity = readModelArray("relative_humidity_2m", model)
            val dewPoint = readModelArray("dew_point_2m", model)
            val pop = readModelArray("precipitation_probability", model)
            val windSpeed = readModelArray("wind_speed_10m", model)
            val windDirection = readModelArray("wind_direction_10m", model)
            val windGusts = readModelArray("wind_gusts_10m", model)
            val pressure = readModelArray("pressure_msl", model)
            val cloudCover = readModelArray("cloud_cover", model)
            val visibility = readModelArray("visibility", model)
            val uvIndex = readModelArray("uv_index", model)
            val weatherCode = readModelArray("weather_code", model)

            val points = linkedMapOf<Long, MemberHourly>()
            for (index in times.indices) {
                val epoch = times[index]
                if (epoch == Long.MIN_VALUE) continue

                val tempValue = valueAt(temperature, index)?.takeIf { it in -100.0..70.0 }
                val precipRaw = valueAt(precipitation, index)
                val precipValue = when {
                    precipRaw == null -> null
                    precipRaw in -0.5..0.0 -> 0.0
                    precipRaw >= 0.0 -> precipRaw.coerceAtMost(500.0)
                    else -> null
                }
                if (tempValue == null && precipValue == null) continue

                points[epoch] = MemberHourly(
                    epochMillis = epoch,
                    temperature = tempValue,
                    relativeHumidity = valueAt(humidity, index)?.coerceIn(0.0, 100.0),
                    dewPoint = valueAt(dewPoint, index)?.takeIf { it in -100.0..70.0 },
                    precipitationProbability = valueAt(pop, index)
                        ?.let { (it / 100.0).coerceIn(0.0, 1.0) },
                    precipitation = precipValue,
                    windSpeed = valueAt(windSpeed, index)?.takeIf { it >= 0.0 },
                    windDegree = valueAt(windDirection, index)?.let { degree ->
                        if (degree < 0.0) -1.0 else degree.mod(360.0)
                    },
                    windGusts = valueAt(windGusts, index)?.takeIf { it >= 0.0 },
                    pressureHpa = valueAt(pressure, index)?.takeIf { it > 0.0 },
                    cloudCover = valueAt(cloudCover, index)?.coerceIn(0.0, 100.0),
                    visibilityMeters = valueAt(visibility, index)?.takeIf { it >= 0.0 },
                    uvIndex = valueAt(uvIndex, index)?.takeIf { it >= 0.0 },
                    weatherCode = wmoCodeToWeatherCode(valueAt(weatherCode, index)?.toInt())
                )
            }

            if (points.isNotEmpty()) {
                result += MemberForecast(
                    evalModelId = model,
                    displayName = model,
                    family = FusionMapping.familyOf(model),
                    sourceId = "openmeteo",
                    hourly = points
                )
            }
        }
        return result
    }

    private fun buildBreezyRequests(): List<BreezyMemberRequest> {
        // EW4ALL stores its selected model in global SourceConfigStore, so the
        // fetched series corresponds to exactly one evaluated model at a time.
        val ew4allKey = SourceConfigStore(context, "ew4all").getString("model", null) ?: "cma_ndfs"
        val ew4allEvalId = when (ew4allKey) {
            "cma_gfs" -> "cma_gfs_ew4all"
            "fengqing" -> "fengqing_ai"
            else -> "cma_ndfs"
        }

        return listOf(
            BreezyMemberRequest(spec("msn_v1", "msn"), msnService),
            BreezyMemberRequest(spec("fuxi_c88", "fuxi"), fuxiService),
            BreezyMemberRequest(spec("fengwu_ghr_9km", "fengwu"), fengwuService),
            // TJWeather exposes one model per request. Fetch the evaluated
            // km-fusion model (nextgen) once instead of multiplying requests
            // across all five evaluated TianJi variants.
            BreezyMemberRequest(
                spec("tj_km_fusion", "tjweather"),
                tjWeatherService,
                parameterOverrides = mapOf("weatherModels" to "nextgen")
            ),
            BreezyMemberRequest(spec(ew4allEvalId, "ew4all"), ew4allService),
            BreezyMemberRequest(spec("moji_v1", "moji"), mojiService),
            BreezyMemberRequest(spec("cma_gowfs_v1", "cma"), cmaService),
            BreezyMemberRequest(spec("accuweather_v1", "accu"), accuService),
            BreezyMemberRequest(spec("qweather_v1", "qweather"), qweatherService),
            BreezyMemberRequest(spec("caiyun_v2_6", "caiyun"), caiyunService),
            BreezyMemberRequest(spec("geovis_v1", "geovis"), geovisService)
        )
    }

    private fun spec(evalModelId: String, sourceId: String): MemberSpec {
        return MemberSpec(
            evalModelId = evalModelId,
            displayName = evalModelId,
            family = FusionMapping.familyOf(evalModelId),
            sourceId = sourceId
        )
    }

    private suspend fun fetchBreezyMember(
        request: BreezyMemberRequest,
        location: Location,
        failures: MutableList<String>
    ): MemberForecast? {
        val service = request.service
        if (!isUsableSource(service, location)) return null

        val overrides = request.parameterOverrides
        val memberLocation = if (overrides == null || overrides.isEmpty()) {
            location
        } else {
            val parameters = location.parameters.toMutableMap()
            parameters[service.id] = parameters[service.id].orEmpty() + overrides
            location.copy(parameters = parameters)
        }

        val wrapper = runCatching {
            withTimeoutOrNull(MEMBER_TIMEOUT_MILLIS) {
                service.requestWeather(
                    context,
                    memberLocation,
                    listOf(SourceFeature.FORECAST)
                ).awaitFirstOrElse {
                    WeatherWrapper(
                        failedFeatures = mapOf(SourceFeature.FORECAST to WeatherException())
                    )
                }
            }
        }.getOrNull()

        if (wrapper == null) {
            failures += "${request.spec.evalModelId}_timeout"
            return null
        }
        if (wrapper.failedFeatures?.containsKey(SourceFeature.FORECAST) == true) {
            failures += "${request.spec.evalModelId}_failed"
            return null
        }
        val hourlyForecast = wrapper.hourlyForecast
        if (hourlyForecast.isNullOrEmpty()) {
            failures += "${request.spec.evalModelId}_empty_hourly"
            return null
        }

        val points = linkedMapOf<Long, MemberHourly>()
        for (hourly in hourlyForecast) {
            val epoch = floorToLocalHour(hourly.date.time, location.timeZone)
            if (epoch <= 0L) continue

            val precipitationMm = hourly.precipitation?.let { precipitation ->
                precipitation.total?.inMillimeters ?: listOfNotNull(
                    precipitation.rain?.inMillimeters,
                    precipitation.snow?.inMillimeters,
                    precipitation.ice?.inMillimeters
                ).takeIf { it.isNotEmpty() }?.sum()
            }
            val probabilityFraction = hourly.precipitationProbability?.let { probability ->
                probability.total?.inFraction ?: listOfNotNull(
                    probability.rain?.inFraction,
                    probability.snow?.inFraction,
                    probability.ice?.inFraction
                ).maxOrNull()
            }

            val point = MemberHourly(
                epochMillis = epoch,
                temperature = hourly.temperature?.temperature?.inCelsius
                    ?.takeIf { it.isFinite() && it in -100.0..70.0 },
                relativeHumidity = hourly.relativeHumidity?.inPercent
                    ?.takeIf { it.isFinite() }?.coerceIn(0.0, 100.0),
                dewPoint = hourly.dewPoint?.inCelsius
                    ?.takeIf { it.isFinite() && it in -100.0..70.0 },
                precipitationProbability = probabilityFraction
                    ?.takeIf { it.isFinite() }?.coerceIn(0.0, 1.0),
                precipitation = precipitationMm
                    ?.takeIf { it.isFinite() && it >= 0.0 }?.coerceAtMost(500.0),
                windSpeed = hourly.wind?.speed?.inMetersPerSecond
                    ?.takeIf { it.isFinite() && it >= 0.0 },
                windDegree = hourly.wind?.degree
                    ?.takeIf { it.isFinite() }
                    ?.let { if (it < 0.0) -1.0 else it.mod(360.0) },
                windGusts = hourly.wind?.gusts?.inMetersPerSecond
                    ?.takeIf { it.isFinite() && it >= 0.0 },
                pressureHpa = hourly.pressure?.inHectopascals
                    ?.takeIf { it.isFinite() && it > 0.0 },
                cloudCover = hourly.cloudCover?.inPercent
                    ?.takeIf { it.isFinite() }?.coerceIn(0.0, 100.0),
                visibilityMeters = hourly.visibility?.inMeters
                    ?.takeIf { it.isFinite() && it >= 0.0 },
                uvIndex = hourly.uV?.index
                    ?.takeIf { it.isFinite() && it >= 0.0 },
                weatherCode = hourly.weatherCode
            )
            if (point.temperature == null &&
                point.precipitation == null &&
                point.windSpeed == null &&
                point.relativeHumidity == null
            ) {
                continue
            }
            val existing = points[epoch]
            points[epoch] = if (existing == null) point else mergeHourly(existing, point)
        }

        if (points.isEmpty()) {
            failures += "${request.spec.evalModelId}_no_usable_points"
            return null
        }

        return MemberForecast(
            evalModelId = request.spec.evalModelId,
            displayName = request.spec.displayName,
            family = request.spec.family,
            sourceId = request.spec.sourceId,
            hourly = points
        )
    }

    private fun isUsableSource(service: WeatherSource, location: Location): Boolean {
        if (service.id == FusionMapping.FUSION_ID) return false
        if (service is RemovedSource) return false
        if (BuildConfig.FLAVOR == "freenet" && service is NonFreeNetSource) return false
        if (service is ConfigurableSource && !service.isConfigured) return false
        if (!service.supportedFeatures.containsKey(SourceFeature.FORECAST)) return false
        if (!service.isFeatureSupportedForLocation(location, SourceFeature.FORECAST)) return false
        return true
    }

    private fun mergeHourly(primary: MemberHourly, fallback: MemberHourly): MemberHourly {
        return primary.copy(
            temperature = primary.temperature ?: fallback.temperature,
            relativeHumidity = primary.relativeHumidity ?: fallback.relativeHumidity,
            dewPoint = primary.dewPoint ?: fallback.dewPoint,
            precipitationProbability = primary.precipitationProbability ?: fallback.precipitationProbability,
            precipitation = primary.precipitation ?: fallback.precipitation,
            windSpeed = primary.windSpeed ?: fallback.windSpeed,
            windDegree = primary.windDegree ?: fallback.windDegree,
            windGusts = primary.windGusts ?: fallback.windGusts,
            pressureHpa = primary.pressureHpa ?: fallback.pressureHpa,
            cloudCover = primary.cloudCover ?: fallback.cloudCover,
            visibilityMeters = primary.visibilityMeters ?: fallback.visibilityMeters,
            uvIndex = primary.uvIndex ?: fallback.uvIndex,
            weatherCode = primary.weatherCode ?: fallback.weatherCode
        )
    }

    private fun wmoCodeToWeatherCode(code: Int?): WeatherCode? {
        return when (code) {
            null -> null
            0, 1 -> WeatherCode.CLEAR
            2 -> WeatherCode.PARTLY_CLOUDY
            3 -> WeatherCode.CLOUDY
            45, 48 -> WeatherCode.FOG
            51, 53, 55, 56, 57, 61, 63, 65, 66, 67, 80, 81, 82 -> WeatherCode.RAIN
            71, 73, 75, 85, 86 -> WeatherCode.SNOW
            77 -> WeatherCode.SLEET
            95, 96, 99 -> WeatherCode.THUNDERSTORM
            else -> null
        }
    }

    private fun valueAt(array: DoubleArray?, index: Int): Double? {
        if (array == null || index !in array.indices) return null
        return array[index].takeIf { it.isFinite() }
    }

    private fun jsonNumber(element: JsonElement?): Double? {
        if (element == null || element is JsonNull) return null
        val primitive = element as? JsonPrimitive ?: return null
        val value = if (primitive.isString) {
            primitive.content.trim().toDoubleOrNull()
        } else {
            primitive.doubleOrNull
        }
        return value?.takeIf { it.isFinite() }
    }

    private fun formatCoordinate(value: Double): String {
        return "%.6f".format(Locale.US, value)
    }

    /**
     * Floors to the local hour boundary instead of the UTC hour boundary.
     * Open-Meteo with `timezone=auto` returns Unix timestamps aligned to local
     * wall-clock hours; for half-hour timezones (e.g. Asia/Kolkata) those are at
     * :30 UTC. Flooring in UTC would misalign them by 30 minutes.
     */
    private fun floorToLocalHour(epochMillis: Long, timeZone: TimeZone): Long {
        val calendar = Calendar.getInstance(timeZone).apply {
            timeInMillis = epochMillis
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return calendar.timeInMillis
    }

    private companion object {
        const val HOUR_MILLIS = 3_600_000L
        const val MEMBER_TIMEOUT_MILLIS = 12_000L
        const val MAX_CONCURRENT_BREEZY = 5
        const val BREEZY_OVERALL_TIMEOUT_MILLIS = 20_000L
        const val OPEN_METEO_OVERALL_TIMEOUT_MILLIS = 30_000L
        const val OPEN_METEO_CHUNK_TIMEOUT_MILLIS = 25_000L
        const val OPEN_METEO_MODELS_PER_REQUEST = 7
        const val OPEN_METEO_FALLBACK_TIMEOUT_MILLIS = 15_000L
        const val DEFAULT_OPEN_METEO_BASE = "https://api.open-meteo.com/"
        const val OPEN_METEO_MAX_BYTES = 20L * 1024L * 1024L
        val OPEN_METEO_HOURLY_VARIABLES = listOf(
            "temperature_2m",
            "relative_humidity_2m",
            "dew_point_2m",
            "precipitation_probability",
            "precipitation",
            "wind_speed_10m",
            "wind_direction_10m",
            "wind_gusts_10m",
            "pressure_msl",
            "cloud_cover",
            "visibility",
            "uv_index",
            "weather_code"
        )
        // Keep the emergency fallback as cheap as possible. Missing optional
        // fields are handled as null by FusionAggregator/CommonConverter.
        val OPEN_METEO_LIGHTWEIGHT_HOURLY_VARIABLES = listOf(
            "temperature_2m",
            "relative_humidity_2m",
            "precipitation_probability",
            "precipitation",
            "wind_speed_10m",
            "wind_direction_10m",
            "wind_gusts_10m",
            "cloud_cover",
            "weather_code"
        )
    }
}
