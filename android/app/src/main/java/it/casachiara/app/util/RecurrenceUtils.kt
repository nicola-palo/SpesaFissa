package it.casachiara.app.util

import it.casachiara.app.data.Recurrence
import java.time.LocalDate

object RecurrenceUtils {
    fun occurrenceDates(
        firstDueDateEpochDay: Long,
        recurrenceStorage: String,
        endDate: LocalDate
    ): List<LocalDate> {
        val firstDueDate = LocalDate.ofEpochDay(firstDueDateEpochDay)
        if (firstDueDate.isAfter(endDate)) return emptyList()

        val recurrence = Recurrence.fromStorage(recurrenceStorage)
        val dates = mutableListOf<LocalDate>()
        var period = 0L

        while (true) {
            val date = recurrence.addTo(firstDueDate, period)
            if (date.isAfter(endDate)) break
            dates += date
            period += 1
        }

        return dates
    }
}
