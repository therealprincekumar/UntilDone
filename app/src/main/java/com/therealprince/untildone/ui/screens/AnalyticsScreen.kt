package com.therealprince.untildone.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.GpsFixed
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.therealprince.untildone.data.AppDatabase
import com.therealprince.untildone.data.DailyLog
import com.therealprince.untildone.data.ProductivityInsight
import com.therealprince.untildone.data.ProductivityInsightEngine
import com.therealprince.untildone.data.ProductivityRiskLevel
import com.therealprince.untildone.ui.theme.Emerald400
import com.therealprince.untildone.ui.theme.UntilDoneTheme
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private data class WeekDayData(val day: String, val done: Boolean)

@Composable
fun AnalyticsScreen(
    userId: Long,
    db: AppDatabase,
    refreshKey: Long = 0L,
    onNavigate: (String, Long?) -> Unit = { _, _ -> },
    onCreateMission: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = UntilDoneTheme.colors

    // Live data
    var totalPoints by remember { mutableIntStateOf(0) }
    var streak by remember { mutableIntStateOf(0) }
    var weekData by remember { mutableStateOf(listOf<WeekDayData>()) }
    var chartData by remember { mutableStateOf(listOf<Float>()) }
    var smartInsight by remember { mutableStateOf<ProductivityInsight?>(null) }

    LaunchedEffect(userId, refreshKey) {
        totalPoints = db.getTotalPoints(userId)
        val allLogs = db.getAllDailyLogsByUser(userId)
        val allJourneys = db.getAllJourneysByUser(userId)
        val focusSessions = db.getAllFocusSessionsByUser(userId)
        val journeyLogs = db.getJourneyProgressLogsByUser(userId)
        streak = calculateStreak(allLogs)

        val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val cal = Calendar.getInstance()
        while (cal.get(Calendar.DAY_OF_WEEK) != Calendar.MONDAY) {
            cal.add(Calendar.DAY_OF_YEAR, -1)
        }
        val weekStartDate = dateFormat.format(cal.time)
        val weekLogs = db.getDailyLogsSince(userId, weekStartDate)

        weekData = computeWeekData(weekLogs)
        chartData = computeChartData(weekLogs)
        smartInsight = ProductivityInsightEngine.analyze(
            journeys = allJourneys,
            dailyLogs = allLogs,
            journeyProgressLogs = journeyLogs,
            focusSessions = focusSessions
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
            .padding(bottom = 80.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Header
        Text(
            text = "Insights",
            style = MaterialTheme.typography.headlineLarge,
            color = colors.textPrimary,
            modifier = Modifier.padding(top = 4.dp)
        )

        // Execution Points Hero Card
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(colors.invertedBackground)
                .padding(24.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.GpsFixed,
                contentDescription = null,
                tint = colors.invertedContent.copy(alpha = 0.1f),
                modifier = Modifier
                    .size(100.dp)
                    .align(Alignment.TopEnd)
            )

            Column {
                Text(
                    text = "EXECUTION POINTS",
                    style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.5.sp),
                    color = colors.invertedSecondary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "%,d".format(totalPoints),
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = 36.sp,
                        fontWeight = FontWeight.Black
                    ),
                    color = colors.invertedContent
                )
                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(colors.invertedContent.copy(alpha = 0.1f))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.LocalFireDepartment,
                        contentDescription = null,
                        tint = Emerald400,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = if (streak > 0) "$streak Day Streak!" else "Start your streak!",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.invertedContent
                    )
                }
            }
        }

        smartInsight?.let { insight ->
            SmartPlanCard(
                insight = insight,
                onOpenJourney = { journeyId -> onNavigate("detail", journeyId) },
                onCreateMission = onCreateMission
            )
            ForecastSignalsCard(insight = insight)
        }

        // Weekly Consistency
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(colors.cardBackground)
                .padding(20.dp)
        ) {
            Text(
                text = "This Week",
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary,
                modifier = Modifier.padding(bottom = 16.dp)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val displayWeek = if (weekData.isNotEmpty()) weekData else defaultWeekData()
                displayWeek.forEach { day ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(
                                    if (day.done) colors.streakActive
                                    else colors.streakInactive
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (day.done) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = "Done",
                                    tint = colors.streakActiveContent,
                                    modifier = Modifier.size(14.dp)
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(
                                            colors.streakInactiveContent.copy(alpha = 0.5f)
                                        )
                                )
                            }
                        }
                        Text(
                            text = day.day,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.textTertiary
                        )
                    }
                }
            }
        }

        // Consistency Load Chart
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(colors.cardBackground)
                .padding(20.dp)
        ) {
            Text(
                text = "Consistency Load",
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary,
                modifier = Modifier.padding(bottom = 16.dp)
            )

            val displayChart = if (chartData.isNotEmpty()) chartData
            else listOf(0f, 0f, 0f, 0f, 0f, 0f, 0f)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(112.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                displayChart.forEach { height ->
                    var targetHeight by remember { mutableFloatStateOf(0f) }
                    val animatedHeight by animateFloatAsState(
                        targetValue = targetHeight,
                        animationSpec = tween(700),
                        label = "bar"
                    )
                    LaunchedEffect(height) {
                        targetHeight = height / 100f
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .height(112.dp)
                            .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                            .background(colors.chartBarBackground),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height((112 * animatedHeight).dp)
                                .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                                .background(colors.chartBarFill)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "MON",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textTertiary
                )
                Text(
                    text = "SUN",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textTertiary
                )
            }
        }
    }
}

