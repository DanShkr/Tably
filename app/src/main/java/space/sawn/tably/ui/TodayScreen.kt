package space.sawn.tably.ui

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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import space.sawn.tably.R
import space.sawn.tably.data.DoseRecordEntity
import space.sawn.tably.data.DoseStatus
import space.sawn.tably.data.MedicationEntity
import space.sawn.tably.data.TodayDose
import space.sawn.tably.data.doseNote
import space.sawn.tably.data.hasEnded

@Composable
fun TodayScreen(
    state: ReminderUiState,
    notificationsGranted: Boolean,
    onAdd: () -> Unit,
    onMarkDose: (TodayDose, DoseStatus) -> Unit,
    onUndo: (DoseRecordEntity) -> Unit,
    onEnableNotifications: () -> Unit,
) {
    val today = state.now.atZone(ZoneId.systemDefault()).toLocalDate()
    val pending = state.doses.filter { it.status == null }
    val taken = state.doses.filter { it.status == DoseStatus.TAKEN }.sortedByDescending { it.record?.completedAt }
    val skipped = state.doses.filter { it.status == DoseStatus.SKIPPED }
    val nextDose = pending.firstOrNull()
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Spacer(Modifier.height(12.dp))
            Text(stringResource(R.string.today), style = MaterialTheme.typography.headlineLarge)
            Text(
                today.format(DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.getDefault())),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        if (state.loaded && !notificationsGranted && state.medications.any { it.enabled && !it.hasEnded(today) }) {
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
                            taken = taken.size,
                            total = state.doses.size,
                            showCompanion = state.showCompanion,
                        )
                    } else {
                        NextDoseCard(dose, state, onMarkDose)
                    }
                }
            }
            if (pending.size > 1) {
                item { SectionTitle(stringResource(R.string.todays_schedule)) }
                items(pending.drop(1), key = { "${it.medication.id}:${it.scheduledFor.toInstant()}" }) { dose ->
                    DoseRow(dose) {
                        IconButton(onClick = { onMarkDose(dose, DoseStatus.TAKEN) }) {
                            LucideIcon(AppIcon.CHECK, contentDescription = stringResource(R.string.mark_as_taken, dose.medication.name))
                        }
                    }
                }
            }
            if (taken.isNotEmpty()) {
                item { SectionTitle(stringResource(R.string.taken_today)) }
                items(taken, key = { requireNotNull(it.record).id }) { dose ->
                    LoggedDoseRow(dose, onUndo)
                }
            }
            if (skipped.isNotEmpty()) {
                item { SectionTitle(stringResource(R.string.skipped)) }
                items(skipped, key = { requireNotNull(it.record).id }) { dose ->
                    LoggedDoseRow(dose, onUndo)
                }
            }
        } else if (state.loaded) {
            item {
                Text(
                    stringResource(R.string.nothing_scheduled),
                    modifier = Modifier.padding(top = 24.dp),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun SectionTitle(title: String) {
    Text(title, modifier = Modifier.padding(top = 8.dp), style = MaterialTheme.typography.titleLarge)
}

@Composable
private fun NextDoseCard(
    dose: TodayDose,
    state: ReminderUiState,
    onMarkDose: (TodayDose, DoseStatus) -> Unit,
) {
    val overdue = dose.scheduledFor.toInstant().isBefore(state.now)
    val colors = MaterialTheme.colorScheme
    Card(
        colors = CardDefaults.cardColors(containerColor = colors.surface),
        shape = MaterialTheme.shapes.extraLarge,
    ) {
        val inset = if (LocalConfiguration.current.screenWidthDp < 350) 16.dp else 20.dp
        Column(modifier = Modifier.padding(horizontal = inset).padding(top = 20.dp, bottom = 12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    stringResource(if (overdue) R.string.dose_due else R.string.next_dose),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.primary,
                )
                LucideIcon(AppIcon.CLOCK, contentDescription = null, modifier = Modifier.size(16.dp), tint = colors.primary)
                Text(
                    dose.scheduledFor.format(reminderTimeFormatter()),
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.primary,
                )
            }
            if (dose.medication.photoPath != null) {
                Spacer(Modifier.height(16.dp))
                MedicationPhoto(
                    photoPath = dose.medication.photoPath,
                    contentDescription = stringResource(R.string.package_photo),
                    modifier = Modifier.fillMaxWidth().height(160.dp),
                )
            }
            Spacer(Modifier.height(20.dp))
            NextDoseDetails(dose.medication)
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
private fun NextDoseDetails(medication: MedicationEntity) {
    val stock = medication.pillCount
    val pills = medication.pillsPerDose
    val headline = MaterialTheme.typography.headlineSmall.copy(fontSize = 26.sp, letterSpacing = (-0.5).sp)
    val amount = if (stock == null) medication.dose else pluralStringResource(R.plurals.pills, pills, pills)
    if (amount.isNotBlank()) {
        Text(
            amount,
            style = headline,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
        )
    }
    Text(
        if (stock == null) medication.name else stringResource(R.string.dose_of_medication, medication.name),
        style = headline,
    )
    if (stock != null) {
        val note = medication.dose.doseNote(pills)
        if (note.isNotBlank()) {
            Text(note, modifier = Modifier.padding(top = 4.dp), style = MaterialTheme.typography.bodyLarge)
        }
        Text(
            pluralStringResource(R.plurals.pills_left, stock, stock),
            modifier = Modifier.padding(top = 8.dp),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun AllDoneCard(taken: Int, total: Int, showCompanion: Boolean) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        shape = MaterialTheme.shapes.extraLarge,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 28.dp, horizontal = 20.dp),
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
            Text(
                stringResource(R.string.all_done),
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center,
            )
            Text(
                pluralStringResource(R.plurals.doses_taken, total, taken, total),
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}

@Composable
private fun LoggedDoseRow(dose: TodayDose, onUndo: (DoseRecordEntity) -> Unit) {
    val record = requireNotNull(dose.record)
    DoseRow(dose) {
        TextButton(onClick = { onUndo(record) }) { Text(stringResource(R.string.undo)) }
    }
}

@Composable
private fun DoseRow(dose: TodayDose, action: @Composable () -> Unit) {
    val formatter = reminderTimeFormatter()
    val loggedAt = dose.record?.let { Instant.ofEpochMilli(it.completedAt).atZone(dose.scheduledFor.zone) }
    val logged = loggedAt?.format(formatter)
    val scheduled = if (loggedAt != null && loggedAt.toLocalDate() != dose.scheduledFor.toLocalDate()) {
        dose.scheduledFor.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.SHORT)) + " · " + dose.scheduledFor.format(formatter)
    } else {
        dose.scheduledFor.format(formatter)
    }
    Surface(color = MaterialTheme.colorScheme.surface, shape = MaterialTheme.shapes.medium) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(dose.medication.name, style = MaterialTheme.typography.titleMedium)
                Text(
                    logged ?: scheduled,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (logged != null && logged != scheduled) {
                    Text(
                        stringResource(R.string.scheduled_time, scheduled),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            action()
        }
    }
}
