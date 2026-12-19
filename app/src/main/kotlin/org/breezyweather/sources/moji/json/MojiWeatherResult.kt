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

package org.breezyweather.sources.moji.json

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Response of `GET /cms/official-website/getCityWeatherAndIndex`.
 *
 * Reverse-engineered from the public interfaces of https://www.moji.com/zh-CN.
 * Success is reported by `code == 0`; code 10 means the requested location is
 * outside the query range.
 */
@Serializable
data class MojiWeatherResult(
    val code: Int? = null,
    val msg: String? = null,
    val data: MojiWeatherData? = null,
)

@Serializable
data class MojiWeatherData(
    val current: MojiCurrent? = null,
    val hourly: List<MojiHourly>? = null,
    val daily: List<MojiDaily>? = null,
    val aqi: MojiAqi? = null,
)

@Serializable
data class MojiCurrent(
    /** Current temperature in °C */
    val temp: Double? = null,
    val weather: String? = null,
    @SerialName("weather_id") val weatherId: Int? = null,
    val icon: Int? = null,
    /** Feels-like temperature in °C */
    @SerialName("real_feel") val realFeel: Double? = null,
    /** Relative humidity in % */
    val humidity: Double? = null,
    /** Dew point in °C */
    val dewpoint: Double? = null,
    /** Visibility in meters */
    val vis: Double? = null,
    /** Mean sea level pressure in hPa */
    val mslp: Double? = null,
    /** Cloud cover in % */
    @SerialName("cloud_cover") val cloudCover: Double? = null,
    /** UV index */
    val uvi: Double? = null,
    /** Precipitation during the last hour in mm */
    @SerialName("precip_1h") val precip1h: Double? = null,
    /** Wind speed in km/h */
    val wspd: Double? = null,
    /** Wind direction in degrees (meteorological convention) */
    @SerialName("wind_degrees") val windDegrees: Double? = null,
    @SerialName("sun_rise") val sunRise: String? = null,
    @SerialName("sun_down") val sunDown: String? = null,
    val tips: String? = null,
    @SerialName("obs_time") val obsTime: String? = null,
)

@Serializable
data class MojiHourly(
    /** Local time in the location time zone, `yyyy-MM-dd HH:mm:ss` */
    @SerialName("predict_time") val predictTime: String? = null,
    /** Temperature in °C */
    val temp: Double? = null,
    /** Feels-like temperature in °C */
    @SerialName("real_feel") val realFeel: Double? = null,
    val weather: String? = null,
    @SerialName("weather_id") val weatherId: Int? = null,
    val icon: Int? = null,
    /** Precipitation probability in % */
    val pop: Double? = null,
    /** Precipitation amount in mm */
    val qpf: Double? = null,
    /** Snow amount in mm */
    val snow: Double? = null,
    /** Relative humidity in % */
    val humidity: Double? = null,
    /** Dew point in °C */
    val dewpoint: Double? = null,
    /** Visibility in meters */
    val vis: Double? = null,
    /** Mean sea level pressure in hPa */
    val mslp: Double? = null,
    /** UV index */
    val uvi: Double? = null,
    /** Cloud cover in % */
    val sky: Double? = null,
    /** Wind speed in km/h */
    val wspd: Double? = null,
    /** Wind direction in degrees (meteorological convention) */
    @SerialName("wind_degrees") val windDegrees: Double? = null,
    /** 1 for daytime, 0 for nighttime */
    val day: Int? = null,
    val summary: String? = null,
)

@Serializable
data class MojiDaily(
    /** Local date in the location time zone, `yyyy-MM-dd` */
    @SerialName("predict_date") val predictDate: String? = null,
    /** High temperature in °C */
    @SerialName("temp_high") val tempHigh: Double? = null,
    /** Low temperature in °C */
    @SerialName("temp_low") val tempLow: Double? = null,
    @SerialName("weather_day") val weatherDay: String? = null,
    @SerialName("weather_night") val weatherNight: String? = null,
    @SerialName("weather_id_day") val weatherIdDay: Int? = null,
    @SerialName("weather_id_night") val weatherIdNight: Int? = null,
    @SerialName("icon_day") val iconDay: Int? = null,
    @SerialName("icon_night") val iconNight: Int? = null,
    /** Daytime feels-like temperature in °C */
    @SerialName("realfeel_d") val realFeelDay: Double? = null,
    /** Nighttime feels-like temperature in °C */
    @SerialName("realfeel_n") val realFeelNight: Double? = null,
    /** Overall precipitation probability in % */
    val pop: Double? = null,
    /** Daytime precipitation probability in % */
    @SerialName("pop_day") val popDay: Double? = null,
    /** Nighttime precipitation probability in % */
    @SerialName("pop_night") val popNight: Double? = null,
    /** Full-day precipitation amount in mm (not split by half-day in this API) */
    val qpf: Double? = null,
    /** Relative humidity in % */
    val humidity: Double? = null,
    /** Mean sea level pressure in hPa */
    val mslp: Double? = null,
    /** UV index */
    val uvi: Double? = null,
    /** Daytime cloud cover in % */
    @SerialName("cloud_cover_day") val cloudCoverDay: Double? = null,
    /** Nighttime cloud cover in % */
    @SerialName("cloud_cover_night") val cloudCoverNight: Double? = null,
    /** Daytime wind direction in degrees */
    @SerialName("wind_degrees_day") val windDegreesDay: Double? = null,
    /** Nighttime wind direction in degrees */
    @SerialName("wind_degrees_night") val windDegreesNight: Double? = null,
    /** Daytime wind speed in km/h */
    @SerialName("wspd_day") val wspdDay: Double? = null,
    /** Nighttime wind speed in km/h */
    @SerialName("wspd_night") val wspdNight: Double? = null,
    val tips: String? = null,
    @SerialName("sun_rise") val sunRise: String? = null,
    @SerialName("sun_down") val sunDown: String? = null,
    @SerialName("moon_rise") val moonRise: String? = null,
    @SerialName("moon_down") val moonDown: String? = null,
    @SerialName("moon_phase") val moonPhase: String? = null,
    @SerialName("update_time") val updateTime: String? = null,
)

/**
 * Current air quality. Pollutant concentrations are raw values; the API also
 * provides AQI indices, but Breezy Weather stores concentrations only.
 */
@Serializable
data class MojiAqi(
    val aqi: Double? = null,
    /** PM2.5 in µg/m³ */
    val pm25: Double? = null,
    /** PM10 in µg/m³ */
    val pm10: Double? = null,
    /** SO2 in µg/m³ */
    val so2: Double? = null,
    /** NO2 in µg/m³ */
    val no2: Double? = null,
    /** O3 in µg/m³ */
    val o3: Double? = null,
    /** CO in mg/m³ */
    val co: Double? = null,
    @SerialName("pub_time") val pubTime: String? = null,
)
