package it.casachiara.app.data

import android.content.Context
import androidx.room.withTransaction
import it.casachiara.app.R
import it.casachiara.app.util.CsvImportRow
import it.casachiara.app.util.CsvRow
import it.casachiara.app.util.RecurrenceUtils
import it.casachiara.app.util.localizedDataString
import java.time.LocalDate
import java.time.YearMonth
import java.util.Locale
import kotlinx.coroutines.flow.Flow

data class ReminderRow(
    val occurrenceId: Long,
    val paymentName: String,
    val amountCents: Long,
    val dueDate: LocalDate
)

data class CsvImportSummary(
    val paymentsAdded: Int = 0,
    val paymentsMerged: Int = 0,
    val occurrencesAdded: Int = 0,
    val occurrencesUpdated: Int = 0,
    val duplicatesSkipped: Int = 0
)

private data class PaymentImportKey(
    val name: String,
    val category: String,
    val recurrence: String
)

class PaymentRepository(
    private val database: AppDatabase,
    private val context: Context? = null
) {
    private val dao = database.paymentDao()
    private val pauseDao = database.pauseIntervalDao()

    val payments: Flow<List<PaymentEntity>> = dao.observePayments()
    val occurrences: Flow<List<OccurrenceEntity>> = dao.observeOccurrences()

    suspend fun ensureOccurrences(today: LocalDate = LocalDate.now()) {
        val paymentIds = dao.getAllPayments().map { it.id }
        paymentIds.forEach { paymentId ->
            database.withTransaction {
                val payment = dao.getPayment(paymentId) ?: return@withTransaction
                if (payment.isActive) {
                    syncOccurrences(payment, today)
                }
            }
        }
    }

    suspend fun addPayment(payment: PaymentEntity, today: LocalDate = LocalDate.now()): Long =
        database.withTransaction {
            validate(payment)
            val paymentId = dao.insertPayment(payment.copy(pausedAtEpochDay = null))
            val storedPayment = payment.copy(id = paymentId, pausedAtEpochDay = null)
            if (storedPayment.isActive) {
                syncOccurrences(storedPayment, today)
            } else {
                pauseDao.insertInterval(
                    PauseIntervalEntity(
                        paymentId = paymentId,
                        startEpochDay = today.toEpochDay()
                    )
                )
            }
            paymentId
        }

    suspend fun updatePayment(payment: PaymentEntity, today: LocalDate = LocalDate.now()) =
        database.withTransaction {
            validate(payment)
            val previous = dao.getPayment(payment.id)
                ?: throw IllegalArgumentException(
                    localizedDataString(
                        context,
                        R.string.data_error_payment_not_found,
                        "Payment not found"
                    )
                )
            val pausing = previous.isActive && !payment.isActive
            val resuming = !previous.isActive && payment.isActive
            val storedPayment = payment.copy(
                pausedAtEpochDay = null,
                firstDueDateEstimated = payment.firstDueDateEstimated &&
                    previous.firstDueDateEpochDay == payment.firstDueDateEpochDay
            )

            dao.updatePayment(storedPayment)
            when {
                pausing -> {
                    if (pauseDao.getOpenIntervals(storedPayment.id).isEmpty()) {
                        pauseDao.insertInterval(
                            PauseIntervalEntity(
                                paymentId = storedPayment.id,
                                startEpochDay = today.toEpochDay()
                            )
                        )
                    }
                }

                resuming -> {
                    if (pauseDao.getIntervalsForPayment(storedPayment.id).isEmpty()) {
                        pauseDao.insertInterval(
                            PauseIntervalEntity(
                                paymentId = storedPayment.id,
                                startEpochDay = previous.pausedAtEpochDay
                                    ?: LEGACY_PAUSE_START_EPOCH_DAY
                            )
                        )
                    }
                    pauseDao.closeOpenIntervals(storedPayment.id, today.toEpochDay())
                    syncOccurrences(storedPayment, today)
                }

                storedPayment.isActive -> syncOccurrences(storedPayment, today)

                else -> {
                    val intervals = pauseDao.getIntervalsForPayment(storedPayment.id)
                    if (intervals.isEmpty()) {
                        pauseDao.insertInterval(
                            PauseIntervalEntity(
                                paymentId = storedPayment.id,
                                startEpochDay = previous.pausedAtEpochDay
                                    ?: LEGACY_PAUSE_START_EPOCH_DAY
                            )
                        )
                    } else if (intervals.none { it.endEpochDay == null }) {
                        pauseDao.insertInterval(
                            PauseIntervalEntity(
                                paymentId = storedPayment.id,
                                startEpochDay = today.toEpochDay()
                            )
                        )
                    }
                }
            }
        }

    suspend fun deletePayment(paymentId: Long) {
        database.withTransaction {
            dao.deletePaymentById(paymentId)
        }
    }

    suspend fun setPaid(
        occurrenceId: Long,
        paid: Boolean,
        today: LocalDate = LocalDate.now(),
        paidDate: LocalDate? = null
    ) {
        val effectivePaidDate = paidDate ?: today
        require(!paid || effectivePaidDate <= today) {
            localizedDataString(
                context,
                R.string.data_error_paid_date_future,
                "The payment date cannot be in the future."
            )
        }
        dao.setPaidDate(occurrenceId, if (paid) effectivePaidDate.toEpochDay() else null)
    }

    suspend fun occurrencesForPayment(paymentId: Long): List<OccurrenceEntity> =
        dao.getOccurrencesForPayment(paymentId)

    suspend fun exportRows(periods: Set<YearMonth>): List<CsvRow> {
        if (periods.isEmpty()) return emptyList()

        val sortedPeriods = periods.sorted()
        val from = sortedPeriods.first().atDay(1)
        val to = sortedPeriods.last().atEndOfMonth()
        val payments = dao.getAllPayments().associateBy { it.id }

        return dao.getOccurrencesBetween(from.toEpochDay(), to.toEpochDay()).mapNotNull { occurrence ->
            val dueDate = LocalDate.ofEpochDay(occurrence.dueDateEpochDay)
            if (YearMonth.from(dueDate) !in periods) return@mapNotNull null

            val payment = payments[occurrence.paymentId] ?: return@mapNotNull null
            CsvRow(
                paymentName = payment.name,
                category = payment.category,
                recurrenceLabel = Recurrence.fromStorage(payment.recurrence).shortLabel,
                dueDate = dueDate,
                paidDate = occurrence.paidDateEpochDay?.let(LocalDate::ofEpochDay),
                amountCents = occurrence.amountCents,
                notes = payment.notes,
                firstDueDate = LocalDate.ofEpochDay(payment.firstDueDateEpochDay),
                importedThroughDate = payment.importedThroughEpochDay?.let(LocalDate::ofEpochDay),
                firstDueDateEstimated = payment.firstDueDateEstimated
            )
        }
    }

    suspend fun importCsv(
        rows: List<CsvImportRow>,
        today: LocalDate = LocalDate.now()
    ): CsvImportSummary {
        if (rows.isEmpty()) return CsvImportSummary()
        rows.forEachIndexed { index, row ->
            require(row.paidDate == null || row.paidDate <= today) {
                localizedDataString(
                    context,
                    R.string.data_error_import_paid_date_future,
                    "Row %1\$d: the payment date cannot be in the future.",
                    index + 2
                )
            }
        }

        var paymentsAdded = 0
        var paymentsMerged = 0
        var occurrencesAdded = 0
        var occurrencesUpdated = 0
        var duplicatesSkipped = 0

        database.withTransaction {
            val existingPayments = dao.getAllPayments().toMutableList()
            rows.groupBy { paymentImportKey(it) }.forEach { (key, groupRows) ->
                val sortedRows = groupRows.sortedBy { it.dueDate }
                val uniqueRows = sortedRows.groupBy { it.dueDate }.values.map { duplicates ->
                    duplicates.lastOrNull { it.paidDate != null } ?: duplicates.last()
                }
                duplicatesSkipped += sortedRows.size - uniqueRows.size

                val explicitFirstDueDate = sortedRows
                    .filter { it.firstDueDate != null && !it.firstDueDateEstimated }
                    .mapNotNull { it.firstDueDate }
                    .minOrNull()
                val firstDueDate = explicitFirstDueDate
                    ?: sortedRows.mapNotNull { it.firstDueDate }.minOrNull()
                    ?: sortedRows.first().dueDate
                val firstDueDateEstimated = explicitFirstDueDate == null
                val lastImportedDate = maxOf(
                    sortedRows.last().dueDate,
                    sortedRows.mapNotNull { it.importedThroughDate }.maxOrNull()
                        ?: sortedRows.last().dueDate
                )
                val importedThroughDate = maxOf(lastImportedDate, today.minusDays(1))
                val latestRow = sortedRows.last()
                val existingPayment = existingPayments.firstOrNull {
                    paymentImportKey(it) == key
                }
                val paymentId: Long

                if (existingPayment == null) {
                    val newPayment = PaymentEntity(
                        name = sortedRows.first().paymentName,
                        amountCents = latestRow.amountCents,
                        category = sortedRows.first().category,
                        recurrence = latestRow.recurrence.storageValue,
                        firstDueDateEpochDay = firstDueDate.toEpochDay(),
                        notes = sortedRows.lastOrNull { it.notes.isNotBlank() }?.notes.orEmpty(),
                        createdAtEpochDay = minOf(firstDueDate, today).toEpochDay(),
                        importedThroughEpochDay = importedThroughDate.toEpochDay(),
                        firstDueDateEstimated = firstDueDateEstimated
                    )
                    paymentId = dao.insertPayment(newPayment)
                    existingPayments += newPayment.copy(id = paymentId)
                    paymentsAdded++
                } else {
                    val cutoff = maxOf(
                        existingPayment.importedThroughEpochDay ?: Long.MIN_VALUE,
                        importedThroughDate.toEpochDay()
                    )
                    val refinedFirstDueDate = explicitFirstDueDate?.takeIf {
                        existingPayment.firstDueDateEstimated
                    }
                    dao.updatePayment(
                        existingPayment.copy(
                            firstDueDateEpochDay = refinedFirstDueDate?.toEpochDay()
                                ?: existingPayment.firstDueDateEpochDay,
                            firstDueDateEstimated = if (refinedFirstDueDate != null) {
                                false
                            } else {
                                existingPayment.firstDueDateEstimated
                            },
                            importedThroughEpochDay = cutoff
                        )
                    )
                    paymentId = existingPayment.id
                    paymentsMerged++
                }

                val existingOccurrences = dao.getOccurrencesForPayment(paymentId)
                    .associateBy { it.dueDateEpochDay }
                uniqueRows.forEach { row ->
                    val epochDay = row.dueDate.toEpochDay()
                    val current = existingOccurrences[epochDay]
                    if (current == null) {
                        dao.insertOccurrences(
                            listOf(
                                OccurrenceEntity(
                                    paymentId = paymentId,
                                    dueDateEpochDay = epochDay,
                                    amountCents = row.amountCents,
                                    paidDateEpochDay = row.paidDate?.toEpochDay(),
                                    notificationSent = row.paidDate != null || row.dueDate.isBefore(today)
                                )
                            )
                        )
                        occurrencesAdded++
                    } else {
                        duplicatesSkipped++
                        val importedPaidDate = row.paidDate?.toEpochDay()
                        if (current.paidDateEpochDay == null && importedPaidDate != null) {
                            dao.updateOccurrence(current.copy(paidDateEpochDay = importedPaidDate))
                            occurrencesUpdated++
                        }
                    }
                }
            }
        }

        ensureOccurrences(today)
        return CsvImportSummary(
            paymentsAdded = paymentsAdded,
            paymentsMerged = paymentsMerged,
            occurrencesAdded = occurrencesAdded,
            occurrencesUpdated = occurrencesUpdated,
            duplicatesSkipped = duplicatesSkipped
        )
    }

    suspend fun dueReminders(today: LocalDate = LocalDate.now()): List<ReminderRow> {
        val payments = dao.getAllPayments().associateBy { it.id }
        val pauseIntervalsByPayment = mutableMapOf<Long, List<PauseIntervalEntity>>()
        payments.keys.forEach { paymentId ->
            pauseIntervalsByPayment[paymentId] = pauseDao.getIntervalsForPayment(paymentId)
        }
        val oldestOverdueDate = today.minusDays(7)

        return dao.getUnnotifiedUnpaidOccurrences().mapNotNull { occurrence ->
            val payment = payments[occurrence.paymentId] ?: return@mapNotNull null
            val dueDate = LocalDate.ofEpochDay(occurrence.dueDateEpochDay)
            val reminderDate = dueDate.minusDays(payment.reminderDays.toLong())
            val isPausedDate = pauseIntervalsByPayment[payment.id].orEmpty().any { interval ->
                isDateWithinPause(interval, occurrence.dueDateEpochDay)
            }
            val shouldNotify = payment.isActive &&
                payment.remindersEnabled &&
                !isPausedDate &&
                !dueDate.isBefore(oldestOverdueDate) &&
                !today.isBefore(reminderDate)

            if (!shouldNotify) {
                null
            } else {
                ReminderRow(
                    occurrenceId = occurrence.id,
                    paymentName = payment.name,
                    amountCents = occurrence.amountCents,
                    dueDate = dueDate
                )
            }
        }
    }

    suspend fun markReminderSent(occurrenceId: Long) {
        dao.markReminderSent(occurrenceId)
    }

    private suspend fun syncOccurrences(
        payment: PaymentEntity,
        today: LocalDate
    ) {
        if (!payment.isActive) return

        val pauseIntervals = pauseDao.getIntervalsForPayment(payment.id)
        val existing = dao.getOccurrencesForPayment(payment.id)
        val latestOpenOccurrenceDate = existing
            .filter { it.paidDateEpochDay == null }
            .maxOfOrNull { LocalDate.ofEpochDay(it.dueDateEpochDay) }
        val importedThroughEpochDay = payment.importedThroughEpochDay
        val firstDueDate = LocalDate.ofEpochDay(payment.firstDueDateEpochDay)
        val importedThroughDate = importedThroughEpochDay?.let(LocalDate::ofEpochDay)
        val endDate = maxOf(
            today.plusYears(1),
            firstDueDate,
            importedThroughDate ?: firstDueDate,
            latestOpenOccurrenceDate ?: firstDueDate
        )
        val recurrenceDates = RecurrenceUtils.occurrenceDates(
            firstDueDateEpochDay = payment.firstDueDateEpochDay,
            recurrenceStorage = payment.recurrence,
            endDate = endDate
        )
        val recurrenceByDate = recurrenceDates.associateBy { it.toEpochDay() }
        val desiredDates = recurrenceDates.filter { dueDate ->
            val epochDay = dueDate.toEpochDay()
            (importedThroughEpochDay == null || epochDay > importedThroughEpochDay) &&
                pauseIntervals.none { interval -> isDateWithinPause(interval, epochDay) }
        }
        val desiredByDate = desiredDates.associateBy { it.toEpochDay() }
        val existingByDate = existing.associateBy { it.dueDateEpochDay }

        existing.forEach { occurrence ->
            val preservedByLegacyPause = pauseIntervals.any { interval ->
                interval.startEpochDay == LEGACY_PAUSE_START_EPOCH_DAY &&
                    isDateWithinPause(interval, occurrence.dueDateEpochDay)
            }
            val preservedByKnownPause = pauseIntervals.any { interval ->
                interval.startEpochDay != LEGACY_PAUSE_START_EPOCH_DAY &&
                    isDateWithinPause(interval, occurrence.dueDateEpochDay)
            }
            val preservedByImport = importedThroughEpochDay != null &&
                occurrence.dueDateEpochDay <= importedThroughEpochDay &&
                (occurrence.dueDateEpochDay in recurrenceByDate || payment.firstDueDateEstimated) &&
                !preservedByKnownPause
            if (occurrence.paidDateEpochDay == null &&
                occurrence.dueDateEpochDay !in desiredByDate &&
                !preservedByLegacyPause &&
                !preservedByImport
            ) {
                dao.deleteOccurrenceById(occurrence.id)
            }
        }

        val toInsert = desiredByDate.mapNotNull { (epochDay, _) ->
            val current = existingByDate[epochDay] ?: return@mapNotNull OccurrenceEntity(
                paymentId = payment.id,
                dueDateEpochDay = epochDay,
                amountCents = payment.amountCents
            )

            if (current.paidDateEpochDay == null &&
                current.amountCents != payment.amountCents &&
                (importedThroughEpochDay == null || epochDay > importedThroughEpochDay)
            ) {
                dao.updateOccurrence(current.copy(amountCents = payment.amountCents))
            }
            null
        }

        if (toInsert.isNotEmpty()) {
            dao.insertOccurrences(toInsert)
        }
    }

    private fun isDateWithinPause(interval: PauseIntervalEntity, epochDay: Long): Boolean {
        val endEpochDay = interval.endEpochDay
        return if (interval.startEpochDay == LEGACY_PAUSE_START_EPOCH_DAY) {
            endEpochDay == null || epochDay <= endEpochDay
        } else {
            epochDay >= interval.startEpochDay &&
                (endEpochDay == null || epochDay <= endEpochDay)
        }
    }

    private fun paymentImportKey(row: CsvImportRow): PaymentImportKey = PaymentImportKey(
        name = normalizeImportValue(row.paymentName),
        category = normalizeImportValue(row.category),
        recurrence = row.recurrence.storageValue
    )

    private fun paymentImportKey(payment: PaymentEntity): PaymentImportKey = PaymentImportKey(
        name = normalizeImportValue(payment.name),
        category = normalizeImportValue(payment.category),
        recurrence = payment.recurrence
    )

    private fun normalizeImportValue(value: String): String =
        value.trim().lowercase(Locale.ROOT).replace(Regex("\\s+"), " ")

    private fun validate(payment: PaymentEntity) {
        require(payment.name.isNotBlank()) {
            localizedDataString(
                context,
                R.string.data_error_payment_name_required,
                "Name is required"
            )
        }
        require(payment.amountCents > 0) {
            localizedDataString(
                context,
                R.string.data_error_payment_amount_positive,
                "The amount must be greater than zero"
            )
        }
        require(payment.reminderDays in 0..30) {
            localizedDataString(
                context,
                R.string.data_error_payment_reminder_days,
                "Invalid reminder lead time"
            )
        }
    }
}
