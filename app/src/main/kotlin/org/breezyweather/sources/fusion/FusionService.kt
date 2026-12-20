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

import android.content.Context
import breezyweather.domain.location.model.Location
import breezyweather.domain.source.SourceContinent
import breezyweather.domain.source.SourceFeature
import breezyweather.domain.weather.wrappers.WeatherWrapper
import dagger.hilt.android.qualifiers.ApplicationContext
import io.reactivex.rxjava3.core.Observable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.rx3.rxObservable
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import org.breezyweather.common.exceptions.WeatherException
import org.breezyweather.common.source.HttpSource
import org.breezyweather.common.source.WeatherSource
import org.breezyweather.common.utils.helpers.LogHelper
import org.breezyweather.sources.accu.AccuService
import org.breezyweather.sources.caiyun.CaiyunService
import org.breezyweather.sources.cma.CmaService
import org.breezyweather.sources.ew4all.Ew4allService
import org.breezyweather.sources.fengwu.FengwuService
import org.breezyweather.sources.fuxi.FuxiService
import org.breezyweather.sources.geovis.GeovisService
import org.breezyweather.sources.moji.MojiService
import org.breezyweather.sources.msn.MsnService
import org.breezyweather.sources.openmeteo.OpenMeteoService
import org.breezyweather.sources.qweather.QWeatherService
import org.breezyweather.sources.tjweather.TJWeatherService
import java.util.TimeZone
import javax.inject.Inject

/**
 * Fusion / 融合预报 source.
 *
 * Dynamically downloads `weather-api-eval/reports/eval_all.json`, reads only
 * raw error statistics (never composite scores), computes per-lead minimum
 * variance weights, fetches several existing Breezy forecast sources in
 * parallel and produces a 16-day hourly + daily forecast.
 *
 * Registration requires only the three lines in [org.breezyweather.sources.SourceManager].
 */
