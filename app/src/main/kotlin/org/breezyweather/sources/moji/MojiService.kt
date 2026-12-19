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

package org.breezyweather.sources.moji

import android.content.Context
import breezyweather.domain.location.model.Location
import breezyweather.domain.location.model.LocationAddressInfo
import breezyweather.domain.source.SourceContinent
import breezyweather.domain.source.SourceFeature
import breezyweather.domain.weather.model.AirQuality
import breezyweather.domain.weather.model.DailyCloudCover
import breezyweather.domain.weather.model.DailyPressure
import breezyweather.domain.weather.model.DailyRelativeHumidity
import breezyweather.domain.weather.model.Precipitation
import breezyweather.domain.weather.model.PrecipitationProbability
import breezyweather.domain.weather.model.UV
import breezyweather.domain.weather.model.Wind
import breezyweather.domain.weather.wrappers.AirQualityWrapper
import breezyweather.domain.weather.wrappers.CurrentWrapper
import breezyweather.domain.weather.wrappers.DailyWrapper
import breezyweather.domain.weather.wrappers.HalfDayWrapper
import breezyweather.domain.weather.wrappers.HourlyWrapper
import breezyweather.domain.weather.wrappers.TemperatureWrapper
import breezyweather.domain.weather.wrappers.WeatherWrapper
import io.reactivex.rxjava3.core.Observable
import org.breezyweather.common.exceptions.InvalidLocationException
import org.breezyweather.common.exceptions.InvalidOrIncompleteDataException
import org.breezyweather.common.exceptions.LocationSearchException
import org.breezyweather.common.exceptions.ReverseGeocodingException
import org.breezyweather.common.exceptions.WeatherException
import org.breezyweather.common.extensions.currentLocale
import org.breezyweather.common.extensions.isChinese
import org.breezyweather.common.extensions.toDateNoHour
import org.breezyweather.common.source.HttpSource
import org.breezyweather.common.source.LocationParametersSource
import org.breezyweather.common.source.LocationSearchSource
import org.breezyweather.common.source.NonFreeNetSource
import org.breezyweather.common.source.ReverseGeocodingSource
import org.breezyweather.common.source.WeatherSource
import org.breezyweather.common.source.WeatherSource.Companion.PRIORITY_HIGHEST
import org.breezyweather.common.source.WeatherSource.Companion.PRIORITY_NONE
import org.breezyweather.sources.moji.json.MojiAqi
import org.breezyweather.sources.moji.json.MojiCity
import org.breezyweather.sources.moji.json.MojiCurrent
import org.breezyweather.sources.moji.json.MojiDaily
import org.breezyweather.sources.moji.json.MojiHourly
import org.breezyweather.sources.moji.json.MojiWeatherResult
import org.breezyweather.unit.distance.Distance.Companion.meters
import org.breezyweather.unit.pollutant.PollutantConcentration.Companion.microgramsPerCubicMeter
import org.breezyweather.unit.pollutant.PollutantConcentration.Companion.milligramsPerCubicMeter
import org.breezyweather.unit.precipitation.Precipitation.Companion.millimeters
import org.breezyweather.unit.pressure.Pressure.Companion.hectopascals
import org.breezyweather.unit.ratio.Ratio
import org.breezyweather.unit.ratio.Ratio.Companion.percent
import org.breezyweather.unit.speed.Speed.Companion.kilometersPerHour
import org.breezyweather.unit.temperature.Temperature.Companion.celsius
import retrofit2.Retrofit
import java.text.ParseException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import javax.inject.Inject
import javax.inject.Named

/**
 * Moji Weather (墨迹天气) service.
 *
 * Forecast, current conditions and current air quality are fetched from a single
 * endpoint of the Moji website. The endpoint can be queried by Moji city id or by
 * coordinates, but coordinate queries only answer inside China, so this source is
 * restricted to Chinese territory (including Hong Kong, Macau and Taiwan) and uses
 * `getCityData` to resolve the Moji city id from coordinates.
 *
 * City search and reverse geocoding are also provided by the same website APIs.
 * No API key is required, but these are internal website endpoints rather than an
 * official developer API, so the source implements [NonFreeNetSource].
 */
