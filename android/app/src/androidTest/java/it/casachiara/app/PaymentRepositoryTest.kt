package it.casachiara.app

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import it.casachiara.app.data.AppDatabase
import it.casachiara.app.data.LEGACY_PAUSE_START_EPOCH_DAY
import it.casachiara.app.data.OccurrenceEntity
import it.casachiara.app.data.PauseIntervalEntity
import it.casachiara.app.data.PaymentEntity
import it.casachiara.app.data.PaymentRepository
import it.casachiara.app.data.Recurrence
import it.casachiara.app.util.CsvImportRow
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PaymentRepositoryTest {
    private lateinit var database: AppDatabase
    private lateinit var repository: PaymentRepository

    @Before
    fun createDatabase() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        repository = PaymentRepository(database, context)
    }

    @After
    fun closeDatabase() {
        database.close()
    }

    @Test
    fun updatePreservesPaidOccurrencesAndRefreshesOpenOnes() = runBlocking {
        val today = LocalDate.of(2026, 6, 15)
        val firstDueDate = today.minusMonths(2)
        val paymentId = repository.addPayment(
            payment(today, firstDueDate, amountCents = 2799),
            today
        )
        val occurrences = repository.occurrencesForPayment(paymentId)
        val current = occurrences.first { LocalDate.ofEpochDay(it.dueDateEpochDay) == today }
        val openBefore = occurrences.first {
            LocalDate.ofEpochDay(it.dueDateEpochDay) == today.plusMonths(1)
        }
        repository.setPaid(current.id, paid = true, today = today)
        database.paymentDao().markReminderSent(openBefore.id)

        repository.updatePayment(
            payment(today, firstDueDate, amountCents = 3999).copy(id = paymentId),
            today
        )

        val updated = repository.occurrencesForPayment(paymentId)
        val paid = updated.first { LocalDate.ofEpochDay(it.dueDateEpochDay) == today }
        val open = updated.first { LocalDate.ofEpochDay(it.dueDateEpochDay) == today.plusMonths(1) }
        assertEquals(today.toEpochDay(), paid.paidDateEpochDay)
        assertEquals(2799, paid.amountCents)
        assertEquals(3999, open.amountCents)
        assertEquals(null, open.paidDateEpochDay)
        assertEquals(openBefore.id, open.id)
        assertTrue(open.notificationSent)
    }

    @Test
    fun pausePreservesOccurrencesAndResumeSkipsOnlyThePauseInterval() = runBlocking {
        val created = LocalDate.of(2026, 1, 15)
        val pauseDate = LocalDate.of(2026, 6, 15)
        val resumeDate = LocalDate.of(2026, 8, 15)
        val paymentId = repository.addPayment(payment(created, created), created)
        val beforePause = repository.occurrencesForPayment(paymentId)

        repository.updatePayment(
            payment(pauseDate, created).copy(id = paymentId, isActive = false),
            pauseDate
        )

        val duringPause = repository.occurrencesForPayment(paymentId)
        assertEquals(beforePause.map { it.id }.toSet(), duringPause.map { it.id }.toSet())
        val openIntervals = database.pauseIntervalDao().getIntervalsForPayment(paymentId)
        assertEquals(1, openIntervals.size)
        assertEquals(pauseDate.toEpochDay(), openIntervals.single().startEpochDay)
        assertEquals(null, openIntervals.single().endEpochDay)
        assertEquals(null, database.paymentDao().getPayment(paymentId)?.pausedAtEpochDay)

        repository.updatePayment(
            payment(resumeDate, created).copy(id = paymentId, isActive = true),
            resumeDate
        )

        val intervals = database.pauseIntervalDao().getIntervalsForPayment(paymentId)
        assertEquals(1, intervals.size)
        assertEquals(resumeDate.toEpochDay(), intervals.single().endEpochDay)
        assertEquals(null, database.paymentDao().getPayment(paymentId)?.pausedAtEpochDay)
        assertPausedDatesAbsent(paymentId, pauseDate, resumeDate)

        repository.ensureOccurrences(resumeDate.plusDays(1))

        assertPausedDatesAbsent(paymentId, pauseDate, resumeDate)
        val dates = repository.occurrencesForPayment(paymentId)
            .map { LocalDate.ofEpochDay(it.dueDateEpochDay) }
        assertTrue(dates.any { it == pauseDate.minusMonths(1) })
        assertTrue(dates.any { it == resumeDate.plusMonths(1) })
    }

    @Test
    fun multiplePauseIntervalsStayExcludedAfterEverySync() = runBlocking {
        val created = LocalDate.of(2026, 1, 15)
        val firstPause = LocalDate.of(2026, 6, 15)
        val firstResume = LocalDate.of(2026, 7, 15)
        val secondPause = LocalDate.of(2026, 9, 15)
        val secondResume = LocalDate.of(2026, 10, 15)
        val paymentId = repository.addPayment(payment(created, created), created)

        repository.updatePayment(
            payment(firstPause, created).copy(id = paymentId, isActive = false),
            firstPause
        )
        repository.updatePayment(
            payment(firstResume, created).copy(id = paymentId, isActive = true),
            firstResume
        )
        repository.updatePayment(
            payment(secondPause, created).copy(id = paymentId, isActive = false),
            secondPause
        )
        repository.updatePayment(
            payment(secondResume, created).copy(id = paymentId, isActive = true),
            secondResume
        )
        repository.ensureOccurrences(LocalDate.of(2026, 11, 15))

        val dates = repository.occurrencesForPayment(paymentId)
            .map { LocalDate.ofEpochDay(it.dueDateEpochDay) }
        assertTrue(dates.none { it >= firstPause && it <= firstResume })
        assertTrue(dates.none { it >= secondPause && it <= secondResume })
        assertTrue(dates.any { it == firstPause.minusMonths(1) })
        assertTrue(dates.any { it == firstResume.plusMonths(1) })
        assertTrue(dates.any { it == secondResume.plusMonths(1) })
        val intervals = database.pauseIntervalDao().getIntervalsForPayment(paymentId)
        assertEquals(2, intervals.size)
        assertTrue(intervals.all { it.endEpochDay != null })
    }

    @Test
    fun legacyPauseWithoutStartDoesNotBackfillOrNotifyOnResume() = runBlocking {
        val created = LocalDate.of(2026, 1, 15)
        val resumeDate = LocalDate.of(2026, 8, 15)
        val existingDueDate = resumeDate.minusDays(2)
        val paymentId = database.paymentDao().insertPayment(
            payment(created, created).copy(isActive = false)
        )
        database.pauseIntervalDao().insertInterval(
            PauseIntervalEntity(
                paymentId = paymentId,
                startEpochDay = LEGACY_PAUSE_START_EPOCH_DAY
            )
        )
        database.paymentDao().insertOccurrences(
            listOf(
                OccurrenceEntity(
                    paymentId = paymentId,
                    dueDateEpochDay = existingDueDate.toEpochDay(),
                    amountCents = 2799
                )
            )
        )
        val existingId = database.paymentDao().getOccurrencesForPayment(paymentId).single().id

        repository.updatePayment(
            payment(resumeDate, created).copy(id = paymentId, isActive = true),
            resumeDate
        )
        repository.ensureOccurrences(resumeDate.plusDays(1))

        val occurrences = repository.occurrencesForPayment(paymentId)
        val dates = occurrences.map { LocalDate.ofEpochDay(it.dueDateEpochDay) }
        assertTrue(dates.any { it == existingDueDate })
        assertEquals(1, dates.count { it <= resumeDate })
        assertTrue(dates.any { it == resumeDate.plusMonths(1) })
        assertTrue(repository.dueReminders(resumeDate).none { it.occurrenceId == existingId })
        val interval = database.pauseIntervalDao().getIntervalsForPayment(paymentId).single()
        assertEquals(LEGACY_PAUSE_START_EPOCH_DAY, interval.startEpochDay)
        assertEquals(resumeDate.toEpochDay(), interval.endEpochDay)
    }

    @Test
    fun futureOccurrenceCanBePaidEarlyWithChosenDate() = runBlocking {
        val today = LocalDate.of(2026, 6, 15)
        val dueDate = today.plusMonths(1)
        val paidDate = today.minusDays(2)
        val paymentId = repository.addPayment(payment(today, dueDate), today)
        val occurrence = repository.occurrencesForPayment(paymentId)
            .first { LocalDate.ofEpochDay(it.dueDateEpochDay) == dueDate }

        repository.setPaid(occurrence.id, paid = true, today = today, paidDate = paidDate)

        val paid = repository.occurrencesForPayment(paymentId)
            .first { it.id == occurrence.id }
        assertEquals(dueDate.toEpochDay(), paid.dueDateEpochDay)
        assertEquals(paidDate.toEpochDay(), paid.paidDateEpochDay)
    }

    @Test
    fun importDoesNotBackfillGapsAndSecondImportDoesNotDuplicate() = runBlocking {
        val firstDueDate = LocalDate.of(2026, 1, 15)
        val january = LocalDate.of(2026, 1, 15)
        val february = LocalDate.of(2026, 2, 15)
        val march = LocalDate.of(2026, 3, 15)
        val april = LocalDate.of(2026, 4, 15)
        val rows = listOf(
            importRow(
                dueDate = january,
                paidDate = january.minusDays(2),
                firstDueDate = firstDueDate,
                importedThroughDate = march
            ),
            importRow(
                dueDate = march,
                firstDueDate = firstDueDate,
                importedThroughDate = march
            )
        )

        val firstSummary = repository.importCsv(rows, today = april)

        assertEquals(1, firstSummary.paymentsAdded)
        assertEquals(2, firstSummary.occurrencesAdded)
        val payment = database.paymentDao().getAllPayments().single()
        assertEquals(firstDueDate.toEpochDay(), payment.firstDueDateEpochDay)
        assertEquals(april.minusDays(1).toEpochDay(), payment.importedThroughEpochDay)
        val occurrences = repository.occurrencesForPayment(payment.id)
        val dates = occurrences.map { LocalDate.ofEpochDay(it.dueDateEpochDay) }
        assertTrue(dates.any { it == january })
        assertTrue(dates.any { it == march })
        assertTrue(dates.none { it == february })
        assertTrue(dates.any { it == april })
        assertEquals(
            january.minusDays(2).toEpochDay(),
            occurrences.first { LocalDate.ofEpochDay(it.dueDateEpochDay) == january }.paidDateEpochDay
        )

        val countAfterFirstImport = occurrences.size
        val secondSummary = repository.importCsv(rows, today = april)

        assertEquals(0, secondSummary.paymentsAdded)
        assertEquals(1, secondSummary.paymentsMerged)
        assertEquals(0, secondSummary.occurrencesAdded)
        assertEquals(countAfterFirstImport, repository.occurrencesForPayment(payment.id).size)
    }

    @Test
    fun oldBackupDoesNotBackfillYearsBeforeImport() = runBlocking {
        val oldDueDate = LocalDate.of(2025, 1, 15)
        val today = LocalDate.of(2026, 12, 15)
        val rows = listOf(
            importRow(
                dueDate = oldDueDate,
                firstDueDate = oldDueDate,
                importedThroughDate = oldDueDate
            )
        )

        repository.importCsv(rows, today = today)

        val payment = database.paymentDao().getAllPayments().single()
        val dates = repository.occurrencesForPayment(payment.id)
            .map { LocalDate.ofEpochDay(it.dueDateEpochDay) }
        assertEquals(listOf(oldDueDate), dates.filter { it < today })
        assertTrue(dates.any { it == today })
        assertTrue(dates.none { it > oldDueDate && it < today })
    }

    @Test
    fun importMergesPaidStateIntoExistingOpenOccurrence() = runBlocking {
        val created = LocalDate.of(2026, 1, 15)
        val dueDate = LocalDate.of(2026, 3, 15)
        val paidDate = LocalDate.of(2026, 3, 10)
        val paymentId = repository.addPayment(payment(created, created), created)
        val local = repository.occurrencesForPayment(paymentId)
            .first { LocalDate.ofEpochDay(it.dueDateEpochDay) == dueDate }
        assertEquals(null, local.paidDateEpochDay)

        val summary = repository.importCsv(
            listOf(
                importRow(
                    dueDate = dueDate,
                    paidDate = paidDate,
                    firstDueDate = created,
                    importedThroughDate = dueDate
                )
            ),
            today = LocalDate.of(2026, 4, 15)
        )

        assertEquals(1, summary.paymentsMerged)
        assertEquals(1, summary.occurrencesUpdated)
        assertEquals(1, database.paymentDao().getAllPayments().size)
        val updated = repository.occurrencesForPayment(paymentId)
            .first { it.id == local.id }
        assertEquals(paidDate.toEpochDay(), updated.paidDateEpochDay)
    }

    @Test
    fun newMetadataRefinesLegacyEstimatedFirstDueDate() = runBlocking {
        val legacyDueDate = LocalDate.of(2026, 2, 28)
        val legacyToday = LocalDate.of(2026, 3, 15)
        repository.importCsv(
            listOf(
                importRow(
                    dueDate = legacyDueDate,
                    recurrence = Recurrence.YEARLY,
                    firstDueDateEstimated = true
                )
            ),
            today = legacyToday
        )
        val legacyPayment = database.paymentDao().getAllPayments().single()
        assertTrue(legacyPayment.firstDueDateEstimated)
        assertEquals(legacyDueDate.toEpochDay(), legacyPayment.firstDueDateEpochDay)

        val realFirstDueDate = LocalDate.of(2025, 1, 31)
        val realDueDate = LocalDate.of(2027, 1, 31)
        val today = LocalDate.of(2027, 2, 15)
        repository.importCsv(
            listOf(
                importRow(
                    dueDate = realDueDate,
                    firstDueDate = realFirstDueDate,
                    importedThroughDate = realDueDate,
                    recurrence = Recurrence.YEARLY
                )
            ),
            today = today
        )

        val updatedPayment = database.paymentDao().getPayment(legacyPayment.id)!!
        assertEquals(realFirstDueDate.toEpochDay(), updatedPayment.firstDueDateEpochDay)
        assertFalse(updatedPayment.firstDueDateEstimated)
        val dates = repository.occurrencesForPayment(legacyPayment.id)
            .map { LocalDate.ofEpochDay(it.dueDateEpochDay) }
        assertTrue(dates.any { it == LocalDate.of(2028, 1, 31) })
        assertTrue(dates.none { it == LocalDate.of(2027, 2, 28) })
        assertTrue(dates.none { it == LocalDate.of(2028, 2, 28) })
    }

    @Test
    fun partialCsvKeepsValidFutureOccurrenceDuringRefinement() = runBlocking {
        val oldFirstDueDate = LocalDate.of(2026, 1, 15)
        val realFirstDueDate = LocalDate.of(2025, 1, 15)
        val validFutureDate = LocalDate.of(2026, 11, 15)
        val partialCsvDate = LocalDate.of(2026, 12, 15)
        val cutoff = LocalDate.of(2026, 12, 31)
        val today = LocalDate.of(2026, 10, 1)
        val paymentId = database.paymentDao().insertPayment(
            payment(LocalDate.of(2026, 1, 1), oldFirstDueDate)
                .copy(firstDueDateEstimated = true)
        )
        database.paymentDao().insertOccurrences(
            listOf(
                OccurrenceEntity(
                    paymentId = paymentId,
                    dueDateEpochDay = validFutureDate.toEpochDay(),
                    amountCents = 2799
                )
            )
        )

        repository.importCsv(
            listOf(
                importRow(
                    dueDate = partialCsvDate,
                    firstDueDate = realFirstDueDate,
                    importedThroughDate = cutoff
                )
            ),
            today = today
        )

        val updatedPayment = database.paymentDao().getPayment(paymentId)!!
        assertEquals(realFirstDueDate.toEpochDay(), updatedPayment.firstDueDateEpochDay)
        assertFalse(updatedPayment.firstDueDateEstimated)
        val dates = repository.occurrencesForPayment(paymentId)
            .map { LocalDate.ofEpochDay(it.dueDateEpochDay) }
        assertTrue(dates.any { it == validFutureDate })
        assertTrue(dates.any { it == partialCsvDate })
    }

    @Test
    fun manualFirstDueDateChangeClearsEstimatedFlag() = runBlocking {
        val oldFirstDueDate = LocalDate.of(2026, 1, 15)
        val newFirstDueDate = LocalDate.of(2026, 2, 20)
        val today = LocalDate.of(2026, 3, 1)
        val paymentId = database.paymentDao().insertPayment(
            payment(oldFirstDueDate, oldFirstDueDate).copy(firstDueDateEstimated = true)
        )

        repository.updatePayment(
            payment(today, newFirstDueDate).copy(
                id = paymentId,
                firstDueDateEstimated = true
            ),
            today
        )

        val updated = database.paymentDao().getPayment(paymentId)!!
        assertEquals(newFirstDueDate.toEpochDay(), updated.firstDueDateEpochDay)
        assertFalse(updated.firstDueDateEstimated)
    }

    @Test
    fun importRejectsFuturePaidDateWithoutPartialWrites() = runBlocking {
        val today = LocalDate.of(2026, 6, 15)
        val rows = listOf(
            importRow(dueDate = today, firstDueDate = today),
            importRow(
                dueDate = today.plusDays(1),
                paidDate = today.plusDays(1),
                firstDueDate = today
            )
        )

        val result = runCatching { repository.importCsv(rows, today) }

        assertTrue(result.isFailure)
        assertTrue(database.paymentDao().getAllPayments().isEmpty())
        assertTrue(database.paymentDao().getOccurrencesBetween(0, Long.MAX_VALUE).isEmpty())
    }

    @Test
    fun knownPauseWinsOverImportedOccurrencePreservation() = runBlocking {
        val firstDueDate = LocalDate.of(2026, 1, 15)
        val pauseStart = LocalDate.of(2026, 1, 1)
        val pauseEnd = LocalDate.of(2026, 1, 31)
        val today = LocalDate.of(2026, 2, 15)
        val paymentId = database.paymentDao().insertPayment(payment(firstDueDate, firstDueDate))
        database.pauseIntervalDao().insertInterval(
            PauseIntervalEntity(
                paymentId = paymentId,
                startEpochDay = pauseStart.toEpochDay(),
                endEpochDay = pauseEnd.toEpochDay()
            )
        )

        repository.importCsv(
            listOf(
                importRow(
                    dueDate = firstDueDate,
                    firstDueDate = firstDueDate,
                    importedThroughDate = pauseEnd
                )
            ),
            today = today
        )

        val dates = repository.occurrencesForPayment(paymentId)
            .map { LocalDate.ofEpochDay(it.dueDateEpochDay) }
        assertTrue(dates.none { it >= pauseStart && it <= pauseEnd })
    }

    @Test
    fun legacyImportKeepsExplicitDatesOutsideEstimatedRecurrence() = runBlocking {
        val today = LocalDate.of(2026, 4, 15)
        val february = LocalDate.of(2026, 2, 28)
        val march = LocalDate.of(2026, 3, 31)

        val summary = repository.importCsv(
            listOf(
                importRow(
                    dueDate = february,
                    firstDueDateEstimated = true
                ),
                importRow(
                    dueDate = march,
                    firstDueDateEstimated = true
                )
            ),
            today = today
        )

        assertEquals(2, summary.occurrencesAdded)
        val payment = database.paymentDao().getAllPayments().single()
        assertTrue(payment.firstDueDateEstimated)
        val dates = repository.occurrencesForPayment(payment.id)
            .map { LocalDate.ofEpochDay(it.dueDateEpochDay) }
        assertTrue(dates.any { it == february })
        assertTrue(dates.any { it == march })

        repository.ensureOccurrences(today)

        val datesAfterSync = repository.occurrencesForPayment(payment.id)
            .map { LocalDate.ofEpochDay(it.dueDateEpochDay) }
        assertTrue(datesAfterSync.any { it == february })
        assertTrue(datesAfterSync.any { it == march })
    }

    @Test
    fun importKeepsMultipleFutureOccurrencesThroughCutoff() = runBlocking {
        val today = LocalDate.of(2026, 6, 15)
        val firstDueDate = LocalDate.of(2028, 1, 1)
        val secondDueDate = LocalDate.of(2028, 2, 1)

        val summary = repository.importCsv(
            listOf(
                importRow(
                    dueDate = firstDueDate,
                    firstDueDate = firstDueDate,
                    importedThroughDate = secondDueDate
                ),
                importRow(
                    dueDate = secondDueDate,
                    firstDueDate = firstDueDate,
                    importedThroughDate = secondDueDate
                )
            ),
            today = today
        )

        assertEquals(2, summary.occurrencesAdded)
        val payment = database.paymentDao().getAllPayments().single()
        val dates = repository.occurrencesForPayment(payment.id)
            .map { LocalDate.ofEpochDay(it.dueDateEpochDay) }
        assertTrue(dates.any { it == firstDueDate })
        assertTrue(dates.any { it == secondDueDate })

        repository.ensureOccurrences(today)

        val datesAfterSync = repository.occurrencesForPayment(payment.id)
            .map { LocalDate.ofEpochDay(it.dueDateEpochDay) }
        assertTrue(datesAfterSync.any { it == firstDueDate })
        assertTrue(datesAfterSync.any { it == secondDueDate })
    }

    @Test
    fun earlierFirstDueDateKeepsValidFutureOccurrenceAndItsState() = runBlocking {
        val today = LocalDate.of(2026, 6, 15)
        val originalFirstDueDate = LocalDate.of(2028, 1, 15)
        val newFirstDueDate = LocalDate.of(2027, 1, 15)
        val paymentId = repository.addPayment(
            payment(today, originalFirstDueDate).copy(
                recurrence = Recurrence.YEARLY.storageValue
            ),
            today
        )
        val originalOccurrence = repository.occurrencesForPayment(paymentId).single()
        database.paymentDao().markReminderSent(originalOccurrence.id)

        repository.updatePayment(
            payment(today, newFirstDueDate).copy(
                id = paymentId,
                recurrence = Recurrence.YEARLY.storageValue
            ),
            today
        )
        repository.ensureOccurrences(today)

        val occurrences = repository.occurrencesForPayment(paymentId)
        val futureOccurrence = occurrences.first {
            LocalDate.ofEpochDay(it.dueDateEpochDay) == originalFirstDueDate
        }
        assertEquals(originalOccurrence.id, futureOccurrence.id)
        assertTrue(futureOccurrence.notificationSent)
        assertTrue(occurrences.any {
            LocalDate.ofEpochDay(it.dueDateEpochDay) == newFirstDueDate
        })
    }

    @Test
    fun futurePaidDateIsRejected() = runBlocking {
        val today = LocalDate.of(2026, 6, 15)
        val paymentId = repository.addPayment(payment(today, today), today)
        val occurrence = repository.occurrencesForPayment(paymentId).first()

        val result = runCatching {
            repository.setPaid(
                occurrence.id,
                paid = true,
                today = today,
                paidDate = today.plusDays(1)
            )
        }

        assertTrue(result.isFailure)
        assertEquals(
            null,
            repository.occurrencesForPayment(paymentId).first { it.id == occurrence.id }.paidDateEpochDay
        )
    }

    @Test
    fun futurePaymentReceivesItsFirstOccurrenceBeyondTheDefaultHorizon() = runBlocking {
        val today = LocalDate.of(2026, 6, 15)
        val firstDueDate = LocalDate.of(2028, 1, 1)

        val paymentId = repository.addPayment(payment(today, firstDueDate), today)

        val occurrences = repository.occurrencesForPayment(paymentId)
        assertEquals(1, occurrences.size)
        assertEquals(firstDueDate.toEpochDay(), occurrences.first().dueDateEpochDay)
    }

    @Test
    fun exportIncludesOnlySelectedNonConsecutiveMonths() = runBlocking {
        val today = LocalDate.of(2026, 6, 15)
        val firstDueDate = LocalDate.of(2026, 1, 1)
        repository.addPayment(payment(today, firstDueDate), today)

        val rows = repository.exportRows(
            setOf(YearMonth.of(2026, 1), YearMonth.of(2026, 3))
        )

        assertEquals(
            listOf(YearMonth.of(2026, 1), YearMonth.of(2026, 3)),
            rows.map { YearMonth.from(it.dueDate) }.distinct()
        )
    }

    @Test
    fun deletingPaymentAlsoDeletesItsOccurrences() = runBlocking {
        val today = LocalDate.of(2026, 6, 15)
        val paymentId = repository.addPayment(
            payment(today, today),
            today
        )
        assertTrue(repository.occurrencesForPayment(paymentId).isNotEmpty())

        repository.deletePayment(paymentId)

        assertTrue(repository.occurrencesForPayment(paymentId).isEmpty())
    }

    private suspend fun assertPausedDatesAbsent(
        paymentId: Long,
        pauseDate: LocalDate,
        resumeDate: LocalDate
    ) {
        val dates = repository.occurrencesForPayment(paymentId)
            .map { LocalDate.ofEpochDay(it.dueDateEpochDay) }
        assertTrue(dates.none { it >= pauseDate && it <= resumeDate })
    }

    private fun importRow(
        dueDate: LocalDate,
        paidDate: LocalDate? = null,
        firstDueDate: LocalDate? = null,
        importedThroughDate: LocalDate? = null,
        recurrence: Recurrence = Recurrence.MONTHLY,
        firstDueDateEstimated: Boolean = false
    ) = CsvImportRow(
        paymentName = "Internet casa",
        category = "Casa",
        recurrence = recurrence,
        dueDate = dueDate,
        paidDate = paidDate,
        amountCents = 2799,
        notes = "",
        firstDueDate = firstDueDate,
        importedThroughDate = importedThroughDate,
        firstDueDateEstimated = firstDueDateEstimated
    )

    private fun payment(
        today: LocalDate,
        firstDueDate: LocalDate,
        amountCents: Long = 2799
    ) = PaymentEntity(
        name = "Internet casa",
        amountCents = amountCents,
        category = "Casa",
        recurrence = Recurrence.MONTHLY.storageValue,
        firstDueDateEpochDay = firstDueDate.toEpochDay(),
        createdAtEpochDay = today.toEpochDay()
    )
}
