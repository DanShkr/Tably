package space.sawn.reminder.data

import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit

data class TodayDose(
    val medication: MedicationEntity,
    val scheduledFor: ZonedDateTime,
    val record: DoseRecordEntity?,
) {
    val status: DoseStatus? get() = record?.status
}

fun nextOccurrence(times: List<LocalTime>, now: ZonedDateTime): ZonedDateTime {
    require(times.isNotEmpty()) { "At least one reminder time is required" }
    return (0L..1L).asSequence()
        .flatMap { offset ->
            val date = now.toLocalDate().plusDays(offset)
            times.asSequence().map { time -> ZonedDateTime.of(date, time, now.zone) }
        }
        .filter { it.isAfter(now) }
        .minOrNull()
        ?: error("No future reminder time found")
}

fun isScheduledOn(medication: MedicationEntity, date: LocalDate): Boolean {
    if (medication.treatmentEndDateEpochDay != null &&
        date.isAfter(LocalDate.ofEpochDay(medication.treatmentEndDateEpochDay))
    ) {
        return false
    }
    return when (medication.frequency) {
        ScheduleFrequency.DAILY -> true
        ScheduleFrequency.EVERY_X_DAYS -> {
            val start = LocalDate.ofEpochDay(medication.startDateEpochDay)
            !date.isBefore(start) && ChronoUnit.DAYS.between(start, date) % medication.intervalDays.coerceAtLeast(1) == 0L
        }
        ScheduleFrequency.WEEKLY -> date.dayOfWeek.value in medication.weekdays
        ScheduleFrequency.MONTHLY -> date.dayOfMonth == medication.dayOfMonth.coerceIn(1, date.lengthOfMonth())
    }
}

fun nextOccurrence(medication: MedicationEntity, now: ZonedDateTime): ZonedDateTime {
    require(medication.reminderTimes.isNotEmpty()) { "At least one reminder time is required" }
    return (0L..370L).asSequence()
        .map { now.toLocalDate().plusDays(it) }
        .filter { isScheduledOn(medication, it) }
        .flatMap { date ->
            medication.reminderTimes.asSequence().map { time -> ZonedDateTime.of(date, time, now.zone) }
        }
        .filter { it.isAfter(now) }
        .minOrNull()
        ?: error("No future reminder time found")
}

fun refillReminderAt(medication: MedicationEntity, now: ZonedDateTime): ZonedDateTime? {
    val pillCount = medication.pillCount ?: return null
    val daysBefore = medication.refillReminderDays ?: return null
    val pillsPerDose = medication.pillsPerDose.coerceAtLeast(1)
    var remainingDoses = (pillCount.coerceAtLeast(0) + pillsPerDose - 1) / pillsPerDose
    if (remainingDoses == 0) return now.plusMinutes(1)

    var runOut = now
    repeat(remainingDoses.coerceAtMost(10_000)) {
        runOut = try {
            nextOccurrence(medication, runOut)
        } catch (_: IllegalStateException) {
            return null
        }
        remainingDoses--
    }
    val reminderDate = runOut.toLocalDate().minusDays(daysBefore.toLong())
    val reminder = ZonedDateTime.of(reminderDate, medication.reminderTimes.min(), now.zone)
    return if (reminder.isAfter(now)) reminder else now.plusMinutes(1)
}

fun todayDoses(
    medications: List<MedicationEntity>,
    records: List<DoseRecordEntity>,
    date: LocalDate,
    zone: ZoneId,
): List<TodayDose> {
    val recordsByDose = records.associateBy { it.medicationId to it.scheduledFor }
    return medications.asSequence()
        .filter { it.enabled && isScheduledOn(it, date) }
        .flatMap { medication ->
            medication.reminderTimes.asSequence().map { time ->
                val scheduledFor = ZonedDateTime.of(date, time, zone)
                val key = medication.id to scheduledFor.toInstant().toEpochMilli()
                TodayDose(medication, scheduledFor, recordsByDose[key])
            }
        }
        .sortedBy { it.scheduledFor.toInstant() }
        .toList()
}
