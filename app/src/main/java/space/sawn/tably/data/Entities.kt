package space.sawn.tably.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.TypeConverter
import java.time.LocalDate
import java.time.LocalTime

enum class ScheduleFrequency { DAILY, EVERY_X_DAYS, WEEKLY, MONTHLY }

data class ScheduleConfig(
    val frequency: ScheduleFrequency = ScheduleFrequency.DAILY,
    val intervalDays: Int = 2,
    val weekdays: Set<Int> = emptySet(),
    val dayOfMonth: Int = LocalDate.now().dayOfMonth,
)

data class MedicationOptions(
    val photoPath: String? = null,
    val pillCount: Int? = null,
    val pillsPerDose: Int = 1,
    val refillReminderDays: Int? = null,
    val treatmentEndDateEpochDay: Long? = null,
)

@Entity(tableName = "medications")
data class MedicationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val dose: String = "",
    val reminderTimes: List<LocalTime>,
    val frequency: ScheduleFrequency = ScheduleFrequency.DAILY,
    val intervalDays: Int = 1,
    val startDateEpochDay: Long = LocalDate.now().toEpochDay(),
    val weekdays: Set<Int> = emptySet(),
    val dayOfMonth: Int = 1,
    val photoPath: String? = null,
    val pillCount: Int? = null,
    val pillsPerDose: Int = 1,
    val refillReminderDays: Int? = null,
    val treatmentEndDateEpochDay: Long? = null,
    val enabled: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
)

// Recognize only a whole pill count. Strengths and instructions must stay intact.
private val pillAmount = Regex("""(10|[1-9])\s+(pills?|tablets?|таблетка|таблетки|таблеток)""", RegexOption.IGNORE_CASE)

fun String.explicitPillCount(): Int? = pillAmount.matchEntire(trim())?.groupValues?.get(1)?.toInt()

fun String.doseNote(pillsPerDose: Int): String = if (explicitPillCount() == pillsPerDose) "" else this

enum class DoseStatus { TAKEN, SKIPPED }

@Entity(
    tableName = "dose_records",
    foreignKeys = [
        ForeignKey(
            entity = MedicationEntity::class,
            parentColumns = ["id"],
            childColumns = ["medicationId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["medicationId", "scheduledFor"], unique = true)],
)
data class DoseRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val medicationId: Long,
    val scheduledFor: Long,
    val status: DoseStatus,
    val completedAt: Long = System.currentTimeMillis(),
    // Null only for records created before stock changes were recorded.
    val pillsDeducted: Int? = null,
)

class Converters {
    @TypeConverter
    fun fromReminderTimes(value: String): List<LocalTime> = value.split(',')
        .filter { it.isNotBlank() }
        .map(LocalTime::parse)
        .sorted()

    @TypeConverter
    fun reminderTimesToString(value: List<LocalTime>): String = value.sorted().joinToString(",")

    @TypeConverter
    fun fromWeekdays(value: String): Set<Int> = value.split(',')
        .filter { it.isNotBlank() }
        .map(String::toInt)
        .toSet()

    @TypeConverter
    fun weekdaysToString(value: Set<Int>): String = value.sorted().joinToString(",")

    @TypeConverter
    fun fromScheduleFrequency(value: String): ScheduleFrequency = ScheduleFrequency.valueOf(value)

    @TypeConverter
    fun scheduleFrequencyToString(value: ScheduleFrequency): String = value.name

    @TypeConverter
    fun fromDoseStatus(value: String): DoseStatus = DoseStatus.valueOf(value)

    @TypeConverter
    fun doseStatusToString(value: DoseStatus): String = value.name
}
