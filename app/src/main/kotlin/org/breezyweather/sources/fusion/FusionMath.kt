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

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Small, dependency-free numerical helpers for the fusion source.
 * Everything here is pure Kotlin and works on tiny matrices (K ≤ ~30).
 */
internal object FusionMath {

    /** Weighted arithmetic mean, ignoring non-finite values and non-positive weights. */
    fun weightedMean(values: List<Pair<Double, Double>>): Double? {
        var sum = 0.0
        var weightSum = 0.0
        for ((value, weight) in values) {
            if (!value.isFinite() || !weight.isFinite() || weight <= 0.0) continue
            sum += value * weight
            weightSum += weight
        }
        return if (weightSum > 0.0) sum / weightSum else null
    }

    /**
     * Weighted mean with a light Huber safeguard against a single gross outlier.
     * Normal member disagreement is preserved; a value far from the weighted
     * median is downweighted instead of dragging the whole forecast.
     */
    fun robustWeightedMean(
        values: List<Pair<Double, Double>>,
        scaleFloor: Double = 0.5,
        huberThreshold: Double = 1.5
    ): Double? {
        val clean = values.filter { it.first.isFinite() && it.second.isFinite() && it.second > 0.0 }
        if (clean.isEmpty()) return null
        if (clean.size <= 2) return weightedMean(clean)

        val median = weightedMedian(clean) ?: return weightedMean(clean)
        val mad = weightedMedian(clean.map { (value, weight) -> abs(value - median) to weight })
            ?: return weightedMean(clean)
        val scale = max(1.4826 * mad, scaleFloor)
        val robust = clean.map { (value, weight) ->
            val u = abs(value - median) / scale
            val huber = if (u <= huberThreshold) 1.0 else huberThreshold / u
            value to weight * huber
        }
        return weightedMean(robust) ?: weightedMean(clean)
    }

    fun weightedMedian(values: List<Pair<Double, Double>>): Double? {
        val clean = values.filter { it.first.isFinite() && it.second.isFinite() && it.second > 0.0 }
            .sortedBy { it.first }
        if (clean.isEmpty()) return null
        val totalWeight = clean.sumOf { it.second }
        if (totalWeight <= 0.0) return null
        var cumulative = 0.0
        for ((value, weight) in clean) {
            cumulative += weight
            if (cumulative >= totalWeight / 2.0) return value
        }
        return clean.last().first
    }

    fun median(values: List<Double>): Double? {
        val clean = values.filter { it.isFinite() }.sorted()
        if (clean.isEmpty()) return null
        val mid = clean.size / 2
        return if (clean.size % 2 == 1) clean[mid] else (clean[mid - 1] + clean[mid]) / 2.0
    }

    /**
     * Euclidean projection onto the capped simplex:
     *   { w : 0 ≤ w_i ≤ cap, Σ w_i = 1 }.
     *
     * Unlike naive clip-then-renormalize, this guarantees the cap is actually
     * respected after projection.
     */
    fun projectCappedSimplex(vector: DoubleArray, cap: Double): DoubleArray {
        val n = vector.size
        if (n == 0) return DoubleArray(0)
        if (n == 1) return doubleArrayOf(1.0)

        val effectiveCap = cap.coerceIn(1.0 / n, 1.0)
        var minValue = vector[0]
        var maxValue = vector[0]
        for (value in vector) {
            if (value < minValue) minValue = value
            if (value > maxValue) maxValue = value
        }
        var low = minValue - 1.0
        var high = maxValue + 1.0

        repeat(64) {
            val mid = (low + high) / 2.0
            var sum = 0.0
            for (v in vector) {
                sum += (v - mid).coerceIn(0.0, effectiveCap)
            }
            if (sum > 1.0) {
                low = mid
            } else {
                high = mid
            }
        }

        val threshold = (low + high) / 2.0
        val projected = DoubleArray(n) { i -> (vector[i] - threshold).coerceIn(0.0, effectiveCap) }
        val sum = projected.sum()
        if (sum <= 0.0 || !sum.isFinite()) {
            return DoubleArray(n) { 1.0 / n }
        }
        return projected
    }

