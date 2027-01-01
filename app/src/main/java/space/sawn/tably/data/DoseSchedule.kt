package space.sawn.tably.data

import java.time.Instant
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

fun MedicationEntity.hasEnded(date: LocalDate): Boolean =
    treatmentEndDateEpochDay != null && treatmentEndDateEpochDay < date.toEpochDay()

fun MedicationEntity.pillsToDeduct(status: DoseStatus): Int =
    if (status == DoseStatus.TAKEN) minOf(pillCount ?: 0, pillsPerDose).coerceAtLeast(0) else 0

fun MedicationEntity.stockAfterUndo(record: DoseRecordEntity): Int? {
    if (pillCount == null || record.status != DoseStatus.TAKEN) return pillCount
    return pillCount + (record.pillsDeducted ?: pillsPerDose)
}

fun isScheduledOn(medication: MedicationEntity, date: LocalDate): Boolean {
    if (medication.hasEnded(date)) return false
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

fun nextOccurrence(
    medication: MedicationEntity,
    now: ZonedDateTime,
    completed: Set<Long> = emptySet(),
): ZonedDateTime {
    require(medication.reminderTimes.isNotEmpty()) { "At least one reminder time is required" }
    for (offset in 0L..370L) {
        val date = now.toLocalDate().plusDays(offset)
        if (medication.hasEnded(date)) break
        if (!isScheduledOn(medication, date)) continue
        val next = medication.reminderTimes.asSequence()
            .map { time -> ZonedDateTime.of(date, time, now.zone) }
            .filter { it.isAfter(now) && it.toInstant().toEpochMilli() !in completed }
            .minOrNull()
        if (next != null) return next
    }
    error("No future reminder time found")
}

fun refillReminderAt(
    medication: MedicationEntity,
    now: ZonedDateTime,
    completed: Set<Long> = emptySet(),
): ZonedDateTime? {
    if (medication.hasEnded(now.toLocalDate())) return null
    val pillCount = medication.pillCount ?: return null
    val daysBefore = medication.refillReminderDays ?: return null
    val pillsPerDose = medication.pillsPerDose.coerceAtLeast(1)
    var remainingDoses = (pillCount.coerceAtLeast(0) + pillsPerDose - 1) / pillsPerDose
    if (remainingDoses == 0) return now.plusMinutes(1)

    var runOut = now
    repeat(remainingDoses.coerceAtMost(10_000)) {
        runOut = try {
            nextOccurrence(medication, runOut, completed)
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
    // Keep completed doses visible even if the schedule is edited or paused later.
    val byId = medications.associateBy { it.id }
    val logged = records.mapNotNull { record ->
        val medication = byId[record.medicationId] ?: return@mapNotNull null
        val time = Instant.ofEpochMilli(record.scheduledFor).atZone(zone)
        val completedDate = Instant.ofEpochMilli(record.completedAt).atZone(zone).toLocalDate()
        if (completedDate == date || time.toLocalDate() == date) TodayDose(medication, time, record) else null
    }
    val completed = records.mapTo(mutableSetOf()) { it.medicationId to it.scheduledFor }
    val pending = medications.filter { it.enabled && isScheduledOn(it, date) }.flatMap { medication ->
        medication.reminderTimes.mapNotNull { time ->
            val scheduledFor = ZonedDateTime.of(date, time, zone)
            val key = medication.id to scheduledFor.toInstant().toEpochMilli()
            if (key in completed) null else TodayDose(medication, scheduledFor, null)
        }
    }
    return (pending + logged).sortedBy { it.scheduledFor.toInstant() }
}
