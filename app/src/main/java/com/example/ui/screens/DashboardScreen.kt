package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.domain.HydrationCalculator
import com.example.domain.model.VolumeUnit
import com.example.domain.model.WaterIntakeEntry
import com.example.ui.AquaTrackUiState
import com.example.ui.components.VirtualWaterBottle
import com.example.ui.theme.AquaAmber
import com.example.ui.theme.AquaDeepBlue
import com.example.ui.theme.AquaPrimaryBlue
import com.example.ui.theme.AquaSecondaryCyan
import com.example.ui.theme.AquaSuccessGreen

@Composable
fun DashboardScreen(
    uiState: AquaTrackUiState,
    onAddWater: (Int, String?) -> Unit,
    onEditEntry: (WaterIntakeEntry) -> Unit,
    onDeleteEntry: (String) -> Unit,
    onUndoLast: () -> Unit,
    onOpenAquaAi: () -> Unit,
    onOpenReminders: () -> Unit,
    onOpenFocusMode: () -> Unit,
    onRefreshWeather: () -> Unit,
    modifier: Modifier = Modifier
) {
    val todaySummary = uiState.analytics.todaySummary
    val unit = uiState.settings.preferredUnit
    val todayEntries = remember(uiState.entries, todaySummary.date) {
        uiState.entries.filter { it.date == todaySummary.date }
            .sortedByDescending { it.timestampMillis }
    }
    val lastDrinkText = remember(todayEntries, unit) {
        todayEntries.firstOrNull()?.let {
            "${HydrationCalculator.formatVolume(it.quantityMl, unit)} at ${HydrationCalculator.formatTime(it.timestampMillis)}"
        } ?: "No water logged yet today"
    }

    var showCustomDialog by remember { mutableStateOf(false) }
    var editingEntry by remember { mutableStateOf<WaterIntakeEntry?>(null) }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isWide = maxWidth >= 700.dp

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top Greeting + Quick Utility Chips
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Welcome back, ${uiState.settings.userName}",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = HydrationCalculator.formatReadableDate(todaySummary.date),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalIconButton(
                            onClick = onOpenReminders,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("open_reminders_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.NotificationsActive,
                                contentDescription = "Smart Reminders"
                            )
                        }
                        FilledTonalIconButton(
                            onClick = onOpenAquaAi,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("open_aqua_ai_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = "Aqua AI Assistant"
                            )
                        }
                    }
                }
            }

            // Active Focus Banner if running
            if (uiState.activeFocus != null) {
                item {
                    val focus = uiState.activeFocus
                    val mins = focus.remainingSeconds / 60
                    val secs = focus.remainingSeconds % 60
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Filled.Timer, contentDescription = null)
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "${focus.session.mode.title} ${if (focus.paused) "(Paused)" else "Active"}",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = String.format("%02d:%02d remaining", mins, secs),
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                            TextButton(onClick = onOpenFocusMode) {
                                Text("Manage")
                            }
                        }
                    }
                }
            }

            // Hero Hydration Progress + Virtual Water Bottle
            item {
                if (isWide) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        HydrationHeroCard(
                            uiState = uiState,
                            lastDrinkText = lastDrinkText,
                            modifier = Modifier.weight(1.25f)
                        )
                        QuickAddCard(
                            unit = unit,
                            hasUndo = uiState.lastAddedEntry != null,
                            onAddPreset = { ml -> onAddWater(ml, null) },
                            onOpenCustom = { showCustomDialog = true },
                            onUndo = onUndoLast,
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        HydrationHeroCard(
                            uiState = uiState,
                            lastDrinkText = lastDrinkText,
                            modifier = Modifier.fillMaxWidth()
                        )
                        QuickAddCard(
                            unit = unit,
                            hasUndo = uiState.lastAddedEntry != null,
                            onAddPreset = { ml -> onAddWater(ml, null) },
                            onOpenCustom = { showCustomDialog = true },
                            onUndo = onUndoLast,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // Secondary Feature Strip: Streak + Achievements + Focus + Weather
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ElevatedCard(
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.LocalFireDepartment,
                                    contentDescription = "Hydration streak",
                                    tint = AquaAmber
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Streak", style = MaterialTheme.typography.labelLarge)
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "${uiState.analytics.currentStreakDays} days",
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${uiState.analytics.completedDaysCount} goal days total",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    val unlockedCount = uiState.achievements.count { it.unlocked }
                    ElevatedCard(
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.EmojiEvents,
                                    contentDescription = "Achievements",
                                    tint = AquaSuccessGreen
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Badges", style = MaterialTheme.typography.labelLarge)
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "$unlockedCount / ${uiState.achievements.size}",
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Stage ${uiState.plantProgress.currentStage.stageNumber}: ${uiState.plantProgress.currentStage.title}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Weather & Focus Quick Cards
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.WbSunny,
                                    contentDescription = "Weather suggestions",
                                    tint = AquaAmber
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Weather Hydration Tip", style = MaterialTheme.typography.titleMedium)
                            }
                            if (uiState.isWeatherConfigured) {
                                TextButton(onClick = onRefreshWeather) {
                                    Text("Refresh")
                                }
                            }
                        }
                        if (uiState.weatherInfo.available && uiState.weatherInfo.temperatureCelsius != null) {
                            Text(
                                text = "${uiState.weatherInfo.city}: ${uiState.weatherInfo.temperatureCelsius.toInt()}°C · ${uiState.weatherInfo.condition}",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = uiState.weatherInfo.suggestion,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        } else {
                            Text(
                                text = uiState.weatherInfo.unavailableReason.ifBlank {
                                    "Weather suggestions are unavailable without WEATHER_API_KEY configured."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = onOpenFocusMode,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Filled.Timer, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Focus Mode")
                            }
                            FilledTonalButton(
                                onClick = onOpenAquaAi,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Ask Aqua AI")
                            }
                        }
                    }
                }
            }

            // Recent Intake History Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Today's Intake Log",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = "${todayEntries.size} ${if (todayEntries.size == 1) "entry" else "entries"}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (todayEntries.isEmpty()) {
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
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(36.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Ready for your first sip today?",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "Tap +250 ml above to log your first glass and start filling your bottle.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(todayEntries, key = { it.id }) { entry ->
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
    }

    if (showCustomDialog) {
        WaterEntryDialog(
            title = "Add Custom Water",
            initialAmountMl = 350,
            initialNote = "",
            unit = unit,
            onDismiss = { showCustomDialog = false },
            onConfirm = { ml, note ->
                showCustomDialog = false
                onAddWater(ml, note)
            }
        )
    }

    editingEntry?.let { target ->
        WaterEntryDialog(
            title = "Edit Water Entry",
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

@Composable
private fun HydrationHeroCard(
    uiState: AquaTrackUiState,
    lastDrinkText: String,
    modifier: Modifier = Modifier
) {
    val summary = uiState.analytics.todaySummary
    val unit = uiState.settings.preferredUnit
    val animatedProgress by animateFloatAsState(
        targetValue = summary.progress.coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 200f),
        label = "ring_progress"
    )

    Card(
        shape = RoundedCornerShape(26.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            AquaPrimaryBlue.copy(alpha = 0.08f),
                            AquaSecondaryCyan.copy(alpha = 0.05f)
                        )
                    )
                )
                .padding(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "TODAY'S HYDRATION",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = HydrationCalculator.formatVolume(summary.totalMl, unit),
                        style = MaterialTheme.typography.displayMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "of ${HydrationCalculator.formatVolume(summary.goalMl, unit)} goal",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(64.dp)) {
                            CircularProgressIndicator(
                                progress = { 1f },
                                modifier = Modifier.fillMaxSize(),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                strokeWidth = 7.dp
                            )
                            CircularProgressIndicator(
                                progress = { animatedProgress },
                                modifier = Modifier.fillMaxSize(),
                                color = if (summary.goalCompleted) AquaSuccessGreen else AquaPrimaryBlue,
                                strokeWidth = 7.dp,
                                strokeCap = StrokeCap.Round
                            )
                            Text(
                                text = "${summary.percentage}%",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            if (summary.goalCompleted) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Filled.CheckCircle,
                                        contentDescription = "Goal achieved",
                                        tint = AquaSuccessGreen,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Goal Completed!",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = AquaSuccessGreen
                                    )
                                }
                            } else {
                                Text(
                                    text = "${HydrationCalculator.formatVolume(summary.remainingMl, unit)} remaining",
                                    style = MaterialTheme.typography.titleSmall
                                )
                            }
                            Text(
                                text = "Last: $lastDrinkText",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(10.dp))

                VirtualWaterBottle(
                    progress = summary.progress,
                    percentage = summary.percentage,
                    goalCompleted = summary.goalCompleted
                )
            }
        }
    }
}

