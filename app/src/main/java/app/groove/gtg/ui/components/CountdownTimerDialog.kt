package app.groove.gtg.ui.components

import android.media.AudioManager
import android.media.ToneGenerator
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import app.groove.gtg.model.Exercise
import app.groove.gtg.model.HunterEngine
import app.groove.gtg.model.SessionFeeling
import app.groove.gtg.ui.WorkoutIcons
import kotlinx.coroutines.delay

@Composable
fun CountdownTimerDialog(
    exercise: Exercise,
    initialFeeling: SessionFeeling? = null,
    onDismiss: () -> Unit,
    onComplete: (secondsDone: Int, feeling: SessionFeeling?) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val view = LocalView.current

    // Keep screen awake for the entire time the timer dialog is open
    DisposableEffect(view) {
        val previous = view.keepScreenOn
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = previous }
    }

    var totalSeconds by remember(exercise.id, exercise.dailyTarget) {
        mutableIntStateOf(exercise.dailyTarget.coerceAtLeast(5))
    }
    var remainingSeconds by remember(exercise.id, exercise.dailyTarget) {
        mutableIntStateOf(exercise.dailyTarget.coerceAtLeast(5))
    }
    var usePrepCountdown by remember { mutableStateOf(true) }
    var prepSeconds by remember { mutableIntStateOf(0) }
    var isRunning by remember { mutableStateOf(false) }
    var isFinished by remember { mutableStateOf(false) }
    var halfwayAnnounced by remember { mutableStateOf(false) }
    var selectedFeeling by remember(exercise.id, initialFeeling) { mutableStateOf(initialFeeling) }

    fun playTone(toneType: Int, durationMs: Int) {
        runCatching {
            val tone = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 85)
            tone.startTone(toneType, durationMs)
        }
    }

    LaunchedEffect(isRunning, prepSeconds, remainingSeconds) {
        if (!isRunning) return@LaunchedEffect

        if (prepSeconds > 0) {
            playTone(ToneGenerator.TONE_PROP_BEEP, 120)
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            delay(1_000L)
            prepSeconds -= 1
            if (prepSeconds == 0) {
                playTone(ToneGenerator.TONE_PROP_BEEP2, 180)
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            }
            return@LaunchedEffect
        }

        if (remainingSeconds > 0) {
            delay(1_000L)
            remainingSeconds -= 1

            val halfwayMark = totalSeconds / 2
            if (!halfwayAnnounced && totalSeconds >= 20 && remainingSeconds == halfwayMark) {
                halfwayAnnounced = true
                playTone(ToneGenerator.TONE_PROP_BEEP2, 180)
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }

            if (remainingSeconds == 0) {
                isRunning = false
                isFinished = true
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                playTone(ToneGenerator.TONE_PROP_ACK, 340)
            }
        }
    }

    val isPrep = isRunning && prepSeconds > 0
    val progress = if (isPrep) {
        prepSeconds / 3f
    } else if (totalSeconds > 0) {
        remainingSeconds.toFloat() / totalSeconds.toFloat()
    } else 0f
    val animatedProgress by animateFloatAsState(targetValue = progress, label = "holdProgress")
    val ringColor = when {
        isFinished -> MaterialTheme.colorScheme.secondary
        isPrep -> MaterialTheme.colorScheme.tertiary
        else -> MaterialTheme.colorScheme.primary
    }
    val trackColor = MaterialTheme.colorScheme.surfaceVariant

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            painter = painterResource(WorkoutIcons.resFor(exercise.iconKey)),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(26.dp)
                        )
                        Column {
                            Text(exercise.name, style = MaterialTheme.typography.headlineMedium)
                            Text(
                                text = "Screen stays awake · Target ${HunterEngine.formatTarget(totalSeconds, exercise.unit)}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // 3-2-1 prep toggle chip before starting
                if (!isRunning && remainingSeconds == totalSeconds && !isFinished) {
                    FilterChip(
                        selected = usePrepCountdown,
                        onClick = { usePrepCountdown = !usePrepCountdown },
                        label = { Text(if (usePrepCountdown) "3-2-1 Prep: On" else "3-2-1 Prep: Off") }
                    )
                }

                Box(
                    modifier = Modifier.size(200.dp),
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
                                isFinished -> "HOLD COMPLETE"
                                isPrep -> "GET READY"
                                isRunning && halfwayAnnounced -> "HALFWAY PASSED!"
                                isRunning -> "HOLDING"
                                else -> "READY"
                            },
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = ringColor
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (isPrep) "$prepSeconds" else HunterEngine.formatTimer(remainingSeconds),
                            style = MaterialTheme.typography.displaySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                // Per-exercise feeling picker right when finished (or ready to claim early)
                if (isFinished || (!isRunning && remainingSeconds < totalSeconds)) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "How did ${exercise.name} feel? (auto-tunes tomorrow)",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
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
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(bg)
                                        .clickable { selectedFeeling = feeling }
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

                // Controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            isRunning = false
                            isFinished = false
                            prepSeconds = 0
                            halfwayAnnounced = false
                            remainingSeconds = totalSeconds
                        },
                        modifier = Modifier.weight(1f).height(48.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Outlined.Refresh, contentDescription = "Reset", modifier = Modifier.size(18.dp))
                    }
                    Button(
                        onClick = {
                            if (isFinished) {
                                onComplete(totalSeconds, selectedFeeling)
                            } else {
                                if (!isRunning && remainingSeconds == totalSeconds && usePrepCountdown && prepSeconds == 0) {
                                    prepSeconds = 3
                                }
                                isRunning = !isRunning
                            }
                        },
                        modifier = Modifier.weight(2f).height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isFinished) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
                        )
                    ) {
                        if (isFinished) {
                            Text("Claim Quest ✓", fontWeight = FontWeight.Bold)
                        } else {
                            Icon(
                                imageVector = if (isRunning) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.size(6.dp))
                            Text(if (isRunning) "Pause" else "Start")
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = {
                            totalSeconds += 5
                            remainingSeconds += 5
                            isFinished = false
                        }
                    ) {
                        Text("+5 sec")
                    }
                    if (!isFinished && remainingSeconds < totalSeconds) {
                        TextButton(
                            onClick = {
                                val elapsed = (totalSeconds - remainingSeconds).coerceAtLeast(1)
                                onComplete(elapsed, selectedFeeling)
                            }
                        ) {
                            Text("Finish early")
                        }
                    }
                    TextButton(onClick = onDismiss) {
                        Text("Close")
                    }
                }
            }
        }
    }
}
