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

import breezyweather.domain.weather.reference.AlertSeverity
import breezyweather.domain.weather.reference.WeatherCode
import java.util.Locale

/**
 * Maps the ZuiMei `wid` weather code to a Breezy Weather [WeatherCode].
 *
 * Codes 1-44 follow the AccuWeather-style icon set used by the website, with
 * codes 45-76 extending it for fine-grained Chinese rain, snow, fog, haze and
 * dust intensities (see the `getWeaByCode()` helper in the website frontend).
 * Unknown codes return null, which lets the app infer a condition from the
 * remaining measurements.
 */
internal fun getZuiMeiWeatherCode(code: Int?): WeatherCode? = when (code) {
    // Clear / mostly clear / hot / cold
    1, 2, 30, 31, 33, 34 -> WeatherCode.CLEAR
    // Partly sunny / intermittent or mostly cloudy (but not overcast)
    3, 4, 6, 35, 36, 38 -> WeatherCode.PARTLY_CLOUDY
    // Cloudy / overcast
    7, 8, 75 -> WeatherCode.CLOUDY
    // Haze, dust and sandstorms
    5, 37, 56, 65, 66, 67, 70, 71, 72 -> WeatherCode.HAZE
    // Fog and mist
    11, 68, 69, 73, 74 -> WeatherCode.FOG
    // Showers and all rain intensities
    12, 13, 14, 18, 39, 40, 46, 47, 48, 49, 50, 51, 57, 58, 59, 60, 61 -> WeatherCode.RAIN
    // Thunderstorms
    15, 16, 17, 41, 42 -> WeatherCode.THUNDERSTORM
    // Rain with hail
    45 -> WeatherCode.HAIL
    // Ice, sleet and freezing rain
    24, 25, 26 -> WeatherCode.SLEET
    // Flurries, snow, blizzard and blowing snow
    19, 20, 21, 22, 23, 43, 44, 52, 53, 54, 55, 62, 63, 64, 76 -> WeatherCode.SNOW
    // Windy
    32 -> WeatherCode.WIND
    else -> null
}

/**
 * Maps a ZuiMei alert `level` (1 blue, 2 yellow, 3 orange, 4 red) to a Breezy
 * [AlertSeverity], falling back to the localized level name when needed.
 */
internal fun getZuiMeiAlertSeverity(
    level: Int?,
    levelName: String?,
): AlertSeverity = when (level) {
    1 -> AlertSeverity.MINOR
    2 -> AlertSeverity.MODERATE
    3 -> AlertSeverity.SEVERE
    4 -> AlertSeverity.EXTREME
    else -> {
        val name = levelName?.lowercase(Locale.ROOT).orEmpty()
        when {
            name.contains("红") || name.contains("red") -> AlertSeverity.EXTREME
            name.contains("橙") || name.contains("orange") -> AlertSeverity.SEVERE
            name.contains("黄") || name.contains("yellow") -> AlertSeverity.MODERATE
            name.contains("蓝") || name.contains("blue") ||
                name.contains("白") || name.contains("white") -> AlertSeverity.MINOR
            else -> AlertSeverity.UNKNOWN
        }
    }
}
