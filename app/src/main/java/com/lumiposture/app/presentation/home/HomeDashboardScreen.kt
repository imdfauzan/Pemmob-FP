package com.lumiposture.app.presentation.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RemoveRedEye
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lumiposture.app.domain.model.MetricStatus
import com.lumiposture.app.domain.model.StudyMode
import com.lumiposture.app.domain.model.StudySessionSummary
import com.lumiposture.app.presentation.components.LumiCard
import com.lumiposture.app.presentation.components.PillButton
import com.lumiposture.app.presentation.components.PillSegmentedControl
import com.lumiposture.app.presentation.components.TabularMetricText
import com.lumiposture.app.presentation.theme.GlassCardShape
import com.lumiposture.app.presentation.theme.LumiTheme
import com.lumiposture.app.presentation.theme.PillShape
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun HomeDashboardScreen(
    hazeState: HazeState,
    onStartSession: (StudyMode) -> Unit,
    onOpenReport: (Long) -> Unit,
    onOpenCalibration: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = LumiTheme.colors
    val latest = uiState.latestSession
    val heroScore = latest?.overallScore ?: 100

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
            .hazeSource(hazeState),
        contentPadding = PaddingValues(
            start = 20.dp,
            end = 20.dp,
            top = 14.dp,
            bottom = 112.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Minimal Top Header Bar (matching .webp top row)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .shadow(
                            elevation = if (colors.isDark) 0.dp else 4.dp,
                            shape = RoundedCornerShape(14.dp),
                            ambientColor = colors.deepNavy.copy(alpha = 0.08f),
                        )
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.cardSurface)
                        .border(0.75.dp, colors.subtleOutline, RoundedCornerShape(14.dp))
                        .clickable(onClick = onOpenCalibration),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RemoveRedEye,
                        contentDescription = "Kalibrasi",
                        tint = colors.primary,
                        modifier = Modifier.size(21.dp),
                    )
                    if (!uiState.preferences.isCalibrated) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(8.dp)
                                .size(7.dp)
                                .clip(PillShape)
                                .background(colors.accentGold),
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.clickable(onClick = onOpenCalibration),
                ) {
                    Text(
                        text = "LumiPosture",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textHeading,
                    )
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(colors.deepNavy),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Sensors,
                            contentDescription = "Diagnostik Sensor",
                            tint = Color.White,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }
            }
        }

        // Headline Activity / Duration Row + Sun Gold Pill (matching .webp)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Durasi Mingguan",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                    )
                    TabularMetricText(
                        text = "${uiState.weeklyTotalMinutes} mnt",
                        style = MaterialTheme.typography.displayMedium.copy(
                            fontSize = 34.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = colors.textHeading,
                    )
                }

                Row(
                    modifier = Modifier
                        .clip(PillShape)
                        .background(colors.accentGold, PillShape)
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Schedule,
                        contentDescription = null,
                        tint = colors.deepNavy,
                        modifier = Modifier.size(15.dp),
                    )
                    Text(
                        text = "7 Hari",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.deepNavy,
                    )
                }
            }
        }

        // Royal Cobalt Blue Hero Card with Layered Depth Illusion (matching .webp purple hero card)
        item {
            Column(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(
                            elevation = 10.dp,
                            shape = GlassCardShape,
                            ambientColor = colors.heroBlue.copy(alpha = 0.25f),
                            spotColor = colors.heroBlue.copy(alpha = 0.25f),
                        )
                        .clip(GlassCardShape)
                        .background(colors.heroBlue)
                        .padding(horizontal = 22.dp, vertical = 22.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = if (latest != null) "Skor Terakhir" else "Siap Belajar",
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontSize = 21.sp,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                color = Color.White,
                            )
                            Text(
                                text = if (latest != null) {
                                    "${latest.studyMode.displayName} · ${latest.statusLabel ?: statusLabelForScore(latest.overallScore)}"
                                } else {
                                    "Pemantauan 6 sensor real-time"
                                },
                                style = MaterialTheme.typography.bodyLarge,
                                color = Color.White.copy(alpha = 0.84f),
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (uiState.preferences.isCalibrated) {
                                    "Baseline 30 cm aktif"
                                } else {
                                    "Ketuk ikon mata untuk kalibrasi 30 cm"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.68f),
                            )
                        }

                        HeroRingGauge(
                            score = heroScore,
                            ringAccent = colors.accentGold,
                        )
                    }
                }

                // Subtle layered card shadow strip beneath hero card (exact .webp cue)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp)
                        .height(8.dp)
                        .clip(RoundedCornerShape(bottomStart = 18.dp, bottomEnd = 18.dp))
                        .background(colors.heroBlue.copy(alpha = 0.22f)),
                )
            }
        }

        // 2x2 Bento Metric Grid (Walk / Heart / Sleep / Water layout from .webp)
        item {
            val avgBlink = latest?.avgBlinkRate ?: 15.0f
            val avgNeck = latest?.avgNeckAngleDeg ?: 12.0f
            val avgDist = latest?.avgDistanceCm ?: 30.0f
            val avgLux = latest?.avgLux ?: 200.0f

            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    // Card 1: Blink Rate Ring (White)
                    BentoMetricCard(
                        title = "Kedipan",
                        icon = Icons.Rounded.RemoveRedEye,
                        iconTint = colors.primary,
                        iconContainerColor = colors.primary.copy(alpha = 0.10f),
                        containerColor = colors.cardSurface,
                        modifier = Modifier.weight(1f),
                    ) {
                        MiniProgressRing(
                            progress = (avgBlink / 20f).coerceIn(0.15f, 1f),
                            primaryText = String.format(Locale.US, "%.1f", avgBlink),
                            secondaryText = "BPM",
                            ringColor = colors.primary,
                            trackColor = colors.surfaceVariant,
                            textColor = colors.textHeading,
                            subTextColor = colors.textSecondary,
                        )
                    }

                    // Card 2: Weekly Score Sparkline (White)
                    BentoMetricCard(
                        title = "Tren Skor",
                        icon = Icons.AutoMirrored.Rounded.ShowChart,
                        iconTint = colors.primary,
                        iconContainerColor = colors.primary.copy(alpha = 0.10f),
                        containerColor = colors.cardSurface,
                        modifier = Modifier.weight(1f),
                    ) {
                        MiniTrendSparkline(
                            points = uiState.weeklyTrends.map { it.avgScore.toFloat() },
                            lineColor = colors.primary,
                            dotColor = colors.accentGold,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(74.dp),
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        TabularMetricText(
                            text = if (uiState.weeklyAverageScore > 0) {
                                "Rata ${uiState.weeklyAverageScore}/100"
                            } else {
                                "7 hari terakhir"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textSecondary,
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    // Card 3: Neck Posture Ring (Sun Gold #EEC643 highlight card like .webp Sleep)
                    BentoMetricCard(
                        title = "Leher",
                        icon = Icons.Rounded.AccessibilityNew,
                        iconTint = colors.deepNavy,
                        iconContainerColor = Color.White.copy(alpha = 0.36f),
                        containerColor = colors.accentGold,
                        titleColor = colors.deepNavy,
                        modifier = Modifier.weight(1f),
                    ) {
                        val postureQuality = (1f - (avgNeck / 60f)).coerceIn(0.15f, 1f)
                        MiniProgressRing(
                            progress = postureQuality,
                            primaryText = "${avgNeck.roundToInt()}°",
                            secondaryText = "Sudut",
                            ringColor = Color.White,
                            trackColor = Color.White.copy(alpha = 0.35f),
                            textColor = colors.deepNavy,
                            subTextColor = colors.deepNavy.copy(alpha = 0.78f),
                        )
                    }

                    // Card 4: Distance & Light Dot Matrix (White like .webp Water)
                    BentoMetricCard(
                        title = "Jarak",
                        icon = Icons.Rounded.Straighten,
                        iconTint = colors.primary,
                        iconContainerColor = colors.primary.copy(alpha = 0.10f),
                        containerColor = colors.cardSurface,
                        modifier = Modifier.weight(1f),
                    ) {
                        val comfortDots = when {
                            avgDist >= 30f && avgLux >= 120f -> 8
                            avgDist >= 28f && avgLux >= 80f -> 6
                            avgDist >= 25f -> 5
                            else -> 3
                        }
                        DotComfortMatrix(
                            activeCount = comfortDots,
                            activeColor = colors.primary,
                            highlightColor = colors.accentGold,
                            inactiveColor = colors.surfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.Bottom,
                        ) {
                            TabularMetricText(
                                text = "${avgDist.roundToInt()} cm",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = colors.textHeading,
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            TabularMetricText(
                                text = "· ${avgLux.roundToInt()} lx",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.textSecondary,
                            )
                        }
                    }
                }
            }
        }

        // Device Position Toggle & Start CTA Card
        item {
            LumiCard {
                Text(
                    text = "Posisi Perangkat",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(10.dp))

                PillSegmentedControl(
                    options = StudyMode.entries,
                    selectedOption = uiState.selectedMode,
                    onOptionSelected = viewModel::selectStudyMode,
                    labelProvider = { it.displayName },
                    modifier = Modifier.fillMaxWidth(),
                )

                Spacer(modifier = Modifier.height(14.dp))

                PillButton(
                    text = "Mulai Sesi Belajar",
                    icon = Icons.Rounded.PlayArrow,
                    onClick = { onStartSession(uiState.selectedMode) },
                    containerColor = colors.primary,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        if (uiState.recentSessions.isNotEmpty()) {
            item {
                Text(
                    text = "Sesi Terbaru",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.textHeading,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }

            items(uiState.recentSessions, key = { it.id }) { session ->
                SessionCompactItem(session = session) {
                    onOpenReport(session.id)
                }
            }
        }
    }
}

@Composable
private fun HeroRingGauge(
    score: Int,
    ringAccent: Color,
) {
    val progress = (score.coerceIn(0, 100) / 100f)
    Box(
        modifier = Modifier.size(92.dp),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(92.dp)) {
            val strokePx = 8.dp.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(size.width - strokePx, size.height - strokePx)
            drawArc(
                color = Color.White.copy(alpha = 0.22f),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round),
            )
            drawArc(
                color = ringAccent,
                startAngle = -90f,
                sweepAngle = 360f * progress,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round),
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            TabularMetricText(
                text = score.toString(),
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                ),
                color = Color.White,
            )
            Text(
                text = "SKOR",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 9.sp,
                    letterSpacing = 0.8.sp,
                ),
                color = Color.White.copy(alpha = 0.78f),
            )
        }
    }
}

@Composable
private fun BentoMetricCard(
    title: String,
    icon: ImageVector,
    iconTint: Color,
    iconContainerColor: Color,
    containerColor: Color,
    modifier: Modifier = Modifier,
    titleColor: Color = LumiTheme.colors.textHeading,
    content: @Composable () -> Unit,
) {
    val colors = LumiTheme.colors
    Column(
        modifier = modifier
            .shadow(
                elevation = if (colors.isDark) 0.dp else 5.dp,
                shape = GlassCardShape,
                ambientColor = colors.deepNavy.copy(alpha = 0.05f),
                spotColor = colors.deepNavy.copy(alpha = 0.05f),
            )
            .clip(GlassCardShape)
            .background(containerColor, GlassCardShape)
            .border(0.75.dp, colors.subtleOutline, GlassCardShape)
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(iconContainerColor),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(18.dp),
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = titleColor,
                maxLines = 1,
            )
        }

        Spacer(modifier = Modifier.height(14.dp))
        content()
    }
}

