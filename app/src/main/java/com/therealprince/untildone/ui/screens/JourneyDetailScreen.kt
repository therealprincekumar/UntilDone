package com.therealprince.untildone.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.therealprince.untildone.data.Journey
import com.therealprince.untildone.ui.theme.UntilDoneTheme
import androidx.compose.ui.platform.LocalConfiguration
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.ceil

@Composable
fun JourneyDetailScreen(
    journey: Journey?,
    onBack: () -> Unit,
    onProgress: (Long, Int) -> Unit,
    onGiveUp: (Long) -> Unit,
    onEdit: (Journey) -> Unit = {},
    modifier: Modifier = Modifier
) {
    if (journey == null) return

    val colors = UntilDoneTheme.colors
    var logAmount by remember(journey.id) { mutableIntStateOf(journey.dailyTarget.coerceAtLeast(1)) }
    var showAbandonDialog by remember { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }

    // Responsive scaling — reference device height is 780dp
    val screenHeight = LocalConfiguration.current.screenHeightDp
    val scale = (screenHeight / 780f).coerceIn(0.85f, 1.35f)

    // Animate progress
    var targetProgress by remember { mutableFloatStateOf(0f) }
    val animatedProgress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = tween(durationMillis = 700),
        label = "detailProgress"
    )
    LaunchedEffect(journey.percentage) {
        targetProgress = journey.percentage / 100f
    }

    val percentage = journey.percentage
    val remainingUnits = journey.remaining
    val isComplete = journey.isComplete
    val daysLeft = if (journey.dailyTarget > 0) {
        ceil(remainingUnits.toDouble() / journey.dailyTarget).toInt()
    } else {
        remainingUnits
    }

    // Estimated completion date
    val estDate = remember(daysLeft) {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, daysLeft)
        val sdf = SimpleDateFormat("MMM dd, yyyy", Locale.US)
        sdf.format(cal.time)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        // Sticky header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.background.copy(alpha = 0.8f))
                .padding(horizontal = 20.dp, vertical = (12 * scale).dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(colors.cardBackground)
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.ChevronLeft,
                    contentDescription = "Back",
                    tint = colors.textSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }

            Text(
                text = "MISSION STATUS",
                style = MaterialTheme.typography.labelMedium,
                color = colors.textTertiary,
                letterSpacing = 2.sp
            )

            // 3-dot menu
            Box {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(colors.cardBackground)
                        .border(1.dp, colors.textTertiary.copy(alpha = 0.15f), CircleShape)
                        .clickable { showMenu = true },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = "Menu",
                        tint = colors.textSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                DropdownMenu(
                    expanded = showMenu,
                    onDismissRequest = { showMenu = false },
                    containerColor = colors.cardBackground,
                    shadowElevation = 8.dp
                ) {
                    DropdownMenuItem(
                        text = {
                            Text(
                                "Edit Mission",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                color = colors.textPrimary
                            )
                        },
                        onClick = {
                            showMenu = false
                            onEdit(journey)
                        }
                    )
                    HorizontalDivider(color = colors.textTertiary.copy(alpha = 0.15f))
                    DropdownMenuItem(
                        text = {
                            Text(
                                "Abandon",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                color = colors.destructive
                            )
                        },
                        onClick = {
                            showMenu = false
                            showAbandonDialog = true
                        }
                    )
                }
            }
        }

        // Scrollable content
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(top = (10 * scale).dp, bottom = (24 * scale).dp)
        ) {
            // Tag
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(colors.tagBackground)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = journey.tag,
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.5.sp),
                    color = colors.tagText
                )
            }

            Spacer(modifier = Modifier.height((10 * scale).dp))

            // Title
            Text(
                text = journey.title,
                style = MaterialTheme.typography.headlineLarge,
                color = colors.textPrimary
            )

            Spacer(modifier = Modifier.height((16 * scale).dp))

            // =========================================================
            // HERO STATS CARD
            // =========================================================
            val gridLineColor = Color.White.copy(alpha = 0.03f)

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                colors.focusCardStart,
                                colors.focusCardEnd
                            )
                        )
                    )
            ) {
                // Blueprint grid overlay
                Canvas(modifier = Modifier.matchParentSize()) {
                    val gridSize = 12.dp.toPx()
                    val cols = (size.width / gridSize).toInt() + 1
                    val rows = (size.height / gridSize).toInt() + 1
                    for (i in 0..cols) {
                        drawLine(
                            color = gridLineColor,
                            start = Offset(i * gridSize, 0f),
                            end = Offset(i * gridSize, size.height),
                            strokeWidth = 1f
                        )
                    }
                    for (j in 0..rows) {
                        drawLine(
                            color = gridLineColor,
                            start = Offset(0f, j * gridSize),
                            end = Offset(size.width, j * gridSize),
                            strokeWidth = 1f
                        )
                    }
                }

                // Subtle emerald illumination glow behind percentage area (top-right)
                Canvas(modifier = Modifier.matchParentSize()) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFF10B981).copy(alpha = 0.12f),
                                Color(0xFF10B981).copy(alpha = 0.04f),
                                Color.Transparent
                            ),
                            center = Offset(size.width - 36.dp.toPx(), 28.dp.toPx()),
                            radius = 70.dp.toPx()
                        ),
                        center = Offset(size.width - 36.dp.toPx(), 28.dp.toPx()),
                        radius = 70.dp.toPx()
                    )
                }

                // Content
                Column(modifier = Modifier.padding((20 * scale).dp)) {
                    // Top Status Row: Pace badge + Percentage
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        if (isComplete) {
                            // Mission Complete badge
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color(0xFF10B981).copy(alpha = 0.2f))
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = Color(0xFF34D399),
                                        modifier = Modifier.size(10.dp)
                                    )
                                    Text(
                                        text = "MISSION COMPLETE",
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 1.sp,
                                        color = Color(0xFF34D399)
                                    )
                                }
                            }
                        } else {
                            // Pace badge with pulse/activity icon
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color(0xFF262626))
                                    .padding(horizontal = 8.dp, vertical = 5.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    // Pulse/heartbeat icon drawn with Canvas
                                    PulseIcon(
                                        modifier = Modifier.size(12.dp),
                                        color = Color(0xFFD4D4D4)
                                    )
                                    Text(
                                        text = "PACE: ${journey.dailyTarget} ${journey.unit.uppercase()}/DAY",
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 1.sp,
                                        color = Color(0xFFD4D4D4)
                                    )
                                }
                            }
                        }

                        // Percentage
                        Text(
                            text = "${percentage}%",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Black,
                            color = Color.White
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Large Days Left / Done
                    if (isComplete) {
                        Text(
                            text = "Done",
                            fontSize = 48.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = (-2).sp,
                            color = Color(0xFF34D399)
                        )
                    } else {
                        Text(
                            text = "$daysLeft",
                            fontSize = (56 * scale).sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = (-3).sp,
                            style = MaterialTheme.typography.displayLarge.copy(
                                fontSize = (56 * scale).sp,
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        Color.White,
                                        Color(0xFF737373)
                                    )
                                )
                            )
                        )
                    }

                    // Subtitle row
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(top = (4 * scale).dp)
                    ) {
                        Text(
                            text = if (isComplete) "MISSION ACCOMPLISHED" else "DAYS TO GOAL",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 2.sp,
                            color = Color(0xFF9CA3AF)
                        )
                        if (!isComplete) {
                            Text(
                                text = "  •  ",
                                fontSize = 10.sp,
                                color = Color(0xFF525252)
                            )
                            // Minimal calendar icon
                            MinimalCalendarIcon(
                                modifier = Modifier.size(10.dp),
                                color = Color(0xFF737373)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = "Est: $estDate",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 1.sp,
                                color = Color(0xFF737373)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height((18 * scale).dp))

                    // Premium Progress Track
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(12.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xFF262626).copy(alpha = 0.8f))
                            .padding(1.5.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(Color(0xFF0C0C0E))
                    ) {
                        val fillFraction = animatedProgress.coerceIn(0f, 1f)
                        if (fillFraction > 0.01f) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(fillFraction.coerceAtLeast(0.03f))
                                    .height(12.dp)
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(
                                        if (isComplete) {
                                            Brush.horizontalGradient(
                                                listOf(Color(0xFF10B981), Color(0xFF10B981))
                                            )
                                        } else {
                                            Brush.horizontalGradient(
                                                listOf(Color(0xFF059669), Color(0xFF34D399))
                                            )
                                        }
                                    )
                            ) {
                                // Glossy highlight
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(4.dp)
                                        .background(
                                            Color.White.copy(alpha = 0.2f),
                                            RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp)
                                        )
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height((16 * scale).dp))

            // =========================================================
            // LOG PROGRESS / COMPLETION CARD
            // =========================================================
            if (!isComplete) {
                // --- Cumulative Daily Logic (matching prototype) ---
                val todayCompleted = journey.todayCompleted
                val potentialTodayTotal = todayCompleted + logAmount
                val isMinReached = potentialTodayTotal >= journey.dailyTarget
                val isMaxReached = journey.dailyMax != null && potentialTodayTotal >= journey.dailyMax
                val emeraldColor = Color(0xFF10B981)
                val emeraldLightColor = Color(0xFF34D399)
                val amberColor = Color(0xFFF59E0B)

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(colors.cardBackground)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = (20 * scale).dp, end = (20 * scale).dp, bottom = (20 * scale).dp, top = (28 * scale).dp)
                    ) {
                        Spacer(modifier = Modifier.height(8.dp))

                        // Title + Min/Max subtitle
                        Text(
                            text = "Log Progress",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = colors.textPrimary
                        )
                        Spacer(modifier = Modifier.height(2.dp))

                        if (journey.dailyMax != null) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Min: ${journey.dailyTarget}",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = if (isMinReached) colors.textPrimary else colors.textTertiary
                                )
                                Text(
                                    text = "•",
                                    fontSize = 11.sp,
                                    color = Color(0xFF404040)
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    // Zap icon
                                    Box(modifier = Modifier.size(10.dp)) {
                                        Canvas(modifier = Modifier.size(10.dp)) {
                                            val w = size.width
                                            val h = size.height
                                            val p = Path().apply {
                                                moveTo(w * 0.55f, 0f)
                                                lineTo(w * 0.2f, h * 0.55f)
                                                lineTo(w * 0.5f, h * 0.55f)
                                                lineTo(w * 0.45f, h)
                                                lineTo(w * 0.8f, h * 0.4f)
                                                lineTo(w * 0.5f, h * 0.4f)
                                                close()
                                            }
                                            drawPath(
                                                path = p,
                                                color = if (isMaxReached) emeraldColor else Color(0xFF737373)
                                            )
                                        }
                                    }
                                    Text(
                                        text = "Max: ${journey.dailyMax}",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = if (isMaxReached) emeraldLightColor else colors.textTertiary
                                    )
                                }
                            }
                        } else {
                            Text(
                                text = "Select completed ${journey.unit}",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textTertiary
                            )
                        }

                        Spacer(modifier = Modifier.height((16 * scale).dp))

                        // --- Premium Stepper with Large Number ---
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Minus button - circular
                            val minusEnabled = logAmount > 1
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (minusEnabled) colors.background.copy(alpha = 0.8f)
                                        else colors.background.copy(alpha = 0.3f)
                                    )
                                    .border(1.dp, colors.textTertiary.copy(alpha = 0.15f), CircleShape)
                                    .then(
                                        if (minusEnabled) Modifier.clickable {
                                            logAmount = (logAmount - 1).coerceAtLeast(1)
                                        } else Modifier
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Remove,
                                    contentDescription = "Decrease",
                                    tint = if (minusEnabled) colors.textSecondary else colors.textTertiary.copy(alpha = 0.3f),
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            // Large number display with gradient
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = "$logAmount",
                                    style = MaterialTheme.typography.displayLarge.copy(
                                        fontSize = (56 * scale).sp,
                                        fontWeight = FontWeight.Black,
                                        letterSpacing = (-2).sp,
                                        brush = Brush.verticalGradient(
                                            colors = if (isMaxReached) {
                                                listOf(emeraldLightColor, Color(0xFF059669))
                                            } else if (isMinReached) {
                                                listOf(Color.White, Color(0xFFD4D4D4))
                                            } else {
                                                listOf(Color.White, Color(0xFF737373))
                                            }
                                        )
                                    ),
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = if (logAmount == 1) journey.unit.uppercase().removeSuffix("S")
                                    else journey.unit.uppercase(),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 2.sp,
                                    color = if (isMaxReached) emeraldColor.copy(alpha = 0.9f)
                                    else if (isMinReached) Color(0xFFD4D4D4)
                                    else colors.textTertiary
                                )
                            }

                            // Plus button - circular
                            val plusEnabled = logAmount < remainingUnits
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (plusEnabled) colors.background.copy(alpha = 0.8f)
                                        else colors.background.copy(alpha = 0.3f)
                                    )
                                    .border(1.dp, colors.textTertiary.copy(alpha = 0.15f), CircleShape)
                                    .then(
                                        if (plusEnabled) Modifier.clickable {
                                            logAmount = (logAmount + 1).coerceAtMost(remainingUnits)
                                        } else Modifier
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = "Increase",
                                    tint = if (plusEnabled) colors.textSecondary else colors.textTertiary.copy(alpha = 0.3f),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height((16 * scale).dp))

                        // --- Fluid Range Slider ---
                        if (remainingUnits > 1) {
                            val sliderFraction = ((logAmount - 1).toFloat() / (remainingUnits - 1).toFloat()).coerceIn(0f, 1f)
                            val remainingForMin = (journey.dailyTarget - todayCompleted).coerceAtLeast(0)
                            val remainingForMax = journey.dailyMax?.let { (it - todayCompleted).coerceAtLeast(0) }

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(32.dp)
                                    .padding(horizontal = 4.dp)
                            ) {
                                Canvas(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(32.dp)
                                ) {
                                    val trackY = size.height / 2f
                                    val trackHeight = 8.dp.toPx()
                                    val trackTop = trackY - trackHeight / 2f
                                    val cornerRadius = trackHeight / 2f
                                    val thumbRadius = 14.dp.toPx()

                                    // Background track
                                    drawRoundRect(
                                        color = Color(0xFF0C0C0E),
                                        topLeft = Offset(0f, trackTop),
                                        size = androidx.compose.ui.geometry.Size(size.width, trackHeight),
                                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(cornerRadius, cornerRadius)
                                    )

                                    // Border on track
                                    drawRoundRect(
                                        color = Color(0xFF262626).copy(alpha = 0.5f),
                                        topLeft = Offset(0f, trackTop),
                                        size = androidx.compose.ui.geometry.Size(size.width, trackHeight),
                                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(cornerRadius, cornerRadius),
                                        style = Stroke(width = 1.dp.toPx())
                                    )

                                    // Min notch
                                    if (remainingForMin > 1 && remainingUnits >= remainingForMin) {
                                        val notchX = ((remainingForMin - 1).toFloat() / (remainingUnits - 1)) * size.width
                                        drawRoundRect(
                                            color = Color(0xFF262626),
                                            topLeft = Offset(notchX - 1.5f, trackY - 6.dp.toPx()),
                                            size = androidx.compose.ui.geometry.Size(3f, 12.dp.toPx()),
                                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(2f, 2f)
                                        )
                                    }

                                    // Max notch
                                    if (remainingForMax != null && remainingForMax > 1 && remainingUnits >= remainingForMax) {
                                        val notchX = ((remainingForMax - 1).toFloat() / (remainingUnits - 1)) * size.width
                                        drawRoundRect(
                                            color = Color(0xFF065F46).copy(alpha = 0.6f),
                                            topLeft = Offset(notchX - 1.5f, trackY - 6.dp.toPx()),
                                            size = androidx.compose.ui.geometry.Size(3f, 12.dp.toPx()),
                                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(2f, 2f)
                                        )
                                    }

                                    // Active fill
                                    val fillWidth = sliderFraction * size.width
                                    if (fillWidth > 0f) {
                                        drawRoundRect(
                                            brush = if (isMaxReached) {
                                                Brush.horizontalGradient(
                                                    listOf(Color(0xFF059669), emeraldLightColor)
                                                )
                                            } else {
                                                Brush.horizontalGradient(
                                                    listOf(Color(0xFF525252), Color(0xFFA3A3A3))
                                                )
                                            },
                                            topLeft = Offset(0f, trackTop),
                                            size = androidx.compose.ui.geometry.Size(fillWidth, trackHeight),
                                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(cornerRadius, cornerRadius)
                                        )
                                    }

                                    // Thumb
                                    val thumbX = sliderFraction * size.width
                                    // Outer circle (background border)
                                    drawCircle(
                                        color = Color(0xFF121212),
                                        radius = thumbRadius,
                                        center = Offset(thumbX, trackY)
                                    )
                                    // Inner white circle
                                    drawCircle(
                                        color = Color.White,
                                        radius = thumbRadius - 4.dp.toPx(),
                                        center = Offset(thumbX, trackY)
                                    )
                                    // Center dot
                                    drawCircle(
                                        color = if (isMaxReached) emeraldColor else Color(0xFF737373),
                                        radius = 3.dp.toPx(),
                                        center = Offset(thumbX, trackY)
                                    )
                                }

                                // Invisible slider for interaction
                                androidx.compose.material3.Slider(
                                    value = logAmount.toFloat(),
                                    onValueChange = { logAmount = it.toInt().coerceIn(1, remainingUnits) },
                                    valueRange = 1f..remainingUnits.toFloat(),
                                    steps = (remainingUnits - 2).coerceAtLeast(0),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(32.dp),
                                    colors = androidx.compose.material3.SliderDefaults.colors(
                                        thumbColor = Color.Transparent,
                                        activeTrackColor = Color.Transparent,
                                        inactiveTrackColor = Color.Transparent,
                                        activeTickColor = Color.Transparent,
                                        inactiveTickColor = Color.Transparent
                                    )
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height((16 * scale).dp))

                        // --- Dynamic Commit Button ---
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height((50 * scale).dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(colors.tagBackground)
                                .border(
                                    width = 1.dp,
                                    color = colors.textTertiary.copy(alpha = 0.15f),
                                    shape = RoundedCornerShape(16.dp)
                                )
                                .clickable {
                                    if (logAmount > 0) {
                                        onProgress(journey.id, logAmount)
                                        logAmount = journey.dailyTarget.coerceAtLeast(1)
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (isMaxReached) {
                                    // Flame icon
                                    Canvas(modifier = Modifier.size(16.dp)) {
                                        val w = size.width
                                        val h = size.height
                                        val flamePath = Path().apply {
                                            moveTo(w * 0.5f, 0f)
                                            cubicTo(w * 0.35f, h * 0.3f, w * 0.1f, h * 0.35f, w * 0.15f, h * 0.7f)
                                            cubicTo(w * 0.2f, h * 0.85f, w * 0.35f, h, w * 0.5f, h)
                                            cubicTo(w * 0.65f, h, w * 0.8f, h * 0.85f, w * 0.85f, h * 0.7f)
                                            cubicTo(w * 0.9f, h * 0.35f, w * 0.65f, h * 0.3f, w * 0.5f, 0f)
                                            close()
                                        }
                                        drawPath(
                                            path = flamePath,
                                            color = emeraldColor
                                        )
                                    }
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = colors.textTertiary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Text(
                                    text = "Commit Progress",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = colors.textPrimary
                                )
                            }
                        }
                    }

                    // Today's Status Indicator (positioned at top-right)
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .clip(
                                RoundedCornerShape(
                                    bottomStart = 16.dp
                                )
                            )
                            .background(colors.tagBackground.copy(alpha = 0.8f))
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            // Target icon
                            Canvas(modifier = Modifier.size(12.dp)) {
                                val r = size.width / 2f
                                drawCircle(
                                    color = if (todayCompleted >= journey.dailyTarget) emeraldLightColor else amberColor,
                                    radius = r,
                                    style = Stroke(width = 1.5f)
                                )
                                drawCircle(
                                    color = if (todayCompleted >= journey.dailyTarget) emeraldLightColor else amberColor,
                                    radius = r * 0.5f,
                                    style = Stroke(width = 1.2f)
                                )
                                drawCircle(
                                    color = if (todayCompleted >= journey.dailyTarget) emeraldLightColor else amberColor,
                                    radius = 2f
                                )
                            }
                            Text(
                                text = "TODAY: ",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp,
                                color = Color(0xFFD4D4D4)
                            )
                            Text(
                                text = "$todayCompleted",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp,
                                color = if (todayCompleted >= journey.dailyTarget) emeraldLightColor else Color.White
                            )
                            Text(
                                text = " / ${journey.dailyTarget}",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp,
                                color = Color(0xFFD4D4D4)
                            )
                        }
                    }
                }
            } else {
                // Mission Accomplished Card
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(colors.emeraldSurface)
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(colors.emeraldBorder),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = "Complete",
                            tint = colors.emerald,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Mission Accomplished",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.emeraldOnSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Execution is everything. Well done.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.emerald.copy(alpha = 0.8f)
                    )
                }
            }

            Spacer(modifier = Modifier.height((16 * scale).dp))

            // =========================================================
            // STATS GRID
            // =========================================================
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(colors.cardBackground)
                        .padding((16 * scale).dp)
                ) {
                    Text(
                        text = "COMPLETED",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.5.sp,
                        color = colors.textTertiary
                    )
                    Spacer(modifier = Modifier.height((6 * scale).dp))
                    Row {
                        Text(
                            text = "${journey.progress}",
                            fontSize = (22 * scale).sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary,
                            modifier = Modifier.alignByBaseline()
                        )
                        Text(
                            text = " / ${journey.target}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = colors.textTertiary,
                            modifier = Modifier.alignByBaseline()
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(colors.cardBackground)
                        .padding((16 * scale).dp)
                ) {
                    Text(
                        text = "REMAINING UNIT",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.5.sp,
                        color = colors.textTertiary
                    )
                    Spacer(modifier = Modifier.height((6 * scale).dp))
                    Row {
                        Text(
                            text = "$remainingUnits",
                            fontSize = (22 * scale).sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary,
                            modifier = Modifier.alignByBaseline()
                        )
                        Text(
                            text = " ${journey.unit.replaceFirstChar { it.uppercase() }}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = colors.textTertiary,
                            modifier = Modifier.alignByBaseline()
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // =========================================================
            // DEEP WORK / FOCUS TIME CARD
            // =========================================================
            run {
                val totalSecs = journey.timeSpent
                val h = (totalSecs / 3600).toInt()
                val m = ((totalSecs % 3600) / 60).toInt()
                val s = (totalSecs % 60).toInt()

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(colors.cardBackground)
                ) {
                    // Subtle glow if there's time spent
                    if (totalSecs > 0) {
                        Box(
                            modifier = Modifier
                                .size(128.dp)
                                .align(Alignment.CenterStart)
                                .clip(CircleShape)
                                .background(Color(0xFF059669).copy(alpha = 0.08f))
                                .blur(40.dp)
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Clock icon circle
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF18181B))
                                    .border(1.dp, Color(0xFF262626), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                // Custom clock icon
                                Canvas(modifier = Modifier.size(16.dp)) {
                                    val center = Offset(size.width / 2, size.height / 2)
                                    val r = size.width / 2 - 1
                                    drawCircle(Color(0xFF10B981), r, center, style = Stroke(2f))
                                    drawLine(
                                        Color(0xFF10B981), center,
                                        Offset(center.x, center.y - r * 0.45f),
                                        2f, cap = StrokeCap.Round
                                    )
                                    drawLine(
                                        Color(0xFF10B981), center,
                                        Offset(center.x + r * 0.35f, center.y),
                                        2f, cap = StrokeCap.Round
                                    )
                                }
                            }

                            Column {
                                Text(
                                    text = "Focus Time",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.textPrimary
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "TOTAL DURATION",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 2.sp,
                                    color = colors.textTertiary
                                )
                            }
                        }

                        // Time display
                        Row(verticalAlignment = Alignment.Bottom) {
                            if (h > 0) {
                                Text(
                                    text = "$h",
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.Black,
                                    color = colors.textPrimary
                                )
                                Text(
                                    text = "h ",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.textTertiary,
                                    modifier = Modifier.padding(bottom = 3.dp)
                                )
                            }
                            if (m > 0 || h > 0) {
                                Text(
                                    text = "$m",
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.Black,
                                    color = colors.textPrimary
                                )
                                Text(
                                    text = "m ",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.textTertiary,
                                    modifier = Modifier.padding(bottom = 3.dp)
                                )
                            }
                            Text(
                                text = "$s",
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Black,
                                color = colors.textPrimary
                            )
                            Text(
                                text = "s",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.textTertiary,
                                modifier = Modifier.padding(bottom = 3.dp)
                            )
                        }
                    }
                }
            }

            // Bottom padding
            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    // Abandon confirmation dialog
    if (showAbandonDialog) {
        AlertDialog(
            onDismissRequest = { showAbandonDialog = false },
            containerColor = colors.cardBackground,
            titleContentColor = colors.textPrimary,
            textContentColor = colors.textSecondary,
            title = {
                Text(
                    text = "Abandon Mission?",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "This will permanently delete \"${journey.title}\" and all its progress. This action cannot be undone.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showAbandonDialog = false
                        onGiveUp(journey.id)
                    }
                ) {
                    Text(
                        text = "Abandon",
                        color = colors.destructive,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showAbandonDialog = false }) {
                    Text(
                        text = "Cancel",
                        color = colors.textSecondary
                    )
                }
            }
        )
    }
}

