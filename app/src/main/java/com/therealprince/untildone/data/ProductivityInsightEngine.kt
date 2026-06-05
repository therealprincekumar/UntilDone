package com.therealprince.untildone.data

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.roundToInt

enum class ProductivityRiskLevel {
    LOW,
    MEDIUM,
    HIGH
}

data class JourneyForecast(
    val journeyId: Long,
    val title: String,
    val predictedDays: Int,
    val plannedDays: Int,
    val predictedDailyPace: Double,
    val riskLevel: ProductivityRiskLevel,
    val riskScore: Int,
    val reason: String
)

data class ProductivityInsight(
    val recommendedJourneyId: Long?,
    val recommendedTitle: String,
    val recommendationReason: String,
    val suggestedFocusMinutes: Int,
    val suggestedFocusReason: String,
    val riskLevel: ProductivityRiskLevel,
    val riskScore: Int,
    val predictedCompletionDays: Int?,
    val forecastSummary: String,
    val forecastDetail: String,
    val momentumScore: Int,
    val consistencyScore: Int,
    val recentProgress: Int,
    val recentFocusMinutes: Int,
    val evidence: List<String>,
    val journeyForecasts: List<JourneyForecast>
)

object ProductivityInsightEngine {
    private const val DayMillis = 86_400_000L

    fun analyze(
        journeys: List<Journey>,
        dailyLogs: List<DailyLog>,
        focusSessions: List<FocusSession>,
        journeyProgressLogs: List<JourneyProgressLog> = emptyList(),
        nowMillis: Long = System.currentTimeMillis()
    ): ProductivityInsight {
        val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val todayEpochDay = epochDay(nowMillis, dateFormat)
        val logsByAge = dailyLogs.mapNotNull { log ->
            val logDay = epochDay(log.date, dateFormat) ?: return@mapNotNull null
            val daysAgo = (todayEpochDay - logDay).toInt()
            if (daysAgo >= 0) DailyLogByAge(daysAgo, log) else null
        }
        val journeyLogsByAge = journeyProgressLogs.mapNotNull { log ->
            val logDay = epochDay(log.date, dateFormat) ?: return@mapNotNull null
            val daysAgo = (todayEpochDay - logDay).toInt()
            if (daysAgo >= 0) JourneyProgressLogByAge(daysAgo, log) else null
        }

        val activeJourneys = journeys
            .filter { !it.isComplete && it.target > 0 }
            .sortedByDescending { it.createdAt }

        val recentLogs = logsByAge.filter { it.daysAgo in 0..6 }.map { it.log }
        val previousLogs = logsByAge.filter { it.daysAgo in 7..13 }.map { it.log }
        val recentProgress = recentLogs.sumOf { it.progressLogged }
        val previousProgress = previousLogs.sumOf { it.progressLogged }
        val recentFocusMinutes = recentLogs.sumOf { it.focusMinutes }
        val activeDays = recentLogs.count { it.progressLogged > 0 || it.focusMinutes > 0 }
        val consistencyScore = ((activeDays / 7.0) * 100).roundToInt().coerceIn(0, 100)

        val dailyProgressSeries = progressSeries(logsByAge)
        val trendSlope = linearTrendSlope(dailyProgressSeries)
        val hasHistory = logsByAge.isNotEmpty()

        val trendRatio = when {
            previousProgress > 0 -> (recentProgress - previousProgress).toDouble() / previousProgress
            recentProgress > 0 -> 0.45
            else -> -0.25
        }
        val focusContribution = ((recentFocusMinutes / 210.0) * 15.0).coerceIn(0.0, 15.0)
        val momentumScore = (
            45.0 +
                activeDays * 5.0 +
                trendRatio.coerceIn(-1.0, 1.0) * 30.0 +
                focusContribution
            ).roundToInt().coerceIn(0, 100)

        if (activeJourneys.isEmpty()) {
            return noActiveJourneyInsight(
                hasHistory = hasHistory,
                momentumScore = momentumScore,
                consistencyScore = consistencyScore,
                recentProgress = recentProgress,
                recentFocusMinutes = recentFocusMinutes
            )
        }

        val forecasts = activeJourneys.map { journey ->
            forecastJourney(
                journey = journey,
                journeyLogsByAge = journeyLogsByAge.filter { it.log.journeyId == journey.id },
                consistencyScore = consistencyScore,
                trendSlope = trendSlope,
                hasHistory = hasHistory
            )
        }

        val maxRemaining = activeJourneys.maxOf { it.remaining.coerceAtLeast(1) }.toDouble()
        val recommendation = activeJourneys
            .zip(forecasts)
            .maxBy { (journey, forecast) ->
                val todayGapRatio = todayGapRatio(journey)
                val remainingLoad = (journey.remaining / maxRemaining) * 20.0
                val finishBoost = if (journey.percentage >= 75) 8.0 else 0.0
                forecast.riskScore * 0.55 + todayGapRatio * 25.0 + remainingLoad + finishBoost
            }

        val recommendedJourney = recommendation.first
        val recommendedForecast = recommendation.second
        val suggestedFocus = suggestFocusMinutes(
            focusSessions = focusSessions,
            nowMillis = nowMillis,
            dateFormat = dateFormat,
            todayEpochDay = todayEpochDay,
            riskLevel = recommendedForecast.riskLevel,
            recentFocusMinutes = recentFocusMinutes,
            hasHistory = hasHistory
        )

        val evidence = buildEvidence(
            hasHistory = hasHistory,
            activeDays = activeDays,
            recentProgress = recentProgress,
            recentFocusMinutes = recentFocusMinutes,
            trendSlope = trendSlope
        )

        return ProductivityInsight(
            recommendedJourneyId = recommendedJourney.id,
            recommendedTitle = recommendedJourney.title,
            recommendationReason = recommendationReason(recommendedJourney, recommendedForecast),
            suggestedFocusMinutes = suggestedFocus,
            suggestedFocusReason = focusReason(recommendedForecast.riskLevel, hasHistory),
            riskLevel = recommendedForecast.riskLevel,
            riskScore = recommendedForecast.riskScore,
            predictedCompletionDays = recommendedForecast.predictedDays,
            forecastSummary = "${recommendedForecast.predictedDays} days predicted",
            forecastDetail = recommendedForecast.reason,
            momentumScore = momentumScore,
            consistencyScore = consistencyScore,
            recentProgress = recentProgress,
            recentFocusMinutes = recentFocusMinutes,
            evidence = evidence,
            journeyForecasts = forecasts.sortedByDescending { it.riskScore }
        )
    }