@Composable
private fun SmartPlanCard(
    insight: ProductivityInsight,
    onOpenJourney: (Long) -> Unit,
    onCreateMission: () -> Unit
) {
    val colors = UntilDoneTheme.colors
    val riskColor = riskAccent(insight.riskLevel)
    val isCompact = LocalConfiguration.current.screenWidthDp < 380
    val title = if (insight.recommendedJourneyId == null) {
        insight.recommendedTitle
    } else {
        "Work on ${insight.recommendedTitle}"
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(colors.cardBackground)
            .clickable {
                val journeyId = insight.recommendedJourneyId
                if (journeyId != null) onOpenJourney(journeyId) else onCreateMission()
            }
            .padding(20.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.AutoAwesome,
                    contentDescription = null,
                    tint = colors.emeraldLight,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "SMART PLAN",
                    style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.5.sp),
                    color = colors.textTertiary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            RiskPill(level = insight.riskLevel, score = insight.riskScore)
        }

        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = colors.textPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = insight.recommendationReason,
            style = MaterialTheme.typography.bodySmall,
            color = colors.textTertiary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(modifier = Modifier.height(18.dp))

        if (isCompact) {
            InsightMetric(
                icon = Icons.Outlined.Schedule,
                label = "FOCUS BLOCK",
                value = "${insight.suggestedFocusMinutes}m",
                caption = insight.suggestedFocusReason,
                tint = colors.emeraldLight,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(14.dp))
            InsightMetric(
                icon = Icons.Outlined.WarningAmber,
                label = "RISK",
                value = riskLabel(insight.riskLevel),
                caption = "${insight.riskScore}/100 forecast score",
                tint = riskColor,
                modifier = Modifier.fillMaxWidth()
            )
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                InsightMetric(
                    icon = Icons.Outlined.Schedule,
                    label = "FOCUS BLOCK",
                    value = "${insight.suggestedFocusMinutes}m",
                    caption = insight.suggestedFocusReason,
                    tint = colors.emeraldLight,
                    modifier = Modifier.weight(1f)
                )
                InsightMetric(
                    icon = Icons.Outlined.WarningAmber,
                    label = "RISK",
                    value = riskLabel(insight.riskLevel),
                    caption = "${insight.riskScore}/100 forecast score",
                    tint = riskColor,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "FORECAST",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.5.sp,
                    color = colors.textTertiary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = insight.forecastSummary,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = insight.forecastDetail,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textTertiary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun ForecastSignalsCard(insight: ProductivityInsight) {
    val colors = UntilDoneTheme.colors

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(colors.cardBackground)
            .padding(20.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.TrendingUp,
                contentDescription = null,
                tint = colors.textSecondary,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = "Forecast Signals",
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        SignalMeter(
            label = "Momentum",
            value = insight.momentumScore,
            accent = colors.emeraldLight
        )
        Spacer(modifier = Modifier.height(14.dp))
        SignalMeter(
            label = "Consistency",
            value = insight.consistencyScore,
            accent = colors.progressFill
        )

        if (insight.evidence.isNotEmpty()) {
            Spacer(modifier = Modifier.height(16.dp))
            insight.evidence.take(4).forEach { evidence ->
                EvidenceRow(text = evidence)
            }
        }
    }
}

@Composable
private fun InsightMetric(
    icon: ImageVector,
    label: String,
    value: String,
    caption: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    val colors = UntilDoneTheme.colors
    Column(modifier = modifier) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = label,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.5.sp,
                color = colors.textTertiary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = value,
            fontSize = 22.sp,
            fontWeight = FontWeight.Black,
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = caption,
            style = MaterialTheme.typography.bodySmall,
            color = colors.textTertiary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SignalMeter(
    label: String,
    value: Int,
    accent: Color
) {
    val colors = UntilDoneTheme.colors
    val normalized = (value / 100f).coerceIn(0f, 1f)

    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                color = colors.textSecondary
            )
            Text(
                text = "$value",
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                color = colors.textPrimary
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(colors.progressTrack)
        ) {
            if (normalized > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(normalized)
                        .height(7.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(accent)
                )
            }
        }
    }
}

@Composable
private fun EvidenceRow(text: String) {
    val colors = UntilDoneTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(5.dp)
                .clip(CircleShape)
                .background(colors.textTertiary.copy(alpha = 0.5f))
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = colors.textTertiary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun RiskPill(level: ProductivityRiskLevel, score: Int) {
    val riskColor = riskAccent(level)
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(riskColor.copy(alpha = 0.12f))
            .border(1.dp, riskColor.copy(alpha = 0.25f), RoundedCornerShape(6.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Text(
            text = "${riskLabel(level)} $score",
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp,
            color = riskColor
        )
    }
}

private fun riskLabel(level: ProductivityRiskLevel): String {
    return when (level) {
        ProductivityRiskLevel.LOW -> "LOW"
        ProductivityRiskLevel.MEDIUM -> "MEDIUM"
        ProductivityRiskLevel.HIGH -> "HIGH"
    }
}

@Composable
private fun riskAccent(level: ProductivityRiskLevel): Color {
    val colors = UntilDoneTheme.colors
    return when (level) {
        ProductivityRiskLevel.LOW -> colors.emeraldLight
        ProductivityRiskLevel.MEDIUM -> Color(0xFFF59E0B)
        ProductivityRiskLevel.HIGH -> colors.destructive
    }
}

private fun defaultWeekData(): List<WeekDayData> {
    return listOf(
        WeekDayData("M", false), WeekDayData("T", false),
        WeekDayData("W", false), WeekDayData("T", false),
        WeekDayData("F", false), WeekDayData("S", false),
        WeekDayData("S", false)
    )
}

private fun calculateStreak(logs: List<DailyLog>): Int {
    val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val logDates = logs.map { it.date }.toSet()

    var streak = 0
    val cal = Calendar.getInstance()
    val todayStr = dateFormat.format(cal.time)

    if (!logDates.contains(todayStr)) {
        cal.add(Calendar.DAY_OF_YEAR, -1)
    }

    while (true) {
        val dateStr = dateFormat.format(cal.time)
        if (logDates.contains(dateStr)) {
            streak++
            cal.add(Calendar.DAY_OF_YEAR, -1)
        } else {
            break
        }
    }

    return streak
}

private fun computeWeekData(weekLogs: List<DailyLog>): List<WeekDayData> {
    val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val dayNames = listOf("M", "T", "W", "T", "F", "S", "S")
    val logDates = weekLogs.map { it.date }.toSet()

    val result = mutableListOf<WeekDayData>()
    val cal = Calendar.getInstance()
    while (cal.get(Calendar.DAY_OF_WEEK) != Calendar.MONDAY) {
        cal.add(Calendar.DAY_OF_YEAR, -1)
    }
    for (i in 0 until 7) {
        val dateStr = dateFormat.format(cal.time)
        result.add(WeekDayData(dayNames[i], logDates.contains(dateStr)))
        cal.add(Calendar.DAY_OF_YEAR, 1)
    }
    return result
}

private fun computeChartData(weekLogs: List<DailyLog>): List<Float> {
    val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val logMap = weekLogs.associate { it.date to it.progressLogged }

    val result = mutableListOf<Float>()
    val cal = Calendar.getInstance()
    while (cal.get(Calendar.DAY_OF_WEEK) != Calendar.MONDAY) {
        cal.add(Calendar.DAY_OF_YEAR, -1)
    }
    for (i in 0 until 7) {
        val dateStr = dateFormat.format(cal.time)
        result.add((logMap[dateStr] ?: 0).toFloat())
        cal.add(Calendar.DAY_OF_YEAR, 1)
    }

    val max = result.maxOrNull() ?: 1f
    return if (max > 0f) result.map { (it / max) * 100f }
    else result.map { 0f }
}
