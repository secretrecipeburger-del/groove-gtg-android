package app.groove.gtg.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.groove.gtg.model.AchievementItem
import app.groove.gtg.model.Exercise
import app.groove.gtg.model.ExerciseUnit
import app.groove.gtg.model.HeatmapDay
import app.groove.gtg.model.HunterEngine
import app.groove.gtg.model.HunterState
import app.groove.gtg.model.PersonalRecord
import app.groove.gtg.model.ProgressionSpeed
import app.groove.gtg.model.WeightEntry
import app.groove.gtg.ui.WorkoutIcons
import app.groove.gtg.ui.components.BodySimulatorCard
import app.groove.gtg.ui.components.WebRadarChartCard
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.roundToInt

@Composable
fun HistoryScreen(
    state: HunterState,
    onAdjustBodyOffset: (Int) -> Unit,
    onLogTodayWeight: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val today = LocalDate.now().toEpochDay()
    val rank = remember(state.totalXp) { HunterEngine.rankInfo(state.totalXp) }
    val streakStatus = remember(state.dailySessions, today) {
        HunterEngine.computeStreakStatus(state.dailySessions, today)
    }
    val clearedCount = remember(state.dailySessions) { state.dailySessions.count { it.clearedAll } }
    val radarMetrics = remember(state, today) { HunterEngine.buildRadarMetrics(state, today) }
    val achievements = remember(state, today) { HunterEngine.buildAchievements(state, today) }
    val records = remember(state) { HunterEngine.personalRecords(state) }
    val calendar = remember(state.dailySessions, today) {
        HunterEngine.buildScrollableCalendar(state.dailySessions, today, weeks = 16)
    }

    var previewDays by remember { mutableIntStateOf(0) }
    val simulation = remember(state, today, previewDays) {
        HunterEngine.buildBodySimulation(state, today, previewDays)
    }

    var selectedExerciseId by remember(state.exercises) {
        mutableStateOf(state.exercises.firstOrNull()?.id)
    }
    val selectedExercise = state.exercises.find { it.id == selectedExerciseId }
        ?: state.exercises.firstOrNull()

    var inspectedDay by remember { mutableStateOf<HeatmapDay?>(null) }
    var showWeightDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Hunter Stats",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Tap any calendar tile to inspect that day's logs.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Rank & Summary Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "${rank.rankLabel} · LV.${rank.level}",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "${rank.title} · ${state.progressionSpeed.label} pace",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = "${state.totalXp} XP",
                            style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum")
                        )
                    }

                    LinearProgressIndicator(
                        progress = { rank.progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MetricTile("Streak", "${streakStatus.currentStreak}d", Modifier.weight(1f))
                        MetricTile("Best", "${streakStatus.bestStreak}d", Modifier.weight(1f))
                        MetricTile("Cleared", "$clearedCount", Modifier.weight(1f))
                        MetricTile("Shields", "${streakStatus.shieldsAvailable}", Modifier.weight(1f))
                    }
                }
            }
        }

        // 5-Axis Web Radar Chart
        item {
            WebRadarChartCard(metrics = radarMetrics)
        }

        // Body Evolution Simulator
        item {
            BodySimulatorCard(
                profile = state.bodyProfile,
                simulation = simulation,
                selectedPreviewDays = previewDays,
                onSelectPreviewDays = { previewDays = it },
                onAdjustOffset = onAdjustBodyOffset
            )
        }

        // Weight & BMI History Line Graph
        item {
            WeightTrendCard(
                weightHistory = state.weightHistory,
                currentWeightKg = state.bodyProfile.weightKg,
                heightCm = state.bodyProfile.heightCm,
                onLogWeight = { showWeightDialog = true }
            )
        }

        // Horizontally Scrollable Growth Line Chart
        if (selectedExercise != null) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        state.exercises.forEach { ex ->
                            val selected = ex.id == selectedExercise.id
                            FilterChip(
                                selected = selected,
                                onClick = { selectedExerciseId = ex.id },
                                leadingIcon = {
                                    Icon(
                                        painter = painterResource(WorkoutIcons.resFor(ex.iconKey)),
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = { Text(ex.name) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            )
                        }
                    }

                    ScrollableGrowthChartCard(
                        exercise = selectedExercise,
                        todayEpochDay = today,
                        speed = state.progressionSpeed
                    )
                }
            }
        }

        // Horizontally Scrollable 16-Week Calendar Heatmap (clickable tiles!)
        item {
            ScrollableCalendarHeatmapCard(
                days = calendar,
                todayEpochDay = today,
                onDayTap = { inspectedDay = it }
            )
        }

        // Personal Records Horizontal Strip
        item {
            PersonalRecordsStrip(records = records)
        }

        // Hunter Achievements Progress
        item {
            AchievementsSectionCard(achievements = achievements)
        }

        item { Spacer(modifier = Modifier.height(10.dp)) }
    }

    inspectedDay?.let { day ->
        DayInspectorDialog(
            day = day,
            state = state,
            onDismiss = { inspectedDay = null }
        )
    }

    if (showWeightDialog) {
        LogWeightDialog(
            currentWeight = state.bodyProfile.weightKg,
            onDismiss = { showWeightDialog = false },
            onSave = { weight ->
                onLogTodayWeight(weight)
                showWeightDialog = false
            }
        )
    }
}

