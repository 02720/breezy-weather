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

import breezyweather.domain.location.model.Location
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sqrt

/**
 * Converts raw evaluation metrics into per-lead fusion weights.
 *
 * First principles:
 * 1. Temperature errors are approximated by their debiased second moment:
 *    σ² = max(RMSE² − MBE², floor²). This separates correctable bias from
 *    irreducible random error.
 * 2. Weights minimize wᵀΣw under the capped simplex constraint. Covariance uses
 *    the upstream error-correlation matrix when available, shrunk toward a
 *    structural family prior and regularized to be positive definite.
 * 3. Small/uncertain evidence is shrunk toward a family-balanced prior instead
 *    of allowing one noisy source to dominate.
 * 4. Precipitation occurrence (ETS/contingency) and amount (relative MAE) are
 *    weighted separately, and occurrence probabilities are calibrated from
 *    POD/FAR/accuracy rather than treating a deterministic 0/1 as a probability.
 * 5. Away from the four South-China evaluation stations, evaluation weights and
 *    bias corrections are progressively shrunk toward neutral values. Model
 *    skill transfers partially; local bias does not.
 */
internal class FusionWeightEngine {

    private enum class MetricKind {
        TEMPERATURE,
        PRECIPITATION
    }

    private data class Evidence(
        val cell: EvalMetricCell,
        val confidence: Double,
        /** True when `cell.n` counts hourly forecast pairs rather than days. */
        val hourlySample: Boolean
    )

    fun buildTable(
        snapshot: EvalSnapshot,
        memberIds: List<String>,
        families: Map<String, String>,
        location: Location,
        nowMillis: Long = System.currentTimeMillis()
    ): FusionWeightTable {
        if (memberIds.isEmpty()) {
            return FusionWeightTable(
                evidenceKind = snapshot.evidenceKind,
                diagnostics = listOf("no_members")
            )
        }

        val referenceTime = snapshot.exportedAtMillis
            ?: snapshot.fetchedAtMillis.takeIf { it > 0L }
            ?: nowMillis
        val ageHours = ((nowMillis - referenceTime).coerceAtLeast(0L)) / HOUR_MILLIS.toDouble()
        val baseFreshness = when {
            ageHours <= 24.0 -> 1.0
            ageHours <= 72.0 -> 0.9
            ageHours <= 24.0 * 7.0 -> 0.75
            ageHours <= 24.0 * 30.0 -> 0.55
            else -> 0.35
        }
        val freshness = if (snapshot.stale) baseFreshness * 0.7 else baseFreshness

        val distanceKm = FusionMapping.nearestCalibrationStationKm(
            location.latitude,
            location.longitude
        )
        // Model ranking is partially transferable globally, so keep at least
        // 50% of the evaluation signal. Local bias is not transferable and is
        // faded out completely over ~1000-1500 km.
        val regionWeightTrust = 0.5 + 0.5 * exp(-(distanceKm / 1200.0).pow(2))
        val regionBiasTrust = exp(-(distanceKm / 800.0).pow(2))
        val weightTrust = (freshness * regionWeightTrust).coerceIn(0.0, 1.0)
        val biasTrust = (freshness * regionBiasTrust).coerceIn(0.0, 1.0)

        val stationTemp = aggregateStationMetrics(snapshot, MetricKind.TEMPERATURE)
        val stationPrecip = aggregateStationMetrics(snapshot, MetricKind.PRECIPITATION)

        val byLead = (1..16).associateWith { lead ->
            buildLeadWeights(
                snapshot = snapshot,
                memberIds = memberIds,
                families = families,
                lead = lead,
                stationTemp = stationTemp,
                stationPrecip = stationPrecip,
                weightTrust = weightTrust,
                biasTrust = biasTrust
            )
        }

        val diagnostics = mutableListOf(
            "evidence=${snapshot.evidenceKind}",
            "age_h=${"%.1f".format(ageHours)}",
            "distance_km=${"%.0f".format(distanceKm)}",
            "weight_trust=${"%.2f".format(weightTrust)}",
            "bias_trust=${"%.2f".format(biasTrust)}"
        )
        if (snapshot.correlation == null) diagnostics += "correlation=structural_prior"
        if (snapshot.stale) diagnostics += "snapshot=stale"

        return FusionWeightTable(
            byLead = byLead,
            snapshotAgeHours = ageHours,
            weightTrust = weightTrust,
            biasTrust = biasTrust,
            evidenceKind = snapshot.evidenceKind,
            diagnostics = diagnostics
        )
    }

