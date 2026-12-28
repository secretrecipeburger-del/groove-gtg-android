package app.groove.gtg

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import app.groove.gtg.model.HunterEngine
import app.groove.gtg.notifications.ReminderScheduler
import app.groove.gtg.ui.GtgViewModel
import app.groove.gtg.ui.screens.ExercisesScreen
import app.groove.gtg.ui.screens.HistoryScreen
import app.groove.gtg.ui.screens.TodayScreen
import app.groove.gtg.ui.theme.GrooveTheme
import kotlinx.coroutines.launch

private enum class GrooveTab(val label: String, val icon: ImageVector) {
    QUEST("Quest", Icons.Outlined.CheckBox),
    WORKOUT("Workout", Icons.Outlined.Tune),
    STATS("Stats", Icons.Outlined.BarChart)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        ReminderScheduler.ensureChannel(this)

        setContent {
            GrooveApp()
        }
    }
}

@Composable
private fun GrooveApp(viewModel: GtgViewModel = viewModel()) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    var currentTab by remember { mutableStateOf(GrooveTab.QUEST) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.setRemindersEnabled(granted)
        scope.launch {
            snackbarHostState.showSnackbar(
                if (granted) {
                    "Daily alarm set for ${HunterEngine.formatReminderTime(state.reminderHour, state.reminderMinute)}"
                } else {
                    "Notification permission denied"
                }
            )
        }
    }

    fun toggleReminders(enable: Boolean) {
        if (!enable) {
            viewModel.setRemindersEnabled(false)
            scope.launch { snackbarHostState.showSnackbar("Daily alarm paused") }
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                return
            }
        }
        viewModel.setRemindersEnabled(true)
        scope.launch {
            snackbarHostState.showSnackbar(
                "Daily alarm enabled for ${HunterEngine.formatReminderTime(state.reminderHour, state.reminderMinute)}"
            )
        }
    }

    GrooveTheme(darkTheme = state.darkTheme) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                NavigationBar {
                    GrooveTab.entries.forEach { tab ->
                        NavigationBarItem(
                            selected = currentTab == tab,
                            onClick = { currentTab = tab },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label) }
                        )
                    }
                }
            }
        ) { innerPadding ->
            val contentModifier = Modifier.padding(innerPadding)
            when (currentTab) {
                GrooveTab.QUEST -> TodayScreen(
                    state = state,
                    onToggleExercise = { ex ->
                        val clearedNow = viewModel.toggleQuestItem(ex)
                        if (clearedNow) {
                            scope.launch {
                                snackbarHostState.showSnackbar(
                                    message = "QUEST CLEARED! +${HunterEngine.XP_QUEST_CLEAR_BONUS} XP · Rate today below",
                                    duration = SnackbarDuration.Short
                                )
                            }
                        }
                    },
                    onUpdateProgress = { ex, value, isDone ->
                        val clearedNow = viewModel.updateQuestProgress(ex, value, isDone)
                        if (clearedNow) {
                            scope.launch {
                                snackbarHostState.showSnackbar(
                                    message = "QUEST CLEARED! +${HunterEngine.XP_QUEST_CLEAR_BONUS} XP · Rate today below",
                                    duration = SnackbarDuration.Short
                                )
                            }
                        }
                    },
                    onSubmitFeeling = { feeling ->
                        val (_, bonusXp) = viewModel.submitDailyFeedback(feeling)
                        if (bonusXp > 0) {
                            scope.launch {
                                snackbarHostState.showSnackbar(
                                    "Tomorrow calibrated (${feeling.label}) · +$bonusXp XP"
                                )
                            }
                        }
                    },
                    onToggleTheme = viewModel::toggleTheme,
                    onOpenReminderSettings = { currentTab = GrooveTab.WORKOUT },
                    modifier = contentModifier
                )

                GrooveTab.WORKOUT -> ExercisesScreen(
                    state = state,
                    onAddExercise = viewModel::addExercise,
                    onUpdateExercise = viewModel::updateExercise,
                    onDeleteExercise = viewModel::deleteExercise,
                    onSetReminderTime = { h, m ->
                        viewModel.setReminderTime(h, m)
                        scope.launch {
                            snackbarHostState.showSnackbar(
                                "Daily alarm updated to ${HunterEngine.formatReminderTime(h, m)}"
                            )
                        }
                    },
                    onToggleReminders = ::toggleReminders,
                    modifier = contentModifier
                )

                GrooveTab.STATS -> HistoryScreen(
                    state = state,
                    modifier = contentModifier
                )
            }
        }
    }
}
