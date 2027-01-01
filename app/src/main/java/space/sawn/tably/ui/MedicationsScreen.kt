package space.sawn.tably.ui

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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import space.sawn.tably.R
import space.sawn.tably.data.MedicationEntity
import space.sawn.tably.data.ScheduleFrequency
import space.sawn.tably.data.hasEnded

@Composable
fun MedicationsScreen(
    state: ReminderUiState,
    onAdd: () -> Unit,
    onEdit: (Long) -> Unit,
    onEnabled: (MedicationEntity, Boolean) -> Unit,
) {
    val today = state.now.atZone(ZoneId.systemDefault()).toLocalDate()
    val (archived, current) = state.medications.partition { it.hasEnded(today) }
    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Spacer(Modifier.height(12.dp))
                Text(stringResource(R.string.medications), style = MaterialTheme.typography.headlineLarge)
                if (current.isNotEmpty()) {
                    Text(
                        stringResource(R.string.your_daily_schedule),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.height(12.dp))
            }
            if (state.loaded && state.medications.isEmpty()) {
                item {
                    Text(
                        stringResource(R.string.empty_medications),
                        modifier = Modifier.padding(top = 48.dp),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            items(current, key = { it.id }) { medication ->
                MedicationCard(medication, onEdit, onEnabled)
            }
            if (archived.isNotEmpty()) {
                item {
                    Text(
                        stringResource(R.string.archive),
                        modifier = Modifier.padding(top = 12.dp),
                        style = MaterialTheme.typography.titleLarge,
                    )
                }
                items(archived.sortedByDescending { it.treatmentEndDateEpochDay }, key = { it.id }) { medication ->
                    MedicationCard(medication, onEdit, onEnabled = null)
                }
            }
            item { Spacer(Modifier.height(72.dp)) }
        }
        FloatingActionButton(
            onClick = onAdd,
            modifier = Modifier.align(Alignment.BottomEnd).padding(24.dp),
        ) {
            LucideIcon(AppIcon.PLUS, contentDescription = stringResource(R.string.add_medication))
        }
    }
}

@Composable
private fun MedicationCard(
    medication: MedicationEntity,
    onEdit: (Long) -> Unit,
    onEnabled: ((MedicationEntity, Boolean) -> Unit)?,
) {
    val colors = MaterialTheme.colorScheme
    Card(
        onClick = { onEdit(medication.id) },
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = colors.surface),
        shape = MaterialTheme.shapes.large,
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (medication.photoPath != null) {
                    MedicationPhoto(
                        photoPath = medication.photoPath,
                        contentDescription = stringResource(R.string.package_photo),
                        modifier = Modifier.size(48.dp),
                    )
                }
                Text(medication.name, modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                if (onEnabled != null) {
                    Switch(checked = medication.enabled, onCheckedChange = { onEnabled(medication, it) })
                }
            }
            Row(
                modifier = Modifier.padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (onEnabled != null) {
                    val formatter = reminderTimeFormatter()
                    LucideIcon(AppIcon.CLOCK, contentDescription = null, tint = colors.primary)
                    Text(
                        scheduleLabel(medication) + " · " + medication.reminderTimes.joinToString(", ") { it.format(formatter) },
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.primary,
                    )
                } else {
                    val end = LocalDate.ofEpochDay(requireNotNull(medication.treatmentEndDateEpochDay))
                    LucideIcon(AppIcon.CALENDAR, contentDescription = null, tint = colors.onSurfaceVariant)
                    Text(
                        stringResource(R.string.ended_on, end.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM))),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant,
                    )
                }
            }
            if (onEnabled != null) DoseDetails(medication)
        }
    }
}

@Composable
private fun scheduleLabel(medication: MedicationEntity): String = when (medication.frequency) {
    ScheduleFrequency.DAILY -> stringResource(R.string.frequency_daily)
    ScheduleFrequency.EVERY_X_DAYS -> pluralStringResource(
        R.plurals.interval_days,
        medication.intervalDays,
        medication.intervalDays,
    )
    ScheduleFrequency.WEEKLY -> stringResource(R.string.frequency_weekly)
    ScheduleFrequency.MONTHLY -> stringResource(R.string.day_of_month, medication.dayOfMonth)
}
