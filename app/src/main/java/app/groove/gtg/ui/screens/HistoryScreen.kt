package app.groove.gtg.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.unit.dp
import app.groove.gtg.model.CategoryStat
import app.groove.gtg.model.Exercise
import app.groove.gtg.model.ExerciseUnit
import app.groove.gtg.model.HeatmapDay
import app.groove.gtg.model.HunterEngine
import app.groove.gtg.model.HunterState
import app.groove.gtg.ui.WorkoutIcons
import java.time.LocalDate
import kotlin.math.ceil
import kotlin.math.roundToInt

@Composable
fun HistoryScreen(
    state: HunterState,
    modifier: Modifier = Modifier
) {
    val today = LocalDate.now().toEpochDay()
    val rank = remember(state.totalXp) { HunterEngine.rankInfo(state.totalXp) }
    val streak = remember(state.dailySessions, today) { HunterEngine.computeCurrentStreak(state.dailySessions, today) }
    val bestStreak = remember(state.dailySessions) { HunterEngine.computeBestStreak(state.dailySessions) }
    val clearedCount = remember(state.dailySessions) { state.dailySessions.count { it.clearedAll } }
    val categoryStats = remember(state, today) { HunterEngine.buildCategoryStats(state, today) }
    val heatmap = remember(state.dailySessions, today) { HunterEngine.build28DayHeatmap(state.dailySessions, today) }

    var selectedExerciseId by remember(state.exercises) {
        mutableStateOf(state.exercises.firstOrNull()?.id)
    }
    val selectedExercise = state.exercises.find { it.id == selectedExerciseId }
        ?: state.exercises.firstOrNull()

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Hunter Stats",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Daily micro-progression calibrated for 7-day consistency.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Rank & Summary Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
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
                                text = rank.title,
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
                        MetricTile("Streak", "${streak}d", Modifier.weight(1f))
                        MetricTile("Best", "${bestStreak}d", Modifier.weight(1f))
                        MetricTile("Cleared", "$clearedCount", Modifier.weight(1f))
                    }
                }
            }
        }

        // Solo Leveling Stat Balance Bars (STR / BACK / AGI / VIT)
        item {
            CategoryBalanceCard(stats = categoryStats)
        }

        // Daily Growth Forecast Chart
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

                    DailyGrowthChartCard(
                        exercise = selectedExercise,
                        todayEpochDay = today
                    )
                }
            }
        }

        // 28-Day Quest Heatmap
        item {
            HeatmapCard(heatmap = heatmap)
        }

        item { Spacer(modifier = Modifier.height(10.dp)) }
    }
}

@Composable
private fun MetricTile(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f))
            .padding(vertical = 10.dp, horizontal = 10.dp),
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
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun CategoryBalanceCard(stats: List<CategoryStat>) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Attribute Balance",
                style = MaterialTheme.typography.titleMedium
            )
            stats.forEach { stat ->
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${stat.category.hunterStat} · ${stat.category.label} (${stat.completedToday}/${stat.exerciseCount} today)",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${stat.progressPercent}%",
                            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    LinearProgressIndicator(
                        progress = { stat.progressPercent / 100f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun DailyGrowthChartCard(
    exercise: Exercise,
    todayEpochDay: Long
) {
    val points = remember(exercise, todayEpochDay) {
        HunterEngine.buildProjectionPoints(exercise, todayEpochDay, horizonDays = 60)
    }
    val d30 = points.find { it.dayOffset == 30 }?.value?.roundToInt() ?: exercise.dailyTarget
    val d60 = points.find { it.dayOffset == 60 }?.value?.roundToInt() ?: exercise.dailyTarget
    val etaDays = HunterEngine.estimateDaysToGoal(exercise)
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

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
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
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
                Column {
                    Text(
                        text = "${exercise.name} Growth Curve",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "Calibrated for daily (7d/wk) micro-progression · auto-updates from Easy/Perfect/Hard",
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
                MetricTile("~60d", "$d60$unitSuffix", Modifier.weight(1f))
                if (exercise.goalTarget != null) {
                    val etaText = when (etaDays) {
                        0 -> "Done!"
                        null -> "—"
                        else -> "~${ceil(etaDays / 7.0).toInt()}w"
                    }
                    MetricTile("Goal ${exercise.goalTarget}$unitSuffix", etaText, Modifier.weight(1f))
                }
            }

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
                    drawCircle(actualColor, 4.dp.toPx(), Offset(mapX(p.dayOffset), mapY(p.value)))
                }
                forecasts.drop(1).forEach { p ->
                    drawCircle(forecastColor, 3.5.dp.toPx(), Offset(mapX(p.dayOffset), mapY(p.value)))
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

@Composable
private fun HeatmapCard(heatmap: List<HeatmapDay>) {
    val cleared = MaterialTheme.colorScheme.secondary
    val empty = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    val activeDays = heatmap.count { it.completedCount > 0 }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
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
                Text("28-Day Quest Log", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "$activeDays / 28 active",
                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.secondary
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                heatmap.chunked(7).forEach { week ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        week.forEach { day ->
                            val color = when (day.intensityLevel) {
                                0 -> empty
                                1 -> cleared.copy(alpha = 0.30f)
                                2 -> cleared.copy(alpha = 0.62f)
                                else -> cleared
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1.4f)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(color)
                            )
                        }
                    }
                }
            }
        }
    }
}