@Composable
private fun QuickAddCard(
    unit: VolumeUnit,
    hasUndo: Boolean,
    onAddPreset: (Int) -> Unit,
    onOpenCustom: () -> Unit,
    onUndo: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "ADD WATER",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                AnimatedVisibility(visible = hasUndo) {
                    TextButton(
                        onClick = onUndo,
                        modifier = Modifier.testTag("undo_button"),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Undo")
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    250 to "quick_add_250",
                    500 to "quick_add_500",
                    750 to "quick_add_750"
                ).forEach { (ml, tag) ->
                    Button(
                        onClick = { onAddPreset(ml) },
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AquaPrimaryBlue,
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
                            .testTag(tag)
                    ) {
                        Text(
                            text = "+${HydrationCalculator.formatVolume(ml, unit)}",
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1
                        )
                    }
                }
            }

            OutlinedButton(
                onClick = onOpenCustom,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("custom_amount_button")
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Custom Amount & Note")
            }
        }
    }
}

@Composable
fun WaterIntakeRowCard(
    entry: WaterIntakeEntry,
    unit: VolumeUnit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(42.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.WaterDrop,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = HydrationCalculator.formatVolume(entry.quantityMl, unit),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                val notePart = entry.note?.takeIf { it.isNotBlank() }?.let { " · $it" } ?: ""
                Text(
                    text = "${HydrationCalculator.formatTime(entry.timestampMillis)}$notePart",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(
                onClick = onEdit,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Edit,
                    contentDescription = "Edit entry",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.DeleteOutline,
                    contentDescription = "Delete entry",
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Composable
fun WaterEntryDialog(
    title: String,
    initialAmountMl: Int,
    initialNote: String,
    unit: VolumeUnit,
    onDismiss: () -> Unit,
    onConfirm: (Int, String?) -> Unit
) {
    val initialText = remember(initialAmountMl, unit) {
        if (unit == VolumeUnit.ML) {
            initialAmountMl.toString()
        } else {
            String.format("%.1f", initialAmountMl / HydrationCalculator.ML_PER_FL_OZ)
        }
    }
    var amountText by remember { mutableStateOf(initialText) }
    var noteText by remember { mutableStateOf(initialNote) }
    var validationError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = amountText,
                    onValueChange = {
                        amountText = it
                        validationError = null
                    },
                    label = { Text("Quantity (${unit.label})") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = if (unit == VolumeUnit.ML) KeyboardType.Number else KeyboardType.Decimal
                    ),
                    isError = validationError != null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_amount_input")
                )
                if (validationError != null) {
                    Text(
                        text = validationError!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                OutlinedTextField(
                    value = noteText,
                    onValueChange = { if (it.length <= 240) noteText = it },
                    label = { Text("Optional note (e.g., After workout)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val parsed = amountText.trim().toDoubleOrNull()
                    if (parsed == null || parsed <= 0.0) {
                        validationError = "Please enter a positive number."
                        return@Button
                    }
                    val ml = HydrationCalculator.toMillilitres(parsed, unit)
                    val valid = HydrationCalculator.validateWaterAmountMl(ml)
                    if (valid.isFailure) {
                        validationError = valid.exceptionOrNull()?.message
                    } else {
                        onConfirm(ml, noteText.trim().ifBlank { null })
                    }
                },
                modifier = Modifier.testTag("confirm_water_dialog_button")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
