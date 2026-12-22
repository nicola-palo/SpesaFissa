package it.casachiara.app

import it.casachiara.app.data.Recurrence
import it.casachiara.app.util.CsvExporter
import it.casachiara.app.util.CsvImporter
import it.casachiara.app.util.CsvRow
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CsvImporterTest {
    @Test
    fun roundTripReadsNewMetadataAndEscapedValues() {
        val firstDueDate = LocalDate.of(2026, 1, 31)
        val importedThrough = LocalDate.of(2026, 3, 28)
        val rows = listOf(
            CsvRow(
                paymentName = "Internet; casa",
                category = "Casa",
                recurrenceLabel = "Mensile",
                dueDate = LocalDate.of(2026, 1, 31),
                paidDate = LocalDate.of(2026, 1, 30),
                amountCents = 2799,
                notes = "Fibra \"1000\";\nseconda riga",
                firstDueDate = firstDueDate,
                importedThroughDate = importedThrough
            ),
            CsvRow(
                paymentName = "Internet; casa",
                category = "Casa",
                recurrenceLabel = "Mensile",
                dueDate = LocalDate.of(2026, 2, 28),
                paidDate = null,
                amountCents = 2799,
                notes = "Fibra \"1000\";\nseconda riga",
                firstDueDate = firstDueDate,
                importedThroughDate = importedThrough
            )
        )

        val parsed = CsvImporter.parse(CsvExporter.create(rows, LocalDate.of(2026, 3, 1)))

        assertEquals(2, parsed.size)
        val paid = parsed.first { it.paidDate != null }
        assertEquals(Recurrence.MONTHLY, paid.recurrence)
        assertEquals(LocalDate.of(2026, 1, 30), paid.paidDate)
        assertEquals(firstDueDate, paid.firstDueDate)
        assertFalse(paid.firstDueDateEstimated)
        assertEquals(importedThrough, paid.importedThroughDate)
        assertEquals("Internet; casa", paid.paymentName)
        assertEquals("Fibra \"1000\";\nseconda riga", paid.notes)
    }

    @Test
    fun readsLegacyTenColumnCsv() {
        val csv = "\uFEFFNome;Categoria;Ricorrenza;Scadenza;Stato;Data pagamento;" +
            "Importo EUR;Mese;Anno;Nota\r\n" +
            "\"Internet; casa\";Casa;Mensile;15 giugno 2026;Pagato;10 giugno 2026;" +
            "27,99;Giugno;2026;Fibra\r\n"

        val row = CsvImporter.parse(csv).single()

        assertEquals("Internet; casa", row.paymentName)
        assertEquals(Recurrence.MONTHLY, row.recurrence)
        assertEquals(LocalDate.of(2026, 6, 15), row.dueDate)
        assertEquals(LocalDate.of(2026, 6, 10), row.paidDate)
        assertEquals(2799, row.amountCents)
        assertNull(row.firstDueDate)
        assertNull(row.importedThroughDate)
        assertTrue(row.firstDueDateEstimated)
    }

    @Test
    fun v4MetadataWithoutEstimatedColumnIsConservativelyEstimated() {
        val csv = "\uFEFFNome;Categoria;Ricorrenza;Scadenza;Stato;Data pagamento;" +
            "Importo EUR;Mese;Anno;Nota;Prima scadenza;Limite importazione\r\n" +
            "Affitto;Casa;Mensile;28 febbraio 2026;In arrivo;;100,00;" +
            "Febbraio;2026;;31 gennaio 2026;28 febbraio 2026\r\n"

        val row = CsvImporter.parse(csv).single()

        assertEquals(LocalDate.of(2026, 1, 31), row.firstDueDate)
        assertTrue(row.firstDueDateEstimated)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsFilesWithoutSpesaFissaHeaders() {
        CsvImporter.parse("nome,importo\nAffitto,100")
    }
}
