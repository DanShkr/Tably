package space.sawn.reminder.data

import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DoseScheduleTest {
    private val zone: ZoneId = ZoneId.of("Europe/Moscow")

    @Test
    fun `next occurrence is later the same day`() {
        val now = ZonedDateTime.of(LocalDate.of(2026, 12, 24), LocalTime.of(8, 30), zone)
        val next = nextOccurrence(listOf(LocalTime.of(9, 0), LocalTime.of(21, 0)), now)
        assertEquals(LocalTime.of(9, 0), next.toLocalTime())
        assertEquals(now.toLocalDate(), next.toLocalDate())
    }

    @Test
    fun `next occurrence rolls over to the earliest time tomorrow`() {
        val now = ZonedDateTime.of(LocalDate.of(2026, 12, 24), LocalTime.of(22, 0), zone)
        val next = nextOccurrence(listOf(LocalTime.of(9, 0), LocalTime.of(21, 0)), now)
        assertEquals(LocalTime.of(9, 0), next.toLocalTime())
        assertEquals(now.toLocalDate().plusDays(1), next.toLocalDate())
    }

    @Test
    fun `current minute does not schedule an alarm in the past`() {
        val now = ZonedDateTime.of(LocalDate.of(2026, 12, 24), LocalTime.of(9, 0), zone)
        val next = nextOccurrence(listOf(LocalTime.of(9, 0)), now)
        assertEquals(now.toLocalDate().plusDays(1), next.toLocalDate())
    }

    @Test(expected = IllegalArgumentException::class)
    fun `empty schedule is rejected`() {
        nextOccurrence(emptyList(), ZonedDateTime.now(zone))
    }

    @Test
    fun `today doses combine records and ignore disabled medication`() {
        val date = LocalDate.of(2026, 12, 24)
        val scheduledFor = ZonedDateTime.of(date, LocalTime.of(9, 0), zone)
        val taken = MedicationEntity(id = 1, name = "Daily", reminderTimes = listOf(LocalTime.of(9, 0)))
        val disabled = MedicationEntity(id = 2, name = "Paused", reminderTimes = listOf(LocalTime.of(10, 0)), enabled = false)
        val records = listOf(
            DoseRecordEntity(
                medicationId = 1,
                scheduledFor = scheduledFor.toInstant().toEpochMilli(),
                status = DoseStatus.TAKEN,
            ),
        )

        val doses = todayDoses(listOf(taken, disabled), records, date, zone)

        assertEquals(1, doses.size)
        assertEquals(DoseStatus.TAKEN, doses.single().status)
    }

    @Test
    fun `today doses are sorted and unmatched records stay pending`() {
        val date = LocalDate.of(2026, 12, 24)
        val medication = MedicationEntity(
            id = 1,
            name = "Daily",
            reminderTimes = listOf(LocalTime.of(21, 0), LocalTime.of(9, 0)),
        )
        val doses = todayDoses(listOf(medication), emptyList(), date, zone)
        assertEquals(listOf(LocalTime.of(9, 0), LocalTime.of(21, 0)), doses.map { it.scheduledFor.toLocalTime() })
        assertTrue(doses.all { it.status == null })
        assertNull(doses.first().record)
    }

    @Test
    fun `every two days respects the start date and finds the next dose`() {
        val start = LocalDate.of(2026, 12, 24)
        val medication = MedicationEntity(
            id = 1,
            name = "Alternate days",
            reminderTimes = listOf(LocalTime.of(9, 0)),
            frequency = ScheduleFrequency.EVERY_X_DAYS,
            intervalDays = 2,
            startDateEpochDay = start.toEpochDay(),
        )
        assertTrue(isScheduledOn(medication, start))
        assertFalse(isScheduledOn(medication, start.plusDays(1)))
        assertTrue(isScheduledOn(medication, start.plusDays(2)))
        assertFalse(isScheduledOn(medication, start.minusDays(2)))

        val now = ZonedDateTime.of(start, LocalTime.of(10, 0), zone)
        assertEquals(start.plusDays(2), nextOccurrence(medication, now).toLocalDate())
    }

    @Test
    fun `weekly schedule only includes selected weekdays`() {
        val medication = MedicationEntity(
            id = 1,
            name = "Weekly",
            reminderTimes = listOf(LocalTime.of(9, 0)),
            frequency = ScheduleFrequency.WEEKLY,
            weekdays = setOf(5),
        )
        val friday = LocalDate.of(2026, 12, 25)
        assertTrue(todayDoses(listOf(medication), emptyList(), friday, zone).isNotEmpty())
        assertTrue(todayDoses(listOf(medication), emptyList(), friday.plusDays(1), zone).isEmpty())
    }

    @Test
    fun `monthly schedule uses the last day of shorter months`() {
        val medication = MedicationEntity(
            id = 1,
            name = "Monthly",
            reminderTimes = listOf(LocalTime.of(9, 0)),
            frequency = ScheduleFrequency.MONTHLY,
            dayOfMonth = 31,
        )
        assertTrue(isScheduledOn(medication, LocalDate.of(2027, 1, 31)))
        assertTrue(isScheduledOn(medication, LocalDate.of(2027, 2, 28)))
        assertTrue(isScheduledOn(medication, LocalDate.of(2027, 4, 30)))
        assertFalse(isScheduledOn(medication, LocalDate.of(2027, 3, 30)))
    }

    @Test
    fun `treatment end date is inclusive and stops future doses`() {
        val endDate = LocalDate.of(2026, 12, 25)
        val medication = MedicationEntity(
            id = 1,
            name = "Short course",
            reminderTimes = listOf(LocalTime.of(9, 0)),
            treatmentEndDateEpochDay = endDate.toEpochDay(),
        )
        assertTrue(isScheduledOn(medication, endDate))
        assertFalse(isScheduledOn(medication, endDate.plusDays(1)))
        assertTrue(todayDoses(listOf(medication), emptyList(), endDate.plusDays(1), zone).isEmpty())
    }

    @Test
    fun `refill reminder is scheduled before the estimated run out date`() {
        val now = ZonedDateTime.of(LocalDate.of(2026, 12, 24), LocalTime.of(10, 0), zone)
        val medication = MedicationEntity(
            id = 1,
            name = "Daily",
            reminderTimes = listOf(LocalTime.of(9, 0)),
            pillCount = 30,
            refillReminderDays = 3,
        )
        val reminder = refillReminderAt(medication, now)
        assertEquals(LocalDate.of(2027, 1, 20), reminder?.toLocalDate())
        assertEquals(LocalTime.of(9, 0), reminder?.toLocalTime())
    }
}
