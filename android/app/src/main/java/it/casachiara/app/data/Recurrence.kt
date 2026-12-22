package it.casachiara.app.data

import java.time.LocalDate

enum class Recurrence(
    val storageValue: String,
    val label: String,
    val shortLabel: String
) {
    MONTHLY("MONTHLY", "Ogni mese", "Mensile"),
    WEEKLY("WEEKLY", "Ogni settimana", "Settimanale"),
    EVERY_2_MONTHS("EVERY_2_MONTHS", "Ogni 2 mesi", "Ogni 2 mesi"),
    EVERY_3_MONTHS("EVERY_3_MONTHS", "Ogni 3 mesi", "Ogni 3 mesi"),
    YEARLY("YEARLY", "Ogni anno", "Annuale");

    fun addTo(start: LocalDate, periods: Long): LocalDate = when (this) {
        MONTHLY -> start.plusMonths(periods)
        WEEKLY -> start.plusWeeks(periods)
        EVERY_2_MONTHS -> start.plusMonths(periods * 2)
        EVERY_3_MONTHS -> start.plusMonths(periods * 3)
        YEARLY -> start.plusYears(periods)
    }

    companion object {
        fun fromStorage(value: String): Recurrence =
            entries.firstOrNull { it.storageValue == value } ?: MONTHLY
    }
}