class FusionService @Inject constructor(
    @ApplicationContext private val context: Context,
    okHttpClient: OkHttpClient,
    openMeteoService: OpenMeteoService,
    msnService: MsnService,
    fuxiService: FuxiService,
    fengwuService: FengwuService,
    tjWeatherService: TJWeatherService,
    ew4allService: Ew4allService,
    mojiService: MojiService,
    cmaService: CmaService,
    accuService: AccuService,
    qweatherService: QWeatherService,
    caiyunService: CaiyunService,
    geovisService: GeovisService
) : HttpSource(), WeatherSource {

    override val id = FusionMapping.FUSION_ID
    override val name = "Fusion 融合预报"
    override val continent = SourceContinent.WORLDWIDE
    override val privacyPolicyUrl = "https://github.com/02720/weather-api-eval"
    override val attributionLinks = mapOf(
        "weather-api-eval" to "https://github.com/02720/weather-api-eval",
        "Open-Meteo" to "https://open-meteo.com/"
    )
    override val supportedFeatures = mapOf(
        SourceFeature.FORECAST to (
            "Fusion 融合预报 · 权重来自 weather-api-eval 原始误差评测" +
                "（Open-Meteo 多模型与已配置的 Breezy 预报源）"
            )
    )

    override val testingLocations: List<Location> = listOf(
        Location(
            city = "梧州",
            latitude = 23.4783,
            longitude = 111.304,
            timeZone = TimeZone.getTimeZone("Asia/Shanghai"),
            country = "China",
            countryCode = "CN",
            forecastSource = id
        ),
        Location(
            city = "博白",
            latitude = 22.2981,
            longitude = 109.99,
            timeZone = TimeZone.getTimeZone("Asia/Shanghai"),
            country = "China",
            countryCode = "CN",
            forecastSource = id
        ),
        Location(
            city = "平南",
            latitude = 23.5431,
            longitude = 110.419,
            timeZone = TimeZone.getTimeZone("Asia/Shanghai"),
            country = "China",
            countryCode = "CN",
            forecastSource = id
        ),
        Location(
            city = "万宁",
            latitude = 18.8006,
            longitude = 110.327,
            timeZone = TimeZone.getTimeZone("Asia/Shanghai"),
            country = "China",
            countryCode = "CN",
            forecastSource = id
        )
    )

    private val repository = EvalReportRepository(context, okHttpClient)
    private val fetcher = FusionMemberFetcher(
        context = context,
        baseClient = okHttpClient,
        openMeteoService = openMeteoService,
        msnService = msnService,
        fuxiService = fuxiService,
        fengwuService = fengwuService,
        tjWeatherService = tjWeatherService,
        ew4allService = ew4allService,
        mojiService = mojiService,
        cmaService = cmaService,
        accuService = accuService,
        qweatherService = qweatherService,
        caiyunService = caiyunService,
        geovisService = geovisService
    )
    private val weightEngine = FusionWeightEngine()
    private val aggregator = FusionAggregator()

    override fun requestWeather(
        context: Context,
        location: Location,
        requestedFeatures: List<SourceFeature>
    ): Observable<WeatherWrapper> {
        if (SourceFeature.FORECAST !in requestedFeatures) {
            return Observable.just(WeatherWrapper())
        }

        return rxObservable {
            val wrapper = withContext(Dispatchers.IO) {
                runCatching { fuse(location) }.getOrElse { error ->
                    LogHelper.log(
                        msg = "Fusion failed: ${error.javaClass.simpleName}: ${error.message}\n" +
                            error.stackTraceToString()
                    )
                    WeatherWrapper(
                        failedFeatures = mapOf(SourceFeature.FORECAST to error)
                    )
                }
            }
            send(wrapper)
        }
    }

    private suspend fun fuse(location: Location): WeatherWrapper {
        // Evaluation data and member forecasts are independent. Fetch them in
        // parallel so a slow eval mirror cannot delay the actual forecast (and
        // vice versa); previously these two stages were strictly sequential.
        val (snapshot, outcome) = coroutineScope {
            val snapshotDeferred = async { repository.getSnapshot() }
            val outcomeDeferred = async { fetcher.fetchAll(location) }
            snapshotDeferred.await() to outcomeDeferred.await()
        }
        if (snapshot.warnings.isNotEmpty() || snapshot.stale) {
            LogHelper.log(
                msg = "Fusion eval: source=${snapshot.sourceUrl}, " +
                    "evidence=${snapshot.evidenceKind}, stale=${snapshot.stale}, " +
                    "warnings=${snapshot.warnings.take(4)}"
            )
        }

        if (outcome.members.isEmpty()) {
            LogHelper.log(
                msg = "Fusion: no member forecasts available; failures=${outcome.failures.take(6)}"
            )
            return WeatherWrapper(
                failedFeatures = mapOf(SourceFeature.FORECAST to WeatherException())
            )
        }

        val memberIds = outcome.members.map { it.evalModelId }
        val families = outcome.members.associate { it.evalModelId to it.family }
        // Weight computation is an optimization, not a prerequisite for
        // producing a forecast. If an unexpected numerical edge case ever
        // throws, fall back to equal weights so refresh still succeeds.
        val weights = runCatching {
            weightEngine.buildTable(
                snapshot = snapshot,
                memberIds = memberIds,
                families = families,
                location = location
            )
        }.getOrElse { error ->
            LogHelper.log(
                msg = "Fusion weights failed, using equal weights: " +
                    "${error.javaClass.simpleName}: ${error.message}\n" +
                    error.stackTraceToString()
            )
            FusionWeightTable(evidenceKind = snapshot.evidenceKind)
        }
        LogHelper.log(msg = "Fusion weights: ${weights.diagnostics.joinToString(", ")}")
        val wrapper = runCatching {
            aggregator.aggregate(
                location = location,
                members = outcome.members,
                snapshot = snapshot,
                weights = weights
            )
        }.getOrElse { error ->
            LogHelper.log(
                msg = "Fusion aggregation failed: ${error.javaClass.simpleName}: " +
                    "${error.message}\n" + error.stackTraceToString()
            )
            null
        } ?: return WeatherWrapper(
            failedFeatures = mapOf(SourceFeature.FORECAST to WeatherException())
        )

        // IMPORTANT: partial member failures must NOT be put into
        // WeatherWrapper.failedFeatures. RefreshHelper treats any
        // failedFeatures[FORECAST] entry from the selected source as a total
        // forecast failure and discards the whole fused forecast. Partial
        // failures are therefore diagnostic-only (logcat), while the fused
        // result from the remaining members is still returned.
        LogHelper.log(
            msg = "Fusion: members=${outcome.members.size}, " +
                "hourly=${wrapper.hourlyForecast?.size ?: 0}, " +
                "daily=${wrapper.dailyForecast?.size ?: 0}, " +
                "evidence=${snapshot.evidenceKind}, " +
                "age=${"%.1f".format(weights.snapshotAgeHours)}h, " +
                "trust=${"%.2f".format(weights.weightTrust)}, " +
                "failed=${outcome.failures.size}"
        )
        return wrapper
    }
}
