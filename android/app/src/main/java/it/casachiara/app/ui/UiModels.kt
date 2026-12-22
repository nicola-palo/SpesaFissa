package it.casachiara.app.ui

import it.casachiara.app.data.OccurrenceEntity
import it.casachiara.app.data.PaymentEntity
import java.time.LocalDate
import java.time.YearMonth

data class SpesaFissaUiState(
    val payments: List<PaymentEntity> = emptyList(),
    val occurrences: List<OccurrenceEntity> = emptyList(),
    val isLoading: Boolean = true
)

data class PaymentOccurrence(
    val payment: PaymentEntity,
    val occurrence: OccurrenceEntity
) {
    val dueDate: LocalDate get() = LocalDate.ofEpochDay(occurrence.dueDateEpochDay)
    val paidDate: LocalDate? get() = occurrence.paidDateEpochDay?.let(LocalDate::ofEpochDay)
    val isPaid: Boolean get() = occurrence.paidDateEpochDay != null
}

data class MonthSummary(
    val month: YearMonth,
    val items: List<PaymentOccurrence>
) {
    val totalCents: Long get() = items.sumOf { it.occurrence.amountCents }
    val paidCents: Long get() = items.filter { it.isPaid }.sumOf { it.occurrence.amountCents }
    val remainingCents: Long get() = totalCents - paidCents
    val paidCount: Int get() = items.count { it.isPaid }
}

fun SpesaFissaUiState.paymentOccurrences(): List<PaymentOccurrence> {
    val paymentsById = payments.associateBy { it.id }
    return occurrences.mapNotNull { occurrence ->
        paymentsById[occurrence.paymentId]?.let { payment ->
            PaymentOccurrence(payment, occurrence)
        }
    }
}

fun List<PaymentOccurrence>.forMonth(month: YearMonth): List<PaymentOccurrence> =
    filter { YearMonth.from(it.dueDate) == month }.sortedBy { it.dueDate }

fun List<PaymentOccurrence>.forPayment(paymentId: Long, currentMonth: YearMonth): PaymentOccurrence? {
    val paymentItems = filter { it.payment.id == paymentId }
    return paymentItems.firstOrNull { YearMonth.from(it.dueDate) == currentMonth }
        ?: paymentItems.filter { !it.isPaid }.minByOrNull { it.dueDate }
}

fun List<PaymentOccurrence>.monthSummaries(): List<MonthSummary> =
    groupBy { YearMonth.from(it.dueDate) }
        .map { (month, items) -> MonthSummary(month, items.sortedBy { it.dueDate }) }
        .sortedByDescending { it.month }