    private fun buildLeadWeights(
        snapshot: EvalSnapshot,
        memberIds: List<String>,
        families: Map<String, String>,
        lead: Int,
        stationTemp: Map<String, EvalMetricCell>,
        stationPrecip: Map<String, EvalMetricCell>,
        weightTrust: Double,
        biasTrust: Double
    ): LeadWeightSet {
        val count = memberIds.size

        val tempEvidence = arrayOfNulls<Evidence>(count)
        val precipEvidence = arrayOfNulls<Evidence>(count)
        val tempEffN = DoubleArray(count)
        val precipEffN = DoubleArray(count)
        val tempVariances = arrayOfNulls<Double>(count)
        val occVariances = arrayOfNulls<Double>(count)
        val amtVariances = arrayOfNulls<Double>(count)
        val appliedTempBias = DoubleArray(count)

        for (i in 0 until count) {
            val model = memberIds[i]

            val temp = findEvidence(
                snapshot = snapshot,
                track = EvalTrack.HOURLY,
                lead = lead,
                modelId = model,
                kind = MetricKind.TEMPERATURE,
                stationAggregated = stationTemp
            )
            tempEvidence[i] = temp
            if (temp != null) {
                tempEffN[i] = effectiveSampleSize(temp)
                // Use the same bias-correction fraction that will actually be
                // applied when fusing. The theoretical debiased variance
                // rmse² - mbe² is only valid if the bias is fully removed;
                // otherwise the residual bias must remain in the error moment.
                val evidenceFactor = shrink(tempEffN[i], 50.0)
                val rawMbe = temp.cell.mbe
                val appliedBias = if (rawMbe != null) {
                    (rawMbe * 0.5 * evidenceFactor * biasTrust).coerceIn(-4.0, 4.0)
                } else {
                    0.0
                }
                appliedTempBias[i] = appliedBias
                tempVariances[i] = temperatureVariance(
                    cell = temp.cell,
                    appliedBias = appliedBias
                )
            }

            val precip = findEvidence(
                snapshot = snapshot,
                track = EvalTrack.HOURLY,
                lead = lead,
                modelId = model,
                kind = MetricKind.PRECIPITATION,
                stationAggregated = stationPrecip
            )
            precipEvidence[i] = precip
            if (precip != null) {
                precipEffN[i] = effectiveSampleSize(precip)
                occVariances[i] = occurrenceVariance(precip.cell)
                amtVariances[i] = amountVariance(precip.cell)
            }
        }

        val tempWeights = computeWeights(
            memberIds = memberIds,
            families = families,
            lead = lead,
            variances = tempVariances.toList(),
            effectiveNs = tempEffN.toList(),
            correlation = snapshot.correlation,
            weightTrust = weightTrust,
            corrShrinkFloor = 0.35,
            kappa = 50.0,
            sigmaShrinkK = 20.0
        )

        val occWeights = computeWeights(
            memberIds = memberIds,
            families = families,
            lead = lead,
            variances = occVariances.toList(),
            effectiveNs = precipEffN.toList(),
            correlation = snapshot.correlation,
            weightTrust = weightTrust,
            corrShrinkFloor = 0.45,
            kappa = 30.0,
            sigmaShrinkK = 20.0,
            fallback = tempWeights
        )

        val amtWeights = computeWeights(
            memberIds = memberIds,
            families = families,
            lead = lead,
            variances = amtVariances.toList(),
            effectiveNs = precipEffN.toList(),
            correlation = snapshot.correlation,
            weightTrust = weightTrust,
            corrShrinkFloor = 0.45,
            kappa = 30.0,
            sigmaShrinkK = 20.0,
            fallback = occWeights
        )

        val tempMap = linkedMapOf<String, Double>()
        val biasMap = linkedMapOf<String, Double>()
        val occMap = linkedMapOf<String, Double>()
        val amtMap = linkedMapOf<String, Double>()
        val amtScaleMap = linkedMapOf<String, Double>()
        val q0Map = linkedMapOf<String, Double>()
        val q1Map = linkedMapOf<String, Double>()

        for (i in 0 until count) {
            val model = memberIds[i]
            tempMap[model] = tempWeights[i]
            occMap[model] = occWeights[i]
            amtMap[model] = amtWeights[i]

            biasMap[model] = appliedTempBias[i]

            val precipCell = precipEvidence[i]?.cell
            val amtBias = precipCell?.amtBias
            amtScaleMap[model] = if (amtBias != null && amtBias > 0.0) {
                val evidenceFactor = shrink(precipEffN[i], 30.0)
                val denominator = 1.0 + 0.5 * evidenceFactor * biasTrust * (amtBias - 1.0)
                (1.0 / denominator.coerceAtLeast(0.1)).coerceIn(0.5, 2.0)
            } else {
                1.0
            }

            val calibrated = precipCell?.let { calibratedContingency(it, hourly = true) }
            if (calibrated != null) {
                q0Map[model] = calibrated.first
                q1Map[model] = calibrated.second
            } else {
                q0Map[model] = DEFAULT_HOURLY_Q0
                q1Map[model] = DEFAULT_HOURLY_Q1
            }
        }

        return LeadWeightSet(
            temperature = tempMap,
            temperatureBias = biasMap,
            precipOccurrence = occMap,
            precipAmount = amtMap,
            precipAmountScale = amtScaleMap,
            precipQ0 = q0Map,
            precipQ1 = q1Map
        )
    }

