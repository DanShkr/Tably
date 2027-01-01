package space.sawn.tably.ui

import android.app.DatePickerDialog
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import space.sawn.tably.R
import space.sawn.tably.data.MedicationOptions

@Composable
fun MedicationOptionsEditor(options: MedicationOptions, onChange: (MedicationOptions) -> Unit) {
    var showPhotoDialog by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (options.photoPath == null) {
            Surface(
                onClick = { showPhotoDialog = true },
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    LucideIcon(AppIcon.CAMERA, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.add_package_photo), style = MaterialTheme.typography.titleMedium)
                        Text(
                            stringResource(R.string.package_photo_description),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    LucideIcon(AppIcon.PLUS, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                }
            }
        } else {
            MedicationPhoto(
                photoPath = options.photoPath,
                contentDescription = stringResource(R.string.package_photo),
                modifier = Modifier.fillMaxWidth().height(180.dp),
                onClick = { showPhotoDialog = true },
            )
            TextButton(onClick = { onChange(options.copy(photoPath = null)) }) {
                Text(stringResource(R.string.remove_photo))
            }
        }

        OptionSwitchRow(
            icon = AppIcon.MEDICATION,
            title = stringResource(R.string.pill_counter),
            description = stringResource(R.string.pill_counter_description),
            checked = options.pillCount != null,
            onCheckedChange = { enabled ->
                onChange(
                    options.copy(
                        pillCount = if (enabled) options.pillCount ?: 30 else null,
                        refillReminderDays = if (enabled) options.refillReminderDays else null,
                    ),
                )
            },
        )
        AnimatedVisibility(
            visible = options.pillCount != null,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                NumberStepper(
                    label = stringResource(
                        R.string.dose_pills,
                        pluralStringResource(R.plurals.pills, options.pillsPerDose, options.pillsPerDose),
                    ),
                    onDecrease = {
                        if (options.pillsPerDose > 1) onChange(options.copy(pillsPerDose = options.pillsPerDose - 1))
                    },
                    onIncrease = {
                        if (options.pillsPerDose < 10) onChange(options.copy(pillsPerDose = options.pillsPerDose + 1))
                    },
                )
                NumberStepper(
                    label = pluralStringResource(R.plurals.pills_left, options.pillCount ?: 0, options.pillCount ?: 0),
                    onDecrease = {
                        val count = options.pillCount ?: 0
                        if (count > 0) onChange(options.copy(pillCount = count - 1))
                    },
                    onIncrease = {
                        val count = options.pillCount ?: 0
                        if (count < 999) onChange(options.copy(pillCount = count + 1))
                    },
                )
                OptionSwitchRow(
                    icon = AppIcon.BELL,
                    title = stringResource(R.string.refill_reminder),
                    description = "",
                    checked = options.refillReminderDays != null,
                    onCheckedChange = { enabled ->
                        onChange(options.copy(refillReminderDays = if (enabled) options.refillReminderDays ?: 3 else null))
                    },
                )
                AnimatedVisibility(visible = options.refillReminderDays != null) {
                    NumberStepper(
                        label = pluralStringResource(
                            R.plurals.refill_days_before,
                            options.refillReminderDays ?: 3,
                            options.refillReminderDays ?: 3,
                        ),
                        onDecrease = {
                            val days = options.refillReminderDays ?: 3
                            if (days > 1) onChange(options.copy(refillReminderDays = days - 1))
                        },
                        onIncrease = {
                            val days = options.refillReminderDays ?: 3
                            if (days < 30) onChange(options.copy(refillReminderDays = days + 1))
                        },
                    )
                }
            }
        }
        DurationOption(options, onChange)
    }

    if (showPhotoDialog) {
        PhotoSourceDialog(
            onDismiss = { showPhotoDialog = false },
            onPhoto = { path -> onChange(options.copy(photoPath = path)) },
        )
    }
}

@Composable
private fun OptionSwitchRow(
    icon: AppIcon,
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = MaterialTheme.shapes.medium) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            LucideIcon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                if (description.isNotEmpty()) {
                    Text(
                        description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(Modifier.width(16.dp))
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = MaterialTheme.colorScheme.primary,
                    checkedTrackColor = MaterialTheme.colorScheme.primaryContainer,
                    uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    uncheckedTrackColor = MaterialTheme.colorScheme.background,
                    uncheckedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                ),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DurationOption(options: MedicationOptions, onChange: (MedicationOptions) -> Unit) {
    val context = LocalContext.current
    var showDurationSheet by remember { mutableStateOf(false) }
    val endDate = options.treatmentEndDateEpochDay?.let(LocalDate::ofEpochDay)
    val value = endDate?.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM))
        ?: stringResource(R.string.ongoing)
    Surface(
        onClick = { showDurationSheet = true },
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = MaterialTheme.shapes.medium,
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            LucideIcon(AppIcon.CALENDAR, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.treatment_duration), style = MaterialTheme.typography.titleMedium)
                Text(value, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            }
            Spacer(Modifier.width(8.dp))
            LucideIcon(AppIcon.CHEVRON_DOWN, contentDescription = null)
        }
    }
    if (showDurationSheet) {
        ModalBottomSheet(
            onDismissRequest = { showDurationSheet = false },
            containerColor = MaterialTheme.colorScheme.background,
        ) {
            Column(modifier = Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.treatment_duration), style = MaterialTheme.typography.headlineSmall)
                TextButton(onClick = {
                    onChange(options.copy(treatmentEndDateEpochDay = null))
                    showDurationSheet = false
                }) { Text(stringResource(R.string.ongoing)) }
                TextButton(onClick = {
                    showDurationSheet = false
                    val initial = endDate ?: LocalDate.now().plusMonths(1)
                    DatePickerDialog(
                        context,
                        { _, year, month, day ->
                            onChange(
                                options.copy(
                                    treatmentEndDateEpochDay = LocalDate.of(year, month + 1, day).toEpochDay(),
                                ),
                            )
                        },
                        initial.year,
                        initial.monthValue - 1,
                        initial.dayOfMonth,
                    ).show()
                }) { Text(stringResource(R.string.set_end_date)) }
            }
        }
    }
}

@Composable
private fun PhotoSourceDialog(onDismiss: () -> Unit, onPhoto: (String) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var cameraFile by remember { mutableStateOf<File?>(null) }
    val takePicture = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { saved ->
        if (saved) cameraFile?.let { onPhoto(it.absolutePath) }
        onDismiss()
    }
    val choosePhoto = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri == null) {
            onDismiss()
            return@rememberLauncherForActivityResult
        }
        scope.launch {
            val path = copyPhotoToStorage(context, uri)
            if (path != null) onPhoto(path)
            onDismiss()
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.package_photo)) },
        text = {
            Column {
                TextButton(onClick = {
                    val file = createPhotoFile(context)
                    cameraFile = file
                    takePicture.launch(
                        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file),
                    )
                }) { Text(stringResource(R.string.take_photo)) }
                TextButton(onClick = {
                    choosePhoto.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                    )
                }) { Text(stringResource(R.string.choose_from_gallery)) }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

private fun createPhotoFile(context: android.content.Context): File {
    val directory = File(context.filesDir, "medication_images").apply { mkdirs() }
    return File(directory, "medication_${System.currentTimeMillis()}.jpg")
}

private suspend fun copyPhotoToStorage(context: android.content.Context, uri: Uri): String? =
    withContext(Dispatchers.IO) {
        runCatching {
            val file = createPhotoFile(context)
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(file).use { output -> input.copyTo(output) }
            } ?: return@runCatching null
            file.absolutePath
        }.getOrNull()
    }
