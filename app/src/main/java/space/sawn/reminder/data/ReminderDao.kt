package space.sawn.reminder.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ReminderDao {
    @Query("SELECT * FROM medications ORDER BY createdAt, id")
    fun observeMedications(): Flow<List<MedicationEntity>>

    @Query("SELECT * FROM medications WHERE id = :id")
    suspend fun medication(id: Long): MedicationEntity?

    @Query("SELECT * FROM medications WHERE enabled = 1 ORDER BY id")
    suspend fun enabledMedications(): List<MedicationEntity>

    @Insert
    suspend fun insert(medication: MedicationEntity): Long

    @Update
    suspend fun update(medication: MedicationEntity)

    @Delete
    suspend fun delete(medication: MedicationEntity)

    @Query("SELECT * FROM dose_records WHERE scheduledFor >= :start AND scheduledFor < :end")
    fun observeDoseRecords(start: Long, end: Long): Flow<List<DoseRecordEntity>>

    @Query("SELECT * FROM dose_records WHERE medicationId = :medicationId AND scheduledFor = :scheduledFor")
    suspend fun doseRecord(medicationId: Long, scheduledFor: Long): DoseRecordEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveDoseRecord(record: DoseRecordEntity)
}
