package it.casachiara.app.util

import android.content.Context
import androidx.annotation.StringRes
import it.casachiara.app.R
import it.casachiara.app.data.Recurrence
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.util.Locale

internal fun localizedDataString(
    context: Context?,
    @StringRes resId: Int,
    englishFallback: String,
    vararg formatArgs: Any?
): String = context?.getString(resId, *formatArgs)
    ?: String.format(Locale.ROOT, englishFallback, *formatArgs)

data class CsvImportRow(
    val paymentName: String,
    val category: String,
    val recurrence: Recurrence,
    val dueDate: LocalDate,
    val paidDate: LocalDate?,
    val amountCents: Long,
    val notes: String,
    val firstDueDate: LocalDate?,
    val importedThroughDate: LocalDate?,
    val firstDueDateEstimated: Boolean = false
)

object CsvImporter {
    private val requiredHeaders = listOf(
        "nome",
        "categoria",
        "ricorrenza",
        "scadenza",
        "importo eur"
    )

    private val dateFormats = listOf(
        DateTimeFormatter.ofPattern("d MMMM uuuu", Locale.ITALY),
        DateTimeFormatter.ISO_LOCAL_DATE,
        DateTimeFormatter.ofPattern("d/M/uuuu", Locale.ITALY),
        DateTimeFormatter.ofPattern("d-M-uuuu", Locale.ITALY)
    )

    fun parse(csv: String, context: Context? = null): List<CsvImportRow> {
        val records = parseRecords(csv.removePrefix("\uFEFF"), context)
        if (records.isEmpty()) {
            throw IllegalArgumentException(
                localizedDataString(
                    context,
                    R.string.data_error_csv_empty,
                    "The CSV file is empty."
                )
            )
        }

        val indexes = records.first()
            .map { normalizeHeader(it) }
            .mapIndexedNotNull { index, header ->
                if (header.isEmpty()) null else header to index
            }
            .toMap()
        val missing = requiredHeaders.filter { it !in indexes }
        if (missing.isNotEmpty()) {
            throw IllegalArgumentException(
                localizedDataString(
                    context,
                    R.string.data_error_csv_missing_headers,
                    "Missing headers: %1\$s. Use a CSV exported from SpesaFissa.",
                    missing.joinToString()
                )
            )
        }

        return records.drop(1).mapIndexedNotNull { index, record ->
            if (record.all { it.isBlank() }) {
                null
            } else {
                val rowNumber = index + 2
                try {
                    parseRow(record, indexes, context)
                } catch (error: IllegalArgumentException) {
                    throw IllegalArgumentException(
                        localizedDataString(
                            context,
                            R.string.data_error_csv_row,
                            "Row %1\$d: %2\$s",
                            rowNumber,
                            error.message
                        ),
                        error
                    )
                }
            }
        }
    }

    private fun parseRow(
        record: List<String>,
        indexes: Map<String, Int>,
        context: Context?
    ): CsvImportRow {
        val name = requiredValue(
            record,
            indexes,
            "nome",
            localizedDataString(context, R.string.data_field_name, "Name"),
            context
        )
        val category = value(record, indexes, "categoria").ifBlank { "Altro" }
        val recurrence = parseRecurrence(
            requiredValue(
                record,
                indexes,
                "ricorrenza",
                localizedDataString(context, R.string.data_field_recurrence, "Recurrence"),
                context
            ),
            context
        )
        val dueDateLabel = localizedDataString(context, R.string.data_field_due_date, "Due date")
        val dueDate = parseDate(
            requiredValue(record, indexes, "scadenza", dueDateLabel, context),
            dueDateLabel,
            context
        )
        val amountCents = Formatters.parseAmount(value(record, indexes, "importo eur"))
            ?: throw IllegalArgumentException(
                localizedDataString(
                    context,
                    R.string.data_error_csv_invalid_amount,
                    "Invalid EUR amount."
                )
            )
        val paidDateText = value(record, indexes, "data pagamento")
        val status = value(record, indexes, "stato")
        val paidDate = parseOptionalDate(
            paidDateText,
            localizedDataString(context, R.string.data_field_paid_date, "Payment date"),
            context
        ) ?: if (status.equals("pagato", ignoreCase = true)) dueDate else null

        val firstDueDate = parseOptionalDate(
            value(record, indexes, "prima scadenza"),
            localizedDataString(context, R.string.data_field_first_due_date, "First due date"),
            context
        )
        val importedThroughDate = parseOptionalDate(
            value(record, indexes, "limite importazione"),
            localizedDataString(context, R.string.data_field_import_limit, "Import limit"),
            context
        )
        val firstDueDateEstimated = if ("prima scadenza stimata" !in indexes) {
            true
        } else {
            when (normalize(value(record, indexes, "prima scadenza stimata"))) {
                "" -> firstDueDate == null
                "sì", "si", "true", "1", "yes" -> true
                "no", "false", "0" -> false
                else -> throw IllegalArgumentException(
                    localizedDataString(
                        context,
                        R.string.data_error_csv_invalid_estimated_first_due_date,
                        "Invalid estimated first due date."
                    )
                )
            }
        }

        return CsvImportRow(
            paymentName = name,
            category = category,
            recurrence = recurrence,
            dueDate = dueDate,
            paidDate = paidDate,
            amountCents = amountCents,
            notes = value(record, indexes, "nota"),
            firstDueDate = firstDueDate,
            importedThroughDate = importedThroughDate,
            firstDueDateEstimated = firstDueDateEstimated
        )
    }

