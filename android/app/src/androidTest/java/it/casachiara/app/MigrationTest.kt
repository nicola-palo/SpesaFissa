package it.casachiara.app

import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import it.casachiara.app.data.AppDatabase
import it.casachiara.app.data.LEGACY_PAUSE_START_EPOCH_DAY
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MigrationTest {
    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        AppDatabase::class.java,
        emptyList(),
        FrameworkSQLiteOpenHelperFactory()
    )

    @Test
    fun migrationFromV1ToV5PreservesPaymentsAndOccurrences() {
        val databaseName = "casachiara-migration-v1"
        val database = helper.createDatabase(databaseName, 1)
        database.execSQL(INSERT_PAYMENT_V1)
        database.execSQL(INSERT_OCCURRENCE)
        database.close()

        val migrated = helper.runMigrationsAndValidate(
            databaseName,
            5,
            true,
            AppDatabase.MIGRATION_1_2,
            AppDatabase.MIGRATION_2_3,
            AppDatabase.MIGRATION_3_4,
            AppDatabase.MIGRATION_4_5
        )
        helper.closeWhenFinished(migrated)
        val sqlite = migrated

        sqlite.query("SELECT name, pausedAtEpochDay FROM payments WHERE id = 1").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("Affitto", cursor.getString(0))
            assertTrue(cursor.isNull(1))
        }
        sqlite.query("SELECT COUNT(*) FROM occurrences WHERE paymentId = 1").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals(1, cursor.getInt(0))
        }
        sqlite.query("SELECT COUNT(*) FROM pause_intervals").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals(0, cursor.getInt(0))
        }
    }

    @Test
    fun migrationFromV2ToV5MovesLegacyPauseIntoInterval() {
        val databaseName = "casachiara-migration-v2"
        val database = helper.createDatabase(databaseName, 2)
        database.execSQL(INSERT_PAYMENT_V2_PAUSED)
        database.execSQL(INSERT_OCCURRENCE)
        database.close()

        val migrated = helper.runMigrationsAndValidate(
            databaseName,
            5,
            true,
            AppDatabase.MIGRATION_2_3,
            AppDatabase.MIGRATION_3_4,
            AppDatabase.MIGRATION_4_5
        )
        helper.closeWhenFinished(migrated)
        val sqlite = migrated

        sqlite.query(
            "SELECT paymentId, startEpochDay, endEpochDay FROM pause_intervals"
        ).use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals(1L, cursor.getLong(0))
            assertEquals(20_100L, cursor.getLong(1))
            assertTrue(cursor.isNull(2))
            assertFalse(cursor.moveToNext())
        }
        sqlite.query("SELECT pausedAtEpochDay FROM payments WHERE id = 1").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertTrue(cursor.isNull(0))
        }
        sqlite.query("SELECT COUNT(*) FROM occurrences WHERE paymentId = 1").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals(1, cursor.getInt(0))
        }
    }

    @Test
    fun migrationFromV1InactiveWithoutDateCreatesLegacyPause() {
        val databaseName = "casachiara-migration-v1-inactive"
        val database = helper.createDatabase(databaseName, 1)
        database.execSQL(INSERT_PAYMENT_V1_INACTIVE)
        database.execSQL(INSERT_OCCURRENCE)
        database.close()

        val migrated = helper.runMigrationsAndValidate(
            databaseName,
            5,
            true,
            AppDatabase.MIGRATION_1_2,
            AppDatabase.MIGRATION_2_3,
            AppDatabase.MIGRATION_3_4,
            AppDatabase.MIGRATION_4_5
        )
        helper.closeWhenFinished(migrated)

        migrated.query(
            "SELECT startEpochDay, endEpochDay FROM pause_intervals WHERE paymentId = 1"
        ).use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals(LEGACY_PAUSE_START_EPOCH_DAY, cursor.getLong(0))
            assertTrue(cursor.isNull(1))
            assertFalse(cursor.moveToNext())
        }
        migrated.query("SELECT COUNT(*) FROM occurrences WHERE paymentId = 1").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals(1, cursor.getInt(0))
        }
    }

    @Test
    fun migrationFromV3ToV5AddsImportCutoffWithoutLosingData() {
        val databaseName = "casachiara-migration-v3"
        val database = helper.createDatabase(databaseName, 3)
        database.execSQL(INSERT_PAYMENT_V1)
        database.execSQL(INSERT_OCCURRENCE)
        database.close()

        val migrated = helper.runMigrationsAndValidate(
            databaseName,
            5,
            true,
            AppDatabase.MIGRATION_3_4,
            AppDatabase.MIGRATION_4_5
        )
        helper.closeWhenFinished(migrated)

        migrated.query("SELECT importedThroughEpochDay FROM payments WHERE id = 1").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertTrue(cursor.isNull(0))
        }
        migrated.query("SELECT COUNT(*) FROM occurrences WHERE paymentId = 1").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals(1, cursor.getInt(0))
        }
    }

    @Test
    fun migrationFromV4ToV5AddsEstimatedFirstDueDateFlag() {
        val databaseName = "casachiara-migration-v4"
        val database = helper.createDatabase(databaseName, 4)
        database.execSQL(INSERT_PAYMENT_V1)
        database.execSQL(INSERT_PAYMENT_V4_IMPORTED)
        database.execSQL(INSERT_OCCURRENCE)
        database.close()

        val migrated = helper.runMigrationsAndValidate(
            databaseName,
            5,
            true,
            AppDatabase.MIGRATION_4_5
        )
        helper.closeWhenFinished(migrated)

        migrated.query(
            "SELECT importedThroughEpochDay, firstDueDateEstimated FROM payments WHERE id = 1"
        ).use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertTrue(cursor.isNull(0))
            assertEquals(0, cursor.getInt(1))
        }
        migrated.query(
            "SELECT importedThroughEpochDay, firstDueDateEstimated FROM payments WHERE id = 2"
        ).use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals(20_100L, cursor.getLong(0))
            assertEquals(1, cursor.getInt(1))
        }
        migrated.query("SELECT COUNT(*) FROM occurrences WHERE paymentId = 1").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals(1, cursor.getInt(0))
        }
    }

    private companion object {
        const val INSERT_PAYMENT_V1 =
            "INSERT INTO payments (" +
                "id, name, amountCents, category, recurrence, firstDueDateEpochDay, " +
                "reminderDays, remindersEnabled, colorIndex, notes, isActive, createdAtEpochDay" +
                ") VALUES (1, 'Affitto', 100000, 'Casa', 'MONTHLY', 20000, 3, 1, 0, '', 1, 20000)"

        const val INSERT_PAYMENT_V1_INACTIVE =
            "INSERT INTO payments (" +
                "id, name, amountCents, category, recurrence, firstDueDateEpochDay, " +
                "reminderDays, remindersEnabled, colorIndex, notes, isActive, createdAtEpochDay" +
                ") VALUES (1, 'Affitto', 100000, 'Casa', 'MONTHLY', 20000, 3, 1, 0, '', 0, 20000)"

        const val INSERT_PAYMENT_V2_PAUSED =
            "INSERT INTO payments (" +
                "id, name, amountCents, category, recurrence, firstDueDateEpochDay, " +
                "reminderDays, remindersEnabled, colorIndex, notes, isActive, createdAtEpochDay, " +
                "pausedAtEpochDay" +
                ") VALUES (1, 'Affitto', 100000, 'Casa', 'MONTHLY', 20000, 3, 1, 0, '', 0, 20000, 20100)"

        const val INSERT_PAYMENT_V4_IMPORTED =
            "INSERT INTO payments (" +
                "id, name, amountCents, category, recurrence, firstDueDateEpochDay, " +
                "reminderDays, remindersEnabled, colorIndex, notes, isActive, createdAtEpochDay, " +
                "pausedAtEpochDay, importedThroughEpochDay" +
                ") VALUES (2, 'Importato', 100000, 'Casa', 'MONTHLY', 20000, 3, 1, 0, '', 1, 20000, NULL, 20100)"

        const val INSERT_OCCURRENCE =
            "INSERT INTO occurrences (" +
                "id, paymentId, dueDateEpochDay, amountCents, paidDateEpochDay, notificationSent" +
                ") VALUES (1, 1, 20000, 100000, NULL, 0)"
    }
}
