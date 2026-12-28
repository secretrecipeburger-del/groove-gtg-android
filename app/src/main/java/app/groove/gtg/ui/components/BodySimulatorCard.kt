package app.groove.gtg.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.groove.gtg.model.BodyProfile
import app.groove.gtg.model.BodySimulation
import kotlin.math.roundToInt

@Composable
fun BodySimulatorCard(
    profile: BodyProfile,
    simulation: BodySimulation,
    selectedPreviewDays: Int,
    onSelectPreviewDays: (Int) -> Unit,
    onAdjustOffset: (delta: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val panelVariant = MaterialTheme.colorScheme.surfaceVariant

    val shoulder by animateFloatAsState(simulation.shoulderFactor, label = "shoulder")
    val arm by animateFloatAsState(simulation.armFactor, label = "arm")
    val chest by animateFloatAsState(simulation.chestFactor, label = "chest")
    val waist by animateFloatAsState(simulation.waistFactor, label = "waist")
    val leg by animateFloatAsState(simulation.legFactor, label = "leg")
    val coreDef by animateFloatAsState(simulation.coreDefinition, label = "coreDef")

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
                        text = "BODY EVOLUTION SIMULATOR",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = primary
                    )
                    Text(
                        text = "Stage ${simulation.stage}/10 · ${simulation.buildLabel}",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "BMI ${String.format("%.1f", simulation.bmi)}",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = primary
                    )
                }
            }

            // Timeline Forecast Selector
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(0 to "Now", 30 to "+30d", 90 to "+90d", 180 to "+180d").forEach { (days, lbl) ->
                    val selected = selectedPreviewDays == days
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectPreviewDays(days) },
                        label = { Text(lbl) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = primary
                        ),
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Stylized Athletic Silhouette Canvas
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(235.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                primary.copy(alpha = 0.08f),
                                panelVariant.copy(alpha = 0.45f),
                                secondary.copy(alpha = 0.08f)
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cx = size.width / 2f
                    val top = size.height * 0.09f
                    val h = size.height * 0.84f

                    val headR = h * 0.085f
                    val headCy = top + headR
                    val neckTop = headCy + headR * 0.9f
                    val shoulderY = neckTop + h * 0.055f
                    val chestY = shoulderY + h * 0.13f
                    val waistY = shoulderY + h * 0.28f
                    val hipY = shoulderY + h * 0.36f
                    val kneeY = hipY + h * 0.24f
                    val ankleY = hipY + h * 0.45f

                    val shHalf = h * 0.175f * shoulder
                    val chestHalf = h * 0.142f * chest
                    val waistHalf = h * 0.105f * waist
                    val hipHalf = h * 0.122f * (0.94f + (leg - 1f) * 0.5f)
                    val armW = h * 0.050f * arm
                    val thighW = h * 0.072f * leg
                    val calfW = h * 0.048f * leg

                    val bodyBrush = Brush.verticalGradient(
                        colors = listOf(
                            primary.copy(alpha = 0.55f + coreDef * 0.22f),
                            secondary.copy(alpha = 0.42f + coreDef * 0.25f)
                        )
                    )
                    val outlineColor = primary.copy(alpha = 0.9f)

                    // Subtle scanner aura behind figure
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(primary.copy(alpha = 0.18f), primary.copy(alpha = 0f)),
                            center = Offset(cx, chestY),
                            radius = h * 0.38f
                        ),
                        center = Offset(cx, chestY),
                        radius = h * 0.38f
                    )

                    // Head
                    drawCircle(
                        brush = bodyBrush,
                        radius = headR,
                        center = Offset(cx, headCy)
                    )
                    drawCircle(
                        color = outlineColor,
                        radius = headR,
                        center = Offset(cx, headCy),
                        style = Stroke(width = 1.6.dp.toPx())
                    )

                    // Neck
                    drawRoundRect(
                        brush = bodyBrush,
                        topLeft = Offset(cx - headR * 0.42f, neckTop - 2f),
                        size = Size(headR * 0.84f, shoulderY - neckTop + 6f),
                        cornerRadius = CornerRadius(6f, 6f)
                    )

                    // Torso V-taper polygon
                    val torso = Path().apply {
                        moveTo(cx - shHalf, shoulderY + 4f)
                        quadraticTo(cx, shoulderY - h * 0.032f, cx + shHalf, shoulderY + 4f)
                        lineTo(cx + chestHalf, chestY)
                        lineTo(cx + waistHalf, waistY)
                        lineTo(cx + hipHalf, hipY)
                        lineTo(cx - hipHalf, hipY)
                        lineTo(cx - waistHalf, waistY)
                        lineTo(cx - chestHalf, chestY)
                        close()
                    }
                    drawPath(torso, brush = bodyBrush)
                    drawPath(torso, color = outlineColor, style = Stroke(width = 1.8.dp.toPx()))

                    // Arms (left & right)
                    listOf(-1f, 1f).forEach { dir ->
                        val armTopX = cx + dir * (shHalf - armW * 0.12f)
                        val elbowX = cx + dir * (shHalf + h * 0.038f)
                        val wristX = cx + dir * (shHalf + h * 0.055f)
                        drawLine(
                            color = primary.copy(alpha = 0.78f),
                            start = Offset(armTopX, shoulderY + h * 0.035f),
                            end = Offset(elbowX, chestY + h * 0.09f),
                            strokeWidth = armW,
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = secondary.copy(alpha = 0.72f),
                            start = Offset(elbowX, chestY + h * 0.09f),
                            end = Offset(wristX, hipY + h * 0.03f),
                            strokeWidth = armW * 0.82f,
                            cap = StrokeCap.Round
                        )
                    }

                    // Legs (left & right)
                    listOf(-1f, 1f).forEach { dir ->
                        val hipX = cx + dir * (hipHalf * 0.56f)
                        val kneeX = cx + dir * (hipHalf * 0.64f)
                        val ankleX = cx + dir * (hipHalf * 0.68f)
                        drawLine(
                            color = primary.copy(alpha = 0.75f),
                            start = Offset(hipX, hipY),
                            end = Offset(kneeX, kneeY),
                            strokeWidth = thighW,
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = secondary.copy(alpha = 0.70f),
                            start = Offset(kneeX, kneeY),
                            end = Offset(ankleX, ankleY),
                            strokeWidth = calfW,
                            cap = StrokeCap.Round
                        )
                    }

                    // Chest pec definition lines
                    val pecAlpha = (0.20f + coreDef * 0.55f).coerceIn(0f, 0.8f)
                    drawLine(
                        color = outlineColor.copy(alpha = pecAlpha),
                        start = Offset(cx - chestHalf * 0.7f, chestY + 2f),
                        end = Offset(cx - 4f, chestY + 6f),
                        strokeWidth = 1.6.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = outlineColor.copy(alpha = pecAlpha),
                        start = Offset(cx + chestHalf * 0.7f, chestY + 2f),
                        end = Offset(cx + 4f, chestY + 6f),
                        strokeWidth = 1.6.dp.toPx(),
                        cap = StrokeCap.Round
                    )

                    // Core abs definition lines glow brighter as VIT/stage rises
                    val absAlpha = (coreDef * 0.72f).coerceIn(0f, 0.85f)
                    val abW = waistHalf * 0.55f
                    drawLine(
                        color = secondary.copy(alpha = absAlpha),
                        start = Offset(cx, chestY + 12f),
                        end = Offset(cx, hipY - 12f),
                        strokeWidth = 1.3.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    listOf(0.28f, 0.52f, 0.76f).forEach { f ->
                        val ay = chestY + 10f + (hipY - chestY - 22f) * f
                        drawLine(
                            color = secondary.copy(alpha = absAlpha),
                            start = Offset(cx - abW, ay),
                            end = Offset(cx + abW, ay),
                            strokeWidth = 1.2.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                }
            }

            // Manual [-] / [+] Body Match Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Match your actual build",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "${profile.weightKg.roundToInt()} kg · ${profile.heightCm.roundToInt()} cm · ${simulation.bmiLabel} (offset ${if (profile.visualBuildOffset > 0) "+${profile.visualBuildOffset}" else profile.visualBuildOffset})",
                        style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .clickable { onAdjustOffset(-1) },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Outlined.Remove, contentDescription = "Slimmer build", modifier = Modifier.size(18.dp))
                        }
                    }
                    Surface(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .clickable { onAdjustOffset(1) },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        border = BorderStroke(1.dp, primary.copy(alpha = 0.5f))
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Outlined.Add, contentDescription = "More athletic build", tint = primary, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}
