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

package org.breezyweather.sources

import breezyweather.domain.weather.reference.AlertSeverity
import breezyweather.domain.weather.reference.WeatherCode
import io.kotest.matchers.shouldBe
import org.breezyweather.sources.zuimei.getZuiMeiAlertSeverity
import org.breezyweather.sources.zuimei.getZuiMeiWeatherCode
import org.junit.jupiter.api.Test

class ZuiMeiWeatherCodesTest {

    @Test
    fun getWeatherCodeTest() {
        getZuiMeiWeatherCode(1) shouldBe WeatherCode.CLEAR
        getZuiMeiWeatherCode(33) shouldBe WeatherCode.CLEAR
        getZuiMeiWeatherCode(3) shouldBe WeatherCode.PARTLY_CLOUDY
        getZuiMeiWeatherCode(35) shouldBe WeatherCode.PARTLY_CLOUDY
        getZuiMeiWeatherCode(7) shouldBe WeatherCode.CLOUDY
        getZuiMeiWeatherCode(75) shouldBe WeatherCode.CLOUDY
        getZuiMeiWeatherCode(5) shouldBe WeatherCode.HAZE
        getZuiMeiWeatherCode(56) shouldBe WeatherCode.HAZE
        getZuiMeiWeatherCode(11) shouldBe WeatherCode.FOG
        getZuiMeiWeatherCode(74) shouldBe WeatherCode.FOG
        getZuiMeiWeatherCode(12) shouldBe WeatherCode.RAIN
        getZuiMeiWeatherCode(46) shouldBe WeatherCode.RAIN
        getZuiMeiWeatherCode(61) shouldBe WeatherCode.RAIN
        getZuiMeiWeatherCode(15) shouldBe WeatherCode.THUNDERSTORM
        getZuiMeiWeatherCode(45) shouldBe WeatherCode.HAIL
        getZuiMeiWeatherCode(25) shouldBe WeatherCode.SLEET
        getZuiMeiWeatherCode(19) shouldBe WeatherCode.SNOW
        getZuiMeiWeatherCode(76) shouldBe WeatherCode.SNOW
        getZuiMeiWeatherCode(32) shouldBe WeatherCode.WIND
        getZuiMeiWeatherCode(null) shouldBe null
    }

    @Test
    fun getAlertSeverityTest() {
        getZuiMeiAlertSeverity(1, "蓝色") shouldBe AlertSeverity.MINOR
        getZuiMeiAlertSeverity(2, "黄色") shouldBe AlertSeverity.MODERATE
        getZuiMeiAlertSeverity(3, "橙色") shouldBe AlertSeverity.SEVERE
        getZuiMeiAlertSeverity(4, "红色") shouldBe AlertSeverity.EXTREME
        getZuiMeiAlertSeverity(null, "Red") shouldBe AlertSeverity.EXTREME
        getZuiMeiAlertSeverity(null, "unknown") shouldBe AlertSeverity.UNKNOWN
    }
}
