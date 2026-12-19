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
 * Response of `GET /system/new/area/citySearch`.
 */
@Serializable
data class MojiCitySearchResult(
    val code: Int? = null,
    val msg: String? = null,
    val data: List<MojiCitySearchItem>? = null,
)

@Serializable
data class MojiCitySearchItem(
    val cityId: Int? = null,
    val name: String? = null,
    val localName: String? = null,
    val pname: String? = null,
    val counname: String? = null,
    val localCounname: String? = null,
    /** Latitude as a string, e.g. "39.904138" */
    val lat: String? = null,
    /** Longitude as a string, e.g. "116.407112" */
    val lon: String? = null,
)

/**
 * Response of `GET /cms/official-website/getCityData`.
 */
@Serializable
data class MojiCityDataResult(
    val code: Int? = null,
    val msg: String? = null,
    val data: MojiCityData? = null,
)

@Serializable
data class MojiCityData(
    val city: MojiCity? = null,
)

@Serializable
data class MojiCity(
    val id: Int? = null,
    val name: String? = null,
    val enname: String? = null,
    val latitude: Double? = null,
    /** The API genuinely spells this field `longtitude` */
    @SerialName("longtitude") val longitude: Double? = null,
    @SerialName("country_code") val countryCode: String? = null,
    @SerialName("country_name") val countryName: String? = null,
    /** Comma-separated parent names, e.g. "广东省,深圳市" or "北京市" */
    @SerialName("parent_names") val parentNames: String? = null,
    @SerialName("time_zone_name") val timeZoneName: String? = null,
)
