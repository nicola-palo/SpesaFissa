package it.casachiara.app

import it.casachiara.app.util.CsvExporter
import it.casachiara.app.util.CsvRow
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CsvExporterTest {
    @Test
    fun createsOneUtf8CsvWithMonthYearAndEscapedValues() {
        val rows = listOf(
            CsvRow(
                paymentName = "Internet; casa",
                category = "Casa",
                recurrenceLabel = "Mensile",
                dueDate = LocalDate.of(2026, 6, 28),
                paidDate = null,
                amountCents = 2799,
                notes = "Fibra \"1000\""
            ),
            CsvRow(
                paymentName = "Affitto",
                category = "Casa",
                recurrenceLabel = "Mensile",
                dueDate = LocalDate.of(2026, 6, 1),
                paidDate = LocalDate.of(2026, 6, 1),
                amountCents = 70000,
                notes = ""
            ),
            CsvRow(
                paymentName = "Palestra",
                category = "Salute",
                recurrenceLabel = "Mensile",
                dueDate = LocalDate.of(2026, 6, 10),
                paidDate = null,
                amountCents = 2990,
                notes = ""
            )
        )

        val csv = CsvExporter.create(rows, today = LocalDate.of(2026, 6, 27))

        assertTrue(csv.startsWith("\uFEFFNome;Categoria;Ricorrenza;Scadenza;Stato;"))
        assertTrue(csv.contains("\"Internet; casa\""))
        assertTrue(csv.contains("\"Fibra \"\"1000\"\"\""))
        assertTrue(csv.contains("In arrivo"))
        assertTrue(csv.contains("Scaduto"))
        assertTrue(csv.contains("Pagato"))
        assertTrue(csv.contains("Giugno;2026"))
        assertEquals(4, csv.lines().filter { it.isNotEmpty() }.size)
    }
}
