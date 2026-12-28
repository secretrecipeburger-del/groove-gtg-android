package app.groove.gtg.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.groove.gtg.model.DayVolume
import app.groove.gtg.model.Exercise
import app.groove.gtg.model.GtgCalculator
import app.groove.gtg.model.GtgData
import app.groove.gtg.model.HeatmapDay
import app.groove.gtg.model.MilestoneBadge
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.ceil
import kotlin.math.roundToInt

@Composable
fun HistoryScreen(
    data: GtgData,
    modifier: Modifier = Modifier
) {
    val today = LocalDate.now().toEpochDay()
    var filterExerciseId by remember { mutableStateOf<String?>(null) }

    val selectedExercise = data.exercises.find { it.id == filterExerciseId }
        ?: data.exercises.find { it.id == data.selectedExerciseId }
        ?: data.exercises.firstOrNull()

    val filteredLogs = remember(data.logs, filterExerciseId) {
        data.logs.filter { filterExerciseId == null || it.exerciseId == filterExerciseId }
    }
    val last7Days = remember(data.logs, filterExerciseId, today) {
        GtgCalculator.buildLast7DaysVolume(data.logs, today, filterExerciseId)
    }
    val heatmap = remember(data.logs, filterExerciseId, selectedExercise?.dailyTargetSets, today) {
        GtgCalculator.build28DayHeatmap(
            logs = data.logs,
            todayEpochDay = today,
            exerciseId = filterExerciseId,
            targetSetsPerDay = selectedExercise?.dailyTargetSets ?: 6
        )
    }
    val weekly = remember(data.logs, filterExerciseId, today) {
        GtgCalculator.buildWeeklyComparison(data.logs, today, filterExerciseId)
    }
    val milestones = remember(data, today) {
        GtgCalculator.computeMilestones(data, today)
    }

    val totalReps = filteredLogs.sumOf { it.reps }
    val bestStreak = GtgCalculator.computeBestStreak(data.logs, filterExerciseId)
    val recentDays = remember(filteredLogs) {
        filteredLogs
            .groupBy { it.epochDay }
            .entries
            .sortedByDescending { it.key }
            .take(10)
    }
    val dateFormatter = remember { DateTimeFormatter.ofPattern("EEE, MMM d") }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Analytics",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Steady practice beats sore workouts every time.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Filter chips with emojis
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = filterExerciseId == null,
                    onClick = { filterExerciseId = null },
                    label = { Text("All") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                )
                data.exercises.forEach { ex ->
                    FilterChip(
                        selected = filterExerciseId == ex.id,
                        onClick = { filterExerciseId = ex.id },
                        label = { Text("${ex.emoji} ${ex.name}") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    )
                }
            }
        }

        // Top confidence metrics: Total Reps, Freshness %, Best Streak
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SummaryBox(
                    label = "Total reps",
                    value = "$totalReps",
                    modifier = Modifier.weight(1f)
                )
                SummaryBox(
                    label = "Fresh quality",
                    value = if (weekly.thisWeekSets == 0) "—" else "${weekly.freshnessPercent}%",
                    modifier = Modifier.weight(1f)
                )
                SummaryBox(
                    label = "Best streak",
                    value = if (bestStreak == 1) "1d" else "${bestStreak}d",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Week-over-week reassurance banner
        item {
            WeeklyTrendCard(
                thisWeekReps = weekly.thisWeekReps,
                lastWeekReps = weekly.lastWeekReps,
                activeDays = weekly.activeDaysThisWeek
            )
        }

        // Strength Growth Forecast Curve (Actual + Projected 30/60d)
        if (selectedExercise != null) {
            item {
                StrengthProjectionCard(
                    exercise = selectedExercise,
                    todayEpochDay = today
                )
            }
        }

        // 7-day Volume Chart
        item {
            VolumeBarChartCard(days = last7Days)
        }

        // 28-Day Consistency Heatmap
        item {
            ConsistencyHeatmapCard(heatmap = heatmap)
        }

        // Quiet Milestones ("Brick by Brick")
        item {
            MilestonesCard(milestones = milestones)
        }

        // Recent Days Breakdown
        item {
            Text(
                text = "Recent days",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        if (recentDays.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                ) {
                    Text(
                        text = "Your daily volume history will show up here once you log your first set.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(recentDays, key = { it.key }) { (epochDay, entries) ->
                val dateLabel = if (epochDay == today) {
                    "Today"
                } else {
                    LocalDate.ofEpochDay(epochDay).format(dateFormatter)
                }
                val reps = entries.sumOf { it.reps }
                val freshPct = GtgCalculator.freshnessScorePercent(entries)
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(text = dateLabel, style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "${entries.size} ${if (entries.size == 1) "set" else "sets"} · $freshPct% fresh",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = "$reps reps",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        item {
            GtgGuideCard()
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun WeeklyTrendCard(
    thisWeekReps: Int,
    lastWeekReps: Int,
    activeDays: Int
) {
    val diff = thisWeekReps - lastWeekReps
    val subtitle = when {
        thisWeekReps == 0 -> "Log your first set this week to start tracking your rhythm."
        lastWeekReps == 0 -> "Strong start! $activeDays active day${if (activeDays == 1) "" else "s"} logged in the last 7 days."
        diff > 0 -> "+$diff reps vs last 7 days · $activeDays/5–6 healthy days active."
        diff == 0 -> "Steady at $thisWeekReps reps vs last 7 days · consistency wins."
        else -> "$activeDays active days this week. Light weeks help joints adapt!"
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = "This week: $thisWeekReps reps",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum"
                ),
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
    }
}

@Composable
private fun StrengthProjectionCard(
    exercise: Exercise,
    todayEpochDay: Long
) {
    val points = remember(exercise, todayEpochDay) {
        GtgCalculator.buildProjectionPoints(exercise, todayEpochDay, horizonDays = 60)
    }
    val day30Reps = points.find { it.dayOffset == 30 }?.reps?.roundToInt() ?: exercise.maxReps
    val day60Reps = points.find { it.dayOffset == 60 }?.reps?.roundToInt() ?: exercise.maxReps
    val daysToGoal = GtgCalculator.estimateDaysToGoal(exercise)
    val usingMeasuredPace = exercise.retestHistory.size >= 2 &&
        (exercise.retestHistory.maxOf { it.epochDay } - exercise.retestHistory.minOf { it.epochDay }) >= 7

    val primaryColor = MaterialTheme.colorScheme.primary
    val forecastColor = MaterialTheme.colorScheme.secondary
    val goalColor = MaterialTheme.colorScheme.tertiary
    val gridColor = MaterialTheme.colorScheme.outlineVariant

    val minOffset = points.minOf { it.dayOffset }.toFloat()
    val maxOffset = points.maxOf { it.dayOffset }.toFloat().coerceAtLeast(minOffset + 1f)
    val goalVal = exercise.goalMaxReps?.toFloat()
    val minY = (points.minOf { it.reps } - 1f).coerceAtLeast(0f)
    val maxY = maxOf(points.maxOf { it.reps }, goalVal ?: 0f) + 2f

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
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${exercise.emoji} ${exercise.name} Max Projection",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = if (usingMeasuredPace) {
                            "Based on your retest trend · dashed line is estimate"
                        } else {
                            "Conservative GtG estimate · retest in 2 weeks to calibrate"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Key projected milestones row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ProjectionStat("Now", "${exercise.maxReps}", Modifier.weight(1f))
                ProjectionStat("~30 days", "$day30Reps", Modifier.weight(1f))
                ProjectionStat("~60 days", "$day60Reps", Modifier.weight(1f))
                if (exercise.goalMaxReps != null) {
                    val etaText = when (daysToGoal) {
                        0 -> "Done!"
                        null -> "—"
                        else -> "~${ceil(daysToGoal / 7.0).toInt()}w"
                    }
                    ProjectionStat("Goal ${exercise.goalMaxReps}", etaText, Modifier.weight(1f), highlight = true)
                }
            }

            // Line Chart Canvas
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(145.dp)
            ) {
                val padX = 8.dp.toPx()
                val padY = 10.dp.toPx()
                val w = size.width - padX * 2
                val h = size.height - padY * 2

                fun mapX(offset: Int): Float =
                    padX + ((offset - minOffset) / (maxOffset - minOffset)) * w
                fun mapY(reps: Float): Float =
                    padY + h - ((reps - minY) / (maxY - minY).coerceAtLeast(1f)) * h

                // Subtle horizontal guides
                listOf(0.25f, 0.5f, 0.75f, 1f).forEach { frac ->
                    val y = padY + h * frac
                    drawLine(
                        color = gridColor.copy(alpha = 0.45f),
                        start = Offset(padX, y),
                        end = Offset(size.width - padX, y),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                // Goal dashed horizontal line
                if (goalVal != null) {
                    val gy = mapY(goalVal)
                    drawLine(
                        color = goalColor.copy(alpha = 0.75f),
                        start = Offset(padX, gy),
                        end = Offset(size.width - padX, gy),
                        strokeWidth = 1.5.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
                    )
                }

                val actuals = points.filter { !it.isForecast }
                val forecasts = listOfNotNull(actuals.lastOrNull()) + points.filter { it.isForecast }

                // Solid actual line
                if (actuals.size >= 2) {
                    val actualPath = Path()
                    actuals.forEachIndexed { idx, p ->
                        val x = mapX(p.dayOffset)
                        val y = mapY(p.reps)
                        if (idx == 0) actualPath.moveTo(x, y) else actualPath.lineTo(x, y)
                    }
                    drawPath(
                        path = actualPath,
                        color = primaryColor,
                        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                    )
                }

                // Dashed forecast line
                if (forecasts.size >= 2) {
                    val forecastPath = Path()
                    forecasts.forEachIndexed { idx, p ->
                        val x = mapX(p.dayOffset)
                        val y = mapY(p.reps)
                        if (idx == 0) forecastPath.moveTo(x, y) else forecastPath.lineTo(x, y)
                    }
                    drawPath(
                        path = forecastPath,
                        color = forecastColor,
                        style = Stroke(
                            width = 2.5.dp.toPx(),
                            cap = StrokeCap.Round,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f))
                        )
                    )
                }

                // Dots
                actuals.forEach { p ->
                    drawCircle(
                        color = primaryColor,
                        radius = 4.5.dp.toPx(),
                        center = Offset(mapX(p.dayOffset), mapY(p.reps))
                    )
                }
                forecasts.drop(1).forEach { p ->
                    drawCircle(
                        color = forecastColor,
                        radius = 3.5.dp.toPx(),
                        center = Offset(mapX(p.dayOffset), mapY(p.reps))
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LegendChip(color = primaryColor, label = "Recorded max")
                LegendChip(color = forecastColor, label = "Projected (est.)")
                if (goalVal != null) {
                    LegendChip(color = goalColor, label = "Goal")
                }
            }
        }
    }
}

@Composable
private fun ProjectionStat(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    highlight: Boolean = false
) {
    val bg = if (highlight) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
    }
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum"
            ),
            color = if (highlight) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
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
private fun LegendChip(color: androidx.compose.ui.graphics.Color, label: String) {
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
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ConsistencyHeatmapCard(heatmap: List<HeatmapDay>) {
    val primary = MaterialTheme.colorScheme.primary
    val empty = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
    val activeCount = heatmap.count { it.setsCount > 0 }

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
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "28-Day Consistency",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "$activeCount / 28 days",
                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                heatmap.chunked(7).forEach { week ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        week.forEach { day ->
                            val tileColor = when (day.intensityLevel) {
                                0 -> empty
                                1 -> primary.copy(alpha = 0.30f)
                                2 -> primary.copy(alpha = 0.62f)
                                else -> primary
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1.35f)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(tileColor)
                            )
                        }
                    }
                }
            }

            Text(
                text = "Rest days keep tendons happy — look for steady green tiles, not perfection.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun MilestonesCard(milestones: List<MilestoneBadge>) {
    val unlockedCount = milestones.count { it.unlocked }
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
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Milestones",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "$unlockedCount / ${milestones.size} unlocked",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                milestones.forEach { badge ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (badge.unlocked) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                }
                            )
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = badge.emoji, fontSize = 22.sp)
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = badge.title,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (badge.unlocked) {
                                    Text(
                                        text = "Unlocked ✓",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            Text(
                                text = badge.subtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (!badge.unlocked) {
                                LinearProgressIndicator(
                                    progress = { badge.progress },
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
}

@Composable
private fun SummaryBox(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium.copy(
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
private fun VolumeBarChartCard(days: List<DayVolume>) {
    val maxReps = (days.maxOfOrNull { it.totalReps } ?: 0).coerceAtLeast(1)
    val barColor = MaterialTheme.colorScheme.primary
    val todayColor = MaterialTheme.colorScheme.primary
    val emptyTrackColor = MaterialTheme.colorScheme.surfaceVariant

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
            Text(
                text = "Last 7 days (total reps)",
                style = MaterialTheme.typography.titleMedium
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                days.forEach { day ->
                    Text(
                        text = if (day.totalReps > 0) day.totalReps.toString() else "—",
                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                        color = if (day.totalReps > 0) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
            ) {
                val count = days.size.coerceAtLeast(1)
                val slotWidth = size.width / count
                val barWidth = slotWidth * 0.48f
                val corner = CornerRadius(10.dp.toPx(), 10.dp.toPx())

                days.forEachIndexed { index, day ->
                    val left = index * slotWidth + (slotWidth - barWidth) / 2f
                    drawRoundRect(
                        color = emptyTrackColor.copy(alpha = 0.55f),
                        topLeft = Offset(left, 0f),
                        size = Size(barWidth, size.height),
                        cornerRadius = corner
                    )
                    if (day.totalReps > 0) {
                        val heightFraction = (day.totalReps.toFloat() / maxReps.toFloat())
                            .coerceIn(0.08f, 1f)
                        val barHeight = size.height * heightFraction
                        drawRoundRect(
                            color = if (index == days.lastIndex) todayColor else barColor.copy(alpha = 0.72f),
                            topLeft = Offset(left, size.height - barHeight),
                            size = Size(barWidth, barHeight),
                            cornerRadius = corner
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                days.forEachIndexed { index, day ->
                    Text(
                        text = day.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (index == days.lastIndex) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun GtgGuideCard() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        )
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Grease the Groove Rules",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            GuideBullet("1. Stay sub-maximal (40–60% of max reps). Never go to failure.")
            GuideBullet("2. Rest 30–60+ minutes between sets so every rep stays snappy.")
            GuideBullet("3. Stop once you hit your daily sweet spot — recovery builds strength.")
            GuideBullet("4. Take 1–2 rest days weekly and retest max every 2–3 weeks.")
        }
    }
}

@Composable
private fun GuideBullet(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onPrimaryContainer
    )
}
