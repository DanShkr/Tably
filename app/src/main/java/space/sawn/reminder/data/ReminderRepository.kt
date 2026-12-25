package space.sawn.reminder.data

import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlinx.coroutines.flow.Flow
import space.sawn.reminder.reminders.ReminderScheduler

class ReminderRepository(
    private val dao: ReminderDao,
    private val scheduler: ReminderScheduler,
    private val settings: SettingsStore,
) {
    val medications: Flow<List<MedicationEntity>> = dao.observeMedications()
    val showMedicationNames: Flow<Boolean> = settings.showMedicationNames
    val themePreference: Flow<ThemePreference> = settings.themePreference
    val showCompanion: Flow<Boolean> = settings.showCompanion

    fun observeDoseRecords(start: Long, end: Long): Flow<List<DoseRecordEntity>> =
        dao.observeDoseRecords(start, end)

    suspend fun medication(id: Long): MedicationEntity? = dao.medication(id)

    suspend fun saveMedication(
        id: Long,
        name: String,
        dose: String,
        reminderTimes: List<java.time.LocalTime>,
        schedule: ScheduleConfig,
        options: MedicationOptions,
    ) {
        require(reminderTimes.isNotEmpty()) { "At least one reminder time is required" }
        require(schedule.frequency != ScheduleFrequency.WEEKLY || schedule.weekdays.isNotEmpty()) {
            "Select at least one weekday"
        }
        val existing = if (id == 0L) null else dao.medication(id)
        val keepStartDate = existing != null && existing.frequency == schedule.frequency &&
            existing.intervalDays == schedule.intervalDays
        val medication = MedicationEntity(
            id = id,
            name = name.trim().ifBlank { "Medication" },
            dose = dose.trim(),
            reminderTimes = reminderTimes.sorted(),
            frequency = schedule.frequency,
            intervalDays = if (schedule.frequency == ScheduleFrequency.EVERY_X_DAYS) {
                schedule.intervalDays.coerceIn(2, 30)
            } else {
                1
            },
            startDateEpochDay = if (keepStartDate) existing!!.startDateEpochDay else LocalDate.now().toEpochDay(),
            weekdays = if (schedule.frequency == ScheduleFrequency.WEEKLY) schedule.weekdays else emptySet(),
            dayOfMonth = schedule.dayOfMonth.coerceIn(1, 31),
            photoPath = options.photoPath,
            pillCount = options.pillCount?.coerceAtLeast(0),
            pillsPerDose = options.pillsPerDose.coerceIn(1, 10),
            refillReminderDays = options.refillReminderDays?.coerceIn(1, 30),
            treatmentEndDateEpochDay = options.treatmentEndDateEpochDay,
            enabled = existing?.enabled ?: true,
            createdAt = existing?.createdAt ?: System.currentTimeMillis(),
        )
        val savedId = if (id == 0L) dao.insert(medication) else {
            dao.update(medication)
            id
        }
        if (existing?.photoPath != null && existing.photoPath != options.photoPath) {
            File(existing.photoPath).delete()
        }
        scheduler.cancel(savedId)
        dao.medication(savedId)?.let {
            scheduler.scheduleNext(it)
            scheduler.scheduleRefill(it)
        }
    }

    suspend fun setEnabled(medication: MedicationEntity, enabled: Boolean) {
        val updated = medication.copy(enabled = enabled)
        dao.update(updated)
        if (enabled) {
            scheduler.scheduleNext(updated)
            scheduler.scheduleRefill(updated)
        } else {
            scheduler.cancel(updated.id)
        }
    }

    suspend fun delete(medication: MedicationEntity) {
        scheduler.cancel(medication.id)
        dao.delete(medication)
        medication.photoPath?.let { File(it).delete() }
    }

    suspend fun markDose(medicationId: Long, scheduledFor: Long, status: DoseStatus) {
        val previousRecord = dao.doseRecord(medicationId, scheduledFor)
        dao.saveDoseRecord(
            DoseRecordEntity(
                medicationId = medicationId,
                scheduledFor = scheduledFor,
                status = status,
            ),
        )
        scheduler.cancel(medicationId)
        dao.medication(medicationId)?.let { medication ->
            val shouldDecrement = status == DoseStatus.TAKEN && previousRecord?.status != DoseStatus.TAKEN
            val updated = if (shouldDecrement && medication.pillCount != null) {
                medication.copy(pillCount = (medication.pillCount - medication.pillsPerDose).coerceAtLeast(0))
            } else {
                medication
            }
            if (updated != medication) dao.update(updated)
            val now = System.currentTimeMillis()
            val after = ZonedDateTime.ofInstant(
                Instant.ofEpochMilli(maxOf(now, scheduledFor)),
                ZoneId.systemDefault(),
            )
            scheduler.scheduleNext(updated, after)
            scheduler.scheduleRefill(updated)
        }
    }

    suspend fun setShowMedicationNames(show: Boolean) = settings.setShowMedicationNames(show)

    suspend fun setThemePreference(theme: ThemePreference) = settings.setThemePreference(theme)

    suspend fun setShowCompanion(show: Boolean) = settings.setShowCompanion(show)

    suspend fun rescheduleAll() {
        dao.enabledMedications().forEach {
            scheduler.scheduleNext(it)
            scheduler.scheduleRefill(it)
        }
    }
}
