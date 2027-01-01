package space.sawn.tably.data

import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DoseHistoryTest {
    private val zone = ZoneId.of("Europe/Moscow")
    private val date = LocalDate.of(2027, 1, 1)
    private val morning = date.atTime(8, 0).atZone(zone)
    private val evening = date.atTime(20, 0).atZone(zone)
    private val medication = MedicationEntity(
        id = 1,
        name = "Test",
        reminderTimes = listOf(morning.toLocalTime(), evening.toLocalTime()),
        pillCount = 10,
        pillsPerDose = 2,
        refillReminderDays = 1,
    )
    private val taken = DoseRecordEntity(
        medicationId = medication.id,
        scheduledFor = evening.toInstant().toEpochMilli(),
        status = DoseStatus.TAKEN,
        pillsDeducted = 2,
        completedAt = morning.toInstant().toEpochMilli(),
    )

    @Test
    fun `undo restores the actual deduction even after changing dose size`() {
        for (stock in listOf(0, 1, 2, 10)) {
            val deducted = medication.copy(pillCount = stock).pillsToDeduct(DoseStatus.TAKEN)
            assertEquals(minOf(stock, 2), deducted)
            val edited = medication.copy(pillCount = stock - deducted, pillsPerDose = 3)
            assertEquals(stock, edited.stockAfterUndo(taken.copy(pillsDeducted = deducted)))
        }
    }

    @Test
    fun `skips and untracked doses never change stock`() {
        assertEquals(0, medication.pillsToDeduct(DoseStatus.SKIPPED))
        assertEquals(10, medication.stockAfterUndo(taken.copy(status = DoseStatus.SKIPPED)))
        val untracked = medication.copy(pillCount = null)
        assertEquals(0, untracked.pillsToDeduct(DoseStatus.TAKEN))
        assertNull(untracked.stockAfterUndo(taken))
        assertEquals(10, medication.stockAfterUndo(taken.copy(pillsDeducted = 0)))
    }

    @Test
    fun `history remains accessible after pausing or editing the schedule`() {
        val edited = medication.copy(reminderTimes = listOf(LocalTime.NOON))
        val doses = todayDoses(listOf(edited), listOf(taken), date, zone)
        assertEquals(listOf(null, DoseStatus.TAKEN), doses.map { it.status })
        val paused = edited.copy(enabled = false)
        assertEquals(taken, todayDoses(listOf(paused), listOf(taken), date, zone).single().record)
        assertTrue(todayDoses(listOf(paused), listOf(taken), date.plusDays(1), zone).isEmpty())
    }

    @Test
    fun `an overnight notification marked today remains undoable`() {
        val late = taken.copy(scheduledFor = evening.minusDays(1).toInstant().toEpochMilli())
        val doses = todayDoses(listOf(medication), listOf(late), date, zone)
        assertEquals(late, doses.first().record)
        assertEquals(2, doses.count { it.status == null })
    }

    @Test
    fun `early mark preserves earlier alarms and undo restores the scheduled time`() {
        val logged = setOf(taken.scheduledFor)
        assertEquals(morning, nextOccurrence(medication, morning.minusHours(1), logged))
        assertEquals(morning.plusDays(1), nextOccurrence(medication, morning, logged))
        assertEquals(evening, nextOccurrence(medication, morning))
        assertEquals(1, todayDoses(listOf(medication), listOf(taken), date, zone).count { it.record == null })
        assertEquals(2, todayDoses(listOf(medication), emptyList(), date, zone).count { it.record == null })
    }

    @Test
    fun `refill skips an early dose already deducted from stock`() {
        val now = morning.minusHours(1)
        val before = medication.copy(pillCount = 12)
        val after = refillReminderAt(medication, now, setOf(taken.scheduledFor))
        assertEquals(morning.plusDays(1), after)
        assertEquals(refillReminderAt(before, now), after)
    }

    @Test
    fun `archive starts after the last treatment day and suppresses even empty stock refills`() {
        val course = medication.copy(treatmentEndDateEpochDay = date.toEpochDay(), pillCount = 0)
        assertFalse(course.hasEnded(date))
        assertTrue(course.hasEnded(date.plusDays(1)))
        assertFalse(medication.hasEnded(date.plusDays(1)))
        assertNull(refillReminderAt(course, morning.plusDays(1)))
    }

    @Test
    fun `only duplicate pill amounts are omitted from notes`() {
        assertEquals(2, "2 tablets".explicitPillCount())
        assertNull("500 mg".explicitPillCount())
        assertNull("0.5 таблетки".explicitPillCount())
        assertEquals("", "2 tablets".doseNote(2))
        assertEquals("", "1 таблетка".doseNote(1))
        assertEquals("500 mg", "500 mg".doseNote(1))
        assertEquals("2 pills with food", "2 pills with food".doseNote(2))
        assertEquals("1 tablet", "1 tablet".doseNote(2))
    }
}
