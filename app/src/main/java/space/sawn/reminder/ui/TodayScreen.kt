package space.sawn.reminder.ui

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import space.sawn.reminder.R
import space.sawn.reminder.data.DoseStatus
import space.sawn.reminder.data.TodayDose

@Composable
fun TodayScreen(
    state: ReminderUiState,
    notificationsGranted: Boolean,
    onAdd: () -> Unit,
    onMarkDose: (TodayDose, DoseStatus) -> Unit,
    onEnableNotifications: () -> Unit,
) {
    val nextDose = state.doses.firstOrNull { it.status == null }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Spacer(Modifier.height(12.dp))
            Text(stringResource(R.string.today), style = MaterialTheme.typography.headlineLarge)
            Text(
                LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.getDefault())),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        if (state.loaded && state.medications.isNotEmpty() && !notificationsGranted) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        LucideIcon(AppIcon.BELL, contentDescription = null)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(stringResource(R.string.reminders_off), style = MaterialTheme.typography.titleSmall)
                            Text(stringResource(R.string.reminders_off_description), style = MaterialTheme.typography.bodySmall)
                        }
                        TextButton(onClick = onEnableNotifications) { Text(stringResource(R.string.enable)) }
                    }
                }
            }
        }

        if (state.loaded && state.medications.isEmpty()) {
            item {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(top = if (state.showCompanion) 24.dp else 64.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    if (state.showCompanion) {
                        TablyCompanion(resting = false, modifier = Modifier.size(160.dp))
                    } else {
                        Box(
                            modifier = Modifier.size(88.dp).background(
                                MaterialTheme.colorScheme.primaryContainer,
                                CircleShape,
                            ),
                            contentAlignment = Alignment.Center,
                        ) {
                            LucideIcon(
                                AppIcon.CHECK,
                                contentDescription = null,
                                modifier = Modifier.size(40.dp),
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                    Spacer(Modifier.height(24.dp))
                    Text(
                        stringResource(if (state.showCompanion) R.string.companion_greeting else R.string.empty_title),
                        style = MaterialTheme.typography.headlineSmall,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        stringResource(if (state.showCompanion) R.string.companion_empty_description else R.string.empty_description),
                        modifier = Modifier.padding(horizontal = 24.dp),
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(24.dp))
                    Button(onClick = onAdd, modifier = Modifier.height(52.dp)) {
                        LucideIcon(AppIcon.PLUS, contentDescription = null)
                        Spacer(Modifier.size(8.dp))
                        Text(stringResource(R.string.add_medication))
                    }
                }
            }
        } else if (state.doses.isNotEmpty()) {
            item {
                Crossfade(targetState = nextDose, label = "dose_summary") { dose ->
                    if (dose == null) {
                        AllDoneCard(
                            taken = state.doses.count { it.status == DoseStatus.TAKEN },
                            total = state.doses.size,
                            showCompanion = state.showCompanion,
                        )
                    } else {
                        NextDoseCard(dose, state, onMarkDose)
                    }
                }
            }
            if (state.doses.size > 1) {
                item {
                    Text(
                        stringResource(R.string.todays_schedule),
                        modifier = Modifier.padding(top = 8.dp),
                        style = MaterialTheme.typography.titleLarge,
                    )
                }
                items(state.doses, key = { "${it.medication.id}:${it.scheduledFor.toInstant()}" }) { dose ->
                    DoseRow(dose = dose, onTaken = { onMarkDose(dose, DoseStatus.TAKEN) })
                }
            }
        }
    }
}

@Composable
private fun NextDoseCard(
    dose: TodayDose,
    state: ReminderUiState,
    onMarkDose: (TodayDose, DoseStatus) -> Unit,
) {
    val overdue = dose.scheduledFor.toInstant().isBefore(state.now)
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        shape = MaterialTheme.shapes.extraLarge,
    ) {
        Column(modifier = Modifier.padding(24.dp)) {
            Text(
                stringResource(if (overdue) R.string.dose_due else R.string.next_dose),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            if (dose.medication.photoPath != null) {
                Spacer(Modifier.height(16.dp))
                MedicationPhoto(
                    photoPath = dose.medication.photoPath,
                    contentDescription = stringResource(R.string.package_photo),
                    modifier = Modifier.fillMaxWidth().height(160.dp),
                )
            }
            Spacer(Modifier.height(16.dp))
            Text(
                dose.scheduledFor.format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT)),
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(4.dp))
            Text(dose.medication.name, style = MaterialTheme.typography.titleLarge)
            if (dose.medication.dose.isNotBlank()) {
                Text(
                    dose.medication.dose,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            dose.medication.pillCount?.let { count ->
                Text(
                    pluralStringResource(R.plurals.pills_left, count, count),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Spacer(Modifier.height(24.dp))
            Button(onClick = { onMarkDose(dose, DoseStatus.TAKEN) }, modifier = Modifier.fillMaxWidth().height(54.dp)) {
                LucideIcon(AppIcon.CHECK, contentDescription = null)
                Spacer(Modifier.size(8.dp))
                Text(stringResource(R.string.taken))
            }
            TextButton(onClick = { onMarkDose(dose, DoseStatus.SKIPPED) }, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.skip_this_dose))
            }
        }
    }
}

@Composable
private fun AllDoneCard(taken: Int, total: Int, showCompanion: Boolean) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        shape = MaterialTheme.shapes.extraLarge,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (showCompanion) {
                TablyCompanion(resting = true, modifier = Modifier.size(120.dp))
            } else {
                Box(
                    modifier = Modifier.size(64.dp).background(MaterialTheme.colorScheme.primary, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    LucideIcon(
                        AppIcon.CHECK,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(32.dp),
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            Text(stringResource(R.string.all_done), style = MaterialTheme.typography.headlineSmall)
            Text(
                pluralStringResource(R.plurals.doses_taken, total, taken, total),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}

@Composable
private fun DoseRow(dose: TodayDose, onTaken: () -> Unit) {
    Surface(color = MaterialTheme.colorScheme.surface, shape = MaterialTheme.shapes.medium) {
        Row(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    dose.scheduledFor.format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT)),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    dose.medication.name,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            when (dose.status) {
                DoseStatus.TAKEN -> Text(stringResource(R.string.taken), color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
                DoseStatus.SKIPPED -> Text(stringResource(R.string.skipped), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelLarge)
                null -> IconButton(onClick = onTaken) {
                    LucideIcon(AppIcon.CHECK, contentDescription = stringResource(R.string.mark_as_taken, dose.medication.name))
                }
            }
        }
    }
}
