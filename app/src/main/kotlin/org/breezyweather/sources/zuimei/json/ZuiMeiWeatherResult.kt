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

package org.breezyweather.sources.zuimei.json

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Response of `GET https://h5-api.zuimeitianqi.com/h5zh/api/pc//actual`.
 *
 * Reverse-engineered from the public website of zuimeitianqi.com.
 * Success is reported by `code == 0`.
 */
@Serializable
data class ZuiMeiWeatherResult(
    val code: Int? = null,
    val data: ZuiMeiWeatherData? = null,
)

@Serializable
data class ZuiMeiWeatherData(
    val actual: ZuiMeiCurrent? = null,
    val hourly: List<ZuiMeiHourly>? = null,
    val hourAqi: List<ZuiMeiHourlyAqi>? = null,
    val aqi: ZuiMeiAqi? = null,
    val days: ZuiMeiDays? = null,
    val cityInfo: ZuiMeiResponseCityInfo? = null,
)

@Serializable
data class ZuiMeiResponseCityInfo(
    val cityCode: String? = null,
    val timeZone: String? = null,
)

/**
 * Current conditions from the `actual` object.
 *
 * Temperatures are in °C, wind speeds in km/h, visibility in km, pressure in
 * hPa, humidity and cloud cover in %, precipitation in mm and UV as an index.
 */
@Serializable
data class ZuiMeiCurrent(
    val temperature: Double? = null,
    /** Feels-like temperature */
    val realfeel: Double? = null,
    /** Feels-like temperature in shade */
    val feelTemperatureShade: Double? = null,
    val humidity: Double? = null,
    /** Visibility in km */
    val visibility: Double? = null,
    val cloudCover: Double? = null,
    /** Pressure in hPa */
    val pressure: Double? = null,
    /** Wind direction (cardinal) */
    val winddir: String? = null,
    /** Wind speed in km/h */
    val windspeed: Double? = null,
    val winddegrees: Double? = null,
    /** Wind gust speed in km/h */
    val windgustspeed: Double? = null,
    /** Weather condition code */
    val weatherid: Int? = null,
    val weaName: String? = null,
    val uvindex: Double? = null,
)

@Serializable
data class ZuiMeiHourly(
    /** Local forecast hour as a Unix timestamp in milliseconds */
    val date: Long? = null,
    val temp: Double? = null,
    /** Feels-like temperature */
    val realfeel: Double? = null,
    /** Dew point */
    val dewTemp: Double? = null,
    val humidity: Double? = null,
    /** Pressure in hPa */
    val pressure: Double? = null,
    /** Wind speed in km/h */
    val ws: Double? = null,
    /** Wind gust speed in km/h */
    val wsGust: Double? = null,
    val wd: String? = null,
    val cloudCover: Double? = null,
    /** Visibility in km */
    val visibility: Double? = null,
    val uvindex: Double? = null,
    /** Precipitation in mm */
    val precipitation: Double? = null,
    /** Precipitation probability in % */
    val rainprobability: Double? = null,
    val weatherid: Int? = null,
    val weaName: String? = null,
    val isdaynight: Boolean? = null,
)

@Serializable
data class ZuiMeiDays(
    val dailyWeathers: List<ZuiMeiDaily>? = null,
)

@Serializable
data class ZuiMeiDaily(
    /** Local midnight as a Unix timestamp in milliseconds */
    val publictime: Long? = null,
    /** Local date formatted as `yyyy-MM-dd` */
    val date: String? = null,
    val maxtemp: Double? = null,
    val mintemp: Double? = null,
    val realFeelTempMax: Double? = null,
    val realFeelTempMin: Double? = null,
    /** Visibility in km */
    val visibility: Double? = null,
    /** Pressure in hPa */
    val pressure: Double? = null,
    val uvIndex: Double? = null,
    val conditionDay: ZuiMeiDailyCondition? = null,
    val conditionNight: ZuiMeiDailyCondition? = null,
)

@Serializable
data class ZuiMeiDailyCondition(
    val cloudCover: Double? = null,
    val humidity: Double? = null,
    /** Ice amount in mm */
    val ice: Double? = null,
    /** Ice probability in % */
    val iceProb: Double? = null,
    /** Precipitation probability in % */
    val precProb: Double? = null,
    /** Rain amount in mm */
    val rain: Double? = null,
    /** Rain probability in % */
    val rainProb: Double? = null,
    /** Snow amount in mm */
    val snow: Double? = null,
    /** Snow probability in % */
    val snowProb: Double? = null,
    /** Thunderstorm probability in % */
    val thunProb: Double? = null,
    /** Total liquid precipitation in mm */
    val totalLiquid: Double? = null,
    val weatherid: Int? = null,
    val winddir: String? = null,
    /** Wind speed in km/h */
    val windspeed: Double? = null,
    val weaName: String? = null,
)

@Serializable
data class ZuiMeiAqi(
    val pm25: Double? = null,
    val pm10: Double? = null,
    val so2: Double? = null,
    val no2: Double? = null,
    val o3: Double? = null,
    /** Carbon monoxide in mg/m³ */
    val co: Double? = null,
)

@Serializable
data class ZuiMeiHourlyAqi(
    val pm25: Double? = null,
    /** Local time formatted as `yyyy-MM-dd HH:mm` */
    val time: String? = null,
)

/**
 * Response of `GET https://h5-api.zuimeitianqi.com/h5zh/api/pc//warn`.
 */
@Serializable
data class ZuiMeiWarnResult(
    val code: Int? = null,
    val data: ZuiMeiWarnData? = null,
)

@Serializable
data class ZuiMeiWarnData(
    val warnList: List<ZuiMeiWarnItem>? = null,
)

@Serializable
data class ZuiMeiWarnItem(
    val id: String? = null,
    val title: String? = null,
    val content: String? = null,
    val summary: String? = null,
    val level: Int? = null,
    val levelName: String? = null,
    @SerialName("TypeName") val typeName: String? = null,
    /** Publication time as a Unix timestamp in milliseconds */
    val publictime: Long? = null,
    /** Relief time as a Unix timestamp in milliseconds, 0 when not relieved */
    val relievedtime: Long? = null,
    val guide: String? = null,
    val releaseAgency: String? = null,
)