    private fun requiredValue(
        record: List<String>,
        indexes: Map<String, Int>,
        header: String,
        label: String,
        context: Context?
    ): String {
        val result = value(record, indexes, header)
        require(result.isNotBlank()) {
            localizedDataString(
                context,
                R.string.data_error_csv_required_field,
                "%1\$s is required.",
                label
            )
        }
        return result
    }

    private fun value(
        record: List<String>,
        indexes: Map<String, Int>,
        header: String
    ): String {
        val index = indexes[header] ?: return ""
        return record.getOrElse(index) { "" }.trim()
    }

    private fun parseOptionalDate(value: String, label: String, context: Context?): LocalDate? =
        if (value.isBlank()) null else parseDate(value, label, context)

    private fun parseDate(value: String, label: String, context: Context?): LocalDate {
        for (formatter in dateFormats) {
            try {
                return LocalDate.parse(value, formatter)
            } catch (_: DateTimeParseException) {
                // Prova il formato successivo.
            }
        }
        throw IllegalArgumentException(
            localizedDataString(
                context,
                R.string.data_error_csv_invalid_date,
                "%1\$s is invalid: %2\$s.",
                label,
                value
            )
        )
    }

    private fun parseRecurrence(value: String, context: Context?): Recurrence {
        val normalized = normalize(value)
        return Recurrence.entries.firstOrNull { recurrence ->
            listOf(recurrence.storageValue, recurrence.label, recurrence.shortLabel)
                .any { normalize(it) == normalized }
        } ?: throw IllegalArgumentException(
            localizedDataString(
                context,
                R.string.data_error_csv_invalid_recurrence,
                "Invalid recurrence: %1\$s.",
                value
            )
        )
    }

    private fun normalizeHeader(value: String): String =
        value.replace("\uFEFF", "").trim().lowercase(Locale.ROOT)

    private fun normalize(value: String): String =
        value.trim().lowercase(Locale.ROOT).replace(Regex("\\s+"), " ")

    private fun parseRecords(csv: String, context: Context?): List<List<String>> {
        val records = mutableListOf<List<String>>()
        var record = mutableListOf<String>()
        val field = StringBuilder()
        var inQuotes = false
        var index = 0

        while (index < csv.length) {
            val char = csv[index]
            when {
                inQuotes && char == '"' -> {
                    if (index + 1 < csv.length && csv[index + 1] == '"') {
                        field.append('"')
                        index += 2
                    } else {
                        inQuotes = false
                        index += 1
                    }
                }

                !inQuotes && char == '"' && field.isEmpty() -> {
                    inQuotes = true
                    index += 1
                }

                !inQuotes && char == ';' -> {
                    record += field.toString()
                    field.clear()
                    index += 1
                }

                !inQuotes && (char == '\r' || char == '\n') -> {
                    record += field.toString()
                    field.clear()
                    if (record.any { it.isNotBlank() }) {
                        records += record.toList()
                    }
                    record = mutableListOf()
                    index += if (char == '\r' && index + 1 < csv.length && csv[index + 1] == '\n') {
                        2
                    } else {
                        1
                    }
                }

                else -> {
                    field.append(char)
                    index += 1
                }
            }
        }

        if (inQuotes) {
            throw IllegalArgumentException(
                localizedDataString(
                    context,
                    R.string.data_error_csv_unclosed_quotes,
                    "Unclosed quotes in the CSV file."
                )
            )
        }
        if (field.isNotEmpty() || record.isNotEmpty()) {
            record += field.toString()
            if (record.any { it.isNotBlank() }) {
                records += record.toList()
            }
        }
        return records
    }
}
