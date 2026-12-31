/*
 * This file is part of Breezy Weather.
 *
 * Breezy Weather is free software: you can redistribute it and/or modify it
 * under the terms of the GNU Lesser General Public License as published by the
 * Free Software Foundation, version 3 of the License.
 *
 * Breezy Weather is distributed in the hope that it will be useful, but
 * WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY
 * or FITNESS FOR A PARTICULAR PURPOSE. See the GNU Lesser General Public License
 * for more details.
 *
 * You should have received a copy of the GNU Lesser General Public License
 * along with Breezy Weather. If not, see <https://www.gnu.org/licenses/>.
 */

package org.breezyweather.sources.zuimei

import android.content.Context
import breezyweather.domain.location.model.Location
import breezyweather.domain.location.model.LocationAddressInfo
import breezyweather.domain.source.SourceContinent
import breezyweather.domain.source.SourceFeature
import breezyweather.domain.weather.model.AirQuality
import breezyweather.domain.weather.model.Alert
import breezyweather.domain.weather.model.DailyCloudCover
import breezyweather.domain.weather.model.DailyPressure
import breezyweather.domain.weather.model.DailyRelativeHumidity
import breezyweather.domain.weather.model.DailyVisibility
import breezyweather.domain.weather.model.Precipitation
import breezyweather.domain.weather.model.PrecipitationProbability
import breezyweather.domain.weather.model.UV
import breezyweather.domain.weather.model.Wind
import breezyweather.domain.weather.reference.WeatherCode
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
import org.breezyweather.common.source.HttpSource
import org.breezyweather.common.source.LocationParametersSource
import org.breezyweather.common.source.LocationSearchSource
import org.breezyweather.common.source.NonFreeNetSource
import org.breezyweather.common.source.ReverseGeocodingSource
import org.breezyweather.common.source.WeatherSource
import org.breezyweather.common.source.WeatherSource.Companion.PRIORITY_HIGH
import org.breezyweather.common.source.WeatherSource.Companion.PRIORITY_NONE
import org.breezyweather.sources.common.buildChineseAlertHeadline
import org.breezyweather.sources.getWindDegree
import org.breezyweather.sources.zuimei.json.ZuiMeiAqi
import org.breezyweather.sources.zuimei.json.ZuiMeiCitySearchItem
import org.breezyweather.sources.zuimei.json.ZuiMeiCurrent
import org.breezyweather.sources.zuimei.json.ZuiMeiDaily
import org.breezyweather.sources.zuimei.json.ZuiMeiDailyCondition
import org.breezyweather.sources.zuimei.json.ZuiMeiGeoData
import org.breezyweather.sources.zuimei.json.ZuiMeiHourly
import org.breezyweather.sources.zuimei.json.ZuiMeiWarnItem
import org.breezyweather.sources.zuimei.json.ZuiMeiWeatherData
import org.breezyweather.sources.zuimei.json.ZuiMeiWeatherResult
import org.breezyweather.ui.theme.weatherView.WeatherViewController
import org.breezyweather.unit.distance.Distance.Companion.kilometers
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
import java.util.Objects
import java.util.TimeZone
import javax.inject.Inject
import javax.inject.Named
import kotlin.math.abs

/**
 * ZuiMei Weather (最美天气) service.
 *
 * Weather data comes from the public `h5zh/api/pc//actual` endpoint used by the
 * official website. It returns current conditions, up to 360 hours of hourly
 * forecast, a 17-day day/night forecast (the first entry is yesterday),
 * current pollutant concentrations and hourly PM2.5, all for a ZuiMei city code.
 * The city code is resolved from coordinates through the reverse geocoding
 * endpoint (or from the city search endpoint).
 *
 * Forecast and current data are available worldwide; air quality and alerts are
 * only populated for Chinese territory. Alerts are fetched from the website's
 * `warn` endpoint. These are internal website/mobile endpoints rather than an
 * official developer API, so the source implements [NonFreeNetSource].
 */
