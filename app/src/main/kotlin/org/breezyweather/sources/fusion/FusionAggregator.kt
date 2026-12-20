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
import breezyweather.domain.weather.model.Precipitation as WeatherPrecipitation
import breezyweather.domain.weather.model.PrecipitationProbability
import breezyweather.domain.weather.model.UV
import breezyweather.domain.weather.model.Wind
import breezyweather.domain.weather.reference.WeatherCode
import breezyweather.domain.weather.wrappers.DailyWrapper
import breezyweather.domain.weather.wrappers.HourlyWrapper
import breezyweather.domain.weather.wrappers.TemperatureWrapper
import breezyweather.domain.weather.wrappers.WeatherWrapper
import org.breezyweather.unit.distance.Distance.Companion.meters
import org.breezyweather.unit.precipitation.Precipitation.Companion.millimeters
import org.breezyweather.unit.pressure.Pressure.Companion.hectopascals
import org.breezyweather.unit.ratio.Ratio.Companion.percent
import org.breezyweather.unit.speed.Speed.Companion.metersPerSecond
import org.breezyweather.unit.temperature.Temperature.Companion.celsius
import java.util.Calendar
import java.util.Date
import java.util.TimeZone
import java.util.TreeSet
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Turns aligned member forecasts and per-lead weights into Breezy Weather
 * hourly and daily wrappers.
 *
 * The fused hourly series is the single source of truth:
 * - daily wrappers are emitted for every local calendar day covered by the
 *   fused hours (up to 16 days);
 * - Breezy's CommonConverter then derives daily max/min, half-day weather,
 *   precipitation sums, wind, humidity, etc. from the same hourly series. This
 *   guarantees daily/hourly physical consistency and matches how the evaluator
 *   itself computes daily values from hourly forecasts.
 */
internal class FusionAggregator {

    fun aggregate(
        location: Location,
        members: List<MemberForecast>,
        snapshot: EvalSnapshot,
        weights: FusionWeightTable,
        nowMillis: Long = System.currentTimeMillis()
    ): WeatherWrapper? {
        if (members.isEmpty()) return null

        val timeZone = location.timeZone
        val todayStart = localMidnight(nowMillis, timeZone)
        val windowEnd = addLocalDays(todayStart, 16, timeZone)

        val timeline = TreeSet<Long>()
        for (member in members) {
            for (epoch in member.hourly.keys) {
                if (epoch >= todayStart && epoch < windowEnd) {
                    timeline += epoch
                }
            }
        }
        if (timeline.isEmpty()) return null

        val fusedHourly = mutableListOf<HourlyWrapper>()
        for (epoch in timeline) {
            val points = members.mapNotNull { member ->
                member.hourly[epoch]?.let { point -> member to point }
            }
            if (points.isEmpty()) continue

            val dayOffset = localDayOffset(todayStart, epoch, timeZone)
            val lead = when {
                dayOffset <= 1 -> 1
                dayOffset >= 16 -> 16
                else -> dayOffset
            }
            val leadWeights = weights.forLead(lead)
            val fused = fuseHour(
                epoch = epoch,
                points = points,
                leadWeights = leadWeights,
                snapshot = snapshot
            )
            if (fused != null) fusedHourly += fused
        }
        if (fusedHourly.isEmpty()) return null

        // Breezy's CommonConverter completes each DailyWrapper from the fused
        // hourly list. Keeping the daily wrappers date-only guarantees that
        // daily extremes/sums are derived from the same fused hourly series.
        val dayStarts = fusedHourly
            .map { localMidnight(it.date.time, timeZone) }
            .distinct()
            .sorted()
            .take(16)
        val dailyForecast = dayStarts.map { DailyWrapper(date = Date(it)) }

        return WeatherWrapper(
            dailyForecast = dailyForecast,
            hourlyForecast = fusedHourly
        )
    }

