package app.groove.gtg.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Update
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.groove.gtg.model.Exercise
import app.groove.gtg.model.ExerciseEmojis
import app.groove.gtg.model.GtgCalculator
import app.groove.gtg.model.GtgData
import java.time.LocalDate
import kotlin.math.roundToInt

@Composable
fun ExercisesScreen(
    data: GtgData,
    onAddExercise: (name: String, emoji: String, maxReps: Int, goalMaxReps: Int?, workingPercent: Int, restMinutes: Int, dailyTargetSets: Int) -> Unit,
    onUpdateExercise: (id: String, name: String, emoji: String, maxReps: Int, goalMaxReps: Int?, workingPercent: Int, restMinutes: Int, dailyTargetSets: Int) -> Unit,
    onLogRetest: (exerciseId: String, newMaxReps: Int) -> Unit,
    onDeleteExercise: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val today = LocalDate.now().toEpochDay()
    var showAddDialog by remember { mutableStateOf(false) }
    var editingExercise by remember { mutableStateOf<Exercise?>(null) }
    var retestingExercise by remember { mutableStateOf<Exercise?>(null) }
    var deletingExercise by remember { mutableStateOf<Exercise?>(null) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Exercises",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Pick 1–2 movements daily. Quality beats quantity.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (data.exercises.isEmpty()) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                    ) {
                        Text(
                            text = "Tap + to add a movement like Pull-ups, Push-ups, or Bodyweight Squats.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(18.dp)
                        )
                    }
                }
            } else {
                items(data.exercises, key = { it.id }) { exercise ->
                    ExerciseCard(
                        exercise = exercise,
                        todayEpochDay = today,
                        onEdit = { editingExercise = exercise },
                        onRetest = { retestingExercise = exercise },
                        onDelete = { deletingExercise = exercise }
                    )
                }
            }
        }

        FloatingActionButton(
            onClick = { showAddDialog = true },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
        ) {
            Icon(Icons.Outlined.Add, contentDescription = "Add exercise")
        }
    }

    if (showAddDialog) {
        ExerciseEditorDialog(
            initial = null,
            onDismiss = { showAddDialog = false },
            onSave = { name, emoji, maxReps, goalMax, pct, rest, sets ->
                onAddExercise(name, emoji, maxReps, goalMax, pct, rest, sets)
                showAddDialog = false
            }
        )
    }

    editingExercise?.let { exercise ->
        ExerciseEditorDialog(
            initial = exercise,
            onDismiss = { editingExercise = null },
            onSave = { name, emoji, maxReps, goalMax, pct, rest, sets ->
                onUpdateExercise(exercise.id, name, emoji, maxReps, goalMax, pct, rest, sets)
                editingExercise = null
            }
        )
    }

    retestingExercise?.let { exercise ->
        RetestDialog(
            exercise = exercise,
            onDismiss = { retestingExercise = null },
            onConfirm = { newMax ->
                onLogRetest(exercise.id, newMax)
                retestingExercise = null
            }
        )
    }

    deletingExercise?.let { exercise ->
        AlertDialog(
            onDismissRequest = { deletingExercise = null },
            title = { Text("Delete ${exercise.emoji} ${exercise.name}?") },
            text = { Text("This removes the exercise and its logged sets from this device.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteExercise(exercise.id)
                        deletingExercise = null
                    }
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingExercise = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun ExerciseCard(
    exercise: Exercise,
    todayEpochDay: Long,
    onEdit: () -> Unit,
    onRetest: () -> Unit,
    onDelete: () -> Unit
) {
    val targetReps = GtgCalculator.targetReps(exercise.maxReps, exercise.workingPercent)
    val retestDue = GtgCalculator.needsRetest(exercise, todayEpochDay)
    val daysSinceRetest = (todayEpochDay - exercise.lastRetestEpochDay).coerceAtLeast(0)
    val daysToGoal = GtgCalculator.estimateDaysToGoal(exercise)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = exercise.emoji, fontSize = 22.sp)
                    }
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = exercise.name,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                            if (retestDue) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(MaterialTheme.colorScheme.secondaryContainer)
                                        .padding(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = "Retest due",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                            }
                        }
                        Text(
                            text = "Last tested ${if (daysSinceRetest == 0L) "today" else "$daysSinceRetest days ago"}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row {
                    IconButton(onClick = onEdit, modifier = Modifier.size(38.dp)) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = "Edit ${exercise.name}",
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(38.dp)) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Delete ${exercise.name}",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SpecPill(
                    label = "GtG set",
                    value = "$targetReps reps",
                    highlighted = true,
                    modifier = Modifier.weight(1f)
                )
                SpecPill(
                    label = if (exercise.goalMaxReps != null) "Max → Goal" else "Max",
                    value = if (exercise.goalMaxReps != null) {
                        "${exercise.maxReps} → ${exercise.goalMaxReps}"
                    } else {
                        "${exercise.maxReps} (${exercise.workingPercent}%)"
                    },
                    modifier = Modifier.weight(1f)
                )
                SpecPill(
                    label = "Plan",
                    value = "${exercise.dailyTargetSets}x · ${exercise.restMinutes}m",
                    modifier = Modifier.weight(1f)
                )
            }

            if (exercise.goalMaxReps != null && daysToGoal != null) {
                val goalHint = when {
                    daysToGoal == 0 -> "🎉 Goal of ${exercise.goalMaxReps} reps reached!"
                    else -> "Est. ~${daysToGoal} days to ${exercise.goalMaxReps} max reps (at steady GtG pace)"
                }
                Text(
                    text = goalHint,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            OutlinedButton(
                onClick = onRetest,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Outlined.Update,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.size(8.dp))
                Text("Log Max Retest")
            }
        }
    }
}

