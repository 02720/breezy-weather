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

package org.breezyweather.sources.fusion

import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Static mapping between weather-api-eval model ids, Breezy source ids and
 * structural error families.
 *
 * This is intentionally a plain data table instead of reflection: new upstream
 * models are ignored safely until they are explicitly mapped here.
 */
internal object FusionMapping {

    const val FUSION_ID = "fusion"

    val openMeteoModels: List<String> = listOf(
        "best_match",
        "ecmwf_ifs",
        "ecmwf_ifs025",
        "ecmwf_aifs025_single",
        "cma_grapes_global",
        "ncep_gfs_global",
        "ncep_aigfs025",
        "ncep_hgefs025_ensemble_mean",
        "jma_gsm",
        "dwd_icon_global_native",
        "dwd_aicon_global_native",
        "cmc_gem_gdps",
        "meteofrance_arpege_world",
        "ukmo_global_deterministic_10km"
    )

    /** Open-Meteo model names used by the evaluator and the Open-Meteo API. */
    val openMeteoEvalIds: Set<String> = openMeteoModels.toSet()

    /**
     * Calibration domain of weather-api-eval: four stations in Guangxi/Hainan.
     * Coordinates are copied from weather-api-eval `config/stations.yaml`.
     */
    private val calibrationStations: List<Pair<Double, Double>> = listOf(
        23.4783 to 111.304, // wuzhou
        22.2981 to 109.99, // bobai
        23.5431 to 110.419, // pingnan
        18.8006 to 110.327 // wanning
    )

    fun familyOf(evalModelId: String): String = when {
        evalModelId == "best_match" -> "openmeteo_best_match"
        evalModelId == "ecmwf_aifs025_single" -> "ecmwf_ai"
        evalModelId.startsWith("ecmwf_") -> "ecmwf"
        evalModelId.startsWith("ncep_") -> "ncep"
        evalModelId.startsWith("dwd_") -> "dwd"
        evalModelId.startsWith("cma_") -> "cma"
        evalModelId.startsWith("tj_") -> "tianji"
        evalModelId.startsWith("fuxi_") -> "fuxi"
        evalModelId == "fengwu_ghr_9km" -> "fengwu"
        evalModelId == "fengqing_ai" -> "fengqing"
        evalModelId.startsWith("cmc_") -> "cmc"
        evalModelId.startsWith("meteofrance_") -> "meteofrance"
        evalModelId.startsWith("ukmo_") -> "ukmo"
        evalModelId.startsWith("jma_") -> "jma"
        evalModelId == "caiyun_v2_6" -> "caiyun"
        evalModelId == "qweather_v1" -> "qweather"
        evalModelId == "geovis_v1" -> "geovis"
        evalModelId == "accuweather_v1" -> "accuweather"
        evalModelId == "msn_v1" -> "msn"
        evalModelId == "moji_v1" -> "moji"
        evalModelId == "zmtq_v1" -> "zmtq"
        else -> "other"
    }

    private fun isAiModel(evalModelId: String): Boolean {
        return evalModelId.contains("aifs") ||
            evalModelId.contains("aigfs") ||
            evalModelId.contains("aicon") ||
            evalModelId.startsWith("fuxi_") ||
            evalModelId.startsWith("fengwu_") ||
            evalModelId.startsWith("fengqing_") ||
            evalModelId == "tj_t1" ||
            evalModelId == "tj_t1h_ai"
    }

    /**
     * Structural correlation prior used when the upstream correlation matrix has
     * no finite pair, and to shrink the finite matrix entries toward a sane
     * physical prior.
     */
    fun structuralCorrelation(modelA: String, modelB: String): Double {
        if (modelA == modelB) return 1.0

        // Same underlying model, different processing / endpoint.
        if ((modelA == "cma_grapes_global" && modelB == "cma_gfs_ew4all") ||
            (modelA == "cma_gfs_ew4all" && modelB == "cma_grapes_global")
        ) {
            return 0.85
        }

        // best_match is an Open-Meteo blend of the other models.
        if (modelA == "best_match" || modelB == "best_match") {
            return 0.65
        }

        val familyA = familyOf(modelA)
        val familyB = familyOf(modelB)
        if (familyA == familyB) return 0.80

        // AI models and traditional NWP have more independent error mechanisms.
        if (isAiModel(modelA) != isAiModel(modelB)) return 0.35

        return 0.50
    }

    /**
     * Family-balanced prior over the currently available members.
     * Each family gets the same total mass; members of a family share it
     * equally. This prevents the 14 Open-Meteo rows from dominating a uniform
     * fallback simply because they are numerous.
     */
    fun familyPriorWeights(memberIds: List<String>, families: Map<String, String>): DoubleArray {
        if (memberIds.isEmpty()) return DoubleArray(0)
        val groups = memberIds.groupBy { families[it] ?: familyOf(it) }
        val out = DoubleArray(memberIds.size)
        val familyMass = 1.0 / groups.size
        for (i in memberIds.indices) {
            val family = families[memberIds[i]] ?: familyOf(memberIds[i])
            val size = groups[family]?.size ?: 1
            out[i] = familyMass / size
        }
        val sum = out.sum()
        if (sum <= 0.0 || !sum.isFinite()) {
            return DoubleArray(memberIds.size) { 1.0 / memberIds.size }
        }
        return DoubleArray(memberIds.size) { out[it] / sum }
    }

    /** Distance in km from the location to the nearest evaluation station. */
    fun nearestCalibrationStationKm(latitude: Double, longitude: Double): Double {
        if (!latitude.isFinite() || !longitude.isFinite()) return 10_000.0
        if (latitude == 0.0 && longitude == 0.0) return 10_000.0
        return calibrationStations.minOf { (stationLat, stationLon) ->
            haversineKm(latitude, longitude, stationLat, stationLon)
        }
    }

    private fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val earthRadiusKm = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2.0).pow(2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2.0).pow(2)
        return 2.0 * earthRadiusKm * asin(sqrt(a.coerceIn(0.0, 1.0)))
    }
}
