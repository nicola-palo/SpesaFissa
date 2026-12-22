package it.casachiara.app

import android.content.Context
import android.content.res.Configuration
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import it.casachiara.app.data.Recurrence
import it.casachiara.app.ui.categoryLabel
import it.casachiara.app.ui.recurrenceShortLabel
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LocalizationTest {
    private val applicationContext = ApplicationProvider.getApplicationContext<Context>()

    @Test
    fun italianIsUsedOnlyForItalianAndOtherLanguagesFallBackToEnglish() {
        val italian = localizedContext(Locale.ITALY)
        val english = localizedContext(Locale.US)
        val french = localizedContext(Locale.FRANCE)

        assertEquals("Le tue uscite,", italian.getString(R.string.main_home_title_line1))
        assertEquals("Your expenses,", english.getString(R.string.main_home_title_line1))
        assertEquals("Your expenses,", french.getString(R.string.main_home_title_line1))
        assertEquals("Totale delle spese", italian.getString(R.string.history_total_title))
        assertEquals("Total expenses", english.getString(R.string.history_total_title))
        assertEquals("Total expenses", french.getString(R.string.history_total_title))
        assertEquals("Pagamento in scadenza oggi", italian.getString(R.string.data_notification_payment_due_today))
        assertEquals("Payment due today", english.getString(R.string.data_notification_payment_due_today))
        assertEquals("Payment due today", french.getString(R.string.data_notification_payment_due_today))
    }

    @Test
    fun categoriesAndRecurrencesAreLocalizedWithoutChangingStoredValues() {
        val italian = localizedContext(Locale.ITALY)
        val english = localizedContext(Locale.US)

        assertEquals("Casa", categoryLabel(italian, "Casa"))
        assertEquals("Home", categoryLabel(english, "Casa"))
        assertEquals("Mensile", recurrenceShortLabel(italian, Recurrence.MONTHLY))
        assertEquals("Monthly", recurrenceShortLabel(english, Recurrence.MONTHLY))
        assertEquals("MONTHLY", Recurrence.MONTHLY.storageValue)
        assertEquals("Mensile", Recurrence.MONTHLY.shortLabel)
    }

    private fun localizedContext(locale: Locale): Context {
        val configuration = Configuration(applicationContext.resources.configuration)
        configuration.setLocale(locale)
        return applicationContext.createConfigurationContext(configuration)
    }
}
