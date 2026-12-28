package app.groove.gtg.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.groove.gtg.model.Exercise
import app.groove.gtg.model.Freshness
import app.groove.gtg.model.GtgCalculator
import app.groove.gtg.model.GtgData
import app.groove.gtg.model.SetEntry
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun TodayScreen(
    data: GtgData,
    nowMillis: Long,
    onSelectExercise: (String) -> Unit,
    onLogSet: (exercise: Exercise, reps: Int, freshness: Freshness) -> Unit,
    onDeleteSet: (String) -> Unit,
    onToggleReminders: (Boolean) -> Unit,
    onGoToExercises: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeExercise = data.exercises.find { it.id == data.selectedExerciseId }
        ?: data.exercises.firstOrNull()

    if (activeExercise == null) {
        EmptyExercisesPrompt(onGoToExercises = onGoToExercises, modifier = modifier)
        return
    }

    val today = LocalDate.now().toEpochDay()
    val todayLogs = remember(data.logs, activeExercise.id, today) {
        data.logs
            .filter { it.exerciseId == activeExercise.id && it.epochDay == today }
            .sortedByDescending { it.timestampMillis }
    }
    val latestSet = remember(data.logs, activeExercise.id) {
        data.logs
            .filter { it.exerciseId == activeExercise.id }
            .maxByOrNull { it.timestampMillis }
    }

    val recommendedReps = GtgCalculator.targetReps(activeExercise.maxReps, activeExercise.workingPercent)
    var plannedReps by remember(activeExercise.id, recommendedReps) { mutableIntStateOf(recommendedReps) }
    var selectedFreshness by remember(activeExercise.id) { mutableStateOf(Freshness.SNAPPY) }

    LaunchedEffect(activeExercise.id, recommendedReps) {
        plannedReps = recommendedReps
    }

    val effectiveRestMinutes = GtgCalculator.effectiveRestMinutes(activeExercise, latestSet)
    val remainingMillis = GtgCalculator.cooldownRemainingMillis(
        lastSetTimestampMillis = latestSet?.timestampMillis,
        restMinutes = effectiveRestMinutes,
        nowMillis = nowMillis
    )
    val progress = GtgCalculator.cooldownProgress(
        lastSetTimestampMillis = latestSet?.timestampMillis,
        restMinutes = effectiveRestMinutes,
        nowMillis = nowMillis
    )
    val isReady = remainingMillis == 0L
    val highEffortWarning = GtgCalculator.isHighEffortWarning(plannedReps, activeExercise.maxReps)
    val todayReps = todayLogs.sumOf { it.reps }
    val todayFreshness = GtgCalculator.freshnessScorePercent(todayLogs)
    val weekly = remember(data.logs, activeExercise.id, today) {
        GtgCalculator.buildWeeklyComparison(data.logs, today, activeExercise.id)
    }
    val dailyTargetReached = todayLogs.size >= activeExercise.dailyTargetSets
    val overdoingWarning = todayLogs.size >= activeExercise.dailyTargetSets + 2
    val grindyFatigueGuardrail = GtgCalculator.hasConsecutiveGrindySetsToday(
        data.logs,
        activeExercise.id,
        today
    )

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Groove",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Sub-maximal sets. Leave reps in the tank.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = { onToggleReminders(!data.remindersEnabled) }) {
                    Icon(
                        imageVector = if (data.remindersEnabled) {
                            Icons.Outlined.NotificationsActive
                        } else {
                            Icons.Outlined.NotificationsOff
                        },
                        contentDescription = if (data.remindersEnabled) {
                            "Disable rest reminders"
                        } else {
                            "Enable rest reminders"
                        },
                        tint = if (data.remindersEnabled) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }
        }

        // Exercise selector chips with emoji
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                data.exercises.forEach { exercise ->
                    val selected = exercise.id == activeExercise.id
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectExercise(exercise.id) },
                        label = {
                            Text(
                                text = "${exercise.emoji} ${exercise.name}",
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    )
                }
            }
        }

        // Satisfaction Finish Line Card when daily target is hit
        if (dailyTargetReached) {
            item {
                DailyCompleteCard(
                    exercise = activeExercise,
                    setsDone = todayLogs.size,
                    totalReps = todayReps,
                    freshnessPercent = todayFreshness,
                    overdoingWarning = overdoingWarning
                )
            }
        }

        // Consecutive grindy guardrail
        if (grindyFatigueGuardrail) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Spa,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Smart Stop Check",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Text(
                                text = "Last 2 sets felt grindy. Calling it a day now—or dropping 1 rep—keeps GtG fast and joint-friendly.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }
            }
        }

        // Hero Readiness / Cooldown Timer Card
        item {
            CooldownHeroCard(
                exercise = activeExercise,
                recommendedReps = recommendedReps,
                effectiveRestMinutes = effectiveRestMinutes,
                remainingMillis = remainingMillis,
                progress = progress,
                isReady = isReady,
                dailyTargetReached = dailyTargetReached,
                extraRestForGrindy = latestSet?.freshness == Freshness.GRINDY && !isReady
            )
        }

        // Daily Sweet-Spot Progress Strip
        item {
            DailySweetSpotBar(
                setsDone = todayLogs.size,
                dailyTarget = activeExercise.dailyTargetSets,
                activeDaysThisWeek = weekly.activeDaysThisWeek
            )
        }

        // Quick Set Logger Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "Reps for this set",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "Sweet spot: $recommendedReps (${activeExercise.workingPercent}% of ${activeExercise.maxReps})",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            StepCircleButton(
                                icon = Icons.Outlined.Remove,
                                contentDescription = "Decrease reps",
                                onClick = { if (plannedReps > 1) plannedReps-- }
                            )
                            Text(
                                text = plannedReps.toString(),
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontFeatureSettings = "tnum"
                                ),
                                modifier = Modifier.width(38.dp),
                                textAlign = TextAlign.Center
                            )
                            StepCircleButton(
                                icon = Icons.Outlined.Add,
                                contentDescription = "Increase reps",
                                onClick = { plannedReps++ }
                            )
                        }
                    }

                    if (highEffortWarning) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.secondaryContainer)
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.WarningAmber,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Over 70% of max! Stopping early builds strength faster than grinding.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "How did it feel?",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Freshness.entries.forEach { freshness ->
                                val selected = selectedFreshness == freshness
                                val containerColor = when {
                                    selected && freshness == Freshness.GRINDY ->
                                        MaterialTheme.colorScheme.secondaryContainer
                                    selected -> MaterialTheme.colorScheme.primaryContainer
                                    else -> MaterialTheme.colorScheme.surfaceVariant
                                }
                                val contentColor = when {
                                    selected && freshness == Freshness.GRINDY ->
                                        MaterialTheme.colorScheme.onSecondaryContainer
                                    selected -> MaterialTheme.colorScheme.onPrimaryContainer
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(containerColor)
                                        .clickable { selectedFreshness = freshness }
                                        .padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = freshness.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = contentColor
                                    )
                                }
                            }
                        }
                        Text(
                            text = selectedFreshness.hint,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (dailyTargetReached) {
                        OutlinedButton(
                            onClick = { onLogSet(activeExercise, plannedReps, selectedFreshness) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Text(
                                text = "Log Bonus Set ($plannedReps reps)",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                    } else {
                        Button(
                            onClick = { onLogSet(activeExercise, plannedReps, selectedFreshness) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Text(
                                text = if (isReady) {
                                    "Log Set ($plannedReps reps)"
                                } else {
                                    "Log Early ($plannedReps reps)"
                                },
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                    }
                }
            }
        }

        // Daily Stats Strip
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatMiniCard(
                    label = "Sets today",
                    value = "${todayLogs.size}/${activeExercise.dailyTargetSets}",
                    modifier = Modifier.weight(1f)
                )
                StatMiniCard(
                    label = "Reps today",
                    value = "$todayReps",
                    modifier = Modifier.weight(1f)
                )
                StatMiniCard(
                    label = "Freshness",
                    value = if (todayLogs.isEmpty()) "—" else "$todayFreshness%",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Today's Set Log
        item {
            Text(
                text = "Today's sets",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        if (todayLogs.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                ) {
                    Text(
                        text = "No sets logged today yet. Knock out $recommendedReps crisp ${activeExercise.name.lowercase()} when you're ready.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(todayLogs, key = { it.id }) { entry ->
                SetLogRow(
                    entry = entry,
                    onDelete = { onDeleteSet(entry.id) }
                )
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun DailyCompleteCard(
    exercise: Exercise,
    setsDone: Int,
    totalReps: Int,
    freshnessPercent: Int,
    overdoingWarning: Boolean
) {
    val bgColor = if (overdoingWarning) {
        MaterialTheme.colorScheme.secondaryContainer
    } else {
        MaterialTheme.colorScheme.primaryContainer
    }
    val fgColor = if (overdoingWarning) {
        MaterialTheme.colorScheme.onSecondaryContainer
    } else {
        MaterialTheme.colorScheme.onPrimaryContainer
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = bgColor)
    ) {
        Row(
            modifier = Modifier.padding(18.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = if (overdoingWarning) Icons.Outlined.Spa else Icons.Outlined.CheckCircle,
                contentDescription = null,
                tint = fgColor,
                modifier = Modifier.size(28.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = if (overdoingWarning) {
                        "Easy does it — you've banked plenty today"
                    } else {
                        "Groove Complete for Today!"
                    },
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = fgColor
                )
                Text(
                    text = if (overdoingWarning) {
                        "$setsDone sets ($totalReps reps) is above your sweet spot. Rest now so your nervous system comes back stronger tomorrow."
                    } else {
                        "You hit $setsDone/${exercise.dailyTargetSets} sets (${totalReps} reps, $freshnessPercent% fresh). That's enough signal — recover and let strength settle overnight."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = fgColor
                )
            }
        }
    }
}

@Composable
private fun DailySweetSpotBar(
    setsDone: Int,
    dailyTarget: Int,
    activeDaysThisWeek: Int
) {
    val safeTarget = dailyTarget.coerceAtLeast(1)
    val fraction = (setsDone.toFloat() / safeTarget.toFloat()).coerceIn(0f, 1f)
    val animatedFraction by animateFloatAsState(targetValue = fraction, label = "dailyBar")

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Daily Sweet Spot",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "$setsDone / $safeTarget sets · Week: $activeDaysThisWeek/5–6d",
                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                    color = if (setsDone >= safeTarget) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }
            LinearProgressIndicator(
                progress = { animatedFraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )
            Text(
                text = "Rest days are part of the plan. Aim for 5–6 calm days per week.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun CooldownHeroCard(
    exercise: Exercise,
    recommendedReps: Int,
    effectiveRestMinutes: Int,
    remainingMillis: Long,
    progress: Float,
    isReady: Boolean,
    dailyTargetReached: Boolean,
    extraRestForGrindy: Boolean
) {
    val ringColor by animateColorAsState(
        targetValue = if (isReady) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
        label = "ringColor"
    )
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val animatedProgress by animateFloatAsState(targetValue = progress, label = "ringProgress")

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier.size(196.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val stroke = Stroke(width = 14.dp.toPx(), cap = StrokeCap.Round)
                    drawArc(
                        color = trackColor,
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = stroke
                    )
                    drawArc(
                        color = ringColor,
                        startAngle = -90f,
                        sweepAngle = 360f * animatedProgress.coerceIn(0f, 1f),
                        useCenter = false,
                        style = stroke
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = when {
                            dailyTargetReached && isReady -> "DONE ✓"
                            isReady -> "READY"
                            else -> "RESTING"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = ringColor
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (isReady) "$recommendedReps reps" else GtgCalculator.formatCountdown(remainingMillis),
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (isReady) "${exercise.emoji} ${exercise.name}" else "Next fresh set",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            val caption = when {
                dailyTargetReached -> "Target reached! Rest now — tomorrow's fresh reps build more strength."
                isReady -> "Fresh CNS, crisp technique. Rest ${exercise.restMinutes}m after logging."
                extraRestForGrindy -> "Last set felt grindy — added +${GtgCalculator.GRINDY_EXTRA_REST_MINUTES}m recovery (${effectiveRestMinutes}m total)."
                else -> "Let fatigue clear before your next $recommendedReps-rep set (${effectiveRestMinutes}m rest)."
            }
            Text(
                text = caption,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun StepCircleButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun StatMiniCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum"
                ),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SetLogRow(
    entry: SetEntry,
    onDelete: () -> Unit
) {
    val formatter = remember { DateTimeFormatter.ofPattern("h:mm a") }
    val timeText = remember(entry.timestampMillis) {
        Instant.ofEpochMilli(entry.timestampMillis)
            .atZone(ZoneId.systemDefault())
            .toLocalTime()
            .format(formatter)
    }

    val badgeBg = if (entry.freshness == Freshness.GRINDY) {
        MaterialTheme.colorScheme.secondaryContainer
    } else {
        MaterialTheme.colorScheme.primaryContainer
    }
    val badgeFg = if (entry.freshness == Freshness.GRINDY) {
        MaterialTheme.colorScheme.onSecondaryContainer
    } else {
        MaterialTheme.colorScheme.onPrimaryContainer
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "${entry.reps} reps",
                    style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum")
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(badgeBg)
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = entry.freshness.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = badgeFg
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = timeText,
                    style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "Delete set",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyExercisesPrompt(
    onGoToExercises: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = Icons.Outlined.FitnessCenter,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(48.dp)
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "Add your first movement",
            style = MaterialTheme.typography.headlineMedium,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Pick 1 or 2 exercises (like pull-ups or push-ups) to start greasing the groove.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(20.dp))
        Button(onClick = onGoToExercises, shape = RoundedCornerShape(14.dp)) {
            Text("Go to Exercises")
        }
    }
}
