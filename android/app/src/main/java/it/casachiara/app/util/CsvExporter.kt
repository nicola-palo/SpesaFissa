package it.casachiara.app.util

import java.time.LocalDate
import java.time.YearMonth

data class CsvRow(
    val paymentName: String,
    val category: String,
    val recurrenceLabel: String,
    val dueDate: LocalDate,
    val paidDate: LocalDate?,
    val amountCents: Long,
    val notes: String,
    val firstDueDate: LocalDate? = null,
    val importedThroughDate: LocalDate? = null,
    val firstDueDateEstimated: Boolean = false
)

object CsvExporter {
    private val headers = listOf(
        "Nome",
        "Categoria",
        "Ricorrenza",
        "Scadenza",
        "Stato",
        "Data pagamento",
        "Importo EUR",
        "Mese",
        "Anno",
        "Nota",
        "Prima scadenza",
        "Limite importazione",
        "Prima scadenza stimata"
    )

    fun create(rows: List<CsvRow>, today: LocalDate): String = buildString {
        append('\uFEFF')
        appendRow(headers)

        rows.sortedWith(compareBy({ it.dueDate }, { it.paymentName })).forEach { row ->
            val status = when {
                row.paidDate != null -> "Pagato"
                row.dueDate.isBefore(today) -> "Scaduto"
                else -> "In arrivo"
            }
            val month = YearMonth.from(row.dueDate)

            appendRow(
                listOf(
                    row.paymentName,
                    row.category,
                    row.recurrenceLabel,
                    Formatters.csvLongDate(row.dueDate),
                    status,
                    row.paidDate?.let(Formatters::csvLongDate).orEmpty(),
                    Formatters.csvDecimal(row.amountCents),
                    Formatters.csvMonthName(month),
                    row.dueDate.year.toString(),
                    row.notes,
                    Formatters.csvLongDate(row.firstDueDate ?: row.dueDate),
                    row.importedThroughDate?.let(Formatters::csvLongDate).orEmpty(),
                    if (row.firstDueDateEstimated) "Sì" else "No"
                )
            )
        }
    }

    private fun StringBuilder.appendRow(values: List<String>) {
        append(values.joinToString(";") { escape(it) })
        append("\r\n")
    }

    private fun escape(value: String): String =
        if (value.any { it == ';' || it == '"' || it == '\n' || it == '\r' }) {
            "\"${value.replace("\"", "\"\"")}\""
        } else {
            value
        }
}