@Composable
private fun MiniProgressRing(
    progress: Float,
    primaryText: String,
    secondaryText: String,
    ringColor: Color,
    trackColor: Color,
    textColor: Color,
    subTextColor: Color,
) {
    Box(
        modifier = Modifier.size(78.dp),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(78.dp)) {
            val strokePx = 6.5.dp.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(size.width - strokePx, size.height - strokePx)
            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round),
            )
            drawArc(
                color = ringColor,
                startAngle = -90f,
                sweepAngle = 360f * progress.coerceIn(0f, 1f),
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round),
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            TabularMetricText(
                text = primaryText,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = textColor,
            )
            Text(
                text = secondaryText,
                style = MaterialTheme.typography.labelSmall,
                color = subTextColor,
            )
        }
    }
}

@Composable
private fun MiniTrendSparkline(
    points: List<Float>,
    lineColor: Color,
    dotColor: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val values = if (points.any { it > 0f }) {
            points.map { if (it > 0f) it else 65f }
        } else {
            listOf(70f, 76f, 74f, 82f, 80f, 88f, 92f)
        }
        val minVal = (values.minOrNull() ?: 0f).coerceAtMost(50f)
        val maxVal = (values.maxOrNull() ?: 100f).coerceAtLeast(minVal + 20f)
        val padH = 8.dp.toPx()
        val padV = 10.dp.toPx()
        val usableW = (size.width - padH * 2f).coerceAtLeast(1f)
        val usableH = (size.height - padV * 2f).coerceAtLeast(1f)

        val coords = values.mapIndexed { idx, v ->
            val x = padH + (idx.toFloat() / (values.size - 1).coerceAtLeast(1)) * usableW
            val norm = ((v - minVal) / (maxVal - minVal)).coerceIn(0f, 1f)
            val y = padV + (1f - norm) * usableH
            Offset(x, y)
        }

        val path = Path().apply {
            moveTo(coords.first().x, coords.first().y)
            for (i in 1 until coords.size) {
                val p0 = coords[i - 1]
                val p1 = coords[i]
                val cx = (p0.x + p1.x) * 0.5f
                cubicTo(cx, p0.y, cx, p1.y, p1.x, p1.y)
            }
        }

        drawPath(
            path = path,
            color = lineColor,
            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round),
        )

        val last = coords.last()
        drawCircle(
            color = dotColor,
            radius = 4.5.dp.toPx(),
            center = last,
        )
        drawCircle(
            color = lineColor,
            radius = 2.dp.toPx(),
            center = last,
        )
    }
}