class ZuiMeiService @Inject constructor(
    @Named("JsonClient") client: Retrofit.Builder,
) : HttpSource(),
    WeatherSource,
    LocationSearchSource,
    ReverseGeocodingSource,
    LocationParametersSource,
    NonFreeNetSource {

    override val id = "zuimei"
    override val name = "最美天气"
    override val continent = SourceContinent.WORLDWIDE
    override val privacyPolicyUrl = "https://static.zuimeitianqi.com/web/privacy/privacy.html"

    private val mWeatherApi by lazy {
        client
            .baseUrl(WEATHER_BASE_URL)
            .build()
            .create(ZuiMeiWeatherApi::class.java)
    }

    private val mSearchApi by lazy {
        client
            .baseUrl(SEARCH_BASE_URL)
            .build()
            .create(ZuiMeiSearchApi::class.java)
    }

    private val mGeoApi by lazy {
        client
            .baseUrl(GEO_BASE_URL)
            .build()
            .create(ZuiMeiGeoApi::class.java)
    }

    private val weatherAttribution = name
    override val supportedFeatures = mapOf(
        SourceFeature.FORECAST to weatherAttribution,
        SourceFeature.CURRENT to weatherAttribution,
        SourceFeature.AIR_QUALITY to weatherAttribution,
        SourceFeature.ALERT to weatherAttribution,
        SourceFeature.REVERSE_GEOCODING to name
    )
    override val locationSearchAttribution = name
    override val attributionLinks = mapOf(
        name to "https://www.zuimeitianqi.com/"
    )

    // The API reports Chinese territory under CN at country level and provides
    // the territory code ("HK", "MO", "TW") at administrative level 1.
    override val knownAmbiguousCountryCodes = arrayOf("CN")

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
            alertSource = id,
            reverseGeocodingSource = id
        ),
        Location(
            city = "Paris",
            latitude = 48.8566,
            longitude = 2.3522,
            timeZone = TimeZone.getTimeZone("Europe/Paris"),
            country = "France",
            countryCode = "FR",
            forecastSource = id,
            currentSource = id,
            reverseGeocodingSource = id
        )
    )

    override fun isFeatureSupportedForLocation(
        location: Location,
        feature: SourceFeature,
    ): Boolean {
        return when (feature) {
            SourceFeature.AIR_QUALITY, SourceFeature.ALERT -> isChineseTerritory(location.countryCode)
            else -> true
        }
    }

    override fun getFeaturePriorityForLocation(
        location: Location,
        feature: SourceFeature,
    ): Int {
        return when {
            !isFeatureSupportedForLocation(location, feature) -> PRIORITY_NONE
            // Keep the existing reverse geocoding source as default.
            feature == SourceFeature.REVERSE_GEOCODING -> PRIORITY_NONE
            // Recommend the source in China without overriding official or
            // other explicitly higher-priority national sources.
            isChineseTerritory(location.countryCode) -> PRIORITY_HIGH
            else -> PRIORITY_NONE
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
        return getCityIdFromGeo(context, location.latitude, location.longitude)
            .map { cityId ->
                mapOf(
                    "cityId" to cityId,
                    "lat" to String.format(Locale.US, "%.6f", location.latitude),
                    "lon" to String.format(Locale.US, "%.6f", location.longitude)
                )
            }
            .onErrorResumeNext { _: Throwable -> Observable.just(emptyMap<String, String>()) }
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

        return getCityIdObservable(context, location).flatMap { cityId ->
            if (features.all { it == SourceFeature.ALERT }) {
                getAlertListObservable(cityId, failedFeatures)
                    .map { alerts -> WeatherWrapper(alertList = alerts, failedFeatures = failedFeatures) }
            } else {
                mWeatherApi.getActual(cityId)
                    .map { result -> convertWeather(result, location, features, failedFeatures) }
                    .flatMap { wrapper ->
                        if (SourceFeature.ALERT in features) {
                            getAlertListObservable(cityId, failedFeatures)
                                .map { alerts -> wrapper.copy(alertList = alerts) }
                        } else {
                            Observable.just(wrapper)
                        }
                    }
            }
        }.onErrorResumeNext { e ->
            features.forEach { failedFeatures[it] = e }
            Observable.just(WeatherWrapper(failedFeatures = failedFeatures))
        }
    }

    private fun convertWeather(
        result: ZuiMeiWeatherResult,
        location: Location,
        features: List<SourceFeature>,
        failedFeatures: MutableMap<SourceFeature, Throwable>,
    ): WeatherWrapper {
        checkWeatherResult(result)
        val data = result.data ?: throw InvalidOrIncompleteDataException()

        val hourlyForecast = if (SourceFeature.FORECAST in features) {
            data.hourly?.let { getHourlyList(it) }
        } else {
            null
        }
        val dailyForecast = if (SourceFeature.FORECAST in features) {
            data.days?.dailyWeathers?.let { getDailyList(it, location) }
        } else {
            null
        }
        val current = if (SourceFeature.CURRENT in features) {
            data.actual?.let { getCurrent(it) }
        } else {
            null
        }
        val airQuality = if (SourceFeature.AIR_QUALITY in features) {
            getAirQuality(data, location)
        } else {
            null
        }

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

        return WeatherWrapper(
            dailyForecast = dailyForecast,
            hourlyForecast = hourlyForecast,
            current = current,
            airQuality = airQuality,
            alertList = if (SourceFeature.ALERT in features) {
                emptyList()
            } else {
                null
            },
            failedFeatures = failedFeatures
        )
    }

    private fun checkWeatherResult(result: ZuiMeiWeatherResult) {
        if (result.code != 0) throw WeatherException()
    }

    private fun getCityIdObservable(
        context: Context,
        location: Location,
    ): Observable<String> {
        val parameters = location.parameters[id]
        val storedLat = parameters?.get("lat")?.toDoubleOrNull()
        val storedLon = parameters?.get("lon")?.toDoubleOrNull()
        val coordinatesMatch = storedLat != null && storedLon != null &&
            abs(storedLat - location.latitude) < COORDINATE_TOLERANCE &&
            abs(storedLon - location.longitude) < COORDINATE_TOLERANCE
        val storedCityId = parameters?.get("cityId")
            ?.takeIf { it.isNotBlank() && coordinatesMatch }
        if (storedCityId != null) return Observable.just(storedCityId)

        return getCityIdFromGeo(context, location.latitude, location.longitude)
            .onErrorResumeNext { e: Throwable ->
                val knownCityId = location.cityId
                    ?.takeIf { !location.isCurrentPosition && looksLikeZuiMeiCityCode(it) }
                if (knownCityId != null) {
                    Observable.just(knownCityId)
                } else {
                    Observable.error(e)
                }
            }
    }

    private fun getCityIdFromGeo(
        context: Context,
        latitude: Double,
        longitude: Double,
    ): Observable<String> {
        val lnglat = String.format(Locale.US, "%.6f,%.6f", longitude, latitude)
        return mGeoApi.getNearestLocation(
            language = getLanguage(context),
            lnglat = lnglat,
            codeType = 0,
            cityLevel = 6
        ).map { result ->
            if (result.code != "0000") throw InvalidLocationException()
            resolveGeoCityId(result.data) ?: throw InvalidLocationException()
        }
    }

    private fun resolveGeoCityId(data: ZuiMeiGeoData?): String? {
        return data?.cityCode?.takeIf { it.isNotBlank() }
            ?: data?.cityInfo?.cityCode?.takeIf { it.isNotBlank() }
    }

    private fun looksLikeZuiMeiCityCode(value: String?): Boolean {
        val code = value?.trim()?.takeIf { it.isNotEmpty() } ?: return false
        return (code.all { it.isDigit() } && (code.length == 8 || code.length == 10)) ||
            code.startsWith("ZM", ignoreCase = true) ||
            code.startsWith("Z_") ||
            code.startsWith("GNJQ") ||
            code.startsWith("ZT")
    }

    private fun getCurrent(current: ZuiMeiCurrent): CurrentWrapper? {
        if (current.temperature == null && current.weatherid == null && current.weaName.isNullOrBlank()) {
            return null
        }
        val weatherCode = getZuiMeiWeatherCode(current.weatherid)
        return CurrentWrapper(
            weatherText = getWeatherText(weatherCode, current.weaName),
            weatherCode = weatherCode,
            temperature = TemperatureWrapper(
                temperature = current.temperature?.celsius,
                feelsLike = (current.realfeel ?: current.feelTemperatureShade)?.celsius
            ),
            wind = getWind(
                degrees = current.winddegrees,
                direction = current.winddir,
                speedKmh = current.windspeed,
                gustKmh = current.windgustspeed
            ),
            uV = current.uvindex?.let { UV(index = it) },
            relativeHumidity = current.humidity?.percent,
            pressure = current.pressure?.hectopascals,
            cloudCover = current.cloudCover?.percent,
            visibility = current.visibility?.kilometers
        )
    }

    private fun getHourlyList(hours: List<ZuiMeiHourly>): List<HourlyWrapper>? {
        return hours.mapNotNull { hour ->
            val date = hour.date?.let { Date(it) } ?: return@mapNotNull null
            val weatherCode = getZuiMeiWeatherCode(hour.weatherid)
            HourlyWrapper(
                date = date,
                isDaylight = hour.isdaynight,
                weatherText = getWeatherText(weatherCode, hour.weaName),
                weatherCode = weatherCode,
                temperature = TemperatureWrapper(
                    temperature = hour.temp?.celsius,
                    feelsLike = hour.realfeel?.celsius
                ),
                precipitation = hour.precipitation?.let { Precipitation(total = it.millimeters) },
                precipitationProbability = hour.rainprobability?.percent?.let {
                    PrecipitationProbability(total = it)
                },
                wind = getWind(
                    degrees = null,
                    direction = hour.wd,
                    speedKmh = hour.ws,
                    gustKmh = hour.wsGust
                ),
                uV = hour.uvindex?.let { UV(index = it) },
                relativeHumidity = hour.humidity?.percent,
                dewPoint = hour.dewTemp?.celsius,
                pressure = hour.pressure?.hectopascals,
                cloudCover = hour.cloudCover?.percent,
                visibility = hour.visibility?.kilometers
            )
        }.sortedBy { it.date.time }.ifEmpty { null }
    }

    private fun getDailyList(
        days: List<ZuiMeiDaily>,
        location: Location,
    ): List<DailyWrapper>? {
        return days.mapNotNull { day ->
            val date = getDailyDate(day, location) ?: return@mapNotNull null
            val dayCondition = day.conditionDay
            val nightCondition = day.conditionNight
            DailyWrapper(
                date = date,
                day = getDailyHalfDay(
                    condition = dayCondition,
                    temperature = day.maxtemp,
                    feelsLike = day.realFeelTempMax
                ),
                night = getDailyHalfDay(
                    condition = nightCondition,
                    temperature = day.mintemp,
                    feelsLike = day.realFeelTempMin
                ),
                uV = day.uvIndex?.let { UV(index = it) },
                relativeHumidity = (dayCondition?.humidity ?: nightCondition?.humidity)?.let {
                    DailyRelativeHumidity(average = it.percent)
                },
                pressure = day.pressure?.let { DailyPressure(average = it.hectopascals) },
                cloudCover = averagePercent(dayCondition?.cloudCover, nightCondition?.cloudCover)?.let {
                    DailyCloudCover(average = it)
                },
                visibility = day.visibility?.let { DailyVisibility(average = it.kilometers) }
            )
        }.sortedBy { it.date.time }.ifEmpty { null }
    }

    private fun getDailyHalfDay(
        condition: ZuiMeiDailyCondition?,
        temperature: Double?,
        feelsLike: Double?,
    ): HalfDayWrapper? {
        if (condition == null && temperature == null && feelsLike == null) return null
        val weatherCode = getZuiMeiWeatherCode(condition?.weatherid)
        return HalfDayWrapper(
            weatherText = getWeatherText(weatherCode, condition?.weaName),
            weatherCode = weatherCode,
            temperature = TemperatureWrapper(
                temperature = temperature?.celsius,
                feelsLike = feelsLike?.celsius
            ),
            precipitation = getDailyPrecipitation(condition),
            precipitationProbability = getDailyPrecipitationProbability(condition),
            wind = getWind(
                degrees = null,
                direction = condition?.winddir,
                speedKmh = condition?.windspeed,
                gustKmh = null
            )
        )
    }

    private fun getDailyPrecipitation(condition: ZuiMeiDailyCondition?): Precipitation? {
        if (condition == null) return null
        val rain = condition.rain
        val snow = condition.snow
        val ice = condition.ice
        val components = listOfNotNull(rain, snow, ice)
        val componentTotal = components.takeIf { it.isNotEmpty() }?.sum()
        // `totalLiquid` is occasionally 0 even when a component amount is set,
        // so only prefer it when it carries a positive value.
        val total = condition.totalLiquid?.takeIf { it > 0.0 }
            ?: componentTotal?.takeIf { it > 0.0 }
            ?: condition.totalLiquid
            ?: componentTotal
        if (total == null && components.isEmpty()) return null
        return Precipitation(
            total = total?.millimeters,
            rain = rain?.millimeters,
            snow = snow?.millimeters,
            ice = ice?.millimeters
        )
    }

    private fun getDailyPrecipitationProbability(condition: ZuiMeiDailyCondition?): PrecipitationProbability? {
        if (condition == null) return null
        val total = condition.precProb
        val thunderstorm = condition.thunProb
        val rain = condition.rainProb
        val snow = condition.snowProb
        val ice = condition.iceProb
        if (total == null && thunderstorm == null && rain == null && snow == null && ice == null) {
            return null
        }
        return PrecipitationProbability(
            total = total?.percent,
            thunderstorm = thunderstorm?.percent,
            rain = rain?.percent,
            snow = snow?.percent,
            ice = ice?.percent
        )
    }

    private fun getAirQuality(
        data: ZuiMeiWeatherData,
        location: Location,
    ): AirQualityWrapper? {
        val current = data.aqi?.let { getCurrentAirQuality(it) }
        val hourlyForecast = data.hourAqi?.mapNotNull { item ->
            val date = item.time?.toLocalDate(HOURLY_AQI_DATE_PATTERN, location.timeZone)
                ?: return@mapNotNull null
            val value = item.pm25?.microgramsPerCubicMeter ?: return@mapNotNull null
            date to AirQuality(pM25 = value)
        }?.toMap()?.takeIf { it.isNotEmpty() }

        if (current == null && hourlyForecast == null) return null
        return AirQualityWrapper(
            current = current,
            hourlyForecast = hourlyForecast
        )
    }

    private fun getCurrentAirQuality(aqi: ZuiMeiAqi): AirQuality? {
        return AirQuality(
            pM25 = aqi.pm25?.microgramsPerCubicMeter,
            pM10 = aqi.pm10?.microgramsPerCubicMeter,
            sO2 = aqi.so2?.microgramsPerCubicMeter,
            nO2 = aqi.no2?.microgramsPerCubicMeter,
            o3 = aqi.o3?.microgramsPerCubicMeter,
            cO = aqi.co?.milligramsPerCubicMeter
        ).takeIf { it.isValid }
    }

    private fun getAlertListObservable(
        cityId: String,
        failedFeatures: MutableMap<SourceFeature, Throwable>,
    ): Observable<List<Alert>> {
        return mWeatherApi.getWarn(cityId).map { result ->
            if (result.code != 0) throw WeatherException()
            getAlertList(result.data?.warnList)
        }.onErrorResumeNext { e: Throwable ->
            failedFeatures[SourceFeature.ALERT] = e
            Observable.just(emptyList<Alert>())
        }
    }

    private fun getAlertList(alerts: List<ZuiMeiWarnItem>?): List<Alert> {
        return alerts.orEmpty().mapNotNull { alert ->
            val severity = getZuiMeiAlertSeverity(alert.level, alert.levelName)
            val headline = alert.title?.takeIf { it.isNotBlank() }
                ?: buildChineseAlertHeadline(alert.typeName, alert.levelName)
            val description = alert.content?.takeIf { it.isNotBlank() }
                ?: alert.summary?.takeIf { it.isNotBlank() }
            if (headline == null && description == null) return@mapNotNull null
            Alert(
                alertId = alert.id?.takeIf { it.isNotBlank() }
                    ?: Objects.hash(headline, description, alert.publictime).toString(),
                startDate = alert.publictime?.takeIf { it > 0 }?.let { Date(it) },
                endDate = alert.relievedtime?.takeIf { it > 0 }?.let { Date(it) },
                headline = headline,
                description = description,
                instruction = alert.guide?.takeIf { it.isNotBlank() },
                source = alert.releaseAgency?.takeIf { it.isNotBlank() } ?: name,
                severity = severity,
                color = Alert.colorFromSeverity(severity)
            )
        }
    }

    private fun getWind(
        degrees: Double?,
        direction: String?,
        speedKmh: Double?,
        gustKmh: Double?,
    ): Wind? {
        val degree = Wind.validateDegree(degrees) ?: getWindDegree(direction)
        if (degree == null && speedKmh == null && gustKmh == null) return null
        return Wind(
            degree = degree,
            speed = speedKmh?.kilometersPerHour,
            gusts = gustKmh?.kilometersPerHour
        )
    }

    private fun getWeatherText(
        weatherCode: WeatherCode?,
        weatherText: String?,
    ): String? {
        return weatherText?.takeIf { it.isNotBlank() }
            ?: weatherCode?.let { WeatherViewController.getWeatherText(it) }
    }

    private fun averagePercent(
        first: Double?,
        second: Double?,
    ): Ratio? {
        return when {
            first != null && second != null -> ((first + second) / 2.0).percent
            first != null -> first.percent
            second != null -> second.percent
            else -> null
        }
    }

    // Location search
    override fun requestLocationSearch(
        context: Context,
        query: String,
    ): Observable<List<LocationAddressInfo>> {
        return mSearchApi.searchCities(
            query = query,
            apiKey = API_KEY,
            gzip = 0,
            language = getLanguage(context),
            cityType = 2
        ).map { result ->
            if (result.resultcode != "0") throw LocationSearchException()
            result.citys.orEmpty().mapNotNull { convertSearchCity(it) }
        }
    }

    private fun convertSearchCity(item: ZuiMeiCitySearchItem): LocationAddressInfo? {
        val latitude = item.ca?.toDoubleOrNull() ?: return null
        val longitude = item.co?.toDoubleOrNull() ?: return null
        if (latitude == 0.0 && longitude == 0.0) return null

        val name = item.localizedname?.takeIf { it.isNotBlank() }
            ?: item.localizednameCn?.takeIf { it.isNotBlank() }
            ?: item.localizednameEn?.takeIf { it.isNotBlank() }
            ?: return null

        val adminName = item.administrativearea?.localizedname?.takeIf { it.isNotBlank() }
        val supplementalAreas = item.supplementalAdminAreas.orEmpty()
        val parentCityArea = supplementalAreas.firstOrNull { it.level == 2 }
        val parentCityName = parentCityArea?.let {
            it.localizedName?.takeIf { name -> name.isNotBlank() }
                ?: it.localizedNameCn?.takeIf { name -> name.isNotBlank() }
                ?: it.localizedNameEn?.takeIf { name -> name.isNotBlank() }
        }
        val districtArea = supplementalAreas.lastOrNull { it.level == 3 }
        val districtName = districtArea?.let {
            it.localizedName?.takeIf { name -> name.isNotBlank() }
                ?: it.localizedNameCn?.takeIf { name -> name.isNotBlank() }
                ?: it.localizedNameEn?.takeIf { name -> name.isNotBlank() }
        }

        val isDistrictOrPoi = (item.level ?: 0) >= 3
        val city = if (isDistrictOrPoi) parentCityName ?: adminName ?: name else name
        val district = if (isDistrictOrPoi) name.takeIf { it != city } else null

        return LocationAddressInfo(
            latitude = latitude,
            longitude = longitude,
            // The search endpoint has no timezone; the app resolves it from coordinates.
            timeZoneId = null,
            countryCode = resolveCountryCode(item.country?.id, item.administrativearea?.id) ?: return null,
            admin1 = adminName?.takeIf { it != city },
            admin1Code = item.administrativearea?.id?.takeIf { it.isNotBlank() },
            admin2 = parentCityName?.takeIf { it != city && it != adminName },
            admin2Code = parentCityArea?.citycode?.takeIf { it.isNotBlank() },
            admin3 = districtName?.takeIf { it != district && it != city },
            admin3Code = districtArea?.citycode?.takeIf { it.isNotBlank() },
            city = city,
            district = district,
            cityCode = item.citycode?.takeIf { it.isNotBlank() }
        )
    }

    // Reverse geocoding
    override fun requestNearestLocation(
        context: Context,
        latitude: Double,
        longitude: Double,
    ): Observable<List<LocationAddressInfo>> {
        val lnglat = String.format(Locale.US, "%.6f,%.6f", longitude, latitude)
        return mGeoApi.getNearestLocation(
            language = getLanguage(context),
            lnglat = lnglat,
            codeType = 0,
            cityLevel = 6
        ).map { result ->
            if (result.code != "0000") throw ReverseGeocodingException()
            val data = result.data ?: throw ReverseGeocodingException()
            listOf(convertNearestLocation(data, latitude, longitude))
        }
    }

    private fun convertNearestLocation(
        data: ZuiMeiGeoData,
        latitude: Double,
        longitude: Double,
    ): LocationAddressInfo {
        val info = data.cityInfo ?: throw ReverseGeocodingException()
        val areas = info.administrativeArea.orEmpty().sortedBy { it.level ?: Int.MAX_VALUE }
        val admin1Area = areas.firstOrNull { it.level == 1 }
        val admin2Area = areas.firstOrNull { it.level == 2 }
        val admin3Areas = areas.filter { it.level == 3 }

        val admin1 = admin1Area?.localizedName?.takeIf { it.isNotBlank() }
        val admin2Raw = admin2Area?.localizedName?.takeIf { it.isNotBlank() }
        val admin2 = admin2Raw?.takeIf { it != admin1 }
        val fallbackName = info.localizedName?.takeIf { it.isNotBlank() }
        val city = admin2Raw ?: admin1 ?: fallbackName ?: throw ReverseGeocodingException()

        val lastAdmin3 = admin3Areas.lastOrNull()
        val district = lastAdmin3?.localizedName?.takeIf { it.isNotBlank() && it != city }
            ?: if (admin2Raw == null && admin1 != null && fallbackName != null && fallbackName != admin1) {
                fallbackName
            } else {
                null
            }
        val parentAdmin3 = if (admin3Areas.size > 1) {
            admin3Areas[admin3Areas.lastIndex - 1]
        } else {
            null
        }

        val countryId = areas.firstOrNull { it.level == 0 }?.id ?: admin1Area?.id
        val countryCode = resolveCountryCode(countryId, admin1Area?.id)
            ?: throw ReverseGeocodingException()

        return LocationAddressInfo(
            latitude = latitude,
            longitude = longitude,
            timeZoneId = info.timeZone?.takeIf { it.isNotBlank() },
            countryCode = countryCode,
            admin1 = admin1,
            admin1Code = admin1Area?.id?.takeIf { it.isNotBlank() },
            admin2 = admin2,
            admin2Code = admin2Area?.id?.takeIf { it.isNotBlank() },
            admin3 = parentAdmin3?.localizedName?.takeIf {
                it.isNotBlank() && it != city && it != district
            },
            admin3Code = parentAdmin3?.id?.takeIf { it.isNotBlank() },
            city = city,
            district = district,
            cityCode = data.cityCode?.takeIf { it.isNotBlank() } ?: info.cityCode?.takeIf { it.isNotBlank() }
        )
    }

    private fun resolveCountryCode(
        countryId: String?,
        admin1Id: String?,
    ): String? {
        val country = countryId?.trim()?.uppercase(Locale.US)
            ?.takeIf { it.matches(COUNTRY_CODE_REGEX) }
        val admin1 = admin1Id?.trim()?.uppercase(Locale.US)
        return when {
            country != null && country != "CN" && isChineseTerritory(country) -> country
            country == "CN" && admin1 != null && admin1 != "CN" && isChineseTerritory(admin1) -> admin1
            country != null -> country
            admin1 != null && isChineseTerritory(admin1) -> admin1
            else -> null
        }
    }

    private fun isChineseTerritory(countryCode: String?): Boolean {
        return CHINA_COUNTRY_CODES.any { it.equals(countryCode, ignoreCase = true) }
    }

    private fun getDailyDate(
        day: ZuiMeiDaily,
        location: Location,
    ): Date? {
        val fromString = day.date?.let {
            it.toLocalDate(DAILY_ISO_DATE_PATTERN, location.timeZone)
                ?: it.toLocalDate(DAILY_COMPACT_DATE_PATTERN, location.timeZone)
        }
        return fromString ?: day.publictime?.takeIf { it > 0 }?.let { Date(it) }
    }

    private fun String?.toLocalDate(
        pattern: String,
        timeZone: TimeZone,
    ): Date? {
        val value = this?.takeIf { it.isNotBlank() } ?: return null
        return try {
            SimpleDateFormat(pattern, Locale.US).apply {
                this.timeZone = timeZone
                isLenient = false
            }.parse(value)
        } catch (_: ParseException) {
            null
        }
    }

    private fun getLanguage(context: Context): String {
        return if (context.currentLocale.isChinese) "zh-cn" else "en-us"
    }

    companion object {
        private const val API_KEY = "18043c3a4dc002fb339ade933d11bdee"
        private const val WEATHER_BASE_URL = "https://h5-api.zuimeitianqi.com/"
        private const val SEARCH_BASE_URL = "https://zmapp.zuimeitianqi.com/"
        private const val GEO_BASE_URL = "https://share-inner.zuimeitianqi.com/"

        private const val DAILY_COMPACT_DATE_PATTERN = "yyyyMMdd"
        private const val DAILY_ISO_DATE_PATTERN = "yyyy-MM-dd"
        private const val HOURLY_AQI_DATE_PATTERN = "yyyy-MM-dd HH:mm"
        private const val COORDINATE_TOLERANCE = 0.001

        private val COUNTRY_CODE_REGEX = Regex("[A-Za-z]{2}")
        private val CHINA_COUNTRY_CODES = arrayOf("CN", "HK", "MO", "TW")
    }
}