@Composable
private fun WeightTrendCard(
    weightHistory: List<WeightEntry>,
    currentWeightKg: Float,
    heightCm: Float,
    onLogWeight: () -> Unit
) {
    val primary = MaterialTheme.colorScheme.primary
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val bmi = HunterEngine.computeBmi(currentWeightKg, heightCm)
    val sorted = remember(weightHistory, currentWeightKg) {
        if (weightHistory.isEmpty()) {
            listOf(WeightEntry(LocalDate.now().toEpochDay(), currentWeightKg))
        } else {
            weightHistory.sortedBy { it.epochDay }.takeLast(30)
        }
    }
    val delta = sorted.last().weightKg - sorted.first().weightKg
    val deltaStr = when {
        delta > 0.05f -> "+${String.format(Locale.US, "%.1f", delta)} kg"
        delta < -0.05f -> "${String.format(Locale.US, "%.1f", delta)} kg"
        else -> "Steady"
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Weight & BMI Trend", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "${String.format(Locale.US, "%.1f", currentWeightKg)} kg · BMI ${String.format(Locale.US, "%.1f", bmi)} · $deltaStr",
                        style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TextButton(onClick = onLogWeight) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.size(4.dp))
                    Text("Log")
                }
            }

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(100.dp)
            ) {
                val padX = 12.dp.toPx()
                val padY = 12.dp.toPx()
                val w = size.width - padX * 2
                val h = size.height - padY * 2
                val minW = (sorted.minOf { it.weightKg } - 1.5f).coerceAtLeast(30f)
                val maxW = sorted.maxOf { it.weightKg } + 1.5f

                listOf(0.25f, 0.5f, 0.75f).forEach { frac ->
                    val y = padY + h * frac
                    drawLine(
                        color = gridColor.copy(alpha = 0.4f),
                        start = Offset(padX, y),
                        end = Offset(size.width - padX, y),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                if (sorted.size >= 2) {
                    val path = Path()
                    sorted.forEachIndexed { idx, entry ->
                        val x = padX + (idx.toFloat() / (sorted.size - 1).toFloat()) * w
                        val y = padY + h - ((entry.weightKg - minW) / (maxW - minW).coerceAtLeast(1f)) * h
                        if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    }
                    drawPath(path, primary, style = Stroke(2.6.dp.toPx(), cap = StrokeCap.Round))
                }

                sorted.forEachIndexed { idx, entry ->
                    val x = if (sorted.size == 1) size.width / 2f else padX + (idx.toFloat() / (sorted.size - 1).toFloat()) * w
                    val y = padY + h - ((entry.weightKg - minW) / (maxW - minW).coerceAtLeast(1f)) * h
                    drawCircle(primary, 4.dp.toPx(), Offset(x, y))
                }
            }
        }
    }
}