    private fun forecastJourney(
        journey: Journey,
        journeyLogsByAge: List<JourneyProgressLogByAge>,
        consistencyScore: Int,
        trendSlope: Double,
        hasHistory: Boolean
    ): JourneyForecast {
        val remaining = journey.remaining.coerceAtLeast(1)
        val plannedDailyPace = journey.dailyTarget.coerceAtLeast(1).toDouble()
        val plannedDays = ceil(remaining / plannedDailyPace).toInt().coerceAtLeast(1)

        val missionSeries = journeyProgressSeries(journeyLogsByAge)
        val hasMissionHistory = journeyLogsByAge.isNotEmpty()
        val missionTrendSlope = if (hasMissionHistory) linearTrendSlope(missionSeries) else 0.0
        val missionSmoothedPace = if (hasMissionHistory) {
            (exponentialMovingAverage(missionSeries) + missionTrendSlope * 2.0).coerceAtLeast(0.0)
        } else {
            0.0
        }
        val hasForecastHistory = hasHistory || hasMissionHistory

        val confidencePace = if (hasMissionHistory && missionSmoothedPace > 0.0) {
            missionSmoothedPace * 0.75 + plannedDailyPace * 0.25
        } else {
            val consistencyMultiplier = 0.55 + consistencyScore / 200.0
            val trendMultiplier = (1.0 + trendSlope.coerceIn(-2.0, 2.0) * 0.04)
                .coerceIn(0.8, 1.15)
            plannedDailyPace * consistencyMultiplier * trendMultiplier
        }
        val predictedDailyPace = confidencePace.coerceAtLeast(0.15)
        val predictedDays = ceil(remaining / predictedDailyPace).toInt().coerceAtLeast(1)

        val todayGapRatio = todayGapRatio(journey)
        val lowConsistencyRatio = 1.0 - consistencyScore / 100.0
        val paceDelayRatio = ((predictedDays - plannedDays).toDouble() / plannedDays).coerceAtLeast(0.0)
        val signalTrendSlope = if (hasMissionHistory) missionTrendSlope else trendSlope
        val trendPenalty = when {
            !hasForecastHistory -> 0.0
            signalTrendSlope < 0.0 -> (abs(signalTrendSlope) * 8.0).coerceAtMost(20.0)
            else -> -(signalTrendSlope * 4.0).coerceAtMost(10.0)
        }

        val rawRisk = if (!hasForecastHistory) {
            42.0 + todayGapRatio * 18.0 + (1.0 - journey.percentage / 100.0) * 10.0
        } else {
            20.0 +
                paceDelayRatio * 38.0 +
                todayGapRatio * 24.0 +
                lowConsistencyRatio * 22.0 +
                trendPenalty -
                journey.percentage * 0.10
        }
        val riskScore = rawRisk.roundToInt().coerceIn(0, 100)
        val riskLevel = riskLevelFor(riskScore)
        val source = when {
            hasMissionHistory -> "mission history"
            hasHistory -> "overall consistency"
            else -> "daily target"
        }

        return JourneyForecast(
            journeyId = journey.id,
            title = journey.title,
            predictedDays = predictedDays,
            plannedDays = plannedDays,
            predictedDailyPace = predictedDailyPace,
            riskLevel = riskLevel,
            riskScore = riskScore,
            reason = "${formatPace(predictedDailyPace)} ${journey.unit}/day from $source"
        )
    }

