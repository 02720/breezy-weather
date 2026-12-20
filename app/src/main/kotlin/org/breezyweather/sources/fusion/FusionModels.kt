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

import breezyweather.domain.weather.reference.WeatherCode

/**
 * Internal, dependency-free models used by the fusion forecast source.
 *
 * All values are stored in SI-friendly units:
 * - temperature: °C
 * - precipitation: mm (hourly amount)
 * - probability: fraction in [0, 1]
 * - wind speed: m/s
 * - pressure: hPa
 * - visibility: m
 * - relative humidity / cloud cover: %
 */

internal enum class EvalTrack {
    HOURLY,
    DAILY
}

internal enum class EvidenceKind {
    LEADERBOARDS,
    SCORECARD,
    PER_STATION,
    NONE
}

/**
 * Raw evaluation metrics for one model × one lead bucket.
 *
 * Deliberately does NOT contain composite scores (`score`, `temp_score`,
 * `precip_score`, `rk`, `amt_skill`, `ord_skill`, `grade_ets`, `ci_width`, ...).
 * Those fields change frequently upstream; only physical error/statistics fields
 * are read by [EvalRawParser].
 */
internal data class EvalMetricCell(
    val rmse: Double? = null,
    val mae: Double? = null,
    val mbe: Double? = null,
    val slope: Double? = null,
    val acc2: Double? = null,
    val r: Double? = null,
    val ets: Double? = null,
    val ts: Double? = null,
    /** Normalized to [0, 1] from upstream percentage or fraction. */
    val pod: Double? = null,
    /** Normalized to [0, 1] from upstream percentage or fraction. */
    val far: Double? = null,
    /** Normalized to [0, 1] from upstream percentage or fraction. */
    val accr: Double? = null,
    /** Frequency bias: forecast event count / observed event count. */
    val bias: Double? = null,
    /** Relative amount MAE: Σ|forecast - obs| / Σobs. */
    val amtMae: Double? = null,
    /** Volume ratio: Σforecast / Σobs. */
    val amtBias: Double? = null,
    val n: Double? = null,
    val nEff: Double? = null,
    val qualified: Boolean? = null,
    /** Daily `temp_halves.max` metrics, when present. */
    val halfMax: EvalMetricCell? = null,
    /** Daily `temp_halves.min` metrics, when present. */
    val halfMin: EvalMetricCell? = null
) {
    val hasTemperature: Boolean
        get() = rmse != null || mae != null

    val hasPrecipitation: Boolean
        get() = ets != null || ts != null || pod != null || far != null ||
            accr != null || bias != null || amtMae != null || amtBias != null

    val hasAnyMetric: Boolean
        get() = hasTemperature || hasPrecipitation
}

internal data class StationEvalMetrics(
    val temp: EvalMetricCell? = null,
    val precip: EvalMetricCell? = null
)

internal data class EvalMeta(
    val models: List<String> = emptyList(),
    val stations: List<String> = emptyList(),
    val hourlyLeadDays: Int = 16,
    val dailyMaxOffsetDays: Int = 16,
    val rainHourlyThresholdMm: Double = 1.0,
    val rainDailyThresholdMm: Double = 1.0,
    val effectiveDays: Double? = null,
    val minSample: Double? = null,
    /** Diagnostics only; never used to compute weights. */
    val scoreScheme: String? = null
)

/**
 * Temperature error correlation matrix exported by weather-api-eval.
 *
 * Upstream rounds values to 3 decimals, may contain nulls and is not guaranteed
 * to be positive semi-definite. [FusionMath.ensurePositiveDefiniteCorrelation]
 * regularizes it before it is used in the quadratic program.
 */
