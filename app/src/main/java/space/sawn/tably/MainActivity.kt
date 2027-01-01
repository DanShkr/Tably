package space.sawn.tably

import android.Manifest
import android.app.AlarmManager
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import space.sawn.tably.ui.AppIcon
import space.sawn.tably.ui.LucideIcon
import space.sawn.tably.ui.MedicationEditorScreen
import space.sawn.tably.ui.MedicationsScreen
import space.sawn.tably.ui.ReminderViewModel
import space.sawn.tably.ui.ReminderViewModelFactory
import space.sawn.tably.ui.SettingsScreen
import space.sawn.tably.ui.TodayScreen
import space.sawn.tably.ui.theme.ReminderTheme

class MainActivity : ComponentActivity() {
    private val viewModel: ReminderViewModel by viewModels {
        ReminderViewModelFactory((application as ReminderApplication).repository)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            ReminderTheme(themePreference = state.themePreference) {
                ReminderApp(viewModel)
            }
        }
    }
}

@Composable
private fun ReminderApp(viewModel: ReminderViewModel) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var selectedTab by rememberSaveable { mutableStateOf("today") }
    var editingId by remember { mutableStateOf<Long?>(null) }
    var notificationsGranted by remember { mutableStateOf(context.notificationsGranted()) }
    var exactAlarmsGranted by remember { mutableStateOf(context.exactAlarmsGranted()) }
    val notificationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { notificationsGranted = it }

    fun refreshPermissions() {
        notificationsGranted = context.notificationsGranted()
        exactAlarmsGranted = context.exactAlarmsGranted()
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { refreshPermissions() }
    LaunchedEffect(Unit) { viewModel.rescheduleAll() }

    val openNotificationSettings = {
        context.startActivity(
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName),
        )
    }
    val requestNotifications = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            openNotificationSettings()
        }
    }
    val requestExactAlarms = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.startActivity(
                Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${context.packageName}")),
            )
        }
        Unit
    }

    BackHandler(enabled = editingId != null) { editingId = null }

    if (editingId == null) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Scaffold(
                bottomBar = {
                    NavigationBar {
                        NavigationBarItem(
                            selected = selectedTab == "today",
                            onClick = { selectedTab = "today" },
                            icon = { LucideIcon(AppIcon.CALENDAR, modifier = Modifier.size(24.dp), contentDescription = null) },
                            label = { Text(stringResource(R.string.today)) },
                        )
                        NavigationBarItem(
                            selected = selectedTab == "medications",
                            onClick = { selectedTab = "medications" },
                            icon = { LucideIcon(AppIcon.MEDICATION, modifier = Modifier.size(24.dp), contentDescription = null) },
                            label = { Text(stringResource(R.string.medications)) },
                        )
                        NavigationBarItem(
                            selected = selectedTab == "settings",
                            onClick = { selectedTab = "settings" },
                            icon = { LucideIcon(AppIcon.SETTINGS, modifier = Modifier.size(24.dp), contentDescription = null) },
                            label = { Text(stringResource(R.string.settings)) },
                        )
                    }
                },
            ) { padding ->
                androidx.compose.foundation.layout.Box(modifier = Modifier.padding(padding)) {
                    when (selectedTab) {
                        "today" -> TodayScreen(
                            state = state,
                            notificationsGranted = notificationsGranted,
                            onAdd = { editingId = 0L },
                            onMarkDose = viewModel::markDose,
                            onUndo = viewModel::undoDose,
                            onEnableNotifications = requestNotifications,
                        )
                        "medications" -> MedicationsScreen(
                            state = state,
                            onAdd = { editingId = 0L },
                            onEdit = { editingId = it },
                            onEnabled = viewModel::setEnabled,
                        )
                        "settings" -> SettingsScreen(
                            showMedicationNames = state.showMedicationNames,
                            themePreference = state.themePreference,
                            onThemePreference = viewModel::setThemePreference,
                            notificationsGranted = notificationsGranted,
                            exactAlarmsGranted = exactAlarmsGranted,
                            showCompanion = state.showCompanion,
                            onShowMedicationNames = viewModel::setShowMedicationNames,
                            onShowCompanion = viewModel::setShowCompanion,
                            onNotificationsChanged = { enabled ->
                                if (enabled) requestNotifications() else openNotificationSettings()
                            },
                            onPreciseAlarmsChanged = { requestExactAlarms() },
                        )
                    }
                }
            }
        }
    } else {
        editingId?.let { id ->
            val existing = state.medications.firstOrNull { it.id == id }
            if (id == 0L || existing != null) {
                MedicationEditorScreen(
                    existing = existing,
                    onDismiss = { editingId = null },
                    onSave = { name, dose, times, schedule, options ->
                        val localizedName = name.ifBlank { context.getString(R.string.default_medication_name) }
                        viewModel.saveMedication(id, localizedName, dose, times, schedule, options)
                    },
                    onDelete = { existing?.let(viewModel::delete) },
                )
            }
        }
    }
}

private fun android.content.Context.notificationsGranted(): Boolean =
    Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || ContextCompat.checkSelfPermission(
        this,
        Manifest.permission.POST_NOTIFICATIONS,
    ) == PackageManager.PERMISSION_GRANTED

private fun android.content.Context.exactAlarmsGranted(): Boolean =
    Build.VERSION.SDK_INT < Build.VERSION_CODES.S || getSystemService(AlarmManager::class.java).canScheduleExactAlarms()
