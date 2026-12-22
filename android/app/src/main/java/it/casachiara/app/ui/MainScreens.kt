package it.casachiara.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Schedule

import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import it.casachiara.app.R
import it.casachiara.app.data.OccurrenceEntity
import it.casachiara.app.data.Recurrence
import it.casachiara.app.util.Formatters
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun HomeScreen(
    state: SpesaFissaUiState,
    onAdd: () -> Unit,
    onHistory: () -> Unit,
    onPayments: () -> Unit,
    onAgenda: () -> Unit,
    onSettings: () -> Unit,
    onPayment: (Long, Long) -> Unit
) {
    val today = LocalDate.now()
    val currentMonth = YearMonth.from(today)
    val allItems = remember(state) { state.paymentOccurrences() }
    val monthItems = allItems.forMonth(currentMonth)
    val summary = MonthSummary(currentMonth, monthItems)
    val upcoming = allItems
        .filter { !it.isPaid && it.payment.isActive && !it.dueDate.isBefore(today) }
        .sortedBy { it.dueDate }
        .distinctBy { it.payment.id }
        .take(3)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 24.dp)
    ) {
        item {
            Row(
                modifier = Modifier.padding(top = 20.dp, bottom = 24.dp),
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Eyebrow(stringResource(R.string.main_home_eyebrow))
                    Text(
                        text = stringResource(R.string.main_home_title_line1),
                        modifier = Modifier.padding(top = 8.dp),
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Text(
                        text = stringResource(R.string.main_home_title_line2),
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.headlineMedium
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppIconButton(
                        icon = Icons.Rounded.Notifications,
                        contentDescription = stringResource(R.string.main_cd_open_agenda),
                        onClick = onAgenda
                    )
                    AppIconButton(
                        icon = Icons.Rounded.Settings,
                        contentDescription = stringResource(R.string.main_cd_open_settings),
                        onClick = onSettings
                    )
                }
            }
        }

        item {
            HomeBalanceCard(summary = summary)
        }

        item {
            Row(
                modifier = Modifier.padding(vertical = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                QuickActionCard(
                    title = stringResource(R.string.main_new_payment),
                    subtitle = stringResource(R.string.main_quick_add_subtitle),
                    icon = Icons.Rounded.Add,
                    onClick = onAdd,
                    primary = true,
                    modifier = Modifier.weight(1f)
                )
                QuickActionCard(
                    title = stringResource(R.string.main_quick_history_title),
                    subtitle = stringResource(R.string.main_quick_history_subtitle),
                    icon = Icons.Rounded.CalendarMonth,
                    onClick = onHistory,
                    primary = false,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            SectionHeading(
                eyebrow = stringResource(R.string.main_upcoming),
                title = stringResource(R.string.main_upcoming_payments_title),
                modifier = Modifier.padding(bottom = 12.dp),
                action = { TextAction(text = stringResource(R.string.main_see_all), onClick = onPayments) }
            )
        }

        if (upcoming.isEmpty()) {
            item {
                EmptyState(
                    title = stringResource(R.string.main_empty_home_title),
                    message = stringResource(R.string.main_empty_home_message),
                    icon = Icons.Rounded.EventAvailable
                )
            }
        } else {
            items(upcoming, key = { it.occurrence.id }) { item ->
                PaymentCard(
                    item = item,
                    onClick = { onPayment(item.payment.id, item.occurrence.id) },
                    modifier = Modifier.padding(bottom = 12.dp),
                    today = today
                )
            }
        }

        item {
            LocalNote(
                text = stringResource(R.string.main_home_note_local)
            )
        }
    }
}

@Composable
private fun HomeBalanceCard(summary: MonthSummary) {
    val progress = if (summary.totalCents == 0L) {
        0f
    } else {
        (summary.paidCents.toFloat() / summary.totalCents.toFloat()).coerceIn(0f, 1f)
    }
    val percentage = (progress * 100).toInt()

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFF294F4A), Color(0xFF3F6F64), Color(0xFF527365))
                )
            )
            .padding(24.dp)
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.main_balance_total_label),
                    modifier = Modifier.weight(1f),
                    color = Color.White,
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = Formatters.monthYear(summary.month).uppercase(),
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.White.copy(alpha = 0.10f))
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                    color = Color.White,
                    style = MaterialTheme.typography.labelSmall
                )
            }
            Text(
                text = Formatters.currency(summary.totalCents),
                modifier = Modifier.padding(vertical = 16.dp),
                color = Color.White,
                style = MaterialTheme.typography.headlineLarge.copy(
                    fontSize = 38.sp,
                    lineHeight = 42.sp
                )
            )
            Row(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(R.string.main_balance_paid, Formatters.currency(summary.paidCents)),
                    modifier = Modifier.weight(1f),
                    color = Color(0xFFE3EEE7),
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = stringResource(R.string.main_balance_remaining, Formatters.currency(summary.remainingCents)),
                    color = Color(0xFFF1E5C9),
                    style = MaterialTheme.typography.bodySmall
                )
            }
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .padding(top = 16.dp)
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape),
                color = Color(0xFFD7E5DC),
                trackColor = Color.White.copy(alpha = 0.18f)
            )
            Row(modifier = Modifier.padding(top = 8.dp)) {
                Text(
                    text = stringResource(R.string.main_balance_progress, percentage),
                    modifier = Modifier.weight(1f),
                    color = Color(0xFFE3EEE7),
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = stringResource(R.string.main_balance_paid_count, summary.paidCount, summary.items.size),
                    color = Color(0xFFE3EEE7),
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

@Composable
private fun QuickActionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit,
    primary: Boolean,
    modifier: Modifier = Modifier
) {
    AppCard(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = if (primary) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (primary) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primaryContainer
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (primary) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
            Text(
                text = title,
                modifier = Modifier.padding(top = 12.dp),
                style = MaterialTheme.typography.titleSmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                modifier = Modifier.padding(top = 4.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.labelSmall
            )
        }
    }
}

private enum class PaymentFilter {
    ALL, UPCOMING, PAID, PAUSED
}

@Composable
fun PaymentsScreen(
    state: SpesaFissaUiState,
    onAdd: () -> Unit,
    onHistory: () -> Unit,
    onPayment: (Long, Long) -> Unit
) {
    var query by rememberSaveable { mutableStateOf("") }
    var filterName by rememberSaveable { mutableStateOf(PaymentFilter.ALL.name) }
    val filter = PaymentFilter.valueOf(filterName)
    val today = LocalDate.now()
    val currentMonth = YearMonth.from(today)
    val allItems = remember(state) { state.paymentOccurrences() }

    val rows = remember(allItems, currentMonth) {
        state.payments.map { payment ->
            val paymentItems = allItems.filter { it.payment.id == payment.id }
            paymentItems.filter { !it.isPaid }.minByOrNull { it.dueDate }
                ?: paymentItems.firstOrNull { YearMonth.from(it.dueDate) == currentMonth }
                ?: paymentItems.maxByOrNull { it.dueDate }
                ?: PaymentOccurrence(
                    payment = payment,
                    occurrence = OccurrenceEntity(
                        id = -payment.id,
                        paymentId = payment.id,
                        dueDateEpochDay = payment.firstDueDateEpochDay,
                        amountCents = payment.amountCents
                    )
                )
        }
    }

    val counts = remember(rows) {
        mapOf(
            PaymentFilter.ALL to rows.size,
            PaymentFilter.UPCOMING to rows.count { !it.isPaid && it.payment.isActive },
            PaymentFilter.PAID to rows.count { it.isPaid },
            PaymentFilter.PAUSED to rows.count { !it.payment.isActive }
        )
    }

    val filteredRows = rows.filter { item ->
        val matchesQuery = query.isBlank() ||
            item.payment.name.contains(query, ignoreCase = true) ||
            item.payment.category.contains(query, ignoreCase = true)
        val matchesFilter = when (filter) {
            PaymentFilter.ALL -> true
            PaymentFilter.UPCOMING -> !item.isPaid && item.payment.isActive
            PaymentFilter.PAID -> item.isPaid
            PaymentFilter.PAUSED -> !item.payment.isActive
        }
        matchesQuery && matchesFilter
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 24.dp)
    ) {
        item {
            Row(
                modifier = Modifier.padding(top = 20.dp, bottom = 20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Eyebrow(stringResource(R.string.main_payments_eyebrow))
                    Text(
                        text = stringResource(R.string.main_payments_title),
                        modifier = Modifier.padding(top = 5.dp),
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Text(
                        text = stringResource(R.string.main_payments_subtitle),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                AppIconButton(
                    icon = Icons.Rounded.Add,
                    contentDescription = stringResource(R.string.main_new_payment),
                    onClick = onAdd
                )
            }
        }

        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text(stringResource(R.string.main_search_placeholder)) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp)
            )
        }

        item {
            Row(
                modifier = Modifier
                    .padding(top = 16.dp, bottom = 4.dp)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterPill(stringResource(R.string.main_filter_all), filter == PaymentFilter.ALL, { filterName = PaymentFilter.ALL.name }, counts[PaymentFilter.ALL])
                FilterPill(stringResource(R.string.main_upcoming), filter == PaymentFilter.UPCOMING, { filterName = PaymentFilter.UPCOMING.name }, counts[PaymentFilter.UPCOMING])
                FilterPill(stringResource(R.string.main_filter_paid), filter == PaymentFilter.PAID, { filterName = PaymentFilter.PAID.name }, counts[PaymentFilter.PAID])
                FilterPill(stringResource(R.string.main_paused), filter == PaymentFilter.PAUSED, { filterName = PaymentFilter.PAUSED.name }, counts[PaymentFilter.PAUSED])
            }
        }

        item {
            Row(
                modifier = Modifier.padding(top = 20.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = pluralStringResource(R.plurals.main_payments_count, filteredRows.size, filteredRows.size),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelMedium
                )
                TextAction(
                    text = stringResource(R.string.main_history_action, Formatters.monthYear(currentMonth)),
                    onClick = onHistory
                )
            }
        }

        if (filteredRows.isEmpty()) {
            item {
                EmptyState(
                    title = stringResource(R.string.main_empty_payments_title),
                    message = if (rows.isEmpty()) {
                        stringResource(R.string.main_empty_payments_message_add)
                    } else {
                        stringResource(R.string.main_empty_payments_message_filter)
                    }
                )
            }
        } else {
            items(filteredRows, key = { it.payment.id }) { item ->
                PaymentCard(
                    item = item,
                    onClick = { onPayment(item.payment.id, item.occurrence.id) },
                    modifier = Modifier.padding(bottom = 12.dp),
                    today = today
                )
            }
        }

        item {
            LocalNote(
                text = stringResource(R.string.main_payments_note_delete),
                icon = Icons.Rounded.History
            )
        }
    }
}

