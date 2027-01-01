package space.sawn.tably.ui

import android.text.format.DateFormat
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import java.time.format.DateTimeFormatter
import space.sawn.tably.R
import space.sawn.tably.data.MedicationEntity
import space.sawn.tably.data.doseNote

@Composable
internal fun reminderTimeFormatter(): DateTimeFormatter {
    val locale = LocalConfiguration.current.locales[0]
    val skeleton = if (DateFormat.is24HourFormat(LocalContext.current)) "Hm" else "hm"
    return DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, skeleton), locale)
}

@Composable
internal fun DoseDetails(medication: MedicationEntity) {
    val stock = medication.pillCount
    val note = if (stock == null) medication.dose else medication.dose.doseNote(medication.pillsPerDose)
    if (stock == null && note.isBlank()) return
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
        shape = MaterialTheme.shapes.medium,
        color = colors.surfaceVariant,
        contentColor = colors.onSurface,
    ) {
        val inset = if (LocalConfiguration.current.screenWidthDp < 350) 10.dp else 14.dp
        Column(Modifier.padding(horizontal = inset, vertical = 10.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.dose_label), style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
                    val pills = medication.pillsPerDose
                    Text(
                        if (stock == null) note else pluralStringResource(R.plurals.pills, pills, pills),
                        style = MaterialTheme.typography.titleSmall,
                    )
                }
                if (stock != null) {
                    VerticalDivider(modifier = Modifier.align(Alignment.CenterVertically).height(32.dp), color = colors.outlineVariant)
                    Column(Modifier.weight(1f).padding(start = inset)) {
                        Text(stringResource(R.string.remaining), style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
                        Text(pluralStringResource(R.plurals.pills, stock, stock), style = MaterialTheme.typography.titleSmall)
                    }
                }
            }
            if (stock != null && note.isNotBlank()) {
                Text(
                    note,
                    modifier = Modifier.padding(top = 6.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                )
            }
        }
    }
}
