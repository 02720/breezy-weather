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

package org.breezyweather.sources

import breezyweather.domain.weather.reference.WeatherCode
import io.kotest.matchers.shouldBe
import org.breezyweather.sources.moji.getMojiWeatherCode
import org.junit.jupiter.api.Test

class MojiWeatherCodesTest {

    @Test
    fun getWeatherCodeFromIconTest() {
        // Clear (day/night), partly cloudy (day/night), overcast
        getMojiWeatherCode(0, null) shouldBe WeatherCode.CLEAR
        getMojiWeatherCode(30, null) shouldBe WeatherCode.CLEAR
        getMojiWeatherCode(1, null) shouldBe WeatherCode.PARTLY_CLOUDY
        getMojiWeatherCode(31, null) shouldBe WeatherCode.PARTLY_CLOUDY
        getMojiWeatherCode(2, null) shouldBe WeatherCode.CLOUDY
        // Showers and rain intensity range
        getMojiWeatherCode(3, null) shouldBe WeatherCode.RAIN
        getMojiWeatherCode(7, null) shouldBe WeatherCode.RAIN
        getMojiWeatherCode(8, null) shouldBe WeatherCode.RAIN
        getMojiWeatherCode(12, null) shouldBe WeatherCode.RAIN
        getMojiWeatherCode(33, null) shouldBe WeatherCode.RAIN
        // Thunderstorm, hail, sleet, freezing rain
        getMojiWeatherCode(4, null) shouldBe WeatherCode.THUNDERSTORM
        getMojiWeatherCode(5, null) shouldBe WeatherCode.HAIL
        getMojiWeatherCode(6, null) shouldBe WeatherCode.SLEET
        getMojiWeatherCode(19, null) shouldBe WeatherCode.SLEET
        // Snow intensity range
        getMojiWeatherCode(13, null) shouldBe WeatherCode.SNOW
        getMojiWeatherCode(14, null) shouldBe WeatherCode.SNOW
        getMojiWeatherCode(17, null) shouldBe WeatherCode.SNOW
        getMojiWeatherCode(28, null) shouldBe WeatherCode.SNOW
        // Fog and haze/dust
        getMojiWeatherCode(32, null) shouldBe WeatherCode.FOG
        getMojiWeatherCode(46, null) shouldBe WeatherCode.HAZE
        getMojiWeatherCode(20, null) shouldBe WeatherCode.HAZE
        getMojiWeatherCode(null, null) shouldBe null
    }

    @Test
    fun getWeatherCodeFromTextFallbackTest() {
        // Unknown icon codes fall back to the localized condition text
        getMojiWeatherCode(999, "雷阵雨") shouldBe WeatherCode.THUNDERSTORM
        getMojiWeatherCode(999, "冰雹") shouldBe WeatherCode.HAIL
        getMojiWeatherCode(999, "雨夹雪") shouldBe WeatherCode.SLEET
        getMojiWeatherCode(999, "中雪") shouldBe WeatherCode.SNOW
        getMojiWeatherCode(999, "小雨") shouldBe WeatherCode.RAIN
        getMojiWeatherCode(999, "雾") shouldBe WeatherCode.FOG
        getMojiWeatherCode(999, "霾") shouldBe WeatherCode.HAZE
        getMojiWeatherCode(999, "大风") shouldBe WeatherCode.WIND
        getMojiWeatherCode(999, "多云") shouldBe WeatherCode.PARTLY_CLOUDY
        getMojiWeatherCode(999, "阴") shouldBe WeatherCode.CLOUDY
        getMojiWeatherCode(999, "晴") shouldBe WeatherCode.CLEAR

        // en-US responses
        getMojiWeatherCode(999, "Partly sunny w/ showers") shouldBe WeatherCode.RAIN
        getMojiWeatherCode(999, "Mostly cloudy w/ flurries") shouldBe WeatherCode.SNOW
        getMojiWeatherCode(999, "Partly sunny") shouldBe WeatherCode.PARTLY_CLOUDY
        getMojiWeatherCode(999, "Mostly cloudy") shouldBe WeatherCode.CLOUDY
        getMojiWeatherCode(999, "Hazy moonlight") shouldBe WeatherCode.HAZE
        getMojiWeatherCode(999, "Clear") shouldBe WeatherCode.CLEAR
        getMojiWeatherCode(999, "Unknown condition") shouldBe null
    }
}
