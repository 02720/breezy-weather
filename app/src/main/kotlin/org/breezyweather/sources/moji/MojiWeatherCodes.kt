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

import breezyweather.domain.weather.reference.WeatherCode

/**
 * Maps the Moji `icon` code to a Breezy Weather [WeatherCode].
 *
 * The Moji API exposes two independent condition code systems (`icon` and
 * `weather_id`) whose values differ between current, hourly and daily blocks.
 * The icon set is the most consistent one across blocks, so it is preferred,
 * with the localized condition text used as a fallback for unknown icons.
 */
internal fun getMojiWeatherCode(icon: Int?, weatherText: String?): WeatherCode? {
    return getMojiWeatherCodeFromIcon(icon) ?: getMojiWeatherCodeFromText(weatherText)
}

private fun getMojiWeatherCodeFromIcon(icon: Int?): WeatherCode? = when (icon) {
    0, 30 -> WeatherCode.CLEAR
    1, 31 -> WeatherCode.PARTLY_CLOUDY
    2 -> WeatherCode.CLOUDY
    // Showers, rain and the light-to-torrential rain range
    3, 33, 7, 8, 9, 10, 11, 12, 21, 22, 23, 24, 25 -> WeatherCode.RAIN
    4 -> WeatherCode.THUNDERSTORM
    5 -> WeatherCode.HAIL
    // Sleet / freezing rain
    6, 19 -> WeatherCode.SLEET
    // Flurries, snow and the light-to-blizzard range
    13, 14, 15, 16, 17, 26, 27, 28 -> WeatherCode.SNOW
    18, 32 -> WeatherCode.FOG
    // Dust, sandstorm and haze
    20, 29, 46 -> WeatherCode.HAZE
    else -> null
}

private fun getMojiWeatherCodeFromText(weatherText: String?): WeatherCode? {
    val text = weatherText?.trim()?.lowercase() ?: return null
    if (text.isEmpty()) return null
    return when {
        text.contains("冰雹") || text.contains("hail") -> WeatherCode.HAIL
        text.contains("雷") || text.contains("thunder") -> WeatherCode.THUNDERSTORM
        text.contains("雨夹雪") || text.contains("sleet") || text.contains("wintry mix") -> WeatherCode.SLEET
        text.contains("雪") || text.contains("snow") || text.contains("flurr") ||
            text.contains("blizzard") -> WeatherCode.SNOW
        text.contains("雨") || text.contains("rain") || text.contains("shower") ||
            text.contains("drizzle") -> WeatherCode.RAIN
        text.contains("雾") || text.contains("fog") || text.contains("mist") -> WeatherCode.FOG
        text.contains("霾") || text.contains("haze") || text.contains("hazy") ||
            text.contains("沙") || text.contains("尘") || text.contains("dust") ||
            text.contains("sand") -> WeatherCode.HAZE
        text.contains("风") || text.contains("wind") -> WeatherCode.WIND
        text.contains("少云") || text.contains("多云") || text.contains("partly") -> WeatherCode.PARTLY_CLOUDY
        text.contains("阴") || text.contains("cloud") || text.contains("overcast") -> WeatherCode.CLOUDY
        text.contains("晴") || text.contains("clear") || text.contains("sunny") -> WeatherCode.CLEAR
        else -> null
    }
}
