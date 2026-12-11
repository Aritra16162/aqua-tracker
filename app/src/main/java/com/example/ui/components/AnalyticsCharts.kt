package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.HydrationCalculator
import com.example.domain.model.DailyHydrationSummary
import com.example.domain.model.VolumeUnit
import com.example.ui.theme.AquaPrimaryBlue
import com.example.ui.theme.AquaSecondaryCyan
import com.example.ui.theme.AquaSuccessGreen
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.math.max

@Composable
fun WeeklyHydrationBarChart(
    series: List<DailyHydrationSummary>,
    goalMl: Int,
    unit: VolumeUnit,
    modifier: Modifier = Modifier
) {
    val maxVal = max(goalMl, series.maxOfOrNull { it.totalMl } ?: goalMl).coerceAtLeast(1)
    val outlineColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
    val barBg = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(175.dp)
        ) {
            val w = size.width
            val h = size.height
            val chartBottom = h - 8f
            val chartTop = 12f
            val chartHeight = chartBottom - chartTop

            // Goal dashed threshold line
            val goalY = chartBottom - (goalMl.toFloat() / maxVal.toFloat()) * chartHeight
            drawLine(
                color = AquaSuccessGreen.copy(alpha = 0.7f),
                start = Offset(0f, goalY),
                end = Offset(w, goalY),
                strokeWidth = 3f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f))
            )

            // Baseline
            drawLine(
                color = outlineColor,
                start = Offset(0f, chartBottom),
                end = Offset(w, chartBottom),
                strokeWidth = 2f
            )

            if (series.isNotEmpty()) {
                val slotW = w / series.size
                val barW = (slotW * 0.54f).coerceAtMost(44f)
                series.forEachIndexed { idx, day ->
                    val left = idx * slotW + (slotW - barW) / 2f
                    // Track
                    drawRoundRect(
                        color = barBg,
                        topLeft = Offset(left, chartTop),
                        size = Size(barW, chartHeight),
                        cornerRadius = CornerRadius(12f, 12f)
                    )
                    if (day.totalMl > 0) {
                        val barH = ((day.totalMl.toFloat() / maxVal.toFloat()) * chartHeight)
                            .coerceAtLeast(8f)
                        val barTop = chartBottom - barH
                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                colors = if (day.goalCompleted) {
                                    listOf(AquaSuccessGreen, AquaSecondaryCyan)
                                } else {
                                    listOf(AquaSecondaryCyan, AquaPrimaryBlue)
                                },
                                startY = barTop,
                                endY = chartBottom
                            ),
                            topLeft = Offset(left, barTop),
                            size = Size(barW, barH),
                            cornerRadius = CornerRadius(12f, 12f)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        val inFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val outFmt = SimpleDateFormat("EEE", Locale.getDefault())
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            series.forEach { day ->
                val shortLabel = try {
                    val d = inFmt.parse(day.date)
                    if (d != null) outFmt.format(d) else day.date.takeLast(2)
                } catch (_: Exception) {
                    day.date.takeLast(2)
                }
                Text(
                    text = shortLabel,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (day.goalCompleted) FontWeight.Bold else FontWeight.Normal,
                    color = if (day.goalCompleted) AquaSuccessGreen else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Dashed line: Daily Goal (${HydrationCalculator.formatVolume(goalMl, unit)})",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun MonthlyTrendLineChart(
    series: List<DailyHydrationSummary>,
    goalMl: Int,
    modifier: Modifier = Modifier
) {
    val maxVal = max(goalMl, series.maxOfOrNull { it.totalMl } ?: goalMl).coerceAtLeast(1)
    val outlineColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(175.dp)
                .padding(horizontal = 4.dp)
        ) {
            val w = size.width
            val h = size.height
            val chartBottom = h - 10f
            val chartTop = 12f
            val chartHeight = chartBottom - chartTop

            val goalY = chartBottom - (goalMl.toFloat() / maxVal.toFloat()) * chartHeight
            drawLine(
                color = AquaSuccessGreen.copy(alpha = 0.65f),
                start = Offset(0f, goalY),
                end = Offset(w, goalY),
                strokeWidth = 3f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f))
            )
            drawLine(
                color = outlineColor,
                start = Offset(0f, chartBottom),
                end = Offset(w, chartBottom),
                strokeWidth = 2f
            )

            if (series.size >= 2) {
                val stepX = w / (series.size - 1).toFloat()
                val linePath = Path()
                val fillPath = Path()

                series.forEachIndexed { idx, item ->
                    val x = idx * stepX
                    val y = chartBottom - (item.totalMl.toFloat() / maxVal.toFloat()) * chartHeight
                    if (idx == 0) {
                        linePath.moveTo(x, y)
                        fillPath.moveTo(x, chartBottom)
                        fillPath.lineTo(x, y)
                    } else {
                        linePath.lineTo(x, y)
                        fillPath.lineTo(x, y)
                    }
                    if (idx == series.lastIndex) {
                        fillPath.lineTo(x, chartBottom)
                        fillPath.close()
                    }
                }

                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            AquaPrimaryBlue.copy(alpha = 0.28f),
                            Color.Transparent
                        ),
                        startY = chartTop,
                        endY = chartBottom
                    )
                )
                drawPath(
                    path = linePath,
                    color = AquaPrimaryBlue,
                    style = Stroke(width = 5f, cap = StrokeCap.Round)
                )

                series.forEachIndexed { idx, item ->
                    if (item.totalMl > 0) {
                        val x = idx * stepX
                        val y = chartBottom - (item.totalMl.toFloat() / maxVal.toFloat()) * chartHeight
                        drawCircle(
                            color = if (item.goalCompleted) AquaSuccessGreen else AquaSecondaryCyan,
                            radius = 5f,
                            center = Offset(x, y)
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "30 days ago",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "15 days ago",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Today",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
fun DailyHourlyChart(
    hourlySeries: List<Pair<Int, Int>>,
    modifier: Modifier = Modifier
) {
    val activeMax = (hourlySeries.maxOfOrNull { it.second } ?: 0).coerceAtLeast(500)
    val barBg = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    val outlineColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(160.dp)
        ) {
            val w = size.width
            val h = size.height
            val chartBottom = h - 8f
            val chartTop = 10f
            val chartH = chartBottom - chartTop

            drawLine(
                color = outlineColor,
                start = Offset(0f, chartBottom),
                end = Offset(w, chartBottom),
                strokeWidth = 2f
            )

            val slotW = w / 24f
            val barW = (slotW * 0.65f).coerceAtLeast(4f)
            hourlySeries.forEach { (hour, ml) ->
                val left = hour * slotW + (slotW - barW) / 2f
                drawRoundRect(
                    color = barBg,
                    topLeft = Offset(left, chartTop),
                    size = Size(barW, chartH),
                    cornerRadius = CornerRadius(6f, 6f)
                )
                if (ml > 0) {
                    val barH = ((ml.toFloat() / activeMax.toFloat()) * chartH).coerceAtLeast(8f)
                    val top = chartBottom - barH
                    drawRoundRect(
                        color = AquaSecondaryCyan,
                        topLeft = Offset(left, top),
                        size = Size(barW, barH),
                        cornerRadius = CornerRadius(6f, 6f)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            listOf("12a", "6a", "12p", "6p", "11p").forEach { label ->
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
