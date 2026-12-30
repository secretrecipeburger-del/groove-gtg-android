package app.groove.gtg.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.groove.gtg.model.DailyQuestEntry
import app.groove.gtg.model.Exercise
import app.groove.gtg.model.ExerciseUnit
import app.groove.gtg.model.HunterEngine
import app.groove.gtg.model.HunterState
import app.groove.gtg.model.SessionFeeling
import app.groove.gtg.ui.WorkoutIcons
import app.groove.gtg.ui.components.CountdownTimerDialog
import app.groove.gtg.ui.components.QuestBurstOverlay
import java.time.LocalDate

@Composable
fun TodayScreen(
    state: HunterState,
    onToggleExercise: (Exercise) -> Unit,
    onUpdateProgress: (Exercise, Int, Boolean, SessionFeeling?) -> Unit,
    onSubmitFeeling: (SessionFeeling) -> Unit,
    onToggleTheme: () -> Unit,
    onOpenReminderSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val today = LocalDate.now().toEpochDay()
    val haptic = LocalHapticFeedback.current
    val rank = remember(state.totalXp) { HunterEngine.rankInfo(state.totalXp) }
    val streakStatus = remember(state.dailySessions, today) {
        HunterEngine.computeStreakStatus(state.dailySessions, today)
    }
    val quote = remember(today) { HunterEngine.dailySystemQuote(today) }
    val todayEntries = remember(state.questEntries, today) {
        state.questEntries.filter { it.epochDay == today }.associateBy { it.exerciseId }
    }
    val todaySession = remember(state.dailySessions, today) {
        state.dailySessions.find { it.epochDay == today }
    }
    val doneCount = state.exercises.count { todayEntries[it.id]?.isDone == true }
    val totalCount = state.exercises.size
    val allCleared = totalCount > 0 && doneCount >= totalCount
    val questFraction by animateFloatAsState(
        targetValue = if (totalCount == 0) 0f else doneCount.toFloat() / totalCount.toFloat(),
        label = "questProgress"
    )

    var burstKey by remember { mutableIntStateOf(0) }
    var timerExercise by remember { mutableStateOf<Exercise?>(null) }
    var adjustExercise by remember { mutableStateOf<Exercise?>(null) }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            // Compact Hunter Status Header
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(MaterialTheme.colorScheme.primaryContainer)
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = rank.rankLabel,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Column {
                                    Text(
                                        text = "LV.${rank.level} · ${rank.title}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "${streakStatus.currentStreak}d streak · ${rank.xpInLevel}/${rank.xpPerLevel} XP",
                                            style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (streakStatus.shieldsAvailable > 0 || streakStatus.shieldsUsed > 0) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Shield,
                                                    contentDescription = "Grace shields",
                                                    tint = MaterialTheme.colorScheme.secondary,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                                Text(
                                                    text = "${streakStatus.shieldsAvailable}",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.secondary
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable(onClick = onOpenReminderSettings)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Alarm,
                                            contentDescription = "Reminder time",
                                            tint = if (state.remindersEnabled) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = HunterEngine.formatReminderTime(
                                                state.reminderHour,
                                                state.reminderMinute
                                            ),
                                            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = onToggleTheme,
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(
                                        imageVector = if (state.darkTheme) {
                                            Icons.Outlined.LightMode
                                        } else {
                                            Icons.Outlined.DarkMode
                                        },
                                        contentDescription = "Toggle theme",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        LinearProgressIndicator(
                            progress = { rank.progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(RoundedCornerShape(3.dp)),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    }
                }
            }

            // Real Grace Shield activation notice
            if (streakStatus.protectedRecently) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Shield,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "SYSTEM: Grace Shield protected your ${streakStatus.currentStreak}-day streak!",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }
            }

            // Main SYSTEM Daily Quest Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (allCleared) {
                            MaterialTheme.colorScheme.secondary.copy(alpha = 0.65f)
                        } else {
                            MaterialTheme.colorScheme.outlineVariant
                        }
                    )
                ) {
                    Column(modifier = Modifier.padding(vertical = 12.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = if (allCleared) "QUEST CLEARED ✓" else "SYSTEM · DAILY QUEST",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.1.sp
                                    ),
                                    color = if (allCleared) {
                                        MaterialTheme.colorScheme.secondary
                                    } else {
                                        MaterialTheme.colorScheme.primary
                                    }
                                )
                                Text(
                                    text = "Tap a row to adjust reps or rate it individually",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = "$doneCount / $totalCount",
                                style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum"),
                                color = if (allCleared) {
                                    MaterialTheme.colorScheme.secondary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                }
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        LinearProgressIndicator(
                            progress = { questFraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp)),
                            color = if (allCleared) {
                                MaterialTheme.colorScheme.secondary
                            } else {
                                MaterialTheme.colorScheme.primary
                            },
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        state.exercises.forEachIndexed { index, exercise ->
                            val entry = todayEntries[exercise.id]
                            val willClear = !allCleared && doneCount == totalCount - 1 && entry?.isDone != true
                            QuestExerciseRow(
                                exercise = exercise,
                                entry = entry,
                                onRowTap = {
                                    if (exercise.unit == ExerciseUnit.SECONDS) {
                                        timerExercise = exercise
                                    } else {
                                        adjustExercise = exercise
                                    }
                                },
                                onActionTap = {
                                    if (exercise.unit == ExerciseUnit.SECONDS && entry?.isDone != true) {
                                        timerExercise = exercise
                                    } else {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        if (willClear) burstKey++
                                        onToggleExercise(exercise)
                                    }
                                }
                            )
                            if (index < state.exercises.lastIndex) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(start = 62.dp, end = 16.dp),
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                                )
                            }
                        }
                    }
                }
            }

            // Post-Workout Feedback Card (calibrates remaining unrated exercises)
            item {
                AnimatedVisibility(
                    visible = allCleared || todaySession?.feeling != null || doneCount >= (totalCount / 2).coerceAtLeast(1),
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    DailyFeedbackCard(
                        existingFeeling = todaySession?.feeling,
                        adjustmentSummary = todaySession?.adjustmentSummary,
                        allCleared = allCleared,
                        onSelectFeeling = { feeling ->
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onSubmitFeeling(feeling)
                        }
                    )
                }
            }

            item {
                Text(
                    text = "“$quote”",
                    style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }

            item { Spacer(modifier = Modifier.height(6.dp)) }
        }

        QuestBurstOverlay(triggerKey = burstKey)
    }

    timerExercise?.let { ex ->
        val currentEntry = todayEntries[ex.id]
        CountdownTimerDialog(
            exercise = ex,
            initialFeeling = currentEntry?.feeling,
            onDismiss = { timerExercise = null },
            onComplete = { secondsDone, feeling ->
                if (!allCleared && doneCount == totalCount - 1 && secondsDone >= ex.dailyTarget) {
                    burstKey++
                }
                onUpdateProgress(ex, secondsDone, secondsDone >= ex.dailyTarget, feeling)
                timerExercise = null
            }
        )
    }

    adjustExercise?.let { ex ->
        val currentEntry = todayEntries[ex.id]
        AdjustRepsDialog(
            exercise = ex,
            initialReps = currentEntry?.completedValue?.takeIf { it > 0 } ?: ex.dailyTarget,
            initialFeeling = currentEntry?.feeling,
            alreadyCalibrated = currentEntry?.calibrated == true,
            onDismiss = { adjustExercise = null },
            onSave = { reps, feeling ->
                if (!allCleared && doneCount == totalCount - 1 && reps >= ex.dailyTarget) {
                    burstKey++
                }
                onUpdateProgress(ex, reps, reps >= ex.dailyTarget, feeling)
                adjustExercise = null
            }
        )
    }
}