/**
 * Custom pulse/heartbeat icon — modern activity monitor line.
 */
@Composable
private fun PulseIcon(modifier: Modifier = Modifier, color: Color) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val midY = h / 2f
        val path = Path().apply {
            moveTo(0f, midY)
            lineTo(w * 0.20f, midY)
            lineTo(w * 0.30f, h * 0.15f) // peak up
            lineTo(w * 0.42f, h * 0.85f) // valley down
            lineTo(w * 0.55f, h * 0.25f) // peak up again
            lineTo(w * 0.65f, midY)
            lineTo(w, midY)
        }
        drawPath(
            path = path,
            color = color,
            style = Stroke(width = 1.8f, cap = StrokeCap.Round)
        )
    }
}

/**
 * Minimal modern calendar icon — clean outline style.
 */
@Composable
private fun MinimalCalendarIcon(modifier: Modifier = Modifier, color: Color) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val pad = w * 0.1f
        val cornerR = w * 0.12f

        // Calendar body
        drawRoundRect(
            color = color,
            topLeft = Offset(pad, pad + h * 0.15f),
            size = androidx.compose.ui.geometry.Size(w - pad * 2, h - pad * 2 - h * 0.1f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(cornerR, cornerR),
            style = Stroke(width = 1.4f)
        )

        // Top line (header separator)
        drawLine(
            color = color,
            start = Offset(pad, pad + h * 0.4f),
            end = Offset(w - pad, pad + h * 0.4f),
            strokeWidth = 1.2f
        )

        // Two binding hooks
        val hookW = 1.4f
        drawLine(
            color = color,
            start = Offset(w * 0.32f, pad),
            end = Offset(w * 0.32f, pad + h * 0.22f),
            strokeWidth = hookW,
            cap = StrokeCap.Round
        )
        drawLine(
            color = color,
            start = Offset(w * 0.68f, pad),
            end = Offset(w * 0.68f, pad + h * 0.22f),
            strokeWidth = hookW,
            cap = StrokeCap.Round
        )
    }
}