    private fun noActiveJourneyInsight(
        hasHistory: Boolean,
        momentumScore: Int,
        consistencyScore: Int,
        recentProgress: Int,
        recentFocusMinutes: Int
    ): ProductivityInsight {
        return ProductivityInsight(
            recommendedJourneyId = null,
            recommendedTitle = "Start a mission",
            recommendationReason = if (hasHistory) {
                "No active mission needs attention"
            } else {
                "Create one mission to build a usable baseline"
            },
            suggestedFocusMinutes = 25,
            suggestedFocusReason = "A standard block starts the signal",
            riskLevel = ProductivityRiskLevel.LOW,
            riskScore = 0,
            predictedCompletionDays = null,
            forecastSummary = "No active forecast",
            forecastDetail = "Mission progress informs prediction data",
            momentumScore = momentumScore,
            consistencyScore = consistencyScore,
            recentProgress = recentProgress,
            recentFocusMinutes = recentFocusMinutes,
            evidence = if (hasHistory) {
                listOf("$recentProgress units this week", "$recentFocusMinutes min focused")
            } else {
                listOf("No historical logs yet", "Focus and progress logs set the baseline")
            },
            journeyForecasts = emptyList()
        )
    }

    private fun suggestFocusMinutes(
        focusSessions: List<FocusSession>,
        nowMillis: Long,
        dateFormat: SimpleDateFormat,
        todayEpochDay: Long,
        riskLevel: ProductivityRiskLevel,
        recentFocusMinutes: Int,
        hasHistory: Boolean
    ): Int {
        if (!hasHistory) return 25

        val recentSessions = focusSessions.filter { session ->
            val sessionDay = epochDay(session.completedAt, dateFormat)
            val daysAgo = (todayEpochDay - sessionDay).toInt()
            daysAgo in 0..13 && session.completedAt <= nowMillis
        }
        val averageSessionMinutes = if (recentSessions.isNotEmpty()) {
            recentSessions.sumOf { it.durationSeconds / 60.0 } / recentSessions.size
        } else {
            25.0
        }

        return when (riskLevel) {
            ProductivityRiskLevel.HIGH -> 50
            ProductivityRiskLevel.MEDIUM -> if (averageSessionMinutes < 20.0) 25 else 50
            ProductivityRiskLevel.LOW -> if (recentFocusMinutes >= 300) 15 else 25
        }
    }

    private fun recommendationReason(journey: Journey, forecast: JourneyForecast): String {
        val remainingForMin = (journey.dailyTarget - journey.todayCompleted).coerceAtLeast(0)
        return when {
            remainingForMin > 0 -> "$remainingForMin ${journey.unit} left for today's minimum"
            forecast.riskLevel == ProductivityRiskLevel.HIGH -> "Pace is behind the target plan"
            forecast.predictedDays <= 3 -> "Close enough to finish with one push"
            else -> "Best balance of urgency and progress"
        }
    }

