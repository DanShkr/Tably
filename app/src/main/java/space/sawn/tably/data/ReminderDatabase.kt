package space.sawn.tably.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(entities = [MedicationEntity::class, DoseRecordEntity::class], version = 4)
@TypeConverters(Converters::class)
abstract class ReminderDatabase : RoomDatabase() {
    abstract fun reminderDao(): ReminderDao

    companion object {
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE medications ADD COLUMN frequency TEXT NOT NULL DEFAULT 'DAILY'")
                database.execSQL("ALTER TABLE medications ADD COLUMN intervalDays INTEGER NOT NULL DEFAULT 1")
                database.execSQL("ALTER TABLE medications ADD COLUMN startDateEpochDay INTEGER NOT NULL DEFAULT 0")
                database.execSQL("ALTER TABLE medications ADD COLUMN weekdays TEXT NOT NULL DEFAULT ''")
                database.execSQL("ALTER TABLE medications ADD COLUMN dayOfMonth INTEGER NOT NULL DEFAULT 1")
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE medications ADD COLUMN photoPath TEXT")
                database.execSQL("ALTER TABLE medications ADD COLUMN pillCount INTEGER")
                database.execSQL("ALTER TABLE medications ADD COLUMN pillsPerDose INTEGER NOT NULL DEFAULT 1")
                database.execSQL("ALTER TABLE medications ADD COLUMN refillReminderDays INTEGER")
                database.execSQL("ALTER TABLE medications ADD COLUMN treatmentEndDateEpochDay INTEGER")
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE dose_records ADD COLUMN pillsDeducted INTEGER")
            }
        }

        fun create(context: Context): ReminderDatabase = Room.databaseBuilder(
            context,
            ReminderDatabase::class.java,
            "reminder.db",
        ).addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4).build()
    }
}