    private fun fuseHour(
        epoch: Long,
        points: List<Pair<MemberForecast, MemberHourly>>,
        leadWeights: LeadWeightSet,
        snapshot: EvalSnapshot
    ): HourlyWrapper? {
        val temperatureItems = ensurePositiveWeights(
            points.mapNotNull { (member, point) ->
                point.temperature?.let { value ->
                    val bias = leadWeights.temperatureBias[member.evalModelId] ?: 0.0
                    (value - bias) to (leadWeights.temperature[member.evalModelId] ?: 0.0)
                }
            }
        )
        val temperature = FusionMath.robustWeightedMean(temperatureItems, scaleFloor = 0.5)
            ?.takeIf { it.isFinite() && it in -100.0..70.0 }

        val threshold = snapshot.meta.rainHourlyThresholdMm
        val probabilityItems = ensurePositiveWeights(
            points.mapNotNull { (member, point) ->
                val id = member.evalModelId
                val probability = point.precipitationProbability?.let { it.coerceIn(0.0, 1.0) }
                    ?: point.precipitation?.let { amount ->
                        val q1 = leadWeights.precipQ1[id] ?: DEFAULT_HOURLY_Q1
                        val q0 = leadWeights.precipQ0[id] ?: DEFAULT_HOURLY_Q0
                        if (amount >= threshold) q1 else q0
                    }
                probability?.let { it to (leadWeights.precipOccurrence[id] ?: 0.0) }
            }
        )
        var precipitationProbability = FusionMath.weightedMean(probabilityItems)

        val amountItems = ensurePositiveWeights(
            points.mapNotNull { (member, point) ->
                point.precipitation?.let { amount ->
                    val scale = leadWeights.precipAmountScale[member.evalModelId] ?: 1.0
                    (amount * scale).coerceAtLeast(0.0) to
                        (leadWeights.precipAmount[member.evalModelId] ?: 0.0)
                }
            }
        )
        var precipitation = FusionMath.weightedMean(amountItems)

        // Dry/wet consistency: never show measurable rain with a near-zero
        // probability, and never show a near-zero probability with a large
        // expected amount.
        val rawProbability = precipitationProbability
        val rawAmount = precipitation
        if (rawProbability != null && rawAmount != null) {
            if (rawProbability < 0.05 && rawAmount < 0.05) {
                precipitation = 0.0
            }
            if (rawAmount > 0.2 && rawProbability < 0.2) {
                precipitationProbability = (rawProbability + 0.3).coerceAtMost(0.5)
            }
        }
        precipitationProbability = precipitationProbability?.coerceIn(0.0, 1.0)
        precipitation = precipitation?.coerceAtLeast(0.0)

        val relativeHumidity = FusionMath.weightedMean(
            continuousItems(points, leadWeights.temperature) { it.relativeHumidity }
        )?.coerceIn(0.0, 100.0)

        val dewPoint = FusionMath.weightedMean(
            continuousItems(points, leadWeights.temperature) { it.dewPoint }
        )?.takeIf { it in -100.0..70.0 }

        val pressure = FusionMath.weightedMean(
            continuousItems(points, leadWeights.temperature) { it.pressureHpa }
        )?.takeIf { it > 0.0 }

        val cloudCover = FusionMath.weightedMean(
            continuousItems(points, leadWeights.temperature) { it.cloudCover }
        )?.coerceIn(0.0, 100.0)

        val visibility = FusionMath.weightedMean(
            ensurePositiveWeights(
                points.mapNotNull { (member, point) ->
                    point.visibilityMeters?.takeIf { it >= 0.0 }?.let { value ->
                        ln(1.0 + value) to (leadWeights.temperature[member.evalModelId] ?: 0.0)
                    }
                }
            )
        )?.let { (exp(it) - 1.0).coerceAtLeast(0.0) }

        val uvIndex = FusionMath.weightedMean(
            continuousItems(points, leadWeights.temperature) { it.uvIndex }
        )?.coerceAtLeast(0.0)

        val wind = fuseWind(points, leadWeights.temperature)
        val weatherCode = fuseWeatherCode(
            points = points,
            temperatureWeights = leadWeights.temperature,
            temperature = temperature,
            cloudCover = cloudCover,
            precipitationProbability = precipitationProbability,
            precipitation = precipitation
        )

        return HourlyWrapper(
            date = Date(epoch),
            weatherCode = weatherCode,
            temperature = temperature?.let { TemperatureWrapper(temperature = it.celsius) },
            precipitation = precipitation?.let {
                WeatherPrecipitation(total = it.millimeters)
            },
            precipitationProbability = precipitationProbability?.let {
                PrecipitationProbability(total = (it * 100.0).percent)
            },
            wind = wind,
            uV = uvIndex?.let { UV(index = it) },
            relativeHumidity = relativeHumidity?.let { it.percent },
            dewPoint = dewPoint?.let { it.celsius },
            pressure = pressure?.let { it.hectopascals },
            cloudCover = cloudCover?.let { it.percent },
            visibility = visibility?.let { it.meters }
        )
    }

