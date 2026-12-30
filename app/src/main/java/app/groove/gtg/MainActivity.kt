package app.groove.gtg

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import app.groove.gtg.model.HunterEngine
import app.groove.gtg.notifications.ReminderScheduler
import app.groove.gtg.ui.GtgViewModel
import app.groove.gtg.ui.screens.ExercisesScreen
import app.groove.gtg.ui.screens.HistoryScreen
import app.groove.gtg.ui.screens.SettingsScreen
import app.groove.gtg.ui.screens.TodayScreen
import app.groove.gtg.ui.theme.GrooveTheme
import kotlinx.coroutines.launch
import java.time.LocalDate

private enum class GrooveTab(val label: String, val icon: ImageVector) {
    QUEST("Quest", Icons.Outlined.CheckBox),
    WORKOUT("Workout", Icons.Outlined.FitnessCenter),
    STATS("Stats", Icons.Outlined.BarChart),
    SETTINGS("Settings", Icons.Outlined.Settings)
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
    val levelUpNotice by viewModel.levelUpNotice.collectAsState()
    val achievementNotice by viewModel.achievementNotice.collectAsState()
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

    val createCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            val ok = viewModel.exportCsvToUri(uri)
            scope.launch {
                snackbarHostState.showSnackbar(
                    if (ok) "CSV saved successfully!" else "Could not save CSV file"
                )
            }
        }
    }

    val backupJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            val ok = viewModel.backupJsonToUri(uri)
            scope.launch {
                snackbarHostState.showSnackbar(
                    if (ok) "JSON backup saved!" else "Could not create backup"
                )
            }
        }
    }

    val restoreJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val ok = viewModel.restoreJsonFromUri(uri)
            scope.launch {
                snackbarHostState.showSnackbar(
                    if (ok) "Backup restored successfully!" else "Invalid backup file"
                )
            }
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

    fun shareCsvFile() {
        val file = viewModel.prepareCsvFileForShare()
        if (file == null) {
            scope.launch { snackbarHostState.showSnackbar("Could not prepare CSV file") }
            return
        }
        runCatching {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/csv"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "Groove Daily Workout Logs")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Share CSV Logs"))
        }.onFailure {
            scope.launch { snackbarHostState.showSnackbar("No app available to share CSV") }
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
                                    message = "QUEST CLEARED! +${HunterEngine.XP_QUEST_CLEAR_BONUS} XP · Rate remaining below",
                                    duration = SnackbarDuration.Short
                                )
                            }
                        }
                    },
                    onUpdateProgress = { ex, value, isDone, feeling ->
                        val clearedNow = viewModel.updateQuestProgress(ex, value, isDone, feeling)
                        if (clearedNow) {
                            scope.launch {
                                snackbarHostState.showSnackbar(
                                    message = "QUEST CLEARED! +${HunterEngine.XP_QUEST_CLEAR_BONUS} XP",
                                    duration = SnackbarDuration.Short
                                )
                            }
                        } else if (feeling != null) {
                            scope.launch {
                                snackbarHostState.showSnackbar(
                                    message = "${ex.name} calibrated (${feeling.label}) for tomorrow"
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
                    onOpenReminderSettings = { currentTab = GrooveTab.SETTINGS },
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
                    onAdjustBodyOffset = viewModel::adjustBodyVisualOffset,
                    onLogTodayWeight = { w ->
                        viewModel.logTodayWeight(w)
                        scope.launch { snackbarHostState.showSnackbar("Weight logged: $w kg") }
                    },
                    modifier = contentModifier
                )

                GrooveTab.SETTINGS -> SettingsScreen(
                    state = state,
                    onUpdateBodyMetrics = viewModel::updateBodyMetrics,
                    onAdjustBodyOffset = viewModel::adjustBodyVisualOffset,
                    onSetProgressionSpeed = viewModel::setProgressionSpeed,
                    onSetReminderTime = { h, m ->
                        viewModel.setReminderTime(h, m)
                        scope.launch {
                            snackbarHostState.showSnackbar(
                                "Daily alarm updated to ${HunterEngine.formatReminderTime(h, m)}"
                            )
                        }
                    },
                    onToggleReminders = ::toggleReminders,
                    onToggleTheme = viewModel::toggleTheme,
                    onSetAutoSaveCsv = viewModel::setAutoSaveCsv,
                    onExportCsv = {
                        createCsvLauncher.launch("groove_logs_${LocalDate.now()}.csv")
                    },
                    onShareCsv = ::shareCsvFile,
                    onBackupJson = {
                        backupJsonLauncher.launch("groove_backup_${LocalDate.now()}.json")
                    },
                    onRestoreJson = {
                        restoreJsonLauncher.launch(arrayOf("application/json", "*/*"))
                    },
                    onResetProgress = {
                        viewModel.resetProgress()
                        scope.launch { snackbarHostState.showSnackbar("Progress reset") }
                    },
                    modifier = contentModifier
                )
            }
        }

        // Achievement Unlocked popup
        achievementNotice?.let { badge ->
            AlertDialog(
                onDismissRequest = viewModel::dismissAchievementNotice,
                title = {
                    Text(
                        text = "ACHIEVEMENT UNLOCKED!",
                        color = MaterialTheme.colorScheme.secondary,
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(badge.title, style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "${badge.subtitle} · Bonus +${badge.xpReward} XP awarded!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                confirmButton = {
                    Button(onClick = viewModel::dismissAchievementNotice) {
                        Text("Claim ✓")
                    }
                }
            )
        }

        // Level-Up Celebration popup (shows after achievement dialog closes if both happen)
        if (achievementNotice == null) {
            levelUpNotice?.let { notice ->
                AlertDialog(
                    onDismissRequest = viewModel::dismissLevelUpNotice,
                    title = {
                        Text(
                            text = "SYSTEM · LEVEL UP!",
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "You reached Level ${notice.newLevel} (${notice.rankLabel})",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "Title unlocked: ${notice.title}. Keep showing up at ${HunterEngine.formatReminderTime(state.reminderHour, state.reminderMinute)}.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    confirmButton = {
                        Button(onClick = viewModel::dismissLevelUpNotice) {
                            Text("Continue")
                        }
                    }
                )
            }
        }
    }
}
