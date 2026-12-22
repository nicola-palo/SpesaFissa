package it.casachiara.app

import android.content.Context
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import it.casachiara.app.data.OccurrenceEntity
import it.casachiara.app.data.PaymentEntity
import it.casachiara.app.data.Recurrence
import it.casachiara.app.ui.SpesaFissaUiState
import it.casachiara.app.ui.HistoryScreen
import it.casachiara.app.ui.theme.SpesaFissaTheme
import it.casachiara.app.util.Formatters
import java.time.YearMonth
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class HistoryScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Test
    fun totalYearAndExpandableMonthAreShown() {
        val currentMonth = YearMonth.now()
        val otherMonth = currentMonth.plusYears(1)
        val firstPayment = payment(1, "Affitto test", 10_000, currentMonth)
        val secondPayment = payment(2, "Internet test", 5_000, currentMonth)
        val state = SpesaFissaUiState(
            payments = listOf(firstPayment, secondPayment),
            occurrences = listOf(
                OccurrenceEntity(
                    id = 1,
                    paymentId = 1,
                    dueDateEpochDay = currentMonth.atDay(10).toEpochDay(),
                    amountCents = 10_000,
                    paidDateEpochDay = currentMonth.atDay(9).toEpochDay()
                ),
                OccurrenceEntity(
                    id = 2,
                    paymentId = 2,
                    dueDateEpochDay = currentMonth.atDay(15).toEpochDay(),
                    amountCents = 5_000
                ),
                OccurrenceEntity(
                    id = 3,
                    paymentId = 1,
                    dueDateEpochDay = otherMonth.atDay(10).toEpochDay(),
                    amountCents = 2_500
                )
            ),
            isLoading = false
        )

        composeRule.setContent {
            SpesaFissaTheme {
                HistoryScreen(
                    state = state,
                    onBack = {},
                    onExport = {},
                    onImport = {},
                    onExportMonth = {},
                    onPayment = { _, _ -> }
                )
            }
        }

        val months = context.resources.getQuantityString(R.plurals.history_months_count, 2, 2)
        val items = context.resources.getQuantityString(R.plurals.history_items_count, 3, 3)
        val totalSummary = context.getString(R.string.history_total_summary, months, items)
        val paidCount = context.getString(R.string.history_paid_count, 1, 3)

        composeRule.onNodeWithText(context.getString(R.string.history_total_title)).assertExists()
        assertTrue(hasText(Formatters.currency(17_500)))
        assertTrue(hasText(Formatters.currency(10_000)))
        assertTrue(hasText(Formatters.currency(7_500)))
        composeRule.onNodeWithText(totalSummary).assertExists()
        composeRule.onNodeWithText(paidCount).assertExists()
        composeRule.onNodeWithText(Formatters.monthYear(currentMonth)).assertExists()

        val otherMonthLabel = Formatters.monthYear(otherMonth)
        val exportLabel = context.getString(R.string.history_export_month_button, otherMonthLabel)
        composeRule.onNodeWithTag("month_header_$otherMonth")
            .performScrollTo()
            .performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) { hasText(exportLabel) }
        composeRule.onNodeWithText(otherMonthLabel).assertExists()
        composeRule.onNodeWithText(exportLabel).assertExists()

        composeRule.onNodeWithTag("month_header_$otherMonth").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) { !hasText(exportLabel) }
        composeRule.onNodeWithText(exportLabel).assertDoesNotExist()
    }

    private fun hasText(text: String): Boolean = runCatching {
        composeRule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
    }.getOrDefault(false)

    private fun payment(id: Long, name: String, amountCents: Long, month: YearMonth) =
        PaymentEntity(
            id = id,
            name = name,
            amountCents = amountCents,
            category = "Casa",
            recurrence = Recurrence.MONTHLY.storageValue,
            firstDueDateEpochDay = month.atDay(1).toEpochDay()
        )
}
