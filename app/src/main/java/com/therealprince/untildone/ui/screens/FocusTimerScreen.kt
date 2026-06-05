package com.therealprince.untildone.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.therealprince.untildone.data.Journey
import com.therealprince.untildone.ui.theme.Emerald500
import com.therealprince.untildone.ui.theme.UntilDoneTheme
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// Colors
private val Cyan500 = Color(0xFF06B6D4)
private val Emerald600 = Color(0xFF059669)
private val Emerald400 = Color(0xFF34D399)
private val Cyan600 = Color(0xFF0891B2)
private val Cyan400 = Color(0xFF22D3EE)
private val Orange500 = Color(0xFFF97316)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FocusTimerScreen(
    onBack: () -> Unit,
    onSessionComplete: (durationSeconds: Int) -> Unit,
    journeys: List<Journey> = emptyList(),
    onLogTime: (journeyId: Long, seconds: Long) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    val colors = UntilDoneTheme.colors

    // --- State ---
    var mode by remember { mutableStateOf("focus") } // focus, short
    var durationPreset by remember { mutableIntStateOf(25) }
    var timeLeft by remember { mutableIntStateOf(25 * 60) }
    var isActive by remember { mutableStateOf(false) }
    var sessionCompleted by remember { mutableStateOf(false) }
    var isCustomizingTime by remember { mutableStateOf(false) }
    var customMinutes by remember { mutableFloatStateOf(25f) }

    // Mission selector
    var isMissionSelectorOpen by remember { mutableStateOf(false) }
    var selectedJourneyId by remember {
        mutableLongStateOf(if (journeys.isNotEmpty()) journeys[0].id else -1L)
    }
    val selectedJourney = journeys.find { it.id == selectedJourneyId }

    val totalTime = durationPreset * 60
    val presets = listOf(15, 25, 50, 90)
    val isCustomPreset = durationPreset !in presets

    // Mode colors
    val isFocusMode = mode == "focus"
    val themeColor = if (isFocusMode) Emerald500 else Cyan500
    val themeDark = if (isFocusMode) Emerald600 else Cyan600
    val themeLight = if (isFocusMode) Emerald400 else Cyan400

    val animatedTheme by animateColorAsState(
        targetValue = themeColor,
        animationSpec = tween(600),
        label = "theme"
    )

    // Handlers
    fun handlePresetChange(mins: Int) {
        durationPreset = mins
        timeLeft = mins * 60
        isActive = false
        sessionCompleted = false
    }

    fun handleModeChange(newMode: String) {
        mode = newMode
        val newMins = when (newMode) {
            "short" -> 5
            else -> 25
        }
        handlePresetChange(newMins)
        customMinutes = newMins.toFloat()
        isCustomizingTime = false
    }

    // Timer countdown & time tracking
    LaunchedEffect(isActive) {
        while (isActive && timeLeft > 0) {
            delay(1000)
            timeLeft--
            // Track time spent if in focus mode and a journey is selected
            if (mode == "focus" && selectedJourneyId > 0) {
                onLogTime(selectedJourneyId, 1L)
            }
        }
        if (timeLeft == 0 && !sessionCompleted) {
            isActive = false
            sessionCompleted = true
            onSessionComplete(totalTime)
        }
    }

    val minutes = timeLeft / 60
    val seconds = timeLeft % 60
    val progress = if (totalTime > 0) (totalTime - timeLeft).toFloat() / totalTime else 0f

    // SVG ring math
    val radius = 110f
    val circumference = (2 * PI * radius).toFloat()

    // Dashed ring rotation animation
    val infiniteTransition = rememberInfiniteTransition(label = "dashedRing")
    val dashRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(30000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "dashRotation"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        // Blueprint grid background
        Canvas(
            modifier = Modifier
                .fillMaxSize()
        ) {
            val gridSize = 24.dp.toPx()
            val gridColor = Color.White.copy(alpha = 0.03f)
            var x = 0f
            while (x < size.width) {
                drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                x += gridSize
            }
            var y = 0f
            while (y < size.height) {
                drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                y += gridSize
            }
        }

        // Ambient glow
        Box(
            modifier = Modifier
                .size(300.dp)
                .align(Alignment.Center)
                .blur(100.dp)
                .clip(CircleShape)
                .background(animatedTheme.copy(alpha = 0.10f))
        )

        // Scrollable content
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // ==================== HEADER ====================
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF121212))
                        .border(1.dp, Color(0xFF262626).copy(alpha = 0.6f), CircleShape)
                        .clickable(onClick = onBack),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.ChevronLeft,
                        contentDescription = "Back",
                        tint = Color(0xFFA3A3A3),
                        modifier = Modifier.size(18.dp)
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "CURRENT PHASE",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.sp,
                        color = Color(0xFF737373)
                    )
                    Text(
                        text = if (isFocusMode) "DEEP FOCUS" else "SHORT REST",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 3.sp,
                        color = animatedTheme
                    )
                }

                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF121212))
                        .border(1.dp, Color(0xFF262626).copy(alpha = 0.6f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "Settings",
                        tint = Color(0xFFA3A3A3),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            // ==================== MISSION SELECTOR ====================
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color(0xFF121212))
                    .border(1.dp, Color(0xFF262626).copy(alpha = 0.6f), RoundedCornerShape(50))
                    .clickable { isMissionSelectorOpen = true }
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Target icon
                    Canvas(modifier = Modifier.size(14.dp)) {
                        val r = size.width / 2f
                        drawCircle(Color(0xFF737373), r, style = Stroke(1.5f))
                        drawCircle(Color(0xFF737373), r * 0.5f, style = Stroke(1.2f))
                        drawCircle(Color(0xFF737373), 2f)
                    }
                    Text(
                        text = selectedJourney?.title ?: "General Focus",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFD4D4D4),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    // Chevron down
                    Icon(
                        imageVector = Icons.Default.ChevronLeft,
                        contentDescription = null,
                        tint = Color(0xFF525252),
                        modifier = Modifier
                            .size(14.dp)
                            .drawBehind { rotate(270f) { } }
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // ==================== THE DIAL (HUD) ====================
            Box(
                modifier = Modifier
                    .size(280.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val radiusPx = size.width / 2f - 20.dp.toPx()
                    val dashedRadius = radiusPx - 15.dp.toPx()

                    // Outer background ring
                    drawCircle(
                        color = Color(0xFF18181B),
                        radius = radiusPx,
                        center = center,
                        style = Stroke(width = 3.dp.toPx())
                    )

                    // Inner dashed ring (decorative, rotates when active)
                    val dashCount = 30
                    val currentRotation = if (isActive) dashRotation else 0f
                    rotate(currentRotation, center) {
                        for (i in 0 until dashCount) {
                            val angle = (i * 360f / dashCount) * (PI / 180f).toFloat()
                            val dashLen = 4.dp.toPx()
                            val startR = dashedRadius - dashLen / 2
                            val endR = dashedRadius + dashLen / 2
                            drawLine(
                                color = Color(0xFF262626),
                                start = Offset(
                                    center.x + startR * cos(angle),
                                    center.y + startR * sin(angle)
                                ),
                                end = Offset(
                                    center.x + endR * cos(angle),
                                    center.y + endR * sin(angle)
                                ),
                                strokeWidth = 1.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                        }
                    }

                    // Active progress ring with gradient
                    val sweepAngle = 360f * progress
                    if (sweepAngle > 0) {
                        drawArc(
                            brush = Brush.sweepGradient(
                                colors = if (isFocusMode) listOf(Emerald600, Emerald400, Emerald600)
                                else listOf(Cyan600, Cyan400, Cyan600)
                            ),
                            startAngle = -90f,
                            sweepAngle = sweepAngle,
                            useCenter = false,
                            topLeft = Offset(
                                center.x - radiusPx,
                                center.y - radiusPx
                            ),
                            size = Size(radiusPx * 2, radiusPx * 2),
                            style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                }

                // Center data
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "${minutes.toString().padStart(2, '0')}:${
                            seconds.toString().padStart(2, '0')
                        }",
                        fontSize = if (isActive) 64.sp else 48.sp,
                        fontWeight = FontWeight.Black,
                        color = if (isActive) Color.White else Color(0xFFD4D4D4),
                        letterSpacing = (-2).sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = if (sessionCompleted) "COMPLETE"
                        else if (isActive) "ENGAGED" else "STANDBY",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 3.sp,
                        color = if (sessionCompleted || isActive) animatedTheme
                        else Color(0xFF525252)
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // ==================== MAIN CONTROLS ====================
            Row(
                horizontalArrangement = Arrangement.spacedBy(24.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Reset
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF121212))
                        .border(1.dp, Color(0xFF262626), CircleShape)
                        .clickable {
                            isActive = false
                            timeLeft = totalTime
                            sessionCompleted = false
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Reset",
                        tint = Color(0xFFA3A3A3),
                        modifier = Modifier.size(18.dp)
                    )
                }

                // Play/Pause (large)
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .clip(CircleShape)
                        .background(if (isActive) Color(0xFF18181B) else Color.White)
                        .border(6.dp, Color.Black, CircleShape)
                        .clickable {
                            if (!sessionCompleted) {
                                isActive = !isActive
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isActive) Icons.Default.Pause
                        else Icons.Default.PlayArrow,
                        contentDescription = if (isActive) "Pause" else "Play",
                        tint = if (isActive) Color.White else Color.Black,
                        modifier = Modifier.size(28.dp)
                    )
                }

                // Skip forward
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF121212))
                        .border(1.dp, Color(0xFF262626), CircleShape)
                        .clickable {
                            timeLeft = 0
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.SkipNext,
                        contentDescription = "Skip",
                        tint = Color(0xFFA3A3A3),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // ==================== PHASE SELECTORS ====================
            Row(
                modifier = Modifier
                    .fillMaxWidth(0.8f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF121212))
                    .border(1.dp, Color(0xFF262626).copy(alpha = 0.6f), RoundedCornerShape(16.dp))
                    .padding(4.dp)
            ) {
                // Focus tab
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .then(
                            if (isFocusMode) Modifier
                                .background(Color(0xFF1A1A1D))
                                .border(
                                    1.dp,
                                    Color(0xFF404040).copy(alpha = 0.5f),
                                    RoundedCornerShape(12.dp)
                                )
                            else Modifier.clickable { handleModeChange("focus") }
                        )
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // Brain icon
                        Canvas(modifier = Modifier.size(12.dp)) {
                            val w = size.width
                            val h = size.height
                            val c = Offset(w / 2, h / 2)
                            drawCircle(
                                color = if (isFocusMode) Emerald500 else Color(0xFF737373),
                                radius = w * 0.4f,
                                center = c,
                                style = Stroke(width = 1.5f)
                            )
                            // Brain line
                            drawLine(
                                color = if (isFocusMode) Emerald500 else Color(0xFF737373),
                                start = Offset(c.x, c.y - w * 0.3f),
                                end = Offset(c.x, c.y + w * 0.3f),
                                strokeWidth = 1.2f
                            )
                        }
                        Text(
                            text = "FOCUS",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 2.sp,
                            color = if (isFocusMode) Color.White else Color(0xFF737373)
                        )
                    }
                }

                // Break tab
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .then(
                            if (!isFocusMode) Modifier
                                .background(Color(0xFF1A1A1D))
                                .border(
                                    1.dp,
                                    Color(0xFF404040).copy(alpha = 0.5f),
                                    RoundedCornerShape(12.dp)
                                )
                            else Modifier.clickable { handleModeChange("short") }
                        )
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // Coffee icon
                        Canvas(modifier = Modifier.size(12.dp)) {
                            val w = size.width
                            val h = size.height
                            // Cup body
                            drawRoundRect(
                                color = if (!isFocusMode) Cyan500 else Color(0xFF737373),
                                topLeft = Offset(w * 0.15f, h * 0.3f),
                                size = Size(w * 0.55f, h * 0.55f),
                                cornerRadius = androidx.compose.ui.geometry.CornerRadius(2f, 2f),
                                style = Stroke(1.5f)
                            )
                            // Handle
                            drawArc(
                                color = if (!isFocusMode) Cyan500 else Color(0xFF737373),
                                startAngle = -60f,
                                sweepAngle = 120f,
                                useCenter = false,
                                topLeft = Offset(w * 0.55f, h * 0.35f),
                                size = Size(w * 0.3f, h * 0.3f),
                                style = Stroke(1.5f)
                            )
                        }
                        Text(
                            text = "BREAK",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 2.sp,
                            color = if (!isFocusMode) Color.White else Color(0xFF737373)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // ==================== TIME PRESETS (visible when paused) ====================
            if (!isActive) {
                if (!isCustomizingTime) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 24.dp)
                    ) {
                        presets.forEach { mins ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .then(
                                        if (durationPreset == mins) Modifier
                                            .background(Color.White)
                                        else Modifier
                                            .border(
                                                1.dp,
                                                Color(0xFF262626),
                                                RoundedCornerShape(8.dp)
                                            )
                                    )
                                    .clickable { handlePresetChange(mins) }
                                    .padding(horizontal = 16.dp, vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${mins}M",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 2.sp,
                                    color = if (durationPreset == mins) Color.Black
                                    else Color(0xFF737373)
                                )
                            }
                        }

                        // Custom button / slider icon
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .then(
                                    if (isCustomPreset) Modifier.background(Color.White)
                                    else Modifier.border(
                                        1.dp,
                                        Color(0xFF262626),
                                        RoundedCornerShape(8.dp)
                                    )
                                )
                                .clickable {
                                    isCustomizingTime = true
                                    customMinutes = durationPreset.toFloat()
                                }
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isCustomPreset) {
                                Text(
                                    text = "${durationPreset}M",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 2.sp,
                                    color = Color.Black
                                )
                            } else {
                                // Slider icon
                                Canvas(modifier = Modifier.size(14.dp)) {
                                    val w = size.width
                                    val h = size.height
                                    val lineColor = Color(0xFF737373)
                                    drawLine(lineColor, Offset(0f, h * 0.3f), Offset(w, h * 0.3f), 1.5f)
                                    drawLine(lineColor, Offset(0f, h * 0.7f), Offset(w, h * 0.7f), 1.5f)
                                    drawCircle(lineColor, 2.5f, Offset(w * 0.3f, h * 0.3f))
                                    drawCircle(lineColor, 2.5f, Offset(w * 0.7f, h * 0.7f))
                                }
                            }
                        }
                    }
                } else {
                    // Custom time slider
                    Row(
                        modifier = Modifier
                            .fillMaxWidth(0.85f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF121212))
                            .border(
                                1.dp,
                                Color(0xFF262626).copy(alpha = 0.6f),
                                RoundedCornerShape(12.dp)
                            )
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "1",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF737373)
                        )
                        Slider(
                            value = customMinutes,
                            onValueChange = {
                                customMinutes = it
                                handlePresetChange(it.toInt().coerceIn(1, 120))
                            },
                            valueRange = 1f..120f,
                            modifier = Modifier.weight(1f),
                            colors = SliderDefaults.colors(
                                thumbColor = Color.White,
                                activeTrackColor = if (isFocusMode) Emerald500 else Cyan500,
                                inactiveTrackColor = Color(0xFF262626)
                            )
                        )
                        Text(
                            text = "${customMinutes.toInt()}M",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.width(32.dp),
                            textAlign = TextAlign.End
                        )
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color.White)
                                .clickable { isCustomizingTime = false },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Confirm",
                                tint = Color.Black,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            // ==================== TODAY'S PERFORMANCE ====================
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
            ) {
                Text(
                    text = "Today's Performance",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.padding(bottom = 12.dp, start = 4.dp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Focused
                    StatCard(
                        modifier = Modifier.weight(1f),
                        iconContent = {
                            // Clock icon
                            Canvas(modifier = Modifier.size(16.dp)) {
                                val center = Offset(size.width / 2, size.height / 2)
                                val r = size.width / 2 - 1
                                drawCircle(Emerald500, r, center, style = Stroke(2f))
                                drawLine(
                                    Emerald500,
                                    center,
                                    Offset(center.x, center.y - r * 0.5f),
                                    2f,
                                    cap = StrokeCap.Round
                                )
                                drawLine(
                                    Emerald500,
                                    center,
                                    Offset(center.x + r * 0.35f, center.y),
                                    2f,
                                    cap = StrokeCap.Round
                                )
                            }
                        },
                        value = "0",
                        suffix = "h",
                        label = "FOCUSED"
                    )

                    // Sessions
                    StatCard(
                        modifier = Modifier.weight(1f),
                        iconContent = {
                            // Pulse/activity icon
                            Canvas(modifier = Modifier.size(16.dp)) {
                                val w = size.width
                                val h = size.height
                                val midY = h / 2
                                val p = Path().apply {
                                    moveTo(0f, midY)
                                    lineTo(w * 0.2f, midY)
                                    lineTo(w * 0.35f, h * 0.15f)
                                    lineTo(w * 0.5f, h * 0.85f)
                                    lineTo(w * 0.65f, h * 0.25f)
                                    lineTo(w * 0.8f, midY)
                                    lineTo(w, midY)
                                }
                                drawPath(p, Cyan500, style = Stroke(2f, cap = StrokeCap.Round))
                            }
                        },
                        value = "0",
                        suffix = null,
                        label = "SESSIONS"
                    )

                    // Streak
                    StatCard(
                        modifier = Modifier.weight(1f),
                        iconContent = {
                            // Flame icon
                            Canvas(modifier = Modifier.size(16.dp)) {
                                val w = size.width
                                val h = size.height
                                val flamePath = Path().apply {
                                    moveTo(w * 0.5f, 0f)
                                    cubicTo(
                                        w * 0.35f, h * 0.3f,
                                        w * 0.1f, h * 0.35f,
                                        w * 0.15f, h * 0.7f
                                    )
                                    cubicTo(
                                        w * 0.2f, h * 0.85f,
                                        w * 0.35f, h,
                                        w * 0.5f, h
                                    )
                                    cubicTo(
                                        w * 0.65f, h,
                                        w * 0.8f, h * 0.85f,
                                        w * 0.85f, h * 0.7f
                                    )
                                    cubicTo(
                                        w * 0.9f, h * 0.35f,
                                        w * 0.65f, h * 0.3f,
                                        w * 0.5f, 0f
                                    )
                                    close()
                                }
                                drawPath(flamePath, Orange500)
                            }
                        },
                        value = "0",
                        suffix = null,
                        label = "DAY STREAK"
                    )
                }
            }

            Spacer(modifier = Modifier.height(32.dp))
        }

        // ==================== MISSION SELECTOR BOTTOM SHEET ====================
        if (isMissionSelectorOpen) {
            val sheetState = rememberModalBottomSheetState()
            ModalBottomSheet(
                onDismissRequest = { isMissionSelectorOpen = false },
                sheetState = sheetState,
                containerColor = Color(0xFF121214),
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                dragHandle = {
                    Box(
                        modifier = Modifier.padding(top = 12.dp, bottom = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = 32.dp, height = 4.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(Color(0xFF3F3F46))
                        )
                    }
                }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .padding(bottom = 32.dp)
                ) {
                    Text(
                        text = "Select Focus Target",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(bottom = 16.dp)
                    )

                    // General Focus option
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .then(
                                if (selectedJourneyId == -1L) Modifier
                                    .background(Color.White.copy(alpha = 0.10f))
                                    .border(
                                        1.dp,
                                        Color.White.copy(alpha = 0.20f),
                                        RoundedCornerShape(20.dp)
                                    )
                                else Modifier
                                    .background(Color(0xFF18181B))
                                    .border(
                                        1.dp,
                                        Color(0xFF262626).copy(alpha = 0.6f),
                                        RoundedCornerShape(20.dp)
                                    )
                            )
                            .clickable {
                                selectedJourneyId = -1L
                                isMissionSelectorOpen = false
                            }
                            .padding(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "General Focus",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            if (selectedJourneyId == -1L) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = "Selected",
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Journey options
                    journeys.forEach { j ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 12.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .then(
                                    if (selectedJourneyId == j.id) Modifier
                                        .background(Color.White.copy(alpha = 0.10f))
                                        .border(
                                            1.dp,
                                            Color.White.copy(alpha = 0.20f),
                                            RoundedCornerShape(20.dp)
                                        )
                                    else Modifier
                                        .background(Color(0xFF18181B))
                                        .border(
                                            1.dp,
                                            Color(0xFF262626).copy(alpha = 0.6f),
                                            RoundedCornerShape(20.dp)
                                        )
                                )
                                .clickable {
                                    selectedJourneyId = j.id
                                    isMissionSelectorOpen = false
                                }
                                .padding(16.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = j.tag,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF737373),
                                        letterSpacing = 2.sp
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = j.title,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                                if (selectedJourneyId == j.id) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = "Selected",
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatCard(
    modifier: Modifier = Modifier,
    iconContent: @Composable () -> Unit,
    value: String,
    suffix: String?,
    label: String
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(Color(0xFF121212))
            .border(1.dp, Color(0xFF262626).copy(alpha = 0.6f), RoundedCornerShape(20.dp))
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        iconContent()
        Spacer(modifier = Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = value,
                fontSize = 20.sp,
                fontWeight = FontWeight.Black,
                color = Color.White
            )
            if (suffix != null) {
                Text(
                    text = suffix,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF737373),
                    modifier = Modifier.padding(start = 2.dp, bottom = 2.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF737373),
            letterSpacing = 2.sp
        )
    }
}