    private fun computeWeights(
        memberIds: List<String>,
        families: Map<String, String>,
        lead: Int,
        variances: List<Double?>,
        effectiveNs: List<Double>,
        correlation: CorrelationMatrix?,
        weightTrust: Double,
        corrShrinkFloor: Double,
        kappa: Double,
        sigmaShrinkK: Double,
        fallback: DoubleArray? = null
    ): DoubleArray {
        val n = memberIds.size
        if (n == 0) return DoubleArray(0)

        val prior = FusionMapping.familyPriorWeights(memberIds, families)
        val validVariances = variances.filterNotNull().filter { it.isFinite() && it > 0.0 }
        if (validVariances.isEmpty()) {
            return (fallback ?: prior).normalized()
        }
        val medianVariance = FusionMath.median(validVariances) ?: 1.0

        val sigmas = DoubleArray(n)
        val evidenceFactors = DoubleArray(n)
        for (i in 0 until n) {
            val rawVariance = variances[i]
            val effectiveN = effectiveNs.getOrElse(i) { 0.0 }.coerceAtLeast(0.0)
            val varianceShrink = shrink(effectiveN, sigmaShrinkK)
            val shrunkVariance = if (rawVariance != null && rawVariance.isFinite() && rawVariance > 0.0) {
                varianceShrink * rawVariance + (1.0 - varianceShrink) * medianVariance
            } else {
                // Unknown evidence is penalized relative to observed members.
                medianVariance * 1.3
            }
            sigmas[i] = sqrt(shrunkVariance.coerceAtLeast(MIN_VARIANCE))
            evidenceFactors[i] = shrink(effectiveN, kappa)
        }

        val covariance = buildCovariance(
            memberIds = memberIds,
            sigmas = sigmas,
            correlation = correlation,
            lead = lead,
            corrShrinkFloor = corrShrinkFloor
        )
        val qpWeights = FusionMath.solveMinVarianceWeights(
            covariance = covariance,
            cap = FusionMath.adaptiveCap(n)
        )

        val finalWeights = DoubleArray(n) { i ->
            val mix = (evidenceFactors[i] * weightTrust).coerceIn(0.0, 1.0)
            mix * qpWeights[i] + (1.0 - mix) * prior[i]
        }
        return finalWeights.normalized()
    }

