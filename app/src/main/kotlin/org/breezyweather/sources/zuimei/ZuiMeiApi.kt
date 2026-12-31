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

import io.reactivex.rxjava3.core.Observable
import org.breezyweather.sources.zuimei.json.ZuiMeiCitySearchResult
import org.breezyweather.sources.zuimei.json.ZuiMeiGeoResult
import org.breezyweather.sources.zuimei.json.ZuiMeiWarnResult
import org.breezyweather.sources.zuimei.json.ZuiMeiWeatherResult
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * ZuiMei Weather (最美天气) public web/mobile APIs.
 *
 * These are the public interfaces used by https://www.zuimeitianqi.com/ and its
 * mobile apps. They require no account or personal API key.
 *
 * Last checked: 2026-12-31
 */
interface ZuiMeiWeatherApi {

    /**
     * Current conditions, up to 360-hour hourly forecast, 17-day day/night
     * forecast (first entry is yesterday), current air quality and hourly AQI.
     * The endpoint requires the ZuiMei city code as `cityId`.
     */
    @GET("h5zh/api/pc//actual")
    fun getActual(
        @Query("cityId") cityId: String,
    ): Observable<ZuiMeiWeatherResult>

    /**
     * Active weather warnings for a city.
     */
    @GET("h5zh/api/pc//warn")
    fun getWarn(
        @Query("cityId") cityId: String,
    ): Observable<ZuiMeiWarnResult>
}

interface ZuiMeiSearchApi {

    /**
     * Keyword city/place search. The response lists cities, districts and POIs;
     * `co`/`ca` are WGS-84 coordinates while `co_gcj02`/`ca_gcj02` are not used.
     */
    @GET("zmAppDbServer/searchcityintention")
    fun searchCities(
        @Query("q") query: String,
        @Query("apikey") apiKey: String,
        @Query("gzip") gzip: Int,
        @Query("language") language: String,
        @Query("cityType") cityType: Int,
    ): Observable<ZuiMeiCitySearchResult>
}

interface ZuiMeiGeoApi {

    /**
     * Reverse geocoding: nearest administrative city/district, timezone and
     * ZuiMei city code for WGS-84 coordinates.
     */
    @GET("locationInfoService/api/city/infoAndParent/geo/{language}/{lnglat}")
    fun getNearestLocation(
        @Path("language") language: String,
        @Path(value = "lnglat", encoded = true) lnglat: String,
        @Query("codeType") codeType: Int,
        @Query("cityLevel") cityLevel: Int,
    ): Observable<ZuiMeiGeoResult>
}
