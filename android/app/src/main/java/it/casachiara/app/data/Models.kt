package it.casachiara.app.data

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

const val LEGACY_PAUSE_START_EPOCH_DAY = -1L

@Entity(tableName = "payments")
data class PaymentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val amountCents: Long,
    val category: String,
    val recurrence: String,
    val firstDueDateEpochDay: Long,
    val reminderDays: Int = 3,
    val remindersEnabled: Boolean = true,
    val colorIndex: Int = 0,
    val notes: String = "",
    val isActive: Boolean = true,
    val createdAtEpochDay: Long = 0,
    val pausedAtEpochDay: Long? = null,
    val importedThroughEpochDay: Long? = null,
    val firstDueDateEstimated: Boolean = false
)

@Entity(
    tableName = "occurrences",
    foreignKeys = [
        ForeignKey(
            entity = PaymentEntity::class,
            parentColumns = ["id"],
            childColumns = ["paymentId"],
            onDelete = ForeignKey.CASCADE,
            onUpdate = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["paymentId", "dueDateEpochDay"], unique = true),
        Index(value = ["paymentId"])
    ]
)
data class OccurrenceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val paymentId: Long,
    val dueDateEpochDay: Long,
    val amountCents: Long,
    val paidDateEpochDay: Long? = null,
    val notificationSent: Boolean = false
)

@Entity(
    tableName = "pause_intervals",
    foreignKeys = [
        ForeignKey(
            entity = PaymentEntity::class,
            parentColumns = ["id"],
            childColumns = ["paymentId"],
            onDelete = ForeignKey.CASCADE,
            onUpdate = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["paymentId"]),
        Index(value = ["paymentId", "startEpochDay", "endEpochDay"])
    ]
)
data class PauseIntervalEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val paymentId: Long,
    val startEpochDay: Long,
    val endEpochDay: Long? = null
)

@Dao
interface PaymentDao {
    @Query("SELECT * FROM payments ORDER BY isActive DESC, name COLLATE NOCASE ASC")
    fun observePayments(): Flow<List<PaymentEntity>>

    @Query("SELECT * FROM payments ORDER BY name COLLATE NOCASE ASC")
    suspend fun getAllPayments(): List<PaymentEntity>

    @Query("SELECT * FROM payments WHERE id = :paymentId")
    suspend fun getPayment(paymentId: Long): PaymentEntity?

    @Insert
    suspend fun insertPayment(payment: PaymentEntity): Long

    @Update
    suspend fun updatePayment(payment: PaymentEntity)

    @Query("DELETE FROM payments WHERE id = :paymentId")
    suspend fun deletePaymentById(paymentId: Long)

    @Query("SELECT * FROM occurrences ORDER BY dueDateEpochDay ASC, id ASC")
    fun observeOccurrences(): Flow<List<OccurrenceEntity>>

    @Query("SELECT * FROM occurrences WHERE paymentId = :paymentId ORDER BY dueDateEpochDay DESC, id DESC")
    suspend fun getOccurrencesForPayment(paymentId: Long): List<OccurrenceEntity>

    @Query(
        "SELECT * FROM occurrences " +
            "WHERE dueDateEpochDay >= :fromEpochDay AND dueDateEpochDay <= :toEpochDay " +
            "ORDER BY dueDateEpochDay ASC, id ASC"
    )
    suspend fun getOccurrencesBetween(fromEpochDay: Long, toEpochDay: Long): List<OccurrenceEntity>

    @Query(
        "SELECT * FROM occurrences " +
            "WHERE paidDateEpochDay IS NULL AND notificationSent = 0 " +
            "ORDER BY dueDateEpochDay ASC"
    )
    suspend fun getUnnotifiedUnpaidOccurrences(): List<OccurrenceEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertOccurrences(occurrences: List<OccurrenceEntity>)

    @Update
    suspend fun updateOccurrence(occurrence: OccurrenceEntity)

    @Query("UPDATE occurrences SET paidDateEpochDay = :paidDateEpochDay WHERE id = :occurrenceId")
    suspend fun setPaidDate(occurrenceId: Long, paidDateEpochDay: Long?)

    @Query("UPDATE occurrences SET notificationSent = 1 WHERE id = :occurrenceId")
    suspend fun markReminderSent(occurrenceId: Long)

    @Query("DELETE FROM occurrences WHERE id = :occurrenceId")
    suspend fun deleteOccurrenceById(occurrenceId: Long)

    @Query(
        "DELETE FROM occurrences WHERE paymentId = :paymentId " +
            "AND paidDateEpochDay IS NULL " +
            "AND dueDateEpochDay >= :fromEpochDay AND dueDateEpochDay <= :toEpochDay"
    )
    suspend fun deleteOpenOccurrencesBetween(
        paymentId: Long,
        fromEpochDay: Long,
        toEpochDay: Long
    )
}

@Dao
interface PauseIntervalDao {
    @Query(
        "SELECT * FROM pause_intervals WHERE paymentId = :paymentId " +
            "ORDER BY startEpochDay ASC, id ASC"
    )
    suspend fun getIntervalsForPayment(paymentId: Long): List<PauseIntervalEntity>

    @Query("SELECT * FROM pause_intervals WHERE paymentId = :paymentId AND endEpochDay IS NULL")
    suspend fun getOpenIntervals(paymentId: Long): List<PauseIntervalEntity>

    @Insert
    suspend fun insertInterval(interval: PauseIntervalEntity): Long

    @Query(
        "UPDATE pause_intervals SET endEpochDay = :endEpochDay " +
            "WHERE paymentId = :paymentId AND endEpochDay IS NULL"
    )
    suspend fun closeOpenIntervals(paymentId: Long, endEpochDay: Long)
}
