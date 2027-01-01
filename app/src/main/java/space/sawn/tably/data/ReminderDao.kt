package space.sawn.tably.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
abstract class ReminderDao {
    @Query("SELECT * FROM medications ORDER BY createdAt, id")
    abstract fun observeMedications(): Flow<List<MedicationEntity>>

    @Query("SELECT * FROM medications WHERE id = :id")
    abstract suspend fun medication(id: Long): MedicationEntity?

    @Query("SELECT * FROM medications WHERE enabled = 1 ORDER BY id")
    abstract suspend fun enabledMedications(): List<MedicationEntity>

    @Insert
    abstract suspend fun insert(medication: MedicationEntity): Long

    @Update
    abstract suspend fun update(medication: MedicationEntity)

    @Query("UPDATE medications SET enabled = :enabled WHERE id = :id")
    abstract suspend fun setEnabled(id: Long, enabled: Boolean)

    @Delete
    abstract suspend fun delete(medication: MedicationEntity)

    @Query(
        """SELECT * FROM dose_records
           WHERE (scheduledFor >= :start AND scheduledFor < :end)
              OR (completedAt >= :start AND completedAt < :end)""",
    )
    abstract fun observeDoseRecords(start: Long, end: Long): Flow<List<DoseRecordEntity>>

    @Query("SELECT * FROM dose_records WHERE medicationId = :medicationId AND scheduledFor = :scheduledFor")
    abstract suspend fun doseRecord(medicationId: Long, scheduledFor: Long): DoseRecordEntity?

    @Query("SELECT scheduledFor FROM dose_records WHERE medicationId = :medicationId AND scheduledFor > :now")
    abstract suspend fun futureRecords(medicationId: Long, now: Long): List<Long>

    @Insert
    protected abstract suspend fun insertRecord(record: DoseRecordEntity)

    @Delete
    protected abstract suspend fun deleteRecord(record: DoseRecordEntity)

    @Transaction
    open suspend fun markDose(medicationId: Long, scheduledFor: Long, status: DoseStatus) {
        val medication = medication(medicationId) ?: return
        if (doseRecord(medicationId, scheduledFor) != null) return
        val deducted = medication.pillsToDeduct(status)
        insertRecord(
            DoseRecordEntity(
                medicationId = medicationId,
                scheduledFor = scheduledFor,
                status = status,
                pillsDeducted = deducted,
            ),
        )
        if (deducted > 0) update(medication.copy(pillCount = medication.pillCount?.minus(deducted)))
    }

    @Transaction
    open suspend fun undoDose(record: DoseRecordEntity) {
        val current = doseRecord(record.medicationId, record.scheduledFor) ?: return
        // A delayed second tap must not undo a new mark for the same time.
        if (current.id != record.id) return
        deleteRecord(current)
        val medication = medication(current.medicationId) ?: return
        val restored = medication.stockAfterUndo(current)
        if (restored != medication.pillCount) update(medication.copy(pillCount = restored))
    }
}