class MojiService @Inject constructor(
    @Named("JsonClient") client: Retrofit.Builder,
) : HttpSource(),
    WeatherSource,
    LocationSearchSource,
    ReverseGeocodingSource,
    LocationParametersSource,
    NonFreeNetSource {

    override val id = "moji"
    override val name = "墨迹天气"
    override val continent = SourceContinent.ASIA
    override val privacyPolicyUrl = "https://www.moji.com/zh-CN"

    private val mApi by lazy {
        client
            .baseUrl(BASE_URL)
            .build()
            .create(MojiApi::class.java)
    }

    private val weatherAttribution = name
    override val supportedFeatures = mapOf(
        SourceFeature.FORECAST to weatherAttribution,
        SourceFeature.CURRENT to weatherAttribution,
        SourceFeature.AIR_QUALITY to weatherAttribution,
        SourceFeature.REVERSE_GEOCODING to name
    )
    override val locationSearchAttribution = name
    override val attributionLinks = mapOf(
        name to "https://www.moji.com/"
    )

    // Moji resolves Hong Kong, Macau and Taiwan to CN
    override val knownAmbiguousCountryCodes = arrayOf("CN")

    // Locations to test in the debug version
    override val testingLocations: List<Location> = listOf(
        Location(
            city = "Beijing",
            latitude = 39.9042,
            longitude = 116.4074,
            timeZone = TimeZone.getTimeZone("Asia/Shanghai"),
            country = "China",
            countryCode = "CN",
            forecastSource = id,
            currentSource = id,
            airQualitySource = id,
            reverseGeocodingSource = id
        )
    )

    override fun isFeatureSupportedForLocation(
        location: Location,
        feature: SourceFeature,
    ): Boolean {
        return when (feature) {
            SourceFeature.REVERSE_GEOCODING ->
                location.countryCode.isNullOrBlank() ||
                    CHINA_COUNTRY_CODES.any { it.equals(location.countryCode, ignoreCase = true) }

            else -> CHINA_COUNTRY_CODES.any { it.equals(location.countryCode, ignoreCase = true) }
        }
    }

    override fun getFeaturePriorityForLocation(
        location: Location,
        feature: SourceFeature,
    ): Int {
        return when {
            !isFeatureSupportedForLocation(location, feature) -> PRIORITY_NONE
            // Keep the existing address lookup source as default, Moji's address
            // lookup remains selectable in the source chooser.
            feature == SourceFeature.REVERSE_GEOCODING -> PRIORITY_NONE
            else -> PRIORITY_HIGHEST
        }
    }

    // Weather
    override fun requestWeather(
        context: Context,
        location: Location,
        requestedFeatures: List<SourceFeature>,
    ): Observable<WeatherWrapper> {
        val failedFeatures = mutableMapOf<SourceFeature, Throwable>()
        val features = requestedFeatures.filter { isFeatureSupportedForLocation(location, it) }
        if (features.isEmpty()) {
            return Observable.just(WeatherWrapper(failedFeatures = failedFeatures))
        }

        val cityId = location.parameters[id]?.get("cityId")?.toIntOrNull()
        return mApi.getWeather(
            language = getLanguage(context),
            cityId = cityId,
            latitude = location.latitude,
            longitude = location.longitude
        ).map { result ->
            checkWeatherResult(result)
            val data = result.data ?: throw InvalidOrIncompleteDataException()

            val hourlyForecast = data.hourly?.let { getHourlyList(it, location) }
            val dailyForecast = data.daily?.let { getDailyList(it, location) }
            val current = data.current?.let {
                getCurrent(
                    it,
                    hourlySummary = data.hourly?.firstOrNull()?.summary,
                    dailySummary = data.daily?.firstOrNull()?.tips
                )
            }
            val airQuality = data.aqi?.let { getAirQuality(it) }

            if (SourceFeature.FORECAST in features &&
                dailyForecast.isNullOrEmpty() && hourlyForecast.isNullOrEmpty()
            ) {
                failedFeatures[SourceFeature.FORECAST] = InvalidOrIncompleteDataException()
            }
            if (SourceFeature.CURRENT in features && current == null) {
                failedFeatures[SourceFeature.CURRENT] = InvalidOrIncompleteDataException()
            }
            if (SourceFeature.AIR_QUALITY in features && airQuality == null) {
                failedFeatures[SourceFeature.AIR_QUALITY] = InvalidOrIncompleteDataException()
            }

            WeatherWrapper(
                dailyForecast = if (SourceFeature.FORECAST in features) dailyForecast else null,
                hourlyForecast = if (SourceFeature.FORECAST in features) hourlyForecast else null,
                current = if (SourceFeature.CURRENT in features) current else null,
                airQuality = if (SourceFeature.AIR_QUALITY in features) airQuality else null,
                failedFeatures = failedFeatures
            )
        }.onErrorResumeNext { e ->
            features.forEach { failedFeatures[it] = e }
            Observable.just(WeatherWrapper(failedFeatures = failedFeatures))
        }
    }

    private fun checkWeatherResult(result: MojiWeatherResult) {
        when (result.code) {
            0 -> Unit
            10 -> throw InvalidLocationException()
            else -> throw WeatherException()
        }
    }

    private fun getCurrent(
        current: MojiCurrent,
        hourlySummary: String?,
        dailySummary: String?,
    ): CurrentWrapper? {
        if (current.temp == null && current.weather == null &&
            current.weatherId == null && current.icon == null
        ) {
            return null
        }
        return CurrentWrapper(
            weatherText = current.weather,
            weatherCode = getMojiWeatherCode(current.icon, current.weather),
            temperature = TemperatureWrapper(
                temperature = current.temp?.celsius,
                feelsLike = current.realFeel?.celsius
            ),
            wind = getWind(current.windDegrees, current.wspd),
            uV = current.uvi?.let { UV(index = it) },
            relativeHumidity = current.humidity?.percent,
            dewPoint = current.dewpoint?.celsius,
            pressure = current.mslp?.hectopascals,
            cloudCover = current.cloudCover?.percent,
            visibility = current.vis?.meters,
            dailyForecast = dailySummary?.takeIf { it.isNotBlank() },
            hourlyForecast = hourlySummary?.takeIf { it.isNotBlank() }
        )
    }

    private fun getDailyList(
        days: List<MojiDaily>,
        location: Location,
    ): List<DailyWrapper>? {
        if (days.isEmpty()) return null
        return days.mapNotNull { day ->
            val date = day.predictDate?.toDateNoHour(location.timeZone) ?: return@mapNotNull null
            DailyWrapper(
                date = date,
                day = getDailyHalfDay(
                    weatherText = day.weatherDay,
                    icon = day.iconDay,
                    temperature = day.tempHigh,
                    feelsLike = day.realFeelDay,
                    precipitationProbability = day.popDay ?: day.pop,
                    windDegrees = day.windDegreesDay,
                    windSpeed = day.wspdDay
                ),
                night = getDailyHalfDay(
                    weatherText = day.weatherNight,
                    icon = day.iconNight,
                    temperature = day.tempLow,
                    feelsLike = day.realFeelNight,
                    precipitationProbability = day.popNight ?: day.pop,
                    windDegrees = day.windDegreesNight,
                    windSpeed = day.wspdNight
                ),
                uV = day.uvi?.let { UV(index = it) },
                relativeHumidity = day.humidity?.let {
                    DailyRelativeHumidity(average = it.percent)
                },
                pressure = day.mslp?.let {
                    DailyPressure(average = it.hectopascals)
                },
                cloudCover = averagePercent(day.cloudCoverDay, day.cloudCoverNight)?.let {
                    DailyCloudCover(average = it)
                }
            )
        }.sortedBy { it.date.time }.ifEmpty { null }
    }

    private fun getDailyHalfDay(
        weatherText: String?,
        icon: Int?,
        temperature: Double?,
        feelsLike: Double?,
        precipitationProbability: Double?,
        windDegrees: Double?,
        windSpeed: Double?,
    ): HalfDayWrapper {
        return HalfDayWrapper(
            weatherText = weatherText,
            weatherCode = getMojiWeatherCode(icon, weatherText),
            temperature = TemperatureWrapper(
                temperature = temperature?.celsius,
                feelsLike = feelsLike?.celsius
            ),
            precipitationProbability = precipitationProbability?.let {
                PrecipitationProbability(total = it.percent)
            },
            wind = getWind(windDegrees, windSpeed)
        )
    }

    private fun getHourlyList(
        hours: List<MojiHourly>,
        location: Location,
    ): List<HourlyWrapper>? {
        if (hours.isEmpty()) return null
        return hours.mapNotNull { hour ->
            val date = hour.predictTime.toLocalDate(location.timeZone) ?: return@mapNotNull null
            HourlyWrapper(
                date = date,
                isDaylight = hour.day?.let { it == 1 },
                weatherText = hour.weather,
                weatherCode = getMojiWeatherCode(hour.icon, hour.weather),
                temperature = TemperatureWrapper(
                    temperature = hour.temp?.celsius,
                    feelsLike = hour.realFeel?.celsius
                ),
                // The API only gives the total precipitation, so it is mapped as total
                precipitation = hour.qpf?.let { Precipitation(total = it.millimeters) },
                precipitationProbability = hour.pop?.let {
                    PrecipitationProbability(total = it.percent)
                },
                wind = getWind(hour.windDegrees, hour.wspd),
                uV = hour.uvi?.let { UV(index = it) },
                relativeHumidity = hour.humidity?.percent,
                dewPoint = hour.dewpoint?.celsius,
                pressure = hour.mslp?.hectopascals,
                cloudCover = hour.sky?.percent,
                visibility = hour.vis?.meters
            )
        }.sortedBy { it.date.time }.ifEmpty { null }
    }

    private fun getAirQuality(aqi: MojiAqi): AirQualityWrapper? {
        val current = AirQuality(
            pM25 = aqi.pm25?.microgramsPerCubicMeter,
            pM10 = aqi.pm10?.microgramsPerCubicMeter,
            sO2 = aqi.so2?.microgramsPerCubicMeter,
            nO2 = aqi.no2?.microgramsPerCubicMeter,
            o3 = aqi.o3?.microgramsPerCubicMeter,
            cO = aqi.co?.milligramsPerCubicMeter
        )
        if (!current.isValid) return null
        return AirQualityWrapper(current = current)
    }

    private fun getWind(degrees: Double?, speedKmh: Double?): Wind? {
        if (degrees == null && speedKmh == null) return null
        return Wind(
            degree = Wind.validateDegree(degrees),
            speed = speedKmh?.kilometersPerHour
        )
    }

    private fun averagePercent(first: Double?, second: Double?): Ratio? {
        return when {
            first != null && second != null -> ((first + second) / 2.0).percent
            first != null -> first.percent
            second != null -> second.percent
            else -> null
        }
    }

    // Location parameters
    override fun needsLocationParametersRefresh(
        location: Location,
        coordinatesChanged: Boolean,
        features: List<SourceFeature>,
    ): Boolean {
        if (coordinatesChanged) return true
        return location.parameters[id]?.get("cityId").isNullOrEmpty()
    }

    override fun requestLocationParameters(
        context: Context,
        location: Location,
    ): Observable<Map<String, String>> {
        return mApi.getCityData(
            language = getLanguage(context),
            cityId = null,
            latitude = location.latitude,
            longitude = location.longitude
        ).map { result ->
            val cityId = if (result.code == 0) result.data?.city?.id else null
            val parameters: Map<String, String> = if (cityId != null) {
                mapOf("cityId" to cityId.toString())
            } else {
                emptyMap()
            }
            parameters
        }.onErrorResumeNext {
            // The weather endpoint also accepts coordinates, so a failed city-id
            // lookup must not prevent the refresh from being attempted.
            Observable.just(emptyMap<String, String>())
        }
    }

    // Location search
    override fun requestLocationSearch(
        context: Context,
        query: String,
    ): Observable<List<LocationAddressInfo>> {
        return mApi.searchCities(
            language = getLanguage(context),
            keywords = query,
            pageNo = 1,
            pageSize = SEARCH_PAGE_SIZE
        ).map { result ->
            if (result.code != 0) throw LocationSearchException()
            result.data.orEmpty().mapNotNull { item ->
                // The search endpoint returns cities worldwide, while the weather
                // endpoint only accepts coordinates inside China. Keep only entries
                // Moji reports as China (which includes HK, MO and TW).
                if (!isChineseTerritory(item.counname, item.localCounname)) {
                    return@mapNotNull null
                }
                val latitude = item.lat?.toDoubleOrNull() ?: return@mapNotNull null
                val longitude = item.lon?.toDoubleOrNull() ?: return@mapNotNull null
                if (latitude == 0.0 && longitude == 0.0) return@mapNotNull null

                val cityName = item.name?.takeIf { it.isNotBlank() }
                    ?: item.localName?.takeIf { it.isNotBlank() }
                    ?: return@mapNotNull null
                LocationAddressInfo(
                    latitude = latitude,
                    longitude = longitude,
                    // Resolved from coordinates by the app timezone source
                    timeZoneId = null,
                    countryCode = "CN",
                    admin1 = item.pname?.takeIf { it.isNotBlank() && it != cityName },
                    city = cityName,
                    cityCode = item.cityId?.toString()
                )
            }
        }
    }

    // Reverse geocoding
    override fun requestNearestLocation(
        context: Context,
        latitude: Double,
        longitude: Double,
    ): Observable<List<LocationAddressInfo>> {
        return mApi.getCityData(
            language = getLanguage(context),
            cityId = null,
            latitude = latitude,
            longitude = longitude
        ).map { result ->
            if (result.code != 0) throw ReverseGeocodingException()
            val city = result.data?.city ?: throw ReverseGeocodingException()
            listOf(convertCity(city, latitude, longitude))
        }
    }

    private fun convertCity(
        city: MojiCity,
        latitude: Double,
        longitude: Double,
    ): LocationAddressInfo {
        val parents = city.parentNames
            ?.split(",")
            ?.map { it.trim() }
            ?.filter { it.isNotEmpty() }
            .orEmpty()
        val cityName = parents.getOrNull(1)
            ?: parents.getOrNull(0)
            ?: city.name
        return LocationAddressInfo(
            latitude = latitude,
            longitude = longitude,
            timeZoneId = city.timeZoneName?.takeIf { it.isNotBlank() },
            countryCode = city.countryCode?.takeIf { it.matches(COUNTRY_CODE_REGEX) } ?: "CN",
            admin1 = parents.getOrNull(0),
            admin2 = parents.getOrNull(1),
            city = cityName,
            district = city.name?.takeIf { it.isNotBlank() && it != cityName },
            cityCode = city.id?.toString()
        )
    }

    private fun isChineseTerritory(
        countryName: String?,
        localCountryName: String?,
    ): Boolean {
        return countryName == "中国" ||
            localCountryName == "中国" ||
            localCountryName.equals("China", ignoreCase = true)
    }

    private fun getLanguage(context: Context): String {
        return if (context.currentLocale.isChinese) "zh-CN" else "en-US"
    }

    private fun String?.toLocalDate(timeZone: TimeZone): Date? {
        val value = this?.takeIf { it.isNotBlank() } ?: return null
        for (pattern in DATE_TIME_PATTERNS) {
            try {
                return SimpleDateFormat(pattern, Locale.US).apply {
                    this.timeZone = timeZone
                    isLenient = true
                }.parse(value)
            } catch (_: ParseException) {
                // Try the next pattern
            }
        }
        return null
    }

    companion object {
        private const val BASE_URL = "https://wwwapi.moji.com/app-api/"
        private const val SEARCH_PAGE_SIZE = 50
        private val COUNTRY_CODE_REGEX = Regex("[A-Za-z]{2}")
        private val DATE_TIME_PATTERNS = arrayOf(
            "yyyy-MM-dd HH:mm:ss",
            "yyyy-M-d H:m:s"
        )

        private val CHINA_COUNTRY_CODES = arrayOf("CN", "HK", "MO", "TW")
    }
}
