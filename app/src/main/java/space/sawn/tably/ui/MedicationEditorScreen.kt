package space.sawn.tably.ui

import android.text.format.DateFormat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TimeInput
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.TextStyle
import java.util.Locale
import space.sawn.tably.R
import space.sawn.tably.data.MedicationEntity
import space.sawn.tably.data.MedicationOptions
import space.sawn.tably.data.ScheduleConfig
import space.sawn.tably.data.ScheduleFrequency
import space.sawn.tably.data.doseNote
import space.sawn.tably.data.explicitPillCount

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MedicationEditorScreen(
    existing: MedicationEntity?,
    onDismiss: () -> Unit,
    onSave: (String, String, List<LocalTime>, ScheduleConfig, MedicationOptions) -> Unit,
    onDelete: () -> Unit,
) {
    var name by remember(existing?.id) { mutableStateOf(existing?.name.orEmpty()) }
    var dose by remember(existing?.id) { mutableStateOf(existing?.dose.orEmpty()) }
    var showNote by remember(existing?.id) {
        mutableStateOf(existing != null && existing.dose.doseNote(existing.pillsPerDose).isNotBlank())
    }
    var times by remember(existing?.id) { mutableStateOf(existing?.reminderTimes ?: emptyList()) }
    var options by remember(existing?.id) {
        mutableStateOf(
            MedicationOptions(
                photoPath = existing?.photoPath,
                pillCount = existing?.pillCount,
                pillsPerDose = existing?.pillsPerDose ?: 1,
                refillReminderDays = existing?.refillReminderDays,
                treatmentEndDateEpochDay = existing?.treatmentEndDateEpochDay,
            ),
        )
    }
    var frequency by remember(existing?.id) {
        mutableStateOf(existing?.frequency ?: ScheduleFrequency.DAILY)
    }
    var intervalDays by remember(existing?.id) {
        mutableStateOf(existing?.intervalDays?.takeIf { it > 1 } ?: 2)
    }
    var weekdays by remember(existing?.id) {
        mutableStateOf(existing?.weekdays?.takeIf { it.isNotEmpty() } ?: setOf(LocalDate.now().dayOfWeek.value))
    }
    var dayOfMonth by remember(existing?.id) {
        mutableStateOf(existing?.dayOfMonth?.takeIf { existing.id != 0L } ?: LocalDate.now().dayOfMonth)
    }
    var showTimePicker by remember { mutableStateOf(false) }
    var editingTime by remember { mutableStateOf<LocalTime?>(null) }
    var timeInputMode by remember { mutableStateOf(TimeInputMode.CLOCK) }
    var confirmDelete by remember { mutableStateOf(false) }
    val fieldColors = TextFieldDefaults.colors(
        focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
        focusedIndicatorColor = Color.Transparent,
        unfocusedIndicatorColor = Color.Transparent,
    )

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        stringResource(if (existing == null) R.string.add_medication else R.string.edit_medication),
                        style = if (LocalConfiguration.current.screenWidthDp < 350) {
                            MaterialTheme.typography.titleMedium
                        } else {
                            MaterialTheme.typography.titleLarge
                        },
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onDismiss) {
                        LucideIcon(AppIcon.CLOSE, contentDescription = stringResource(R.string.close))
                    }
                },
                actions = {
                    if (existing != null) {
                        IconButton(onClick = { confirmDelete = true }) {
                            LucideIcon(AppIcon.DELETE, contentDescription = stringResource(R.string.delete_medication))
                        }
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
        bottomBar = {
            Surface(color = MaterialTheme.colorScheme.background) {
                Button(
                    onClick = {
                        onSave(
                            name,
                            if (options.pillCount != null && !showNote) "" else dose,
                            times,
                            ScheduleConfig(frequency, intervalDays, weekdays, dayOfMonth),
                            options,
                        )
                        onDismiss()
                    },
                    enabled = times.isNotEmpty() && (frequency != ScheduleFrequency.WEEKLY || weekdays.isNotEmpty()),
                    modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 24.dp, vertical = 16.dp).height(56.dp),
                ) {
                    Text(stringResource(R.string.save_medication))
                }
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).imePadding()
                .padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Spacer(Modifier.height(4.dp))
            TextField(
                value = name,
                onValueChange = { name = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.name)) },
                placeholder = { Text(stringResource(R.string.default_medication_name)) },
                singleLine = true,
                shape = MaterialTheme.shapes.medium,
                colors = fieldColors,
            )
            val tracking = options.pillCount != null
            AnimatedVisibility(visible = !tracking || showNote) {
                TextField(
                    value = dose,
                    onValueChange = { dose = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(if (tracking) R.string.dose_note else R.string.dose_optional)) },
                    placeholder = { if (!tracking) Text(stringResource(R.string.dose_example)) },
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                    colors = fieldColors,
                )
            }
            MedicationOptionsEditor(options = options, onChange = {
                options = if (!tracking && it.pillCount != null) {
                    val amount = dose.explicitPillCount()
                    showNote = amount == null && dose.isNotBlank()
                    it.copy(pillsPerDose = amount ?: it.pillsPerDose)
                } else {
                    it
                }
            })
            FrequencyDropdown(selected = frequency, onSelected = { frequency = it })
            AnimatedVisibility(
                visible = frequency != ScheduleFrequency.DAILY,
                enter = expandVertically(
                    expandFrom = Alignment.Top,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMedium,
                    ),
                ) + fadeIn(animationSpec = tween(180)),
                exit = shrinkVertically(
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMedium,
                    ),
                ) + fadeOut(animationSpec = tween(120)),
                label = "schedule_options",
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    when (frequency) {
                        ScheduleFrequency.EVERY_X_DAYS -> NumberStepper(
                            label = pluralStringResource(R.plurals.interval_days, intervalDays, intervalDays),
                            onDecrease = { if (intervalDays > 2) intervalDays-- },
                            onIncrease = { if (intervalDays < 30) intervalDays++ },
                        )
                        ScheduleFrequency.WEEKLY -> WeekdaySelector(
                            selected = weekdays,
                            onChange = { weekdays = it },
                        )
                        ScheduleFrequency.MONTHLY -> {
                            NumberStepper(
                                label = stringResource(R.string.day_of_month, dayOfMonth),
                                onDecrease = { if (dayOfMonth > 1) dayOfMonth-- },
                                onIncrease = { if (dayOfMonth < 31) dayOfMonth++ },
                            )
                            if (dayOfMonth > 28) {
                                Text(
                                    stringResource(R.string.monthly_short_month),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        ScheduleFrequency.DAILY -> Unit
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(stringResource(R.string.daily_reminders), style = MaterialTheme.typography.titleLarge)
                Text(
                    stringResource(R.string.daily_reminders_description),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            times.sorted().forEach { time ->
                val formattedTime = time.format(reminderTimeFormatter())
                Card(
                    onClick = {
                        editingTime = time
                        showTimePicker = true
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier.size(44.dp).background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            LucideIcon(
                                AppIcon.CLOCK,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Spacer(Modifier.width(16.dp))
                        Text(
                            formattedTime,
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                        )
                        IconButton(onClick = { times = times - time }) {
                            LucideIcon(
                                AppIcon.CLOSE,
                                contentDescription = stringResource(R.string.remove_time, formattedTime),
                            )
                        }
                    }
                }
            }
            OutlinedButton(
                onClick = {
                    editingTime = null
                    showTimePicker = true
                },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
            ) {
                LucideIcon(AppIcon.PLUS, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.add_a_time))
            }
            Spacer(Modifier.height(12.dp))
        }
    }

    if (showTimePicker) {
        val defaultTime = editingTime ?: LocalTime.now()
        val pickerState = rememberTimePickerState(
            initialHour = defaultTime.hour,
            initialMinute = defaultTime.minute,
            is24Hour = DateFormat.is24HourFormat(LocalContext.current),
        )
        AlertDialog(
            onDismissRequest = {
                showTimePicker = false
                editingTime = null
            },
            title = { Text(stringResource(if (editingTime == null) R.string.reminder_time else R.string.edit_time)) },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    TabRow(
                        selectedTabIndex = timeInputMode.ordinal,
                        containerColor = Color.Transparent,
                        contentColor = MaterialTheme.colorScheme.primary,
                    ) {
                        TimeInputMode.entries.forEach { mode ->
                            Tab(
                                selected = timeInputMode == mode,
                                onClick = { timeInputMode = mode },
                                text = {
                                    Text(
                                        stringResource(
                                            if (mode == TimeInputMode.CLOCK) R.string.clock else R.string.keyboard,
                                        ),
                                    )
                                },
                            )
                        }
                    }
                    when (timeInputMode) {
                        TimeInputMode.CLOCK -> TimePicker(state = pickerState)
                        TimeInputMode.KEYBOARD -> TimeInput(state = pickerState)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val newTime = LocalTime.of(pickerState.hour, pickerState.minute)
                    val updatedTimes = if (editingTime == null) times else times - editingTime!!
                    times = if (newTime in updatedTimes) updatedTimes else updatedTimes + newTime
                    showTimePicker = false
                    editingTime = null
                }) {
                    Text(stringResource(if (editingTime == null) R.string.add else R.string.save))
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showTimePicker = false
                    editingTime = null
                }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.delete_medication_confirmation)) },
            text = { Text(stringResource(R.string.delete_medication_description)) },
            confirmButton = {
                TextButton(onClick = { onDelete(); onDismiss() }) { Text(stringResource(R.string.delete)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FrequencyDropdown(selected: ScheduleFrequency, onSelected: (ScheduleFrequency) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy),
        label = "schedule_chevron",
    )
    Box(modifier = Modifier.fillMaxWidth()) {
        Surface(
            onClick = { expanded = !expanded },
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.surfaceVariant,
            shape = MaterialTheme.shapes.medium,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LucideIcon(AppIcon.REPEAT, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(12.dp))
                Text(
                    stringResource(R.string.repeat_schedule),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    frequencyLabel(selected),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.width(8.dp))
                LucideIcon(
                    AppIcon.CHEVRON_DOWN,
                    contentDescription = null,
                    modifier = Modifier.graphicsLayer { rotationZ = chevronRotation },
                )
            }
        }
        if (expanded) {
            ModalBottomSheet(
                onDismissRequest = { expanded = false },
                containerColor = MaterialTheme.colorScheme.background,
            ) {
                Text(
                    stringResource(R.string.repeat_schedule),
                    modifier = Modifier.padding(horizontal = 24.dp),
                    style = MaterialTheme.typography.headlineSmall,
                )
                Spacer(Modifier.height(16.dp))
                ScheduleFrequency.entries.forEach { frequency ->
                    FrequencyOption(
                        frequency = frequency,
                        selected = frequency == selected,
                        onClick = {
                            onSelected(frequency)
                            expanded = false
                        },
                    )
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun FrequencyOption(frequency: ScheduleFrequency, selected: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
        shape = MaterialTheme.shapes.medium,
        color = if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant,
        border = if (selected) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null,
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            LucideIcon(
                if (frequency == ScheduleFrequency.EVERY_X_DAYS) AppIcon.REPEAT else AppIcon.CALENDAR,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(frequencyLabel(frequency), style = MaterialTheme.typography.titleMedium)
                Text(
                    frequencyDescription(frequency),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (selected) LucideIcon(AppIcon.CHECK, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun frequencyDescription(frequency: ScheduleFrequency): String = when (frequency) {
    ScheduleFrequency.DAILY -> stringResource(R.string.frequency_daily_description)
    ScheduleFrequency.EVERY_X_DAYS -> stringResource(R.string.frequency_interval_description)
    ScheduleFrequency.WEEKLY -> stringResource(R.string.frequency_weekly_description)
    ScheduleFrequency.MONTHLY -> stringResource(R.string.frequency_monthly_description)
}

@Composable
private fun frequencyLabel(frequency: ScheduleFrequency): String = when (frequency) {
    ScheduleFrequency.DAILY -> stringResource(R.string.frequency_daily)
    ScheduleFrequency.EVERY_X_DAYS -> stringResource(R.string.frequency_every_x_days)
    ScheduleFrequency.WEEKLY -> stringResource(R.string.frequency_weekly)
    ScheduleFrequency.MONTHLY -> stringResource(R.string.frequency_monthly)
}

@Composable
fun NumberStepper(label: String, onDecrease: () -> Unit, onIncrease: () -> Unit) {
    Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = MaterialTheme.shapes.medium) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onDecrease) {
                LucideIcon(AppIcon.MINUS, contentDescription = stringResource(R.string.decrease))
            }
            Text(
                label,
                modifier = Modifier.weight(1f),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                style = MaterialTheme.typography.titleMedium,
            )
            IconButton(onClick = onIncrease) {
                LucideIcon(AppIcon.PLUS, contentDescription = stringResource(R.string.increase))
            }
        }
    }
}

@Composable
private fun WeekdaySelector(selected: Set<Int>, onChange: (Set<Int>) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        DayOfWeek.values().forEach { day ->
            val isSelected = day.value in selected
            Surface(
                modifier = Modifier.size(40.dp).clickable {
                    onChange(if (isSelected) selected - day.value else selected + day.value)
                },
                shape = CircleShape,
                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        day.getDisplayName(TextStyle.NARROW, Locale.getDefault()),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
    }
}

private enum class TimeInputMode { CLOCK, KEYBOARD }
