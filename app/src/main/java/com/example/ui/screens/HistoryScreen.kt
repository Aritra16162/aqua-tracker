package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.HydrationCalculator
import com.example.domain.model.WaterIntakeEntry
import com.example.ui.AquaTrackUiState
import com.example.ui.theme.AquaSuccessGreen
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun HistoryScreen(
    uiState: AquaTrackUiState,
    selectedDate: String,
    onSelectDate: (String) -> Unit,
    onAddForDate: (Int, String, String?) -> Unit,
    onEditEntry: (WaterIntakeEntry) -> Unit,
    onDeleteEntry: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val today = HydrationCalculator.todayDateString()
    val unit = uiState.settings.preferredUnit
    val goalMl = uiState.settings.dailyGoalMl

    val dateStrip = remember(today) {
        (-13..0).map { offset -> HydrationCalculator.dateStringOffsetDays(offset) }.reversed()
    }

    val selectedSummary = remember(uiState.entries, selectedDate, goalMl) {
        HydrationCalculator.summarizeDay(selectedDate, uiState.entries, goalMl)
    }

    val selectedEntries = remember(uiState.entries, selectedDate) {
        uiState.entries.filter { it.date == selectedDate }
            .sortedByDescending { it.timestampMillis }
    }

    var showAddHistoricalDialog by remember { mutableStateOf(false) }
    var editingEntry by remember { mutableStateOf<WaterIntakeEntry?>(null) }

    val inFmt = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }
    val dayOfWeekFmt = remember { SimpleDateFormat("EEE", Locale.getDefault()) }
    val dayNumFmt = remember { SimpleDateFormat("d", Locale.getDefault()) }

    fun shiftSelectedDate(deltaDays: Int) {
        val cal = Calendar.getInstance()
        try {
            val parsed = inFmt.parse(selectedDate)
            if (parsed != null) cal.time = parsed
        } catch (_: Exception) { }
        cal.add(Calendar.DAY_OF_YEAR, deltaDays)
        val next = inFmt.format(cal.time)
        if (next <= today) {
            onSelectDate(next)
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Hydration History",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
                if (selectedDate != today) {
                    TextButton(onClick = { onSelectDate(today) }) {
                        Icon(Icons.Filled.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Today")
                    }
                }
            }
        }

        // Date-wise navigation bar
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { shiftSelectedDate(-1) },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous day")
                        }
                        Text(
                            text = if (selectedDate == today) "Today · ${HydrationCalculator.formatReadableDate(selectedDate)}"
                            else HydrationCalculator.formatReadableDate(selectedDate),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        IconButton(
                            onClick = { shiftSelectedDate(1) },
                            enabled = selectedDate < today,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next day")
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(dateStrip, key = { it }) { dateStr ->
                            val daySummary = HydrationCalculator.summarizeDay(dateStr, uiState.entries, goalMl)
                            val isSelected = dateStr == selectedDate
                            val parsed = try { inFmt.parse(dateStr) } catch (_: Exception) { null }
                            val dow = parsed?.let { dayOfWeekFmt.format(it) } ?: ""
                            val dnum = parsed?.let { dayNumFmt.format(it) } ?: dateStr.takeLast(2)

                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = when {
                                    isSelected -> MaterialTheme.colorScheme.primary
                                    daySummary.goalCompleted -> AquaSuccessGreen.copy(alpha = 0.14f)
                                    else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                                },
                                modifier = Modifier
                                    .width(56.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { onSelectDate(dateStr) }
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = dow,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = dnum,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(
                                                when {
                                                    isSelected -> Color.White
                                                    daySummary.goalCompleted -> AquaSuccessGreen
                                                    daySummary.totalMl > 0 -> MaterialTheme.colorScheme.primary
                                                    else -> Color.Transparent
                                                }
                                            )
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Selected Date Daily Summary Card
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = HydrationCalculator.formatVolume(selectedSummary.totalMl, unit),
                                style = MaterialTheme.typography.headlineLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "of ${HydrationCalculator.formatVolume(selectedSummary.goalMl, unit)} goal (${selectedSummary.percentage}%)",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (selectedSummary.goalCompleted) AquaSuccessGreen.copy(alpha = 0.16f)
                            else MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (selectedSummary.goalCompleted) {
                                    Icon(
                                        Icons.Filled.CheckCircle,
                                        contentDescription = null,
                                        tint = AquaSuccessGreen,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                }
                                Text(
                                    text = if (selectedSummary.goalCompleted) "Goal Met" else "In Progress",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selectedSummary.goalCompleted) AquaSuccessGreen else MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    LinearProgressIndicator(
                        progress = { selectedSummary.progress.coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(6.dp)),
                        color = if (selectedSummary.goalCompleted) AquaSuccessGreen else MaterialTheme.colorScheme.primary,
                        strokeCap = StrokeCap.Round
                    )

                    FilledTonalButton(
                        onClick = { showAddHistoricalDialog = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("add_historical_entry_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Log Water for ${HydrationCalculator.formatReadableDate(selectedDate)}")
                    }
                }
            }
        }

        item {
            Text(
                text = "Records (${selectedEntries.size})",
                style = MaterialTheme.typography.titleLarge
            )
        }

        if (selectedEntries.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Filled.WaterDrop,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(34.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "No records on ${HydrationCalculator.formatReadableDate(selectedDate)}",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Tap the button above if you'd like to log hydration for this date.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(selectedEntries, key = { it.id }) { entry ->
                WaterIntakeRowCard(
                    entry = entry,
                    unit = unit,
                    onEdit = { editingEntry = entry },
                    onDelete = { onDeleteEntry(entry.id) }
                )
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }

    if (showAddHistoricalDialog) {
        WaterEntryDialog(
            title = "Log Water (${HydrationCalculator.formatReadableDate(selectedDate)})",
            initialAmountMl = 250,
            initialNote = "",
            unit = unit,
            onDismiss = { showAddHistoricalDialog = false },
            onConfirm = { ml, note ->
                showAddHistoricalDialog = false
                onAddForDate(ml, selectedDate, note)
            }
        )
    }

    editingEntry?.let { target ->
        WaterEntryDialog(
            title = "Edit Entry",
            initialAmountMl = target.quantityMl,
            initialNote = target.note.orEmpty(),
            unit = unit,
            onDismiss = { editingEntry = null },
            onConfirm = { ml, note ->
                editingEntry = null
                onEditEntry(target.copy(quantityMl = ml, note = note))
            }
        )
    }
}