    private fun focusReason(riskLevel: ProductivityRiskLevel, hasHistory: Boolean): String {
        if (!hasHistory) return "Start with the default baseline"
        return when (riskLevel) {
            ProductivityRiskLevel.HIGH -> "Protect today's target with a deeper block"
            ProductivityRiskLevel.MEDIUM -> "Enough time to move the leading mission"
            ProductivityRiskLevel.LOW -> "Maintain momentum without overload"
        }
    }

    private fun buildEvidence(
        hasHistory: Boolean,
        activeDays: Int,
        recentProgress: Int,
        recentFocusMinutes: Int,
        trendSlope: Double
    ): List<String> {
        if (!hasHistory) {
            return listOf("No history yet", "First logs will set the baseline")
        }

        val trendText = when {
            trendSlope > 0.05 -> "Trend +${formatPace(trendSlope)}/day"
            trendSlope < -0.05 -> "Trend ${formatPace(trendSlope)}/day"
            else -> "Trend stable"
        }

        return listOf(
            "$activeDays/7 active days",
            "$recentProgress units this week",
            "$recentFocusMinutes min focused",
            trendText
        )
    }

    private fun progressSeries(logsByAge: List<DailyLogByAge>): List<Int> {
        val progressByAge = logsByAge.associate { it.daysAgo to it.log.progressLogged }
        return (13 downTo 0).map { age -> progressByAge[age] ?: 0 }
    }

    private fun journeyProgressSeries(logsByAge: List<JourneyProgressLogByAge>): List<Int> {
        val progressByAge = logsByAge.associate { it.daysAgo to it.log.progressLogged }
        return (13 downTo 0).map { age -> progressByAge[age] ?: 0 }
    }

    private fun linearTrendSlope(values: List<Int>): Double {
        if (values.size < 2) return 0.0
        val n = values.size.toDouble()
        val meanX = (values.indices.sum()).toDouble() / n
        val meanY = values.sum().toDouble() / n
        val numerator = values.indices.sumOf { index ->
            (index - meanX) * (values[index] - meanY)
        }
        val denominator = values.indices.sumOf { index ->
            val delta = index - meanX
            delta * delta
        }
        return if (denominator == 0.0) 0.0 else numerator / denominator
    }

    private fun exponentialMovingAverage(values: List<Int>, alpha: Double = 0.35): Double {
        if (values.isEmpty()) return 0.0
        var ema = values.first().toDouble()
        values.drop(1).forEach { value ->
            ema = alpha * value + (1.0 - alpha) * ema
        }
        return ema
    }

    private fun todayGapRatio(journey: Journey): Double {
        val dailyTarget = journey.dailyTarget.coerceAtLeast(1)
        return ((dailyTarget - journey.todayCompleted).coerceAtLeast(0) / dailyTarget.toDouble())
            .coerceIn(0.0, 1.0)
    }

    private fun riskLevelFor(score: Int): ProductivityRiskLevel {
        return when {
            score >= 67 -> ProductivityRiskLevel.HIGH
            score >= 36 -> ProductivityRiskLevel.MEDIUM
            else -> ProductivityRiskLevel.LOW
        }
    }

    private fun epochDay(millis: Long, dateFormat: SimpleDateFormat): Long {
        val normalized = dateFormat.parse(dateFormat.format(Date(millis))) ?: Date(millis)
        return Math.floorDiv(normalized.time, DayMillis)
    }

    private fun epochDay(date: String, dateFormat: SimpleDateFormat): Long? {
        return try {
            dateFormat.parse(date)?.time?.let { Math.floorDiv(it, DayMillis) }
        } catch (_: Exception) {
            null
        }
    }

    private fun formatPace(value: Double): String {
        return if (abs(value - value.roundToInt()) < 0.05) {
            value.roundToInt().toString()
        } else {
            String.format(Locale.US, "%.1f", value)
        }
    }

    private data class DailyLogByAge(
        val daysAgo: Int,
        val log: DailyLog
    )

    private data class JourneyProgressLogByAge(
        val daysAgo: Int,
        val log: JourneyProgressLog
    )
}