    /**
     * Solves
     *   min wᵀ Σ w  s.t.  0 ≤ w_i ≤ cap, Σ w_i = 1
     * using projected gradient descent. `Σ` is expected to be positive
     * semi-definite (the caller regularizes the correlation matrix first).
     */
    fun solveMinVarianceWeights(
        covariance: Array<DoubleArray>,
        cap: Double,
        maxIterations: Int = 300
    ): DoubleArray {
        val n = covariance.size
        if (n == 0) return DoubleArray(0)
        if (n == 1) return doubleArrayOf(1.0)

        var weights = DoubleArray(n) { 1.0 / n }
        var maxRowAbsSum = 0.0
        for (row in covariance) {
            var rowSum = 0.0
            for (value in row) {
                rowSum += abs(value)
            }
            maxRowAbsSum = max(maxRowAbsSum, rowSum)
        }
        if (!maxRowAbsSum.isFinite() || maxRowAbsSum <= 1e-12) {
            return weights
        }

        // Gradient is 2Σw, so the Lipschitz constant is 2·λmax(Σ) ≤ 2·maxRowAbsSum.
        val step = 1.0 / (2.0 * maxRowAbsSum)
        repeat(maxIterations) {
            val gradient = DoubleArray(n) { i ->
                var acc = 0.0
                val row = covariance[i]
                for (j in 0 until n) {
                    acc += row[j] * weights[j]
                }
                2.0 * acc
            }
            val candidate = DoubleArray(n) { i -> weights[i] - step * gradient[i] }
            val next = projectCappedSimplex(candidate, cap)
            var maxDelta = 0.0
            for (i in 0 until n) {
                maxDelta = max(maxDelta, abs(next[i] - weights[i]))
            }
            weights = next
            if (maxDelta < 1e-8) return weights
        }
        return weights
    }

    /**
     * Regularizes a correlation matrix until it is positive definite.
     *
     * Upstream correlation matrices are estimated from finite samples and may
     * contain nulls or small negative eigenvalues. We first shrink the
     * off-diagonal entries toward zero, then verify with a Cholesky
     * factorization, increasing shrinkage and diagonal jitter only as needed.
     */
    fun ensurePositiveDefiniteCorrelation(
        correlation: Array<DoubleArray>,
        startShrink: Double = 0.35,
        jitter: Double = 0.01
    ): Array<DoubleArray> {
        val n = correlation.size
        if (n == 0) return correlation
        if (n == 1) return arrayOf(doubleArrayOf(1.0 + jitter))

        var shrink = startShrink.coerceIn(0.0, 0.99)
        while (shrink <= 0.96) {
            val candidate = Array(n) { i ->
                DoubleArray(n) { j ->
                    if (i == j) {
                        1.0 + jitter
                    } else {
                        val symmetric = (correlation[i][j] + correlation[j][i]) / 2.0
                        (1.0 - shrink) * symmetric.coerceIn(-0.95, 0.95)
                    }
                }
            }
            if (isPositiveDefinite(candidate)) {
                return candidate
            }
            shrink += 0.1
        }

        // Last resort: independent errors. This can only happen with a severely
        // malformed upstream matrix; equal-ish weights remain safe.
        return Array(n) { i -> DoubleArray(n) { j -> if (i == j) 1.0 + jitter else 0.0 } }
    }

    fun isPositiveDefinite(matrix: Array<DoubleArray>): Boolean {
        val n = matrix.size
        val lower = Array(n) { DoubleArray(n) }
        for (i in 0 until n) {
            for (j in 0..i) {
                var sum = matrix[i][j]
                for (k in 0 until j) {
                    sum -= lower[i][k] * lower[j][k]
                }
                if (i == j) {
                    if (!sum.isFinite() || sum <= 1e-12) return false
                    lower[i][j] = sqrt(sum)
                } else {
                    if (!lower[j][j].isFinite() || abs(lower[j][j]) <= 1e-12) return false
                    lower[i][j] = sum / lower[j][j]
                }
            }
        }
        return true
    }

    /** Stable logit used by bounded probability blending when needed. */
    fun logit(probability: Double): Double {
        val p = probability.coerceIn(0.001, 0.999)
        return kotlin.math.ln(p / (1.0 - p))
    }

    fun sigmoid(value: Double): Double {
        val v = value.coerceIn(-30.0, 30.0)
        return 1.0 / (1.0 + kotlin.math.exp(-v))
    }

    fun adaptiveCap(memberCount: Int): Double = when {
        memberCount <= 1 -> 1.0
        memberCount == 2 -> 0.75
        memberCount == 3 -> 0.55
        else -> 0.45
    }

    fun clamp(value: Double, low: Double, high: Double): Double = min(max(value, low), high)
}