    private fun buildCovariance(
        memberIds: List<String>,
        sigmas: DoubleArray,
        correlation: CorrelationMatrix?,
        lead: Int,
        corrShrinkFloor: Double
    ): Array<DoubleArray> {
        // weather-api-eval's correlation matrix is estimated over leads 1-10.
        // Beyond that range, lean more on the structural prior.
        val observedWeight = if (lead <= 10) 0.65 else 0.35
        val n = memberIds.size
        val rawCorrelation = Array(n) { i ->
            DoubleArray(n) { j ->
                if (i == j) {
                    1.0
                } else {
                    val modelA = memberIds[i]
                    val modelB = memberIds[j]
                    val prior = FusionMapping.structuralCorrelation(modelA, modelB)
                    val observed = correlation?.get(modelA, modelB)
                    // Shrink observed correlation toward the structural prior so
                    // one noisy pair cannot create an extreme covariance entry.
                    val blended = if (observed != null) {
                        observedWeight * observed + (1.0 - observedWeight) * prior
                    } else {
                        prior
                    }
                    blended.coerceIn(-0.95, 0.95)
                }
            }
        }
        val positiveDefinite = FusionMath.ensurePositiveDefiniteCorrelation(
            correlation = rawCorrelation,
            startShrink = corrShrinkFloor
        )
        return Array(n) { i ->
            DoubleArray(n) { j ->
                positiveDefinite[i][j] * sigmas[i] * sigmas[j]
            }
        }
    }

    private fun findEvidence(
        snapshot: EvalSnapshot,
        track: EvalTrack,
        lead: Int,
        modelId: String,
        kind: MetricKind,
        stationAggregated: Map<String, EvalMetricCell>
    ): Evidence? {
        val boards = when (track) {
            EvalTrack.HOURLY -> snapshot.hourly
            EvalTrack.DAILY -> snapshot.daily
        }
        if (boards.isNotEmpty()) {
            boards[lead]?.get(modelId)?.takeIf { matches(it, kind) }?.let {
                return Evidence(it, 1.0, hourlySample = track == EvalTrack.HOURLY)
            }
            // Evidence is sparse at long leads. Carry the nearest lead metric
            // forward with a decaying confidence instead of dropping a source
            // that still produces a valid 16-day forecast.
            for (distance in 1..15) {
                val confidence = 0.85.pow(distance)
                val lower = lead - distance
                if (lower >= 1) {
                    boards[lower]?.get(modelId)?.takeIf { matches(it, kind) }?.let {
                        return Evidence(it, confidence, hourlySample = track == EvalTrack.HOURLY)
                    }
                }
                val higher = lead + distance
                if (higher <= 16) {
                    boards[higher]?.get(modelId)?.takeIf { matches(it, kind) }?.let {
                        return Evidence(it, confidence, hourlySample = track == EvalTrack.HOURLY)
                    }
                }
            }
        }

        // Fallback 1: if the hourly track is completely unavailable, the daily
        // board is still raw temperature/precipitation evidence. Use it with a
        // deliberately low confidence; never mix tracks when hourly data exists.
        if (track == EvalTrack.HOURLY && snapshot.hourly.isEmpty() && snapshot.daily.isNotEmpty()) {
            snapshot.daily[lead]?.get(modelId)?.takeIf { matches(it, kind) }?.let {
                return Evidence(it, 0.30, hourlySample = false)
            }
        }

        // Fallback 2: scorecard (time-independent 24h/72h/all aggregates).
        val scorecard = snapshot.scorecard[modelId]
        if (scorecard != null) {
            val keys = scorecardKeys(kind, lead)
            for (key in keys) {
                scorecard[key]?.takeIf { matches(it, kind) }?.let {
                    return Evidence(it, 0.35, hourlySample = true)
                }
            }
        }

        // Fallback 3: median of per-station raw metrics.
        stationAggregated[modelId]?.takeIf { matches(it, kind) }?.let {
            return Evidence(it, 0.25, hourlySample = true)
        }
        return null
    }

    private fun matches(cell: EvalMetricCell, kind: MetricKind): Boolean {
        return when (kind) {
            MetricKind.TEMPERATURE -> cell.hasTemperature
            MetricKind.PRECIPITATION -> cell.hasPrecipitation
        }
    }

    private fun scorecardKeys(kind: MetricKind, lead: Int): List<String> {
        return if (kind == MetricKind.TEMPERATURE) {
            when {
                lead <= 1 -> listOf("temp_24h", "temp_72h", "temp_all")
                lead <= 3 -> listOf("temp_72h", "temp_all")
                else -> listOf("temp_all")
            }
        } else {
            when {
                lead <= 1 -> listOf("precip_24h", "precip_72h", "precip_all")
                lead <= 3 -> listOf("precip_72h", "precip_all")
                else -> listOf("precip_all")
            }
        }
    }