internal class CorrelationMatrix(
    val names: List<String>,
    private val matrix: Array<DoubleArray>
) {
    private val index: Map<String, Int> = names.withIndex().associate { it.value to it.index }

    fun get(modelA: String, modelB: String): Double? {
        val i = index[modelA] ?: return null
        val j = index[modelB] ?: return null
        val row = matrix.getOrNull(i) ?: return null
        if (j !in row.indices) return null
        val value = row[j]
        return if (value.isFinite()) value.coerceIn(-0.99, 0.99) else null
    }

    fun contains(model: String): Boolean = index.containsKey(model)
}

internal data class EvalSnapshot(
    val schema: String? = null,
    val exportedAt: String? = null,
    val exportedAtMillis: Long? = null,
    val fetchedAtMillis: Long = 0L,
    val sourceUrl: String? = null,
    val meta: EvalMeta = EvalMeta(),
    val hourly: Map<Int, Map<String, EvalMetricCell>> = emptyMap(),
    val daily: Map<Int, Map<String, EvalMetricCell>> = emptyMap(),
    val scorecard: Map<String, Map<String, EvalMetricCell>> = emptyMap(),
    val perStation: Map<String, Map<String, StationEvalMetrics>> = emptyMap(),
    val correlation: CorrelationMatrix? = null,
    val evidenceKind: EvidenceKind = EvidenceKind.NONE,
    val stale: Boolean = false,
    val warnings: List<String> = emptyList()
) {
    val isEmpty: Boolean
        get() = hourly.isEmpty() && daily.isEmpty() && scorecard.isEmpty() && perStation.isEmpty()
}

/**
 * One hourly point of one member forecast.
 * Null always means "unknown"; never a sentinel value.
 */
internal data class MemberHourly(
    val epochMillis: Long,
    val temperature: Double? = null,
    val relativeHumidity: Double? = null,
    val dewPoint: Double? = null,
    val precipitationProbability: Double? = null,
    val precipitation: Double? = null,
    val windSpeed: Double? = null,
    val windDegree: Double? = null,
    val windGusts: Double? = null,
    val pressureHpa: Double? = null,
    val cloudCover: Double? = null,
    val visibilityMeters: Double? = null,
    val uvIndex: Double? = null,
    val weatherCode: WeatherCode? = null
)

internal data class MemberSpec(
    val evalModelId: String,
    val displayName: String,
    val family: String,
    val sourceId: String
)

internal data class MemberForecast(
    val evalModelId: String,
    val displayName: String,
    val family: String,
    val sourceId: String,
    /** Keyed by epoch millis floored to the hour. */
    val hourly: Map<Long, MemberHourly>
)

internal data class MemberFetchOutcome(
    val members: List<MemberForecast>,
    val failures: List<String>
)

internal data class LeadWeightSet(
    val temperature: Map<String, Double> = emptyMap(),
    /** Bias correction to subtract from member temperature, in °C. */
    val temperatureBias: Map<String, Double> = emptyMap(),
    val precipOccurrence: Map<String, Double> = emptyMap(),
    val precipAmount: Map<String, Double> = emptyMap(),
    /** Multiplicative volume calibration for member precipitation amounts. */
    val precipAmountScale: Map<String, Double> = emptyMap(),
    /** Calibrated P(rain | member says dry), from contingency metrics. */
    val precipQ0: Map<String, Double> = emptyMap(),
    /** Calibrated P(rain | member says wet), from contingency metrics. */
    val precipQ1: Map<String, Double> = emptyMap()
)

internal data class FusionWeightTable(
    val byLead: Map<Int, LeadWeightSet> = emptyMap(),
    val snapshotAgeHours: Double = 0.0,
    val weightTrust: Double = 0.0,
    val biasTrust: Double = 0.0,
    val evidenceKind: EvidenceKind = EvidenceKind.NONE,
    val diagnostics: List<String> = emptyList()
) {
    fun forLead(lead: Int): LeadWeightSet {
        val clamped = lead.coerceIn(1, 16)
        return byLead[clamped]
            ?: byLead[clamped.coerceAtMost(byLead.keys.maxOrNull() ?: 1)]
            ?: LeadWeightSet()
    }
}
