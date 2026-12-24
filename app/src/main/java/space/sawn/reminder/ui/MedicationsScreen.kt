package space.sawn.reminder.ui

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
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
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import space.sawn.reminder.R
import space.sawn.reminder.data.MedicationEntity
import space.sawn.reminder.data.ScheduleFrequency

@Composable
fun MedicationsScreen(
    medications: List<MedicationEntity>,
    onAdd: () -> Unit,
    onEdit: (Long) -> Unit,
    onEnabled: (MedicationEntity, Boolean) -> Unit,
) {
    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Spacer(Modifier.height(12.dp))
                Text(stringResource(R.string.medications), style = MaterialTheme.typography.headlineLarge)
                Text(
                    stringResource(R.string.your_daily_schedule),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(12.dp))
            }
            if (medications.isEmpty()) {
                item {
                    Text(
                        stringResource(R.string.empty_medications),
                        modifier = Modifier.padding(top = 48.dp),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            items(medications, key = { it.id }) { medication ->
                Card(modifier = Modifier.fillMaxWidth().clickable { onEdit(medication.id) }) {
                    Row(modifier = Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (medication.photoPath != null) {
                            MedicationPhoto(
                                photoPath = medication.photoPath,
                                contentDescription = stringResource(R.string.package_photo),
                                modifier = Modifier.size(64.dp),
                            )
                            Spacer(Modifier.width(16.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(medication.name, style = MaterialTheme.typography.titleLarge)
                            if (medication.dose.isNotBlank()) {
                                Text(
                                    medication.dose,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(
                                scheduleLabel(medication) + "  ·  " + medication.reminderTimes.joinToString(", ") {
                                    it.format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT))
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            medication.pillCount?.let { count ->
                                Text(
                                    pluralStringResource(R.plurals.pills_left, count, count),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Switch(
                            checked = medication.enabled,
                            onCheckedChange = { onEnabled(medication, it) },
                        )
                    }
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
