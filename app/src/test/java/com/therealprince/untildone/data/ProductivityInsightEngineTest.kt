package com.therealprince.untildone.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class ProductivityInsightEngineTest {
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private val nowMillis = dateFormat.parse("2026-06-05")!!.time

    @Test
    fun analyze_recommendsMissionWithMissedTargetAndWeakPace() {
        val journeys = listOf(
            Journey(
                id = 1,
                userId = 10,
                title = "DSAI Report",
                tag = "COLLEGE",
                progress = 10,
                target = 100,
                dailyTarget = 10,
                todayCompleted = 0,
                unit = "pages"
            ),
            Journey(
                id = 2,
                userId = 10,
                title = "Reading",
                tag = "STUDY",
                progress = 70,
                target = 100,
                dailyTarget = 3,
                todayCompleted = 3,
                unit = "pages"
            )
        )
        val sparseLogs = listOf(
            log(daysAgo = 1, progress = 2, focus = 15),
            log(daysAgo = 4, progress = 1, focus = 10)
        )
        val sparseJourneyLogs = listOf(
            journeyLog(journeyId = 1, daysAgo = 1, progress = 2),
            journeyLog(journeyId = 1, daysAgo = 4, progress = 1),
            journeyLog(journeyId = 2, daysAgo = 1, progress = 5)
        )

        val insight = ProductivityInsightEngine.analyze(
            journeys = journeys,
            dailyLogs = sparseLogs,
            focusSessions = emptyList(),
            journeyProgressLogs = sparseJourneyLogs,
            nowMillis = nowMillis
        )

        assertEquals(1L, insight.recommendedJourneyId)
        assertEquals(ProductivityRiskLevel.HIGH, insight.riskLevel)
        assertTrue(insight.recommendationReason.contains("left for today's minimum"))
        assertTrue(insight.predictedCompletionDays!! > 9)
    }

    @Test
    fun analyze_marksConsistentProgressAsLowRisk() {
        val journeys = listOf(
            Journey(
                id = 3,
                userId = 10,
                title = "Build prototype",
                tag = "PROJECT",
                progress = 80,
                target = 100,
                dailyTarget = 4,
                todayCompleted = 4,
                unit = "tasks"
            )
        )
        val logs = (0..6).map { daysAgo ->
            log(daysAgo = daysAgo, progress = 8, focus = 50)
        }
        val journeyLogs = (0..6).map { daysAgo ->
            journeyLog(journeyId = 3, daysAgo = daysAgo, progress = 8)
        }
        val sessions = (0..6).map { daysAgo ->
            FocusSession(
                userId = 10,
                durationSeconds = 50 * 60,
                completedAt = millisFor(daysAgo)
            )
        }

        val insight = ProductivityInsightEngine.analyze(
            journeys = journeys,
            dailyLogs = logs,
            focusSessions = sessions,
            journeyProgressLogs = journeyLogs,
            nowMillis = nowMillis
        )

        assertEquals(3L, insight.recommendedJourneyId)
        assertEquals(ProductivityRiskLevel.LOW, insight.riskLevel)
        assertEquals(15, insight.suggestedFocusMinutes)
        assertTrue(insight.predictedCompletionDays!! <= 5)
        assertTrue(insight.consistencyScore >= 90)
    }

    @Test
    fun analyze_ignoresOtherMissionHistoryForSpecificForecast() {
        val journeys = listOf(
            Journey(
                id = 1,
                userId = 10,
                title = "DSAI Report",
                tag = "COLLEGE",
                progress = 30,
                target = 100,
                dailyTarget = 5,
                todayCompleted = 2,
                unit = "pages"
            ),
            Journey(
                id = 2,
                userId = 10,
                title = "App Polish",
                tag = "PROJECT",
                progress = 30,
                target = 100,
                dailyTarget = 5,
                todayCompleted = 5,
                unit = "tasks"
            )
        )
        val aggregateLogs = (0..6).map { daysAgo ->
            log(daysAgo = daysAgo, progress = 20, focus = 30)
        }
        val reportHistory = listOf(
            journeyLog(journeyId = 1, daysAgo = 1, progress = 3),
            journeyLog(journeyId = 1, daysAgo = 2, progress = 3),
            journeyLog(journeyId = 1, daysAgo = 3, progress = 3)
        )

        val baseline = ProductivityInsightEngine.analyze(
            journeys = journeys,
            dailyLogs = aggregateLogs,
            focusSessions = emptyList(),
            journeyProgressLogs = reportHistory,
            nowMillis = nowMillis
        )
        val withUnrelatedHistory = ProductivityInsightEngine.analyze(
            journeys = journeys,
            dailyLogs = aggregateLogs,
            focusSessions = emptyList(),
            journeyProgressLogs = reportHistory + journeyLog(journeyId = 2, daysAgo = 1, progress = 1000),
            nowMillis = nowMillis
        )

        val baselineReportForecast = baseline.journeyForecasts.first { it.journeyId == 1L }
        val isolatedReportForecast = withUnrelatedHistory.journeyForecasts.first { it.journeyId == 1L }

        assertEquals(baselineReportForecast.predictedDays, isolatedReportForecast.predictedDays)
        assertEquals(baselineReportForecast.predictedDailyPace, isolatedReportForecast.predictedDailyPace, 0.001)
    }

    @Test
    fun analyze_handlesEmptyHistoryWithoutActiveMission() {
        val insight = ProductivityInsightEngine.analyze(
            journeys = emptyList(),
            dailyLogs = emptyList(),
            focusSessions = emptyList(),
            nowMillis = nowMillis
        )

        assertEquals(null, insight.recommendedJourneyId)
        assertEquals(ProductivityRiskLevel.LOW, insight.riskLevel)
        assertEquals(25, insight.suggestedFocusMinutes)
        assertNotNull(insight.evidence)
        assertTrue(insight.journeyForecasts.isEmpty())
    }

    private fun log(daysAgo: Int, progress: Int, focus: Int): DailyLog {
        return DailyLog(
            userId = 10,
            date = dateFor(daysAgo),
            progressLogged = progress,
            focusMinutes = focus,
            journeysWorkedOn = if (progress > 0) 1 else 0
        )
    }

    private fun journeyLog(journeyId: Long, daysAgo: Int, progress: Int): JourneyProgressLog {
        return JourneyProgressLog(
            userId = 10,
            journeyId = journeyId,
            date = dateFor(daysAgo),
            progressLogged = progress
        )
    }

    private fun dateFor(daysAgo: Int): String {
        val calendar = Calendar.getInstance()
        calendar.timeInMillis = nowMillis
        calendar.add(Calendar.DAY_OF_YEAR, -daysAgo)
        return dateFormat.format(calendar.time)
    }

    private fun millisFor(daysAgo: Int): Long {
        val calendar = Calendar.getInstance()
        calendar.timeInMillis = nowMillis
        calendar.add(Calendar.DAY_OF_YEAR, -daysAgo)
        return calendar.timeInMillis
    }
}
