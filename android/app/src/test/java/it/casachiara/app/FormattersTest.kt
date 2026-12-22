package it.casachiara.app

import it.casachiara.app.util.Formatters
import java.time.LocalDate
import java.time.YearMonth
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FormattersTest {
    @Test
    fun parsesItalianAndInternationalAmounts() {
        val actual = mapOf(
            "1.299,90" to Formatters.parseAmount("1.299,90"),
            "27,99" to Formatters.parseAmount("27,99"),
            "1299.90" to Formatters.parseAmount("1299.90"),
            "€ 1.300,00" to Formatters.parseAmount("€ 1.300,00")
        )

        assertEquals(
            mapOf(
                "1.299,90" to 129990L,
                "27,99" to 2799L,
                "1299.90" to 129990L,
                "€ 1.300,00" to 130000L
            ),
            actual
        )
    }

    @Test
    fun rejectsInvalidNonPositiveOrOverpreciseAmounts() {
        assertNull(Formatters.parseAmount(""))
        assertNull(Formatters.parseAmount("0"))
        assertNull(Formatters.parseAmount("-10,00"))
        assertNull(Formatters.parseAmount("10,999"))
        assertNull(Formatters.parseAmount("abc"))
    }

    @Test
    fun formatsCurrencyAndDatesInItalian() {
        assertEquals("897,36", Formatters.decimal(89736, Locale.ITALY))
        assertEquals("1.300,00", Formatters.decimal(130000, Locale.ITALY))
        assertEquals("€ 27,99", Formatters.currency(2799, Locale.ITALY))
        assertEquals("15 giugno 2026", Formatters.longDate(LocalDate.of(2026, 6, 15), Locale.ITALY))
        assertEquals("15 giu", Formatters.shortDate(LocalDate.of(2026, 6, 15), Locale.ITALY))
        assertEquals("Giugno 2026", Formatters.monthYear(YearMonth.of(2026, 6), Locale.ITALY))
    }

    @Test
    fun formatsCurrencyAndDatesInEnglishForOtherLocales() {
        assertEquals("1,300.00", Formatters.decimal(130000, Locale.US))
        assertEquals("€ 27.99", Formatters.currency(2799, Locale.US))
        assertEquals("15 June 2026", Formatters.longDate(LocalDate.of(2026, 6, 15), Locale.US))
        assertEquals("15 Jun", Formatters.shortDate(LocalDate.of(2026, 6, 15), Locale.US))
        assertEquals("June 2026", Formatters.monthYear(YearMonth.of(2026, 6), Locale.US))
        assertEquals("15 June 2026", Formatters.longDate(LocalDate.of(2026, 6, 15), Locale.FRANCE))
    }

    @Test
    fun keepsLegacyCsvFormatItalian() {
        assertEquals("15 giugno 2026", Formatters.csvLongDate(LocalDate.of(2026, 6, 15)))
        assertEquals("1.300,00", Formatters.csvDecimal(130000))
        assertEquals("Giugno", Formatters.csvMonthName(YearMonth.of(2026, 6)))
    }
}