@Composable
fun AgendaScreen(
    state: SpesaFissaUiState,
    onHistory: () -> Unit,
    onPayment: (Long, Long) -> Unit
) {
    val today = LocalDate.now()
    val allItems = remember(state) { state.paymentOccurrences() }
    val openItems = allItems.filter { !it.isPaid && it.payment.isActive }
    val overdue = openItems.filter { it.dueDate.isBefore(today) }.sortedBy { it.dueDate }
    val upcoming = openItems.filter { !it.dueDate.isBefore(today) }.sortedBy { it.dueDate }
    val next30Days = upcoming.filter { !it.dueDate.isAfter(today.plusDays(30)) }
    val next30Total = next30Days.sumOf { it.occurrence.amountCents }
    val grouped = upcoming.groupBy { YearMonth.from(it.dueDate) }.toSortedMap()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 24.dp)
    ) {
        item {
            Row(
                modifier = Modifier.padding(top = 20.dp, bottom = 20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Eyebrow(stringResource(R.string.main_agenda_eyebrow))
                    Text(
                        text = stringResource(R.string.main_due_dates),
                        modifier = Modifier.padding(top = 5.dp),
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Text(
                        text = stringResource(R.string.main_agenda_subtitle),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                AppIconButton(
                    icon = Icons.Rounded.CalendarMonth,
                    contentDescription = stringResource(R.string.main_cd_open_history),
                    onClick = onHistory
                )
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFF2D3B35), Color(0xFF4A5B4F))))
                    .padding(20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White.copy(alpha = 0.09f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Schedule,
                        contentDescription = null,
                        tint = Color(0xFFD7E3D7)
                    )
                }
                Spacer(modifier = Modifier.width(16.dp))
                Column {
                    Text(
                        text = stringResource(R.string.main_agenda_next30_label),
                        color = Color(0xFFCBD5CA),
                        style = MaterialTheme.typography.labelSmall
                    )
                    Text(
                        text = pluralStringResource(R.plurals.main_agenda_upcoming_count, next30Days.size, next30Days.size),
                        modifier = Modifier.padding(top = 5.dp),
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = stringResource(R.string.main_agenda_expected_total, Formatters.currency(next30Total)),
                        color = Color(0xFFD0D9CE),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }

        if (overdue.isNotEmpty()) {
            item {
                SectionHeading(
                    eyebrow = stringResource(R.string.main_agenda_overdue_eyebrow),
                    title = stringResource(R.string.main_agenda_overdue_title),
                    modifier = Modifier.padding(top = 24.dp, bottom = 12.dp),
                    action = { CountBadge(overdue.size) }
                )
            }
            items(overdue, key = { "overdue-${it.occurrence.id}" }) { item ->
                PaymentCard(
                    item = item,
                    onClick = { onPayment(item.payment.id, item.occurrence.id) },
                    modifier = Modifier.padding(bottom = 12.dp),
                    today = today
                )
            }
        }

        grouped.forEach { (month, monthItems) ->
            item(key = "agenda-heading-$month") {
                SectionHeading(
                    eyebrow = Formatters.monthYear(month),
                    title = if (month == YearMonth.from(today)) stringResource(R.string.main_upcoming) else stringResource(R.string.main_agenda_later),
                    modifier = Modifier.padding(top = 24.dp, bottom = 12.dp),
                    action = { CountBadge(monthItems.size) }
                )
            }
            items(monthItems, key = { "agenda-${it.occurrence.id}" }) { item ->
                PaymentCard(
                    item = item,
                    onClick = { onPayment(item.payment.id, item.occurrence.id) },
                    modifier = Modifier.padding(bottom = 12.dp),
                    today = today
                )
            }
        }

        if (openItems.isEmpty()) {
            item {
                EmptyState(
                    title = stringResource(R.string.main_empty_agenda_title),
                    message = stringResource(R.string.main_empty_agenda_message),
                    icon = Icons.Rounded.CheckCircle
                )
            }
        }

        item {
            LocalNote(
                text = stringResource(R.string.main_agenda_note),
                icon = Icons.Rounded.CalendarMonth
            )
        }
    }
}

@Composable
private fun CountBadge(count: Int) {
    Box(
        modifier = Modifier
            .size(28.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = count.toString(),
            color = MaterialTheme.colorScheme.primary,
            style = MaterialTheme.typography.labelMedium
        )
    }
}