@Composable
private fun QuestExerciseRow(
    exercise: Exercise,
    entry: DailyQuestEntry?,
    onRowTap: () -> Unit,
    onActionTap: () -> Unit
) {
    val isDone = entry?.isDone == true
    val accent by animateColorAsState(
        targetValue = if (isDone) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
        label = "rowAccent"
    )
    val iconBg by animateColorAsState(
        targetValue = if (isDone) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceVariant
        },
        label = "iconBg"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onRowTap)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(WorkoutIcons.resFor(exercise.iconKey)),
                    contentDescription = exercise.name,
                    tint = accent,
                    modifier = Modifier.size(23.dp)
                )
            }

            Column {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = exercise.name,
                        style = MaterialTheme.typography.titleMedium.copy(
                            textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None
                        ),
                        color = if (isDone) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        }
                    )
                    if (entry?.feeling != null) {
                        val badgeColor = when (entry.feeling) {
                            SessionFeeling.EASY -> MaterialTheme.colorScheme.secondary
                            SessionFeeling.PERFECT -> MaterialTheme.colorScheme.primary
                            SessionFeeling.HARD -> MaterialTheme.colorScheme.tertiary
                        }
                        Text(
                            text = entry.feeling.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = badgeColor
                        )
                    } else if (exercise.lastDelta != 0) {
                        val positive = exercise.lastDelta > 0
                        Text(
                            text = if (positive) "+${exercise.lastDelta}" else "${exercise.lastDelta}",
                            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                            color = if (positive) {
                                MaterialTheme.colorScheme.secondary
                            } else {
                                MaterialTheme.colorScheme.tertiary
                            }
                        )
                    }
                }

                val targetLabel = HunterEngine.formatTarget(exercise.dailyTarget, exercise.unit)
                val progressText = if (entry != null && !isDone && entry.completedValue > 0) {
                    "${entry.completedValue} / $targetLabel"
                } else {
                    "${exercise.category.hunterStat} · $targetLabel"
                }
                Text(
                    text = progressText,
                    style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (exercise.unit == ExerciseUnit.SECONDS && !isDone) {
            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onActionTap),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.PlayArrow,
                        contentDescription = "Start timer",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = HunterEngine.formatTarget(exercise.dailyTarget, exercise.unit),
                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        } else {
            Surface(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onActionTap),
                shape = CircleShape,
                color = if (isDone) {
                    MaterialTheme.colorScheme.secondary
                } else {
                    MaterialTheme.colorScheme.surfaceVariant
                },
                border = if (isDone) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (isDone) {
                        Icon(
                            imageVector = Icons.Outlined.Check,
                            contentDescription = "Completed",
                            tint = MaterialTheme.colorScheme.onSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DailyFeedbackCard(
    existingFeeling: SessionFeeling?,
    adjustmentSummary: String?,
    allCleared: Boolean,
    onSelectFeeling: (SessionFeeling) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (existingFeeling != null) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
            } else {
                MaterialTheme.colorScheme.surface
            }
        ),
        border = BorderStroke(
            1.dp,
            if (existingFeeling != null) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (existingFeeling != null) {
                Text(
                    text = "SYSTEM NOTICE · TOMORROW CALIBRATED (${existingFeeling.label.uppercase()})",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = adjustmentSummary ?: "Targets calibrated for steady daily training.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = if (allCleared) "Quest Cleared! Rate remaining exercises" else "Overall difficulty rating",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "Applies only to exercises you didn't rate individually.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SessionFeeling.entries.forEach { feeling ->
                        val bg = when (feeling) {
                            SessionFeeling.EASY -> MaterialTheme.colorScheme.secondaryContainer
                            SessionFeeling.PERFECT -> MaterialTheme.colorScheme.primaryContainer
                            SessionFeeling.HARD -> MaterialTheme.colorScheme.tertiaryContainer
                        }
                        val fg = when (feeling) {
                            SessionFeeling.EASY -> MaterialTheme.colorScheme.onSecondaryContainer
                            SessionFeeling.PERFECT -> MaterialTheme.colorScheme.onPrimaryContainer
                            SessionFeeling.HARD -> MaterialTheme.colorScheme.onTertiaryContainer
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(bg)
                                .clickable { onSelectFeeling(feeling) }
                                .padding(vertical = 11.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = feeling.label,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = fg
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdjustRepsDialog(
    exercise: Exercise,
    initialReps: Int,
    initialFeeling: SessionFeeling?,
    alreadyCalibrated: Boolean,
    onDismiss: () -> Unit,
    onSave: (Int, SessionFeeling?) -> Unit
) {
    var count by remember { mutableIntStateOf(initialReps.coerceAtLeast(1)) }
    var selectedFeeling by remember { mutableStateOf(initialFeeling) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(exercise.name) },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Target: ${HunterEngine.formatTarget(exercise.dailyTarget, exercise.unit)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    Surface(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .clickable { if (count > 0) count-- },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Outlined.Remove, contentDescription = "Decrease")
                        }
                    }
                    Text(
                        text = "$count",
                        style = MaterialTheme.typography.displaySmall,
                        modifier = Modifier.width(68.dp),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                    Surface(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .clickable { count++ },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Outlined.Add, contentDescription = "Increase")
                        }
                    }
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = if (alreadyCalibrated) {
                            "Already rated today (${initialFeeling?.label ?: "Saved"})"
                        } else {
                            "How did ${exercise.name} feel? (optional)"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (!alreadyCalibrated) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SessionFeeling.entries.forEach { feeling ->
                                val active = selectedFeeling == feeling
                                val bg = when {
                                    active && feeling == SessionFeeling.EASY -> MaterialTheme.colorScheme.secondaryContainer
                                    active && feeling == SessionFeeling.HARD -> MaterialTheme.colorScheme.tertiaryContainer
                                    active -> MaterialTheme.colorScheme.primaryContainer
                                    else -> MaterialTheme.colorScheme.surfaceVariant
                                }
                                val fg = when {
                                    active && feeling == SessionFeeling.EASY -> MaterialTheme.colorScheme.onSecondaryContainer
                                    active && feeling == SessionFeeling.HARD -> MaterialTheme.colorScheme.onTertiaryContainer
                                    active -> MaterialTheme.colorScheme.primary
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(bg)
                                        .clickable {
                                            selectedFeeling = if (selectedFeeling == feeling) null else feeling
                                        }
                                        .padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = feeling.label,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = fg
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onSave(count, selectedFeeling) }) {
                Text(if (count >= exercise.dailyTarget) "Complete ✓" else "Save Partial")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
