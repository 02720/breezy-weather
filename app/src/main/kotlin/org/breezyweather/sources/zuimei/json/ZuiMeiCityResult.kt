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

import kotlinx.serialization.Serializable

/**
 * Response of `GET https://zmapp.zuimeitianqi.com/zmAppDbServer/searchcityintention`.
 */
@Serializable
data class ZuiMeiCitySearchResult(
    val resultcode: String? = null,
    val resultinfo: String? = null,
    val citys: List<ZuiMeiCitySearchItem>? = null,
)

@Serializable
data class ZuiMeiCitySearchItem(
    val country: ZuiMeiCountry? = null,
    val citycode: String? = null,
    val localizedname: String? = null,
    val localizednameCn: String? = null,
    val localizednameEn: String? = null,
    val level: Int? = null,
    /** Longitude in WGS-84 */
    val co: String? = null,
    /** Latitude in WGS-84 */
    val ca: String? = null,
    val administrativearea: ZuiMeiAdminArea? = null,
    val supplementalAdminAreas: List<ZuiMeiSupplementalAdminArea>? = null,
)

@Serializable
data class ZuiMeiCountry(
    val id: String? = null,
    val localizedname: String? = null,
)

@Serializable
data class ZuiMeiAdminArea(
    val id: String? = null,
    val localizedname: String? = null,
)

@Serializable
data class ZuiMeiSupplementalAdminArea(
    val citycode: String? = null,
    val level: Int? = null,
    val localizedName: String? = null,
    val localizedNameCn: String? = null,
    val localizedNameEn: String? = null,
)

/**
 * Response of `GET https://share-inner.zuimeitianqi.com/locationInfoService/api/city/infoAndParent/geo/...`.
 */
@Serializable
data class ZuiMeiGeoResult(
    val code: String? = null,
    val message: String? = null,
    val data: ZuiMeiGeoData? = null,
)

@Serializable
data class ZuiMeiGeoData(
    val cityCode: String? = null,
    val cityInfo: ZuiMeiGeoCityInfo? = null,
)

@Serializable
data class ZuiMeiGeoCityInfo(
    val cityCode: String? = null,
    val localizedName: String? = null,
    val englishName: String? = null,
    val chineseName: String? = null,
    val timeZone: String? = null,
    val administrativeArea: List<ZuiMeiGeoAdminArea>? = null,
)

@Serializable
data class ZuiMeiGeoAdminArea(
    val id: String? = null,
    val localizedName: String? = null,
    val englishName: String? = null,
    val chineseName: String? = null,
    val level: Int? = null,
)
