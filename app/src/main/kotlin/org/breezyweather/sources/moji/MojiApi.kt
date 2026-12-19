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

import io.reactivex.rxjava3.core.Observable
import org.breezyweather.sources.moji.json.MojiCityDataResult
import org.breezyweather.sources.moji.json.MojiCitySearchResult
import org.breezyweather.sources.moji.json.MojiWeatherResult
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Headers
import retrofit2.http.Query

/**
 * Moji Weather (墨迹天气) web API.
 *
 * Reverse-engineered from the Nuxt frontend of https://www.moji.com/zh-CN.
 * All endpoints are unauthenticated GET requests and answer with HTTP 200,
 * reporting errors in the JSON `code` field (0 = success).
 *
 * Last checked: 2026-12-19
 */
interface MojiApi {

    /**
     * Single call returning current conditions, 25-hour hourly forecast,
     * 16-day daily forecast and current air quality.
     *
     * At least one of `cityId`, or `lat`+`lon`, is required. Supplying all three
     * matches the official website request and is the most reliable.
     */
    @Headers(
        "Content-Type: application/json",
        "Referer: https://www.moji.com/",
        "User-Agent: Mozilla/5.0"
    )
    @GET("cms/official-website/getCityWeatherAndIndex")
    fun getWeather(
        @Header("x-Language") language: String,
        @Query("cityId") cityId: Int?,
        @Query("lat") latitude: Double?,
        @Query("lon") longitude: Double?,
    ): Observable<MojiWeatherResult>

    /**
     * City metadata, including the official `country_code` and time zone name.
     * Called by coordinates, this resolves the nearest Moji city id used by
     * [getWeather] and also powers reverse geocoding.
     */
    @Headers(
        "Content-Type: application/json",
        "Referer: https://www.moji.com/",
        "User-Agent: Mozilla/5.0"
    )
    @GET("cms/official-website/getCityData")
    fun getCityData(
        @Header("x-Language") language: String,
        @Query("cityId") cityId: Int?,
        @Query("lat") latitude: Double?,
        @Query("lon") longitude: Double?,
    ): Observable<MojiCityDataResult>

    /**
     * Keyword search for cities and districts.
     */
    @Headers(
        "Content-Type: application/json",
        "Referer: https://www.moji.com/",
        "User-Agent: Mozilla/5.0"
    )
    @GET("system/new/area/citySearch")
    fun searchCities(
        @Header("x-Language") language: String,
        @Query("keywords") keywords: String,
        @Query("pageNo") pageNo: Int,
        @Query("pageSize") pageSize: Int,
    ): Observable<MojiCitySearchResult>
}