@Composable
private fun LogWeightDialog(
    currentWeight: Float,
    onDismiss: () -> Unit,
    onSave: (Float) -> Unit
) {
    var text by remember { mutableStateOf(String.format(Locale.US, "%.1f", currentWeight)) }
    val parsed = text.toFloatOrNull()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Log Today's Weight") },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it.filter { ch -> ch.isDigit() || ch == '.' }.take(5) },
                label = { Text("Weight (kg)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(
                onClick = { parsed?.let(onSave) },
                enabled = parsed != null && parsed in 30f..200f
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun DayInspectorDialog(
    day: HeatmapDay,
    state: HunterState,
    onDismiss: () -> Unit
) {
    val dateFmt = remember { DateTimeFormatter.ofPattern("EEE, MMM d, yyyy", Locale.US) }
    val dateLabel = LocalDate.ofEpochDay(day.epochDay).format(dateFmt)
    val session = state.dailySessions.find { it.epochDay == day.epochDay }
    val entries = state.questEntries
        .filter { it.epochDay == day.epochDay }
        .associateBy { it.exerciseId }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(dateLabel, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                if (day.shielded) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            Icons.Outlined.Shield,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            "Grace Shield protected streak",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (session == null && entries.isEmpty()) {
                    Text(
                        text = if (day.shielded) {
                            "Rest day covered by your Grace Shield."
                        } else {
                            "No exercises logged on this day."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Text(
                        text = "Completed: ${day.completedCount}/${day.totalCount.coerceAtLeast(state.exercises.size)} · Feeling: ${session?.feeling?.label ?: "—"} · +${session?.xpEarned ?: 0} XP",
                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.primary
                    )
                    entries.values.forEach { entry ->
                        val ex = state.exercises.find { it.id == entry.exerciseId }
                        val unit = ex?.unit ?: ExerciseUnit.REPS
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${if (entry.isDone) "✓" else "•"} ${ex?.name ?: entry.exerciseId}",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Text(
                                text = "${HunterEngine.formatTarget(entry.completedValue, unit)}${entry.feeling?.let { " · ${it.label}" } ?: ""}",
                                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
private fun MetricTile(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f))
            .padding(vertical = 10.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum"
            )
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}

@Composable
private fun ScrollableGrowthChartCard(
    exercise: Exercise,
    todayEpochDay: Long,
    speed: ProgressionSpeed
) {
    val points = remember(exercise, todayEpochDay, speed) {
        HunterEngine.buildProjectionPoints(exercise, todayEpochDay, horizonDays = 90, speed = speed)
    }
    val d30 = points.find { it.dayOffset == 30 }?.value?.roundToInt() ?: exercise.dailyTarget
    val d90 = points.find { it.dayOffset == 90 }?.value?.roundToInt() ?: exercise.dailyTarget
    val etaDays = HunterEngine.estimateDaysToGoal(exercise, speed)
    val unitSuffix = if (exercise.unit == ExerciseUnit.SECONDS) "s" else ""

    val actualColor = MaterialTheme.colorScheme.primary
    val forecastColor = MaterialTheme.colorScheme.secondary
    val goalColor = MaterialTheme.colorScheme.tertiary
    val gridColor = MaterialTheme.colorScheme.outlineVariant

    val minOffset = points.minOf { it.dayOffset }.toFloat()
    val maxOffset = points.maxOf { it.dayOffset }.toFloat().coerceAtLeast(minOffset + 1f)
    val goalVal = exercise.goalTarget?.toFloat()
    val minY = (points.minOf { it.value } - 2f).coerceAtLeast(0f)
    val maxY = maxOf(points.maxOf { it.value }, goalVal ?: 0f) + 3f

    val scrollState = rememberScrollState()
    val chartWidthDp = 560.dp
    val dateFmt = remember { DateTimeFormatter.ofPattern("MMM d", Locale.US) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    painter = painterResource(WorkoutIcons.resFor(exercise.iconKey)),
                    contentDescription = null,
                    tint = actualColor,
                    modifier = Modifier.size(22.dp)
                )
                Column {
                    Text("${exercise.name} Growth Curve", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "Swipe horizontally for past records & 90-day forecast",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MetricTile("Now", "${exercise.dailyTarget}$unitSuffix", Modifier.weight(1f))
                MetricTile("~30d", "$d30$unitSuffix", Modifier.weight(1f))
                MetricTile("~90d", "$d90$unitSuffix", Modifier.weight(1f))
                if (exercise.goalTarget != null) {
                    val etaText = when (etaDays) {
                        0 -> "Done!"
                        null -> "—"
                        else -> "~${ceil(etaDays / 7.0).toInt()}w"
                    }
                    MetricTile("Goal ${exercise.goalTarget}$unitSuffix", etaText, Modifier.weight(1f))
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(scrollState)
            ) {
                Canvas(
                    modifier = Modifier
                        .width(chartWidthDp)
                        .height(160.dp)
                ) {
                    val padX = 24.dp.toPx()
                    val padY = 14.dp.toPx()
                    val w = size.width - padX * 2
                    val h = size.height - padY * 2

                    fun mapX(offset: Int): Float =
                        padX + ((offset - minOffset) / (maxOffset - minOffset)) * w
                    fun mapY(valY: Float): Float =
                        padY + h - ((valY - minY) / (maxY - minY).coerceAtLeast(1f)) * h

                    listOf(0.25f, 0.5f, 0.75f, 1f).forEach { frac ->
                        val y = padY + h * frac
                        drawLine(
                            color = gridColor.copy(alpha = 0.45f),
                            start = Offset(padX, y),
                            end = Offset(size.width - padX, y),
                            strokeWidth = 1.dp.toPx()
                        )
                    }

                    val tx = mapX(0)
                    drawLine(
                        color = actualColor.copy(alpha = 0.35f),
                        start = Offset(tx, padY),
                        end = Offset(tx, padY + h),
                        strokeWidth = 1.5.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))
                    )

                    if (goalVal != null) {
                        val gy = mapY(goalVal)
                        drawLine(
                            color = goalColor.copy(alpha = 0.8f),
                            start = Offset(padX, gy),
                            end = Offset(size.width - padX, gy),
                            strokeWidth = 1.5.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
                        )
                    }

                    val actuals = points.filter { !it.isForecast }
                    val forecasts = listOfNotNull(actuals.lastOrNull()) + points.filter { it.isForecast }

                    if (actuals.size >= 2) {
                        val path = Path()
                        actuals.forEachIndexed { idx, p ->
                            val x = mapX(p.dayOffset)
                            val y = mapY(p.value)
                            if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                        }
                        drawPath(path, actualColor, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))
                    }

                    if (forecasts.size >= 2) {
                        val path = Path()
                        forecasts.forEachIndexed { idx, p ->
                            val x = mapX(p.dayOffset)
                            val y = mapY(p.value)
                            if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                        }
                        drawPath(
                            path,
                            forecastColor,
                            style = Stroke(
                                2.5.dp.toPx(),
                                cap = StrokeCap.Round,
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f))
                            )
                        )
                    }

                    actuals.forEach { p ->
                        drawCircle(actualColor, 4.2.dp.toPx(), Offset(mapX(p.dayOffset), mapY(p.value)))
                    }
                    forecasts.drop(1).forEach { p ->
                        drawCircle(forecastColor, 3.8.dp.toPx(), Offset(mapX(p.dayOffset), mapY(p.value)))
                    }
                }

                Row(
                    modifier = Modifier
                        .width(chartWidthDp)
                        .padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val stepMarkers = listOf(points.first().dayOffset, 0, 30, 60, 90).distinct().sorted()
                    stepMarkers.forEach { offset ->
                        val label = when {
                            offset == 0 -> "Today"
                            offset > 0 -> "+${offset}d"
                            else -> LocalDate.ofEpochDay(todayEpochDay + offset).format(dateFmt)
                        }
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (offset == 0) actualColor else MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                LegendDot(actualColor, "Actual")
                LegendDot(forecastColor, "Projected (est.)")
                if (goalVal != null) LegendDot(goalColor, "Goal")
            }
        }
    }
}

@Composable
private fun ScrollableCalendarHeatmapCard(
    days: List<HeatmapDay>,
    todayEpochDay: Long,
    onDayTap: (HeatmapDay) -> Unit
) {
    val cleared = MaterialTheme.colorScheme.secondary
    val primary = MaterialTheme.colorScheme.primary
    val empty = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    val activeDays = days.count { it.completedCount > 0 }
    val weeks = remember(days) { days.chunked(7) }
    val monthFmt = remember { DateTimeFormatter.ofPattern("MMM", Locale.US) }
    val scrollState = rememberScrollState()

    LaunchedEffect(weeks.size) {
        scrollState.scrollTo(scrollState.maxValue)
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("16-Week Quest Calendar", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "Swipe left for older months · tap a day for details",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = "$activeDays active",
                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                    color = cleared
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(scrollState),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                weeks.forEachIndexed { wIndex, week ->
                    val firstDay = LocalDate.ofEpochDay(week.first().epochDay)
                    val prevMonth = if (wIndex > 0) {
                        LocalDate.ofEpochDay(weeks[wIndex - 1].first().epochDay).month
                    } else null
                    val monthTag = if (wIndex == 0 || firstDay.month != prevMonth) {
                        firstDay.format(monthFmt)
                    } else ""

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = monthTag,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.height(16.dp)
                        )
                        week.forEach { day ->
                            val isToday = day.epochDay == todayEpochDay
                            val color = when {
                                day.shielded -> primary.copy(alpha = 0.45f)
                                day.intensityLevel == 0 -> empty
                                day.intensityLevel == 1 -> cleared.copy(alpha = 0.30f)
                                day.intensityLevel == 2 -> cleared.copy(alpha = 0.65f)
                                else -> cleared
                            }
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(color)
                                    .then(
                                        if (isToday || day.shielded) {
                                            Modifier.border(
                                                1.5.dp,
                                                primary,
                                                RoundedCornerShape(5.dp)
                                            )
                                        } else Modifier
                                    )
                                    .clickable { onDayTap(day) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PersonalRecordsStrip(records: List<PersonalRecord>) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "Personal Records",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            records.forEach { pr ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            painter = painterResource(WorkoutIcons.resFor(pr.iconKey)),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text(
                                text = HunterEngine.formatTarget(pr.bestValue, pr.unit),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                )
                            )
                            Text(
                                text = pr.name,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AchievementsSectionCard(achievements: List<AchievementItem>) {
    val unlockedCount = achievements.count { it.unlocked }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Hunter Achievements", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "$unlockedCount / ${achievements.size}",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                achievements.forEach { item ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (item.unlocked) {
                                    MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.48f)
                                }
                            )
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (item.unlocked) "✓ ${item.title}" else item.title,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (item.unlocked) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (item.unlocked) "+${item.xpReward} XP claimed" else item.currentText,
                                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                color = if (item.unlocked) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
                            )
                        }
                        Text(
                            text = item.subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (!item.unlocked) {
                            LinearProgressIndicator(
                                progress = { item.progress },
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
            }
        }
    }
}

@Composable
private fun LegendDot(color: androidx.compose.ui.graphics.Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(color)
        )
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