    private fun continuousItems(
        points: List<Pair<MemberForecast, MemberHourly>>,
        weights: Map<String, Double>,
        selector: (MemberHourly) -> Double?
    ): List<Pair<Double, Double>> {
        return ensurePositiveWeights(
            points.mapNotNull { (member, point) ->
                selector(point)?.takeIf { it.isFinite() }?.let { value ->
                    value to (weights[member.evalModelId] ?: 0.0)
                }
            }
        )
    }

    private fun fuseWind(
        points: List<Pair<MemberForecast, MemberHourly>>,
        weights: Map<String, Double>
    ): Wind? {
        val hasPositiveWeights = points.any { (member, _) ->
            (weights[member.evalModelId] ?: 0.0) > 0.0
        }
        fun weightOf(member: MemberForecast): Double {
            val w = weights[member.evalModelId] ?: 0.0
            return if (hasPositiveWeights) w else 1.0
        }

        var uSum = 0.0
        var vSum = 0.0
        var vectorWeight = 0.0
        var scalarSpeedSum = 0.0
        var scalarSpeedWeight = 0.0
        var gustSum = 0.0
        var gustWeight = 0.0

        for ((member, point) in points) {
            val weight = weightOf(member)
            if (weight <= 0.0) continue

            val speed = point.windSpeed?.takeIf { it.isFinite() && it >= 0.0 }
            if (speed != null) {
                scalarSpeedSum += speed * weight
                scalarSpeedWeight += weight

                val degree = point.windDegree
                if (degree != null && degree.isFinite() && degree >= 0.0) {
                    val radians = Math.toRadians(degree)
                    // Meteorological convention: direction the wind blows FROM.
                    uSum += (-speed * sin(radians)) * weight
                    vSum += (-speed * cos(radians)) * weight
                    vectorWeight += weight
                }
            }
            point.windGusts?.takeIf { it.isFinite() && it >= 0.0 }?.let { gust ->
                gustSum += gust * weight
                gustWeight += weight
            }
        }

        var speed: Double? = null
        var degree: Double? = null
        if (vectorWeight > 0.0) {
            val u = uSum / vectorWeight
            val v = vSum / vectorWeight
            val vectorSpeed = sqrt(u * u + v * v)
            speed = vectorSpeed
            degree = if (vectorSpeed < 0.3) {
                -1.0
            } else {
                ((Math.toDegrees(atan2(-u, -v)) + 360.0) % 360.0)
            }
        } else if (scalarSpeedWeight > 0.0) {
            speed = scalarSpeedSum / scalarSpeedWeight
            degree = -1.0
        }

        var gusts = if (gustWeight > 0.0) gustSum / gustWeight else null
        if (speed != null && gusts != null && gusts < speed) {
            gusts = speed
        }
        // A Wind without speed is not considered valid by Breezy's Wind model.
        if (speed == null) return null

        return Wind(
            degree = degree,
            speed = speed?.metersPerSecond,
            gusts = gusts?.metersPerSecond
        )
    }

