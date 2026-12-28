package app.groove.gtg.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun QuestBurstOverlay(
    triggerKey: Int,
    modifier: Modifier = Modifier
) {
    if (triggerKey == 0) return
    val progress = remember(triggerKey) { Animatable(0f) }
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary

    LaunchedEffect(triggerKey) {
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 900, easing = FastOutSlowInEasing)
        )
    }

    val p = progress.value
    if (p <= 0f || p >= 1f) return

    Canvas(modifier = modifier.fillMaxSize()) {
        val cx = size.width / 2f
        val cy = size.height * 0.34f
        val maxR = size.minDimension * 0.48f
        val count = 24
        val alpha = (1f - p).coerceIn(0f, 1f)

        for (i in 0 until count) {
            val angle = (2.0 * PI / count) * i + (i % 3) * 0.08
            val speed = 0.65f + (i % 4) * 0.14f
            val r = maxR * p * speed
            val x = cx + (r * cos(angle)).toFloat()
            val y = cy + (r * sin(angle)).toFloat() - (1f - p) * 20f
            val color = when (i % 3) {
                0 -> primary
                1 -> secondary
                else -> tertiary
            }
            drawCircle(
                color = color.copy(alpha = alpha),
                radius = (5f - p * 3f).coerceAtLeast(1.5f).dp.toPx(),
                center = Offset(x, y)
            )
        }
    }
}
