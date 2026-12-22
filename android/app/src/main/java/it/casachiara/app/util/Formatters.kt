package it.casachiara.app.util

import java.math.BigDecimal
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

object Formatters {
    private val italian = Locale.ITALY
    private val english = Locale.US

    fun displayLocale(locale: Locale = Locale.getDefault()): Locale =
        if (locale.language.equals("it", ignoreCase = true)) italian else english

    fun decimal(amountCents: Long, locale: Locale = Locale.getDefault()): String =
        String.format(displayLocale(locale), "%,.2f", BigDecimal.valueOf(amountCents, 2))

    fun currency(amountCents: Long, locale: Locale = Locale.getDefault()): String =
        "€ ${decimal(amountCents, locale)}"

    fun parseAmount(input: String): Long? {
        var normalized = input
            .trim()
            .replace("€", "")
            .replace(" ", "")
            .replace("\u00A0", "")

        if (normalized.isEmpty() || !normalized.matches(Regex("[0-9.,+-]+"))) return null

        normalized = when {
            normalized.contains(',') && normalized.contains('.') -> {
                if (normalized.lastIndexOf(',') > normalized.lastIndexOf('.')) {
                    normalized.replace(".", "").replace(',', '.')
                } else {
                    normalized.replace(",", "")
                }
            }

            normalized.contains(',') -> normalized.replace(',', '.')
            normalized.count { it == '.' } > 1 -> normalized.replace(".", "")
            else -> normalized
        }

        return try {
            val value = normalized.toBigDecimal()
            if (value.signum() <= 0) return null
            value.movePointRight(2).longValueExact()
        } catch (_: NumberFormatException) {
            null
        } catch (_: ArithmeticException) {
            null
        }
    }

    fun longDate(date: LocalDate, locale: Locale = Locale.getDefault()): String =
        date.format(DateTimeFormatter.ofPattern("d MMMM yyyy", displayLocale(locale)))

    fun shortDate(date: LocalDate, locale: Locale = Locale.getDefault()): String =
        date.format(DateTimeFormatter.ofPattern("d MMM", displayLocale(locale))).replace(".", "")

    fun monthName(month: YearMonth, locale: Locale = Locale.getDefault()): String {
        val displayLocale = displayLocale(locale)
        return month.month
            .getDisplayName(TextStyle.FULL_STANDALONE, displayLocale)
            .replaceFirstChar { it.uppercase(displayLocale) }
    }

    fun monthYear(month: YearMonth, locale: Locale = Locale.getDefault()): String =
        "${monthName(month, locale)} ${month.year}"

    fun capitalize(value: String, locale: Locale = Locale.getDefault()): String {
        val displayLocale = displayLocale(locale)
        return value.replaceFirstChar { it.uppercase(displayLocale) }
    }

    fun csvLongDate(date: LocalDate): String = longDate(date, italian)

    fun csvDecimal(amountCents: Long): String = decimal(amountCents, italian)

    fun csvMonthName(month: YearMonth): String = monthName(month, italian)
}
