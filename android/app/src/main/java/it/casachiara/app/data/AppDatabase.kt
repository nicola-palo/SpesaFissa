package it.casachiara.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [PaymentEntity::class, OccurrenceEntity::class, PauseIntervalEntity::class],
    version = 5,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun paymentDao(): PaymentDao
    abstract fun pauseIntervalDao(): PauseIntervalDao

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE payments ADD COLUMN pausedAtEpochDay INTEGER")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `pause_intervals` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`paymentId` INTEGER NOT NULL, " +
                        "`startEpochDay` INTEGER NOT NULL, " +
                        "`endEpochDay` INTEGER, " +
                        "FOREIGN KEY(`paymentId`) REFERENCES `payments`(`id`) " +
                        "ON UPDATE CASCADE ON DELETE CASCADE )"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_pause_intervals_paymentId` " +
                        "ON `pause_intervals` (`paymentId`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS " +
                        "`index_pause_intervals_paymentId_startEpochDay_endEpochDay` " +
                        "ON `pause_intervals` (`paymentId`, `startEpochDay`, `endEpochDay`)"
                )
                db.execSQL(
                    "INSERT INTO pause_intervals (paymentId, startEpochDay, endEpochDay) " +
                        "SELECT id, COALESCE(pausedAtEpochDay, $LEGACY_PAUSE_START_EPOCH_DAY), NULL " +
                        "FROM payments " +
                        "WHERE pausedAtEpochDay IS NOT NULL OR isActive = 0"
                )
                db.execSQL("UPDATE payments SET pausedAtEpochDay = NULL")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE payments ADD COLUMN importedThroughEpochDay INTEGER")
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE payments ADD COLUMN firstDueDateEstimated INTEGER NOT NULL DEFAULT 0"
                )
                db.execSQL(
                    "UPDATE payments SET firstDueDateEstimated = 1 " +
                        "WHERE importedThroughEpochDay IS NOT NULL"
                )
            }
        }

        fun getInstance(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "casachiara.db"
                ).addMigrations(
                    MIGRATION_1_2,
                    MIGRATION_2_3,
                    MIGRATION_3_4,
                    MIGRATION_4_5
                ).build().also { instance = it }
            }
    }
}
