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
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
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
import app.groove.gtg.model.GtgCalculator
import app.groove.gtg.notifications.ReminderScheduler
import app.groove.gtg.ui.GtgViewModel
import app.groove.gtg.ui.screens.ExercisesScreen
import app.groove.gtg.ui.screens.HistoryScreen
import app.groove.gtg.ui.screens.TodayScreen
import app.groove.gtg.ui.theme.GrooveTheme
import kotlinx.coroutines.launch

private enum class GrooveTab(val label: String, val icon: ImageVector) {
    TODAY("Today", Icons.Outlined.Timer),
    EXERCISES("Exercises", Icons.Outlined.FitnessCenter),
    HISTORY("Analytics", Icons.Outlined.BarChart)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        ReminderScheduler.ensureChannel(this)

        setContent {
            GrooveTheme {
                GrooveApp()
            }
        }
    }
}

@Composable
private fun GrooveApp(viewModel: GtgViewModel = viewModel()) {
    val state by viewModel.state.collectAsState()
    val nowMillis by viewModel.nowMillis.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    var currentTab by remember { mutableStateOf(GrooveTab.TODAY) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.setRemindersEnabled(granted)
        scope.launch {
            snackbarHostState.showSnackbar(
                if (granted) "Rest reminders enabled" else "Notification permission denied"
            )
        }
    }

    fun requestOrToggleReminders(enable: Boolean) {
        if (!enable) {
            viewModel.setRemindersEnabled(false)
            scope.launch { snackbarHostState.showSnackbar("Rest reminders paused") }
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
        scope.launch { snackbarHostState.showSnackbar("Rest reminders enabled") }
    }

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
            GrooveTab.TODAY -> TodayScreen(
                data = state,
                nowMillis = nowMillis,
                onSelectExercise = viewModel::selectExercise,
                onLogSet = { exercise, reps, freshness ->
                    val entry = viewModel.logSet(exercise.id, reps, freshness)
                    if (entry != null) {
                        val rest = GtgCalculator.effectiveRestMinutes(exercise, entry)
                        scope.launch {
                            val result = snackbarHostState.showSnackbar(
                                message = "Logged $reps ${exercise.name.lowercase()} · rest ${rest}m",
                                actionLabel = "Undo",
                                duration = SnackbarDuration.Short
                            )
                            if (result == SnackbarResult.ActionPerformed) {
                                viewModel.deleteSet(entry.id)
                            }
                        }
                    }
                },
                onDeleteSet = viewModel::deleteSet,
                onToggleReminders = ::requestOrToggleReminders,
                onGoToExercises = { currentTab = GrooveTab.EXERCISES },
                modifier = contentModifier
            )

            GrooveTab.EXERCISES -> ExercisesScreen(
                data = state,
                onAddExercise = viewModel::addExercise,
                onUpdateExercise = viewModel::updateExercise,
                onLogRetest = { id, newMax ->
                    viewModel.logRetest(id, newMax)
                    scope.launch {
                        snackbarHostState.showSnackbar("Max updated to $newMax reps!")
                    }
                },
                onDeleteExercise = viewModel::deleteExercise,
                modifier = contentModifier
            )

            GrooveTab.HISTORY -> HistoryScreen(
                data = state,
                modifier = contentModifier
            )
        }
    }
}
