package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.HydrationCalculator
import com.example.ui.AquaTrackUiState
import com.example.ui.components.DailyHourlyChart
import com.example.ui.components.MonthlyTrendLineChart
import com.example.ui.components.WeeklyHydrationBarChart
import com.example.ui.theme.AquaAmber
import com.example.ui.theme.AquaPrimaryBlue
import com.example.ui.theme.AquaSecondaryCyan
import com.example.ui.theme.AquaSuccessGreen

private enum class InsightsRange(val label: String) {
    DAILY("Daily"),
    WEEKLY("Weekly"),
    MONTHLY("Monthly")
}

@Composable
fun InsightsScreen(
    uiState: AquaTrackUiState,
    modifier: Modifier = Modifier
) {
    var selectedRange by remember { mutableStateOf(InsightsRange.WEEKLY) }
    val analytics = uiState.analytics
    val unit = uiState.settings.preferredUnit
    val goalMl = uiState.settings.dailyGoalMl

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "Analytics & Insights",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Live daily, weekly, and 30-day hydration metrics from your saved logs.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Range Switcher
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                InsightsRange.entries.forEach { range ->
                    FilterChip(
                        selected = selectedRange == range,
                        onClick = { selectedRange = range },
                        label = { Text(range.label) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Interactive Chart Card
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = when (selectedRange) {
                            InsightsRange.DAILY -> "Today's Hourly Consumption"
                            InsightsRange.WEEKLY -> "7-Day Hydration Intake"
                            InsightsRange.MONTHLY -> "30-Day Consumption Trend"
                        },
                        style = MaterialTheme.typography.titleLarge
                    )

                    if (uiState.entries.isEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Analytics,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(40.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "No hydration data recorded yet",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "Log your first glass of water on Home to see live charts and trends.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        when (selectedRange) {
                            InsightsRange.DAILY -> DailyHourlyChart(hourlySeries = analytics.hourlyTodaySeries)
                            InsightsRange.WEEKLY -> WeeklyHydrationBarChart(
                                series = analytics.weeklySeries,
                                goalMl = goalMl,
                                unit = unit
                            )
                            InsightsRange.MONTHLY -> MonthlyTrendLineChart(
                                series = analytics.monthlySeries,
                                goalMl = goalMl
                            )
                        }
                    }
                }
            }
        }

        // Metrics Grid
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MetricTile(
                    title = "Weekly Average",
                    value = HydrationCalculator.formatVolume(analytics.weeklyAverageMl, unit),
                    subtitle = "Per day (7d)",
                    icon = Icons.AutoMirrored.Filled.TrendingUp,
                    accent = AquaPrimaryBlue,
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    title = "Total Weekly",
                    value = HydrationCalculator.formatVolume(analytics.weeklyTotalMl, unit),
                    subtitle = "Last 7 days",
                    icon = Icons.Filled.WaterDrop,
                    accent = AquaSecondaryCyan,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val high = analytics.highestDay?.takeIf { it.totalMl > 0 }
                val low = analytics.lowestDay
                MetricTile(
                    title = "Highest Day",
                    value = high?.let { HydrationCalculator.formatVolume(it.totalMl, unit) } ?: "—",
                    subtitle = high?.let { HydrationCalculator.formatReadableDate(it.date) } ?: "No data",
                    icon = Icons.Filled.ArrowUpward,
                    accent = AquaSuccessGreen,
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    title = "Lowest Active Day",
                    value = low?.let { HydrationCalculator.formatVolume(it.totalMl, unit) } ?: "—",
                    subtitle = low?.let { HydrationCalculator.formatReadableDate(it.date) } ?: "No data",
                    icon = Icons.Filled.ArrowDownward,
                    accent = AquaAmber,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MetricTile(
                    title = "Today's Progress",
                    value = "${analytics.todaySummary.percentage}%",
                    subtitle = "${HydrationCalculator.formatVolume(analytics.todaySummary.totalMl, unit)} / ${HydrationCalculator.formatVolume(goalMl, unit)}",
                    icon = Icons.Filled.Analytics,
                    accent = AquaPrimaryBlue,
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    title = "Hydration Streak",
                    value = "${analytics.currentStreakDays} days",
                    subtitle = "${analytics.completedDaysCount} goal days total",
                    icon = Icons.Filled.LocalFireDepartment,
                    accent = AquaAmber,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun MetricTile(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier
) {
    ElevatedCard(
        shape = RoundedCornerShape(20.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
