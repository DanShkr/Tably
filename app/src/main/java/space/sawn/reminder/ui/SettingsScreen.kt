package space.sawn.reminder.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import space.sawn.reminder.R
import space.sawn.reminder.data.ThemePreference

@Composable
fun SettingsScreen(
    showMedicationNames: Boolean,
    themePreference: ThemePreference,
    notificationsGranted: Boolean,
    exactAlarmsGranted: Boolean,
    showCompanion: Boolean,
    onShowMedicationNames: (Boolean) -> Unit,
    onShowCompanion: (Boolean) -> Unit,
    onThemePreference: (ThemePreference) -> Unit,
    onNotificationsChanged: (Boolean) -> Unit,
    onPreciseAlarmsChanged: (Boolean) -> Unit,
) {
    var showThemeDialog by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(24.dp),
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp),
    ) {
        item {
            Spacer(Modifier.height(12.dp))
            Text(stringResource(R.string.settings), style = MaterialTheme.typography.headlineLarge)
            Spacer(Modifier.height(12.dp))
        }
        item {
            SettingRow(
                icon = AppIcon.APPEARANCE,
                title = stringResource(R.string.appearance),
                description = themeLabel(themePreference),
                onClick = { showThemeDialog = true },
                action = { LucideIcon(AppIcon.CHEVRON_DOWN, contentDescription = null) },
            )
        }
        item {
            SettingRow(
                icon = AppIcon.MEDICATION,
                title = stringResource(R.string.tably_companion),
                description = stringResource(R.string.tably_companion_description),
                action = { Switch(checked = showCompanion, onCheckedChange = onShowCompanion) },
            )
        }
        item {
            SettingRow(
                icon = AppIcon.BELL,
                title = stringResource(R.string.notifications),
                description = stringResource(if (notificationsGranted) R.string.allowed else R.string.notifications_required),
                action = { Switch(checked = notificationsGranted, onCheckedChange = onNotificationsChanged) },
            )
        }
        item {
            SettingRow(
                icon = AppIcon.CLOCK,
                title = stringResource(R.string.precise_reminders),
                description = stringResource(if (exactAlarmsGranted) R.string.enabled else R.string.precise_reminders_description),
                action = { Switch(checked = exactAlarmsGranted, onCheckedChange = onPreciseAlarmsChanged) },
            )
        }
        item {
            SettingRow(
                icon = AppIcon.LOCK,
                title = stringResource(R.string.show_names),
                description = stringResource(R.string.show_names_description),
                action = { Switch(checked = showMedicationNames, onCheckedChange = onShowMedicationNames) },
            )
        }
        item {
            TextButton(onClick = { showPrivacyDialog = true }, modifier = Modifier.fillMaxWidth()) {
                LucideIcon(AppIcon.LOCK, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.private_by_design), style = MaterialTheme.typography.bodySmall)
            }
        }
    }

    if (showThemeDialog) {
        AlertDialog(
            onDismissRequest = { showThemeDialog = false },
            title = { Text(stringResource(R.string.appearance)) },
            text = {
                Column {
                    ThemePreference.entries.forEach { theme ->
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable {
                                onThemePreference(theme)
                                showThemeDialog = false
                            }.padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(
                                selected = theme == themePreference,
                                onClick = {
                                    onThemePreference(theme)
                                    showThemeDialog = false
                                },
                            )
                            Text(themeLabel(theme), style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showThemeDialog = false }) { Text(stringResource(R.string.close)) }
            },
        )
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            title = { Text(stringResource(R.string.private_by_design)) },
            text = { Text(stringResource(R.string.private_description)) },
            confirmButton = {
                TextButton(onClick = { showPrivacyDialog = false }) { Text(stringResource(R.string.close)) }
            },
        )
    }
}

@Composable
private fun SettingRow(
    icon: AppIcon,
    title: String,
    description: String,
    onClick: (() -> Unit)? = null,
    action: @Composable () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth().then(
            if (onClick == null) Modifier else Modifier.clickable { onClick() },
        ),
    ) {
        Row(modifier = Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
            LucideIcon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Column(modifier = Modifier.weight(1f).padding(horizontal = 16.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(
                    description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            action()
        }
    }
}

@Composable
private fun themeLabel(theme: ThemePreference): String = when (theme) {
    ThemePreference.SYSTEM -> stringResource(R.string.theme_system)
    ThemePreference.LIGHT -> stringResource(R.string.theme_light)
    ThemePreference.DARK -> stringResource(R.string.theme_dark)
}