@Composable
private fun SpecPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false
) {
    val bg = if (highlighted) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
    }
    val fg = if (highlighted) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum"
            ),
            color = fg
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExerciseEditorDialog(
    initial: Exercise?,
    onDismiss: () -> Unit,
    onSave: (name: String, emoji: String, maxReps: Int, goalMaxReps: Int?, workingPercent: Int, restMinutes: Int, dailyTargetSets: Int) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var emoji by remember { mutableStateOf(initial?.emoji ?: "💪") }
    var maxRepsText by remember { mutableStateOf((initial?.maxReps ?: 10).toString()) }
    var goalMaxText by remember { mutableStateOf(initial?.goalMaxReps?.toString() ?: "") }
    var workingPct by remember { mutableFloatStateOf((initial?.workingPercent ?: 50).toFloat()) }
    var restMinutes by remember { mutableFloatStateOf((initial?.restMinutes ?: 30).toFloat()) }
    var dailySets by remember { mutableFloatStateOf((initial?.dailyTargetSets ?: 6).toFloat()) }

    val parsedMax = maxRepsText.toIntOrNull()?.coerceAtLeast(1) ?: 1
    val parsedGoal = goalMaxText.toIntOrNull()?.takeIf { it > 0 }
    val previewTarget = GtgCalculator.targetReps(parsedMax, workingPct.roundToInt())

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "New Exercise" else "Edit Exercise") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Choose an emoji",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ExerciseEmojis.curated.forEach { candidate ->
                            val selected = emoji == candidate
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (selected) MaterialTheme.colorScheme.primaryContainer
                                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                                    )
                                    .then(
                                        if (selected) Modifier.border(
                                            1.5.dp,
                                            MaterialTheme.colorScheme.primary,
                                            RoundedCornerShape(10.dp)
                                        ) else Modifier
                                    )
                                    .clickable { emoji = candidate },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(text = candidate, fontSize = 18.sp)
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Movement name") },
                    placeholder = { Text("e.g. Pull-ups, Dips, Squats") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = maxRepsText,
                        onValueChange = { maxRepsText = it.filter(Char::isDigit).take(4) },
                        label = { Text("Max reps") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = goalMaxText,
                        onValueChange = { goalMaxText = it.filter(Char::isDigit).take(4) },
                        label = { Text("Goal (opt)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Column {
                    Text(
                        text = "Working intensity: ${workingPct.roundToInt()}% → $previewTarget reps/set",
                        style = MaterialTheme.typography.labelMedium
                    )
                    Slider(
                        value = workingPct,
                        onValueChange = { workingPct = it },
                        valueRange = GtgCalculator.MIN_WORKING_PERCENT.toFloat()..GtgCalculator.MAX_WORKING_PERCENT.toFloat()
                    )
                }

                Column {
                    Text(
                        text = "Rest interval: ${restMinutes.roundToInt()} min",
                        style = MaterialTheme.typography.labelMedium
                    )
                    Slider(
                        value = restMinutes,
                        onValueChange = { restMinutes = (it / 5f).roundToInt() * 5f },
                        valueRange = 15f..90f
                    )
                }

                Column {
                    Text(
                        text = "Daily sweet spot: ${dailySets.roundToInt()} sets (${dailySets.roundToInt() * previewTarget} reps)",
                        style = MaterialTheme.typography.labelMedium
                    )
                    Slider(
                        value = dailySets,
                        onValueChange = { dailySets = it },
                        valueRange = 3f..15f
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        name,
                        emoji,
                        parsedMax,
                        parsedGoal,
                        workingPct.roundToInt(),
                        restMinutes.roundToInt().coerceAtLeast(15),
                        dailySets.roundToInt()
                    )
                },
                enabled = name.trim().isNotEmpty() && (maxRepsText.toIntOrNull() ?: 0) > 0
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

@Composable
private fun RetestDialog(
    exercise: Exercise,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit
) {
    var maxText by remember { mutableStateOf(exercise.maxReps.toString()) }
    val newMax = maxText.toIntOrNull()?.coerceAtLeast(1) ?: exercise.maxReps
    val nextTarget = GtgCalculator.targetReps(newMax, exercise.workingPercent)
    val delta = newMax - exercise.maxReps

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Retest ${exercise.emoji} ${exercise.name}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Do one fresh, strict max set. Enter your total clean reps below.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = maxText,
                    onValueChange = { maxText = it.filter(Char::isDigit).take(4) },
                    label = { Text("New max reps (was ${exercise.maxReps})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                val deltaText = when {
                    delta > 0 -> "+$delta reps improvement!"
                    delta < 0 -> "$delta reps"
                    else -> "Same as previous max"
                }
                Text(
                    text = "New GtG set: $nextTarget reps (${exercise.workingPercent}%). $deltaText",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(newMax) },
                enabled = (maxText.toIntOrNull() ?: 0) > 0
            ) {
                Text("Update Max")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
