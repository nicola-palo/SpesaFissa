package it.casachiara.app

import it.casachiara.app.data.Recurrence
import it.casachiara.app.util.RecurrenceUtils
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RecurrenceUtilsTest {
    @Test
    fun monthlyRecurrenceKeepsTheOriginalDayWhenPossible() {
        val firstDueDate = LocalDate.of(2026, 1, 31)

        val dates = RecurrenceUtils.occurrenceDates(
            firstDueDateEpochDay = firstDueDate.toEpochDay(),
            recurrenceStorage = Recurrence.MONTHLY.storageValue,
            endDate = LocalDate.of(2026, 5, 1)
        )

        assertEquals(
            listOf(
                LocalDate.of(2026, 1, 31),
                LocalDate.of(2026, 2, 28),
                LocalDate.of(2026, 3, 31),
                LocalDate.of(2026, 4, 30)
            ),
            dates
        )
    }

    @Test
    fun customMonthlyAndYearlyRecurrencesUseTheExpectedIntervals() {
        val firstDueDate = LocalDate.of(2026, 1, 31)

        val everyTwoMonths = RecurrenceUtils.occurrenceDates(
            firstDueDate.toEpochDay(),
            Recurrence.EVERY_2_MONTHS.storageValue,
            LocalDate.of(2026, 7, 31)
        )
        val yearly = RecurrenceUtils.occurrenceDates(
            firstDueDate.toEpochDay(),
            Recurrence.YEARLY.storageValue,
            LocalDate.of(2028, 1, 31)
        )

        assertEquals(
            listOf(
                LocalDate.of(2026, 1, 31),
                LocalDate.of(2026, 3, 31),
                LocalDate.of(2026, 5, 31),
                LocalDate.of(2026, 7, 31)
            ),
            everyTwoMonths
        )
        assertEquals(3, yearly.size)
        assertEquals(LocalDate.of(2028, 1, 31), yearly.last())
    }

    @Test
    fun weeklyRecurrenceIncludesTheEndDate() {
        val firstDueDate = LocalDate.of(2026, 6, 1)

        val dates = RecurrenceUtils.occurrenceDates(
            firstDueDate.toEpochDay(),
            Recurrence.WEEKLY.storageValue,
            LocalDate.of(2026, 6, 15)
        )

        assertEquals(3, dates.size)
        assertEquals(LocalDate.of(2026, 6, 15), dates.last())
    }

    @Test
    fun longWeeklyRecurrenceReachesDatesBeyondTheOldCap() {
        val firstDueDate = LocalDate.of(2000, 1, 3)
        val endDate = firstDueDate.plusWeeks(1300)

        val dates = RecurrenceUtils.occurrenceDates(
            firstDueDate.toEpochDay(),
            Recurrence.WEEKLY.storageValue,
            endDate
        )

        assertEquals(1301, dates.size)
        assertEquals(endDate, dates.last())
    }

    @Test
    fun noOccurrenceIsCreatedBeforeTheFirstDueDate() {
        val firstDueDate = LocalDate.of(2026, 6, 30)

        val dates = RecurrenceUtils.occurrenceDates(
            firstDueDate.toEpochDay(),
            Recurrence.MONTHLY.storageValue,
            LocalDate.of(2026, 6, 29)
        )

        assertTrue(dates.isEmpty())
    }
}
