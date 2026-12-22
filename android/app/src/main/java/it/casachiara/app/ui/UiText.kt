package it.casachiara.app.ui

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import it.casachiara.app.R
import it.casachiara.app.data.Recurrence

@StringRes
private fun recurrenceLabelRes(recurrence: Recurrence): Int = when (recurrence) {
    Recurrence.MONTHLY -> R.string.recurrence_monthly
    Recurrence.WEEKLY -> R.string.recurrence_weekly
    Recurrence.EVERY_2_MONTHS -> R.string.recurrence_every_2_months
    Recurrence.EVERY_3_MONTHS -> R.string.recurrence_every_3_months
    Recurrence.YEARLY -> R.string.recurrence_yearly
}

@StringRes
private fun recurrenceShortLabelRes(recurrence: Recurrence): Int = when (recurrence) {
    Recurrence.MONTHLY -> R.string.recurrence_monthly_short
    Recurrence.WEEKLY -> R.string.recurrence_weekly_short
    Recurrence.EVERY_2_MONTHS -> R.string.recurrence_every_2_months_short
    Recurrence.EVERY_3_MONTHS -> R.string.recurrence_every_3_months_short
    Recurrence.YEARLY -> R.string.recurrence_yearly_short
}

@Composable
fun recurrenceLabel(recurrence: Recurrence): String = stringResource(recurrenceLabelRes(recurrence))

@Composable
fun recurrenceShortLabel(recurrence: Recurrence): String =
    stringResource(recurrenceShortLabelRes(recurrence))

fun recurrenceLabel(context: Context, recurrence: Recurrence): String =
    context.getString(recurrenceLabelRes(recurrence))

fun recurrenceShortLabel(context: Context, recurrence: Recurrence): String =
    context.getString(recurrenceShortLabelRes(recurrence))

@StringRes
private fun categoryLabelRes(category: String): Int? = when (category) {
    "Casa", "Home" -> R.string.category_home
    "Svago", "Leisure" -> R.string.category_leisure
    "Auto", "Car" -> R.string.category_auto
    "Salute", "Health" -> R.string.category_health
    "Lavoro", "Work" -> R.string.category_work
    "Altro", "Other" -> R.string.category_other
    else -> null
}

@Composable
fun categoryLabel(category: String): String {
    val labelRes = categoryLabelRes(category)
    return if (labelRes == null) category else stringResource(labelRes)
}

fun categoryLabel(context: Context, category: String): String {
    val labelRes = categoryLabelRes(category)
    return if (labelRes == null) category else context.getString(labelRes)
}