@Composable
private fun DotComfortMatrix(
    activeCount: Int,
    activeColor: Color,
    highlightColor: Color,
    inactiveColor: Color,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.padding(top = 6.dp),
    ) {
        for (row in 0 until 2) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                for (col in 0 until 4) {
                    val idx = row * 4 + col
                    val dotColor = when {
                        idx >= activeCount -> inactiveColor
                        idx >= 6 -> highlightColor
                        else -> activeColor
                    }
                    Box(
                        modifier = Modifier
                            .size(11.dp)
                            .clip(PillShape)
                            .background(dotColor),
                    )
                }
            }
        }
    }
}

@Composable
fun SessionCompactItem(
    session: StudySessionSummary,
    onClick: () -> Unit,
) {
    val colors = LumiTheme.colors
    val formatter = SimpleDateFormat("dd MMM, HH:mm", Locale.forLanguageTag("id-ID"))
    val dateStr = formatter.format(Date(session.startTimeMillis))
    val durationMin = (session.durationSeconds / 60).coerceAtLeast(1)

    LumiCard(onClick = onClick) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = "$dateStr · ${session.studyMode.displayName}",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textHeading,
                )
                TabularMetricText(
                    text = "$durationMin mnt · ${String.format(Locale.US, "%.1f", session.avgBlinkRate)} BPM · ${String.format(Locale.US, "%.0f", session.avgDistanceCm)} cm",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TabularMetricText(
                    text = session.overallScore.toString(),
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = when (scoreToStatus(session.overallScore)) {
                        MetricStatus.OPTIMAL -> colors.optimal
                        MetricStatus.WARNING -> colors.warning
                        MetricStatus.CRITICAL -> colors.critical
                    },
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = "Buka laporan",
                    tint = colors.textTertiary,
                )
            }
        }
    }
}

fun scoreToStatus(score: Int): MetricStatus = when {
    score >= 80 -> MetricStatus.OPTIMAL
    score >= 60 -> MetricStatus.WARNING
    else -> MetricStatus.CRITICAL
}

fun statusLabelForScore(score: Int): String = when {
    score >= 85 -> "Optimal"
    score >= 70 -> "Cukup Baik"
    score >= 50 -> "Perlu Perhatian"
    else -> "Berisiko"
}
