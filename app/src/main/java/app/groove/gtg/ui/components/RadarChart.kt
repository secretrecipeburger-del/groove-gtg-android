package app.groove.gtg.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.groove.gtg.model.RadarMetric
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun WebRadarChartCard(
    metrics: List<RadarMetric>,
    modifier: Modifier = Modifier
) {
    if (metrics.size < 3) return
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val gridColor = MaterialTheme.colorScheme.outlineVariant

    val animatedValues = metrics.map { metric ->
        val animated by animateFloatAsState(
            targetValue = metric.value.coerceIn(0.1f, 1f),
            label = "radar_${metric.code}"
        )
        animated
    }

    Card(
        modifier = modifier.fillMaxWidth(),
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
                        text = "SYSTEM · STATUS RADAR",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = primary
                    )
                    Text(
                        text = "5-Axis Hunter Balance",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                val avgPct = (metrics.map { it.value }.average() * 100).roundToInt()
                Text(
                    text = "AVG $avgPct%",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = secondary
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val radius = min(size.width, size.height) * 0.36f
                    val count = metrics.size
                    val stepAngle = (2.0 * PI) / count

                    fun pointAt(index: Int, scale: Float): Offset {
                        val angle = -PI / 2.0 + index * stepAngle
                        return Offset(
                            x = center.x + (radius * scale * cos(angle)).toFloat(),
                            y = center.y + (radius * scale * sin(angle)).toFloat()
                        )
                    }

                    // Concentric web rings (25%, 50%, 75%, 100%)
                    listOf(0.25f, 0.5f, 0.75f, 1.0f).forEach { ring ->
                        val ringPath = Path()
                        for (i in 0 until count) {
                            val pt = pointAt(i, ring)
                            if (i == 0) ringPath.moveTo(pt.x, pt.y) else ringPath.lineTo(pt.x, pt.y)
                        }
                        ringPath.close()
                        drawPath(
                            path = ringPath,
                            color = gridColor.copy(alpha = if (ring == 1f) 0.7f else 0.42f),
                            style = Stroke(width = if (ring == 1f) 1.5.dp.toPx() else 1.dp.toPx())
                        )
                    }

                    // Axis spokes
                    for (i in 0 until count) {
                        drawLine(
                            color = gridColor.copy(alpha = 0.5f),
                            start = center,
                            end = pointAt(i, 1f),
                            strokeWidth = 1.dp.toPx()
                        )
                    }

                    // Data polygon
                    val dataPath = Path()
                    animatedValues.forEachIndexed { idx, value ->
                        val pt = pointAt(idx, value)
                        if (idx == 0) dataPath.moveTo(pt.x, pt.y) else dataPath.lineTo(pt.x, pt.y)
                    }
                    dataPath.close()

                    drawPath(
                        path = dataPath,
                        color = primary.copy(alpha = 0.24f)
                    )
                    drawPath(
                        path = dataPath,
                        color = primary,
                        style = Stroke(width = 2.4.dp.toPx())
                    )

                    // Vertex nodes
                    animatedValues.forEachIndexed { idx, value ->
                        val pt = pointAt(idx, value)
                        drawCircle(color = primary, radius = 4.2.dp.toPx(), center = pt)
                        drawCircle(color = Color.White.copy(alpha = 0.85f), radius = 1.8.dp.toPx(), center = pt)
                    }
                }
            }

            // Clean numeric readout bar for all 5 axes
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                metrics.forEach { metric ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = metric.code,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = primary
                        )
                        Text(
                            text = "${(metric.value * 100).roundToInt()}%",
                            style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}