    private fun aggregateStationMetrics(
        snapshot: EvalSnapshot,
        kind: MetricKind
    ): Map<String, EvalMetricCell> {
        if (snapshot.perStation.isEmpty()) return emptyMap()
        val models = snapshot.perStation.values.flatMap { it.keys }.toSet()
        val result = linkedMapOf<String, EvalMetricCell>()
        for (model in models) {
            val cells = snapshot.perStation.values.mapNotNull { station ->
                val metrics = station[model] ?: return@mapNotNull null
                when (kind) {
                    MetricKind.TEMPERATURE -> metrics.temp
                    MetricKind.PRECIPITATION -> metrics.precip
                }
            }.filter { matches(it, kind) }
            if (cells.isEmpty()) continue
            result[model] = EvalMetricCell(
                rmse = FusionMath.median(cells.mapNotNull { it.rmse }),
                mae = FusionMath.median(cells.mapNotNull { it.mae }),
                mbe = FusionMath.median(cells.mapNotNull { it.mbe }),
                slope = FusionMath.median(cells.mapNotNull { it.slope }),
                acc2 = FusionMath.median(cells.mapNotNull { it.acc2 }),
                r = FusionMath.median(cells.mapNotNull { it.r }),
                ets = FusionMath.median(cells.mapNotNull { it.ets }),
                ts = FusionMath.median(cells.mapNotNull { it.ts }),
                pod = FusionMath.median(cells.mapNotNull { it.pod }),
                far = FusionMath.median(cells.mapNotNull { it.far }),
                accr = FusionMath.median(cells.mapNotNull { it.accr }),
                bias = FusionMath.median(cells.mapNotNull { it.bias }),
                amtMae = FusionMath.median(cells.mapNotNull { it.amtMae }),
                amtBias = FusionMath.median(cells.mapNotNull { it.amtBias }),
                n = FusionMath.median(cells.mapNotNull { it.n }),
                nEff = FusionMath.median(cells.mapNotNull { it.nEff })
            )
        }
        return result
    }

    private fun effectiveSampleSize(evidence: Evidence): Double {
        val cell = evidence.cell
        val nEff = cell.nEff
        val n = cell.n
        val raw = when {
            nEff != null -> nEff
            n != null -> if (evidence.hourlySample) n / 24.0 else n
            else -> 0.0
        }
        val qualifiedFactor = if (cell.qualified == false) 0.33 else 1.0
        return (raw * qualifiedFactor * evidence.confidence).coerceAtLeast(0.0)
    }

    private fun temperatureVariance(
        cell: EvalMetricCell,
        appliedBias: Double
    ): Double? {
        val rmse = cell.rmse
        val mbe = cell.mbe ?: 0.0
        if (rmse != null && rmse.isFinite() && rmse >= 0.0) {
            // E[(e - appliedBias)²] = rmse² - 2·mbe·appliedBias + appliedBias²
            val residualMoment = rmse * rmse - 2.0 * mbe * appliedBias + appliedBias * appliedBias
            return max(residualMoment, MIN_TEMPERATURE_VARIANCE)
        }
        val mae = cell.mae
        if (mae != null && mae.isFinite() && mae >= 0.0) {
            val sigma = mae * SQRT_HALF_PI
            return max(sigma * sigma, MIN_TEMPERATURE_VARIANCE)
        }
        return null
    }

