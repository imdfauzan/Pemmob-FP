package com.lumiposture.app.presentation.history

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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Dock
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lumiposture.app.domain.model.MetricStatus
import com.lumiposture.app.domain.model.StudyMode
import com.lumiposture.app.presentation.components.LumiCard
import com.lumiposture.app.presentation.components.TabularMetricText
import com.lumiposture.app.presentation.home.DailyTrendPoint
import com.lumiposture.app.presentation.home.HomeViewModel
import com.lumiposture.app.presentation.home.scoreToStatus
import com.lumiposture.app.presentation.theme.GlassCardShape
import com.lumiposture.app.presentation.theme.LumiTheme
import com.lumiposture.app.presentation.theme.PillShape
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HistoryScreen(
    hazeState: HazeState,
    onOpenReport: (Long) -> Unit,
    onQuickStartSession: () -> Unit = {},
    viewModel: HistoryViewModel = hiltViewModel(),
    homeViewModel: HomeViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val homeState by homeViewModel.uiState.collectAsStateWithLifecycle()
    val colors = LumiTheme.colors

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
            .hazeSource(hazeState),
        contentPadding = PaddingValues(bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Curved Royal Cobalt Header + Overlapping Bar Chart Card (exact .webp right screen)
        item {
            Box(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp)
                        .clip(RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp))
                        .background(colors.heroBlue)
                        .statusBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text(
                                text = "Grafik & Riwayat",
                                style = MaterialTheme.typography.headlineLarge.copy(fontSize = 26.sp),
                                color = Color.White,
                            )
                            Text(
                                text = "Tren skor ergonomi mingguan",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.78f),
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(PillShape)
                                .background(colors.accentGold, PillShape)
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                        ) {
                            TabularMetricText(
                                text = "${uiState.sessions.size} Sesi",
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.deepNavy,
                            )
                        }
                    }
                }

                // Overlapping White Bar Chart Card
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .padding(top = 114.dp)
                        .shadow(
                            elevation = if (colors.isDark) 0.dp else 8.dp,
                            shape = GlassCardShape,
                            ambientColor = colors.deepNavy.copy(alpha = 0.08f),
                            spotColor = colors.deepNavy.copy(alpha = 0.08f),
                        )
                        .clip(GlassCardShape)
                        .background(colors.cardSurface, GlassCardShape)
                        .border(0.75.dp, colors.subtleOutline, GlassCardShape)
                        .padding(20.dp),
                ) {
                    AlternatingPillBarChart(
                        trends = homeState.weeklyTrends,
                        primaryBarColor = colors.heroBlue,
                        goldBarColor = colors.accentGold,
                        trackColor = colors.canvas,
                        labelColor = colors.textSecondary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(152.dp),
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column {
                            Text(
                                text = "Total Durasi",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.textSecondary,
                            )
                            TabularMetricText(
                                text = "${uiState.totalMinutesAllTime} mnt",
                                style = MaterialTheme.typography.titleLarge,
                                color = colors.textHeading,
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "Rata-Rata Skor",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.textSecondary,
                            )
                            TabularMetricText(
                                text = if (uiState.sessions.isEmpty()) "-" else "${uiState.averageScoreAllTime}/100",
                                style = MaterialTheme.typography.titleLarge,
                                color = colors.primary,
                            )
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "Daftar Sesi",
                style = MaterialTheme.typography.titleLarge,
                color = colors.textHeading,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 2.dp),
            )
        }

        if (uiState.sessions.isEmpty()) {
            item {
                LumiCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                ) {
                    Text(
                        text = "Belum Ada Riwayat Sesi",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textHeading,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Mulai sesi belajar pertama untuk melihat ringkasan sensor dan grafik tren.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                    )
                }
            }
        } else {
            items(uiState.sessions, key = { it.id }) { session ->
                val dateStr = SimpleDateFormat("dd MMM · HH:mm", Locale.forLanguageTag("id-ID"))
                    .format(Date(session.startTimeMillis))
                val durationMin = (session.durationSeconds / 60).coerceAtLeast(1)
                val status = scoreToStatus(session.overallScore)
                val isHandheld = session.studyMode == StudyMode.HANDHELD

                val badgeBg = if (isHandheld) {
                    colors.primary.copy(alpha = 0.11f)
                } else {
                    colors.accentGold.copy(alpha = 0.24f)
                }
                val badgeTint = if (isHandheld) colors.primary else colors.deepNavy

                LumiCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    innerPadding = 16.dp,
                    onClick = { onOpenReport(session.id) },
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(badgeBg),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (isHandheld) Icons.Rounded.PhoneAndroid else Icons.Rounded.Dock,
                                contentDescription = null,
                                tint = badgeTint,
                                modifier = Modifier.size(22.dp),
                            )
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Text(
                                text = "$dateStr · ${session.studyMode.displayName}",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.textHeading,
                            )
                            TabularMetricText(
                                text = "$durationMin mnt · ${String.format(Locale.US, "%.1f", session.avgBlinkRate)} BPM · ${String.format(Locale.US, "%.0f", session.avgDistanceCm)} cm",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textSecondary,
                            )
                        }

                        MiniSessionRing(
                            score = session.overallScore,
                            ringColor = when (status) {
                                MetricStatus.OPTIMAL -> colors.primary
                                MetricStatus.WARNING -> colors.accentGold
                                MetricStatus.CRITICAL -> colors.critical
                            },
                            trackColor = colors.surfaceVariant,
                            textColor = colors.textHeading,
                        )

                        IconButton(
                            onClick = { viewModel.deleteSession(session.id) },
                            modifier = Modifier.size(30.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Hapus sesi",
                                tint = colors.textTertiary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }

        // Sun Gold Bottom Action Banner (matching .webp gold "See more" banner)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(top = 4.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(colors.accentGold)
                    .clickable(onClick = onQuickStartSession)
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White.copy(alpha = 0.36f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = colors.deepNavy,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    Column {
                        Text(
                            text = "Mulai Sesi Baru",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = colors.deepNavy,
                        )
                        Text(
                            text = "Pantau mata & postur leher",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.deepNavy.copy(alpha = 0.78f),
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(Color.White),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = "Buka Beranda",
                        tint = colors.deepNavy,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun AlternatingPillBarChart(
    trends: List<DailyTrendPoint>,
    primaryBarColor: Color,
    goldBarColor: Color,
    trackColor: Color,
    labelColor: Color,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) {
            if (trends.isEmpty()) return@Canvas
            val slotWidth = size.width / trends.size
            val barWidth = (slotWidth * 0.34f).coerceIn(8.dp.toPx(), 16.dp.toPx())
            val maxHeight = size.height - 8.dp.toPx()

            trends.forEachIndexed { idx, point ->
                val centerX = (slotWidth * idx) + (slotWidth * 0.5f)
                val left = centerX - (barWidth * 0.5f)

                drawRoundRect(
                    color = trackColor,
                    topLeft = Offset(left, 4.dp.toPx()),
                    size = Size(barWidth, maxHeight),
                    cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f),
                )

                if (point.avgScore > 0) {
                    val barHeight = (maxHeight * (point.avgScore / 100f)).coerceAtLeast(12.dp.toPx())
                    val topY = 4.dp.toPx() + (maxHeight - barHeight)
                    val barColor = if (idx % 2 == 0) primaryBarColor else goldBarColor
                    drawRoundRect(
                        color = barColor,
                        topLeft = Offset(left, topY),
                        size = Size(barWidth, barHeight),
                        cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(modifier = Modifier.fillMaxWidth()) {
            trends.forEach { point ->
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = point.dayLabel.lowercase(Locale.forLanguageTag("id-ID")),
                        style = MaterialTheme.typography.labelMedium,
                        color = labelColor,
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniSessionRing(
    score: Int,
    ringColor: Color,
    trackColor: Color,
    textColor: Color,
) {
    val progress = (score.coerceIn(0, 100) / 100f)
    Box(
        modifier = Modifier.size(38.dp),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(38.dp)) {
            val strokePx = 3.5.dp.toPx()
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
                sweepAngle = 360f * progress,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round),
            )
        }
        TabularMetricText(
            text = score.toString(),
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = textColor,
        )
    }
}