    private fun fuseWeatherCode(
        points: List<Pair<MemberForecast, MemberHourly>>,
        temperatureWeights: Map<String, Double>,
        temperature: Double?,
        cloudCover: Double?,
        precipitationProbability: Double?,
        precipitation: Double?
    ): WeatherCode? {
        val hasPositiveWeights = points.any { (member, _) ->
            (temperatureWeights[member.evalModelId] ?: 0.0) > 0.0
        }
        val scores = linkedMapOf<WeatherCode, Double>()
        for ((member, point) in points) {
            val code = point.weatherCode ?: continue
            val weight = if (hasPositiveWeights) {
                temperatureWeights[member.evalModelId] ?: 0.0
            } else {
                1.0
            }
            if (weight <= 0.0) continue
            scores[code] = (scores[code] ?: 0.0) + weight
        }

        var chosen = scores.entries.maxWithOrNull(
            compareBy<Map.Entry<WeatherCode, Double>> { it.value }
                .thenBy { weatherCodeSeverity(it.key) }
        )?.key

        if (chosen == null) {
            val hasAtmosphericData = temperature != null ||
                cloudCover != null ||
                precipitationProbability != null ||
                precipitation != null
            if (hasAtmosphericData) {
                chosen = when {
                    (precipitationProbability ?: 0.0) >= 0.5 || (precipitation ?: 0.0) >= 1.0 ->
                        if ((temperature ?: 15.0) <= 0.0) WeatherCode.SNOW else WeatherCode.RAIN
                    (cloudCover ?: 0.0) >= 80.0 -> WeatherCode.CLOUDY
                    (cloudCover ?: 0.0) >= 40.0 -> WeatherCode.PARTLY_CLOUDY
                    else -> WeatherCode.CLEAR
                }
            }
        }

        val votedCode = chosen
        if (votedCode != null && precipitationProbability != null &&
            precipitationProbability < 0.15 && isPrecipitationCode(votedCode)
        ) {
            chosen = when {
                (cloudCover ?: 0.0) >= 70.0 -> WeatherCode.CLOUDY
                (cloudCover ?: 0.0) >= 30.0 -> WeatherCode.PARTLY_CLOUDY
                else -> WeatherCode.CLEAR
            }
        }
        val finalCode = chosen
        if (precipitationProbability != null && precipitationProbability >= 0.55 &&
            (finalCode == null || !isPrecipitationCode(finalCode))
        ) {
            chosen = if ((temperature ?: 15.0) <= 0.0) WeatherCode.SNOW else WeatherCode.RAIN
        }
        return chosen
    }

    private fun isPrecipitationCode(code: WeatherCode): Boolean {
        return when (code) {
            WeatherCode.RAIN,
            WeatherCode.SNOW,
            WeatherCode.SLEET,
            WeatherCode.HAIL,
            WeatherCode.THUNDER,
            WeatherCode.THUNDERSTORM -> true
            else -> false
        }
    }

    private fun weatherCodeSeverity(code: WeatherCode): Int {
        return when (code) {
            WeatherCode.CLEAR -> 0
            WeatherCode.PARTLY_CLOUDY -> 1
            WeatherCode.CLOUDY -> 2
            WeatherCode.HAZE -> 3
            WeatherCode.FOG -> 4
            WeatherCode.WIND -> 5
            WeatherCode.RAIN -> 6
            WeatherCode.SNOW -> 7
            WeatherCode.SLEET -> 8
            WeatherCode.HAIL -> 9
            WeatherCode.THUNDER -> 10
            WeatherCode.THUNDERSTORM -> 11
        }
    }

    private fun ensurePositiveWeights(
        items: List<Pair<Double, Double>>
    ): List<Pair<Double, Double>> {
        if (items.isEmpty()) return items
        val positive = items.filter { it.second.isFinite() && it.second > 0.0 }
        return if (positive.isNotEmpty()) positive else items.map { it.first to 1.0 }
    }

    private fun localMidnight(epochMillis: Long, timeZone: TimeZone): Long {
        val calendar = Calendar.getInstance(timeZone).apply {
            timeInMillis = epochMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return calendar.timeInMillis
    }

    private fun addLocalDays(midnightMillis: Long, days: Int, timeZone: TimeZone): Long {
        val calendar = Calendar.getInstance(timeZone).apply {
            timeInMillis = midnightMillis
            add(Calendar.DAY_OF_MONTH, days)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return calendar.timeInMillis
    }

    private fun localDayOffset(
        fromMidnight: Long,
        epochMillis: Long,
        timeZone: TimeZone
    ): Int {
        // Use local noon so DST transitions (23/25-hour days) round correctly.
        val start = Calendar.getInstance(timeZone).apply {
            timeInMillis = fromMidnight
            set(Calendar.HOUR_OF_DAY, 12)
        }
        val target = Calendar.getInstance(timeZone).apply {
            timeInMillis = epochMillis
            set(Calendar.HOUR_OF_DAY, 12)
        }
        return Math.round((target.timeInMillis - start.timeInMillis) / DAY_MILLIS.toDouble()).toInt()
    }

    private companion object {
        const val DAY_MILLIS = 86_400_000L
        const val DEFAULT_HOURLY_Q0 = 0.05
        const val DEFAULT_HOURLY_Q1 = 0.55
    }
}