    private fun occurrenceVariance(cell: EvalMetricCell): Double? {
        // Prefer a Brier-skill proxy derived from the raw contingency table.
        // For calibrated two-level probabilities this is exactly the Brier
        // skill score, which is the loss we want for precipitation occurrence.
        val pod = cell.pod
        val far = cell.far
        val accuracy = cell.accr
        val frequencyBias = cell.bias
        if (pod != null && far != null && accuracy != null && frequencyBias != null) {
            val denominator = far * frequencyBias + (1.0 - pod)
            if (denominator > 1e-6) {
                val p0 = ((1.0 - accuracy) / denominator).coerceIn(0.001, 0.999)
                val forecastEventRate = (frequencyBias * p0).coerceIn(0.0, 1.0)
                // A near-one forecast event rate makes q0 unstable; fall back
                // to ETS/TS rather than trusting a degenerate contingency table.
                if (forecastEventRate < 0.999) {
                    val q1 = (1.0 - far).coerceIn(0.0, 1.0)
                    val q0 = ((1.0 - pod) * p0 / (1.0 - forecastEventRate)).coerceIn(0.0, 1.0)
                    val baseVariance = p0 * (1.0 - p0)
                    if (baseVariance > 1e-9) {
                        val numerator = forecastEventRate * (q1 - p0).pow(2) +
                            (1.0 - forecastEventRate) * (q0 - p0).pow(2)
                        val bss = numerator / baseVariance
                        return (1.0 - bss.coerceIn(-1.0, 0.95)).coerceAtLeast(0.05)
                    }
                }
            }
        }

        val ets = cell.ets
        if (ets != null && ets.isFinite()) {
            return (1.0 - ets.coerceIn(-0.5, 0.95)).coerceAtLeast(0.05)
        }
        val ts = cell.ts
        if (ts != null && ts.isFinite()) {
            return (1.0 - ts.coerceIn(-0.5, 0.95)).coerceAtLeast(0.05)
        }
        val bias = cell.bias
        if (bias != null && bias.isFinite() && bias > 0.0) {
            return (1.0 + abs(ln(bias.coerceAtLeast(0.1)))).coerceAtLeast(0.05)
        }
        return null
    }

    private fun amountVariance(cell: EvalMetricCell): Double? {
        val amtMae = cell.amtMae
        if (amtMae != null && amtMae.isFinite()) {
            return max(amtMae, 0.1).pow(2)
        }
        val bias = cell.bias
        if (bias != null && bias.isFinite()) {
            return max(bias, 0.1).pow(2)
        }
        return null
    }

    /**
     * Converts raw POD / FAR / accuracy / frequency bias into calibrated
     * P(observed rain | member says dry/wet) values.
     *
     * p0 = P(observed event) = (1 - accuracy) / (FAR·bias + 1 - POD)
     * q1 = P(observed | forecast wet) = 1 - FAR
     * q0 = P(observed | forecast dry) = (1 - POD)·p0 / (1 - bias·p0)
     */
    private fun calibratedContingency(
        cell: EvalMetricCell,
        hourly: Boolean
    ): Pair<Double, Double>? {
        val pod = cell.pod ?: return null
        val far = cell.far ?: return null
        val accuracy = cell.accr
        val bias = cell.bias ?: 1.0

        val denominator = far * bias + (1.0 - pod)
        val p0 = if (accuracy != null && denominator > 1e-6) {
            ((1.0 - accuracy) / denominator).coerceIn(0.001, 0.999)
        } else {
            if (hourly) 0.15 else 0.25
        }
        val forecastEventRate = (bias * p0).coerceIn(0.0, 1.0)
        val q1 = (1.0 - far).coerceIn(0.005, 0.995)
        val q0 = if (1.0 - forecastEventRate > 1e-6) {
            ((1.0 - pod) * p0 / (1.0 - forecastEventRate)).coerceIn(0.005, 0.995)
        } else {
            0.005
        }
        return q0 to q1
    }

    private fun shrink(sample: Double, k: Double): Double {
        if (!sample.isFinite() || sample <= 0.0) return 0.0
        return sample / (sample + k)
    }

    private fun DoubleArray.normalized(): DoubleArray {
        if (isEmpty()) return this
        var sum = 0.0
        for (i in indices) {
            if (!this[i].isFinite() || this[i] < 0.0) this[i] = 0.0
            sum += this[i]
        }
        if (sum <= 0.0 || !sum.isFinite()) {
            return DoubleArray(size) { 1.0 / size }
        }
        return DoubleArray(size) { this[it] / sum }
    }

    private companion object {
        const val HOUR_MILLIS = 3_600_000L
        const val MIN_TEMPERATURE_VARIANCE = 0.05 * 0.05
        const val MIN_VARIANCE = 0.0025
        val SQRT_HALF_PI = sqrt(kotlin.math.PI / 2.0)
        const val DEFAULT_HOURLY_Q0 = 0.05
        const val DEFAULT_HOURLY_Q1 = 0.55
    }
}
