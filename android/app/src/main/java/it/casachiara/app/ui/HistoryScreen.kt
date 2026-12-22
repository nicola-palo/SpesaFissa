package it.casachiara.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import it.casachiara.app.R
import it.casachiara.app.util.Formatters
import java.time.LocalDate
import java.time.YearMonth

@Composable
fun HistoryScreen(
    state: SpesaFissaUiState,
    onBack: () -> Unit,
    onExport: () -> Unit,
    onImport: () -> Unit,
    onExportMonth: (YearMonth) -> Unit,
    onPayment: (Long, Long) -> Unit
) {
    val currentMonth = YearMonth.now()
    val summaries = remember(state) { state.paymentOccurrences().monthSummaries() }
    val totalCents = remember(summaries) { summaries.sumOf { it.totalCents } }
    val paidCents = remember(summaries) { summaries.sumOf { it.paidCents } }
    val remainingCents = remember(summaries) { summaries.sumOf { it.remainingCents } }
    val itemCount = remember(summaries) { summaries.sumOf { it.items.size } }
    val paidCount = remember(summaries) { summaries.sumOf { it.paidCount } }
    var expandedMonth by rememberSaveable { mutableStateOf<String?>(currentMonth.toString()) }

    Column(modifier = Modifier.fillMaxSize()) {
        DetailTopBar(
            title = stringResource(R.string.history_title),
            onBack = onBack,
            actionIcon = Icons.Rounded.Download,
            onAction = onExport,
            actionDescription = stringResource(R.string.history_export_action_description)
        )

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 24.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.padding(vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CalendarMonth,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = stringResource(R.string.history_your_months_title), style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = stringResource(R.string.history_your_months_subtitle),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            if (summaries.isNotEmpty()) {
                item(key = "history-total") {
                    HistoryTotalCard(
                        totalCents = totalCents,
                        paidCents = paidCents,
                        remainingCents = remainingCents,
                        itemCount = itemCount,
                        paidCount = paidCount,
                        monthCount = summaries.size
                    )
                }
            }

            if (summaries.isEmpty()) {
                item {
                    EmptyState(
                        title = stringResource(R.string.history_empty_title),
                        message = stringResource(R.string.history_empty_message),
                        icon = Icons.Rounded.History
                    )
                }
            } else {
                summaries.forEach { summary ->
                    item(key = summary.month.toString()) {
                        MonthCard(
                            summary = summary,
                            expanded = expandedMonth == summary.month.toString(),
                            onToggle = {
                                expandedMonth = if (expandedMonth == summary.month.toString()) {
                                    null
                                } else {
                                    summary.month.toString()
                                }
                            },
                            onExportMonth = onExportMonth,
                            onPayment = onPayment
                        )
                    }
                }
            }

            item {
                AppCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 24.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Cloud,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.history_backup_title),
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = stringResource(R.string.history_backup_subtitle),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }

                        Row(
                            modifier = Modifier
                                .padding(top = 16.dp)
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shield,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.history_local_save_title),
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = stringResource(R.string.history_local_save_subtitle),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer) {
                                Text(
                                    text = stringResource(R.string.history_active_badge),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.padding(top = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            SecondaryButton(
                                text = stringResource(R.string.history_export_csv_button),
                                onClick = onExport,
                                modifier = Modifier.weight(1f),
                                icon = Icons.Rounded.Download
                            )
                            PrimaryButton(
                                text = stringResource(R.string.history_connect_drive_button),
                                onClick = {},
                                modifier = Modifier.weight(1f),
                                enabled = false,
                                icon = Icons.Rounded.Cloud
                            )
                        }
                        SecondaryButton(
                            text = stringResource(R.string.history_import_csv_button),
                            onClick = onImport,
                            modifier = Modifier
                                .padding(top = 12.dp)
                                .fillMaxWidth(),
                            icon = Icons.Rounded.Upload
                        )
                        Text(
                            text = stringResource(R.string.history_drive_note),
                            modifier = Modifier.padding(top = 12.dp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HistoryTotalCard(
    totalCents: Long,
    paidCents: Long,
    remainingCents: Long,
    itemCount: Int,
    paidCount: Int,
    monthCount: Int
) {
    val contentColor = MaterialTheme.colorScheme.onPrimaryContainer
    val secondaryColor = contentColor.copy(alpha = 0.72f)
    val monthsLabel = pluralStringResource(R.plurals.history_months_count, monthCount, monthCount)
    val itemsLabel = pluralStringResource(R.plurals.history_items_count, itemCount, itemCount)

    AppCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 20.dp),
        color = MaterialTheme.colorScheme.primaryContainer
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(
                text = stringResource(R.string.history_total_title),
                color = contentColor,
                style = MaterialTheme.typography.titleSmall
            )
            Text(
                text = Formatters.currency(totalCents),
                modifier = Modifier.padding(top = 6.dp),
                color = contentColor,
                style = MaterialTheme.typography.headlineMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = stringResource(R.string.history_total_summary, monthsLabel, itemsLabel),
                modifier = Modifier.padding(top = 4.dp),
                color = secondaryColor,
                style = MaterialTheme.typography.labelSmall
            )
            Row(
                modifier = Modifier.padding(top = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.history_paid_count, paidCount, itemCount),
                        color = secondaryColor,
                        style = MaterialTheme.typography.labelSmall
                    )
                    Text(
                        text = Formatters.currency(paidCents),
                        modifier = Modifier.padding(top = 4.dp),
                        color = contentColor,
                        style = MaterialTheme.typography.titleSmall
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.End
                ) {
                    Text(
                        text = if (remainingCents == 0L) {
                            stringResource(R.string.history_all_paid)
                        } else {
                            stringResource(R.string.history_upcoming)
                        },
                        color = secondaryColor,
                        style = MaterialTheme.typography.labelSmall
                    )
                    Text(
                        text = if (remainingCents == 0L) "—" else Formatters.currency(remainingCents),
                        modifier = Modifier.padding(top = 4.dp),
                        color = contentColor,
                        style = MaterialTheme.typography.titleSmall
                    )
                }
            }
        }
    }
}

@Composable
private fun MonthCard(
    summary: MonthSummary,
    expanded: Boolean,
    onToggle: () -> Unit,
    onExportMonth: (YearMonth) -> Unit,
    onPayment: (Long, Long) -> Unit
) {
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 90f else 0f,
        animationSpec = tween(220),
        label = "monthChevronRotation"
    )

    AppCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp)
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("month_header_${summary.month}")
                    .clickable(onClick = onToggle)
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CalendarMonth,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(21.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = Formatters.monthYear(summary.month),
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        text = stringResource(
                            R.string.history_month_paid_count,
                            summary.paidCount,
                            summary.items.size
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = Formatters.currency(summary.totalCents),
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        text = if (summary.remainingCents == 0L) {
                            stringResource(R.string.history_month_fully_paid)
                        } else {
                            stringResource(
                                R.string.history_month_remaining,
                                Formatters.currency(summary.remainingCents)
                            )
                        },
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    modifier = Modifier
                        .padding(start = 8.dp)
                        .rotate(chevronRotation),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(animationSpec = tween(240)) +
                    fadeIn(animationSpec = tween(180)),
                exit = shrinkVertically(animationSpec = tween(200)) +
                    fadeOut(animationSpec = tween(140))
            ) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    summary.items.forEach { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onPayment(item.payment.id, item.occurrence.id) }
                                .padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.payment.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = Formatters.shortDate(item.dueDate),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                            Text(
                                text = Formatters.currency(item.occurrence.amountCents),
                                modifier = Modifier.padding(horizontal = 8.dp),
                                style = MaterialTheme.typography.labelLarge
                            )
                            Text(
                                text = when {
                                    item.isPaid -> stringResource(R.string.history_status_paid)
                                    item.dueDate.isBefore(LocalDate.now()) -> stringResource(R.string.history_status_overdue)
                                    else -> stringResource(R.string.history_upcoming)
                                },
                                modifier = Modifier.width(64.dp),
                                color = when {
                                    item.isPaid -> MaterialTheme.colorScheme.primary
                                    item.dueDate.isBefore(LocalDate.now()) -> MaterialTheme.colorScheme.error
                                    else -> MaterialTheme.colorScheme.tertiary
                                },
                                style = MaterialTheme.typography.labelSmall,
                                textAlign = TextAlign.End
                            )
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    }
                    SecondaryButton(
                        text = stringResource(
                            R.string.history_export_month_button,
                            Formatters.monthYear(summary.month)
                        ),
                        onClick = { onExportMonth(summary.month) },
                        modifier = Modifier
                            .padding(top = 12.dp)
                            .fillMaxWidth(),
                        icon = Icons.Rounded.Download
                    )
                }
            }
        }
    }
}
