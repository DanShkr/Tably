package space.sawn.tably.data

import java.time.LocalTime
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReminderDaoTest {
    @Test
    fun `duplicate and stale actions cannot charge or refund a dose twice`() = runBlocking {
        val dao = SingleDoseDao()
        dao.markDose(1, 100, DoseStatus.TAKEN)
        val first = requireNotNull(dao.record)
        dao.markDose(1, 100, DoseStatus.TAKEN)
        assertEquals(first, dao.record)
        assertEquals(8, dao.current.pillCount)

        dao.undoDose(first)
        dao.undoDose(first)
        assertNull(dao.record)
        assertEquals(10, dao.current.pillCount)

        dao.markDose(1, 100, DoseStatus.TAKEN)
        dao.undoDose(first)
        assertEquals(DoseStatus.TAKEN, dao.record?.status)
        assertEquals(8, dao.current.pillCount)
    }

    @Test
    fun `a skipped dose can be undone and taken instead`() = runBlocking {
        val dao = SingleDoseDao()
        dao.markDose(1, 100, DoseStatus.SKIPPED)
        assertEquals(10, dao.current.pillCount)
        dao.undoDose(requireNotNull(dao.record))
        assertEquals(10, dao.current.pillCount)
        dao.markDose(1, 100, DoseStatus.TAKEN)
        assertEquals(8, dao.current.pillCount)
    }

    private class SingleDoseDao : ReminderDao() {
        var current = MedicationEntity(
            id = 1,
            name = "Test",
            reminderTimes = listOf(LocalTime.NOON),
            pillCount = 10,
            pillsPerDose = 2,
        )
        var record: DoseRecordEntity? = null
        private var nextId = 1L

        override suspend fun medication(id: Long) = current.takeIf { it.id == id }
        override suspend fun update(medication: MedicationEntity) { current = medication }
        override suspend fun doseRecord(medicationId: Long, scheduledFor: Long) =
            record?.takeIf { it.medicationId == medicationId && it.scheduledFor == scheduledFor }

        override suspend fun insertRecord(record: DoseRecordEntity) {
            check(this.record == null)
            this.record = record.copy(id = nextId++)
        }

        override suspend fun deleteRecord(record: DoseRecordEntity) {
            check(this.record == record)
            this.record = null
        }

        override fun observeMedications() = error("Unused")
        override fun observeDoseRecords(start: Long, end: Long) = error("Unused")
        override suspend fun enabledMedications() = error("Unused")
        override suspend fun insert(medication: MedicationEntity) = error("Unused")
        override suspend fun setEnabled(id: Long, enabled: Boolean) = error("Unused")
        override suspend fun delete(medication: MedicationEntity) = error("Unused")
        override suspend fun futureRecords(medicationId: Long, now: Long) = error("Unused")
    }
}
