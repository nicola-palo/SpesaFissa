package it.casachiara.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import it.casachiara.app.R
import it.casachiara.app.data.PaymentEntity
import it.casachiara.app.data.Recurrence
import it.casachiara.app.util.Formatters
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneOffset

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaymentDetailScreen(
    paymentId: Long,
    occurrenceId: Long,
    state: SpesaFissaUiState,
    onBack: () -> Unit,
    onEdit: (Long) -> Unit,
    onDelete: (Long) -> Unit,
    onSetPaid: (Long, Boolean, LocalDate?) -> Unit
) {
    val payment = state.payments.firstOrNull { it.id == paymentId }
    if (payment == null) {
        Column(modifier = Modifier.fillMaxSize()) {
            DetailTopBar(title = stringResource(R.string.payment_detail_title), onBack = onBack)
            EmptyState(
                title = stringResource(R.string.payment_not_found_title),
                message = stringResource(R.string.payment_not_found_message)
            )
        }
        return
    }

    val today = remember { LocalDate.now() }
    val currentMonth = YearMonth.from(today)
    val paymentItems = remember(state, paymentId) {
        state.paymentOccurrences().filter { it.payment.id == paymentId }
    }
    val currentItem = paymentItems.firstOrNull { YearMonth.from(it.dueDate) == currentMonth }
    val requestedItem = paymentItems.firstOrNull { it.occurrence.id == occurrenceId }
    val actionItem = when {
        requestedItem != null -> requestedItem
        else -> paymentItems.filter { !it.isPaid }.minByOrNull { it.dueDate }
            ?: currentItem
            ?: paymentItems.maxByOrNull { it.dueDate }
    }
    val paidHistory = paymentItems
        .filter { it.isPaid }
        .sortedByDescending { it.paidDate ?: it.dueDate }
        .take(5)
    var showDeleteDialog by rememberSaveable { mutableStateOf(false) }
    var showPaidDatePicker by rememberSaveable { mutableStateOf(false) }
    var paidDateEpochDay by rememberSaveable { mutableLongStateOf(today.toEpochDay()) }
    val recurrence = Recurrence.fromStorage(payment.recurrence)

    Column(modifier = Modifier.fillMaxSize()) {
        DetailTopBar(
            title = stringResource(R.string.payment_detail_title),
            onBack = onBack,
            actionIcon = Icons.Rounded.Delete,
            onAction = { showDeleteDialog = true },
            actionDescription = stringResource(R.string.payment_delete_payment_description),
            actionTint = MaterialTheme.colorScheme.error
        )

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 24.dp)
        ) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    PaymentIcon(
                        payment = payment,
                        size = 72.dp,
                        shape = RoundedCornerShape(24.dp)
                    )
                    Eyebrow(
                        text = "${categoryLabel(payment.category)} · ${recurrenceShortLabel(recurrence)}",
                        modifier = Modifier.padding(top = 16.dp)
                    )
                    Text(
                        text = payment.name,
                        modifier = Modifier.padding(top = 8.dp),
                        style = MaterialTheme.typography.headlineSmall,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = Formatters.currency(actionItem?.occurrence?.amountCents ?: payment.amountCents),
                        modifier = Modifier.padding(top = 8.dp),
                        style = MaterialTheme.typography.headlineLarge.copy(fontSize = 36.sp)
                    )
                    val statusColor = when {
                        actionItem == null -> MaterialTheme.colorScheme.onSurfaceVariant
                        actionItem.isPaid -> MaterialTheme.colorScheme.primary
                        actionItem.dueDate.isBefore(today) -> MaterialTheme.colorScheme.error
                        else -> MaterialTheme.colorScheme.tertiary
                    }
                    val statusText = when {
                        actionItem == null -> stringResource(R.string.payment_status_no_open)
                        actionItem.isPaid && actionItem.paidDate?.isBefore(actionItem.dueDate) == true ->
                            stringResource(
                                R.string.payment_status_paid_early,
                                actionItem.paidDate?.let(Formatters::shortDate).orEmpty()
                            )
                        actionItem.isPaid ->
                            stringResource(
                                R.string.payment_status_paid,
                                actionItem.paidDate?.let(Formatters::shortDate)
                                    ?: Formatters.shortDate(actionItem.dueDate)
                            )
                        actionItem.dueDate.isBefore(today) ->
                            stringResource(
                                R.string.payment_status_overdue,
                                Formatters.shortDate(actionItem.dueDate)
                            )
                        else ->
                            stringResource(
                                R.string.payment_status_next,
                                Formatters.shortDate(actionItem.dueDate)
                            )
                    }
                    Surface(
                        modifier = Modifier.padding(top = 12.dp),
                        shape = CircleShape,
                        color = statusColor.copy(alpha = 0.10f)
                    ) {
                        Text(
                            text = statusText,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            color = statusColor,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }

            item {
                AppCard(modifier = Modifier.fillMaxWidth()) {
                    Column {
                        Row {
                            DetailCell(
                                label = stringResource(R.string.payment_frequency_label),
                                value = recurrenceShortLabel(recurrence),
                                modifier = Modifier.weight(1f)
                            )
                            DetailCell(
                                label = stringResource(R.string.payment_next_date_label),
                                value = actionItem?.let { Formatters.longDate(it.dueDate) } ?: "—",
                                modifier = Modifier.weight(1f)
                            )
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                        Row {
                            DetailCell(
                                label = stringResource(R.string.payment_reminder_label),
                                value = if (payment.remindersEnabled) {
                                    pluralStringResource(
                                        R.plurals.payment_reminder_days_before,
                                        payment.reminderDays,
                                        payment.reminderDays
                                    )
                                } else {
                                    stringResource(R.string.payment_reminder_off)
                                },
                                modifier = Modifier.weight(1f)
                            )
                            DetailCell(
                                label = stringResource(R.string.payment_state_label),
                                value = if (payment.isActive) {
                                    stringResource(R.string.payment_state_active)
                                } else {
                                    stringResource(R.string.payment_state_paused)
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            item {
                SectionHeading(
                    eyebrow = stringResource(R.string.payment_history_eyebrow),
                    title = stringResource(R.string.payment_history_title),
                    modifier = Modifier.padding(top = 24.dp, bottom = 12.dp)
                )
            }

            if (paidHistory.isEmpty()) {
                item {
                    EmptyState(
                        title = stringResource(R.string.payment_history_empty_title),
                        message = stringResource(R.string.payment_history_empty_message),
                        icon = Icons.Rounded.CheckCircle
                    )
                }
            } else {
                item {
                    AppCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                            paidHistory.forEachIndexed { index, item ->
                                Row(
                                    modifier = Modifier.padding(vertical = 16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(MaterialTheme.colorScheme.primaryContainer),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = Formatters.monthYear(YearMonth.from(item.dueDate)),
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                        Text(
                                            text = stringResource(
                                                R.string.payment_paid_on,
                                                item.paidDate?.let(Formatters::longDate).orEmpty()
                                            ),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = Formatters.currency(item.occurrence.amountCents),
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                        TextAction(
                                            text = stringResource(R.string.payment_action_cancel),
                                            onClick = { onSetPaid(item.occurrence.id, false, null) }
                                        )
                                    }
                                }
                                if (index < paidHistory.lastIndex) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                                }
                            }
                        }
                    }
                }
            }

            if (actionItem != null && !actionItem.isPaid) {
                item {
                    AppCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            SelectorField(
                                label = stringResource(R.string.payment_paid_date_label),
                                value = Formatters.longDate(LocalDate.ofEpochDay(paidDateEpochDay)),
                                onClick = { showPaidDatePicker = true }
                            )
                            Text(
                                text = if (actionItem.dueDate.isAfter(today)) {
                                    stringResource(R.string.payment_paid_early_hint)
                                } else {
                                    stringResource(R.string.payment_paid_date_hint)
                                },
                                modifier = Modifier.padding(top = 8.dp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }

            item {
                LocalNote(
                    text = stringResource(R.string.payment_history_note),
                    icon = Icons.Rounded.CheckCircle
                )
            }
        }

        Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 0.dp) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SecondaryButton(
                    text = stringResource(R.string.payment_action_edit),
                    onClick = { onEdit(payment.id) },
                    modifier = Modifier.weight(0.8f),
                    icon = Icons.Rounded.Edit
                )
                PrimaryButton(
                    text = when {
                        actionItem == null -> stringResource(R.string.payment_action_no_due)
                        actionItem.isPaid -> stringResource(R.string.payment_action_paid_recorded)
                        actionItem.dueDate.isAfter(today) ->
                            stringResource(R.string.payment_action_mark_paid_early)
                        else -> stringResource(R.string.payment_action_mark_paid)
                    },
                    onClick = {
                        actionItem?.let {
                            onSetPaid(
                                it.occurrence.id,
                                true,
                                LocalDate.ofEpochDay(paidDateEpochDay)
                            )
                        }
                    },
                    modifier = Modifier.weight(1.2f),
                    enabled = actionItem != null && !actionItem.isPaid,
                    icon = Icons.Rounded.Check
                )
            }
        }
    }

    if (showPaidDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = LocalDate.ofEpochDay(paidDateEpochDay)
                .atStartOfDay(ZoneOffset.UTC)
                .toInstant()
                .toEpochMilli(),
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean =
                    utcTimeMillis <= today.atStartOfDay(ZoneOffset.UTC)
                        .toInstant()
                        .toEpochMilli()

                override fun isSelectableYear(year: Int): Boolean = year <= today.year
            }
        )
        DatePickerDialog(
            onDismissRequest = { showPaidDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            paidDateEpochDay = Instant.ofEpochMilli(millis)
                                .atZone(ZoneOffset.UTC)
                                .toLocalDate()
                                .toEpochDay()
                        }
                        showPaidDatePicker = false
                    }
                ) {
                    Text(stringResource(R.string.payment_action_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { showPaidDatePicker = false }) {
                    Text(stringResource(R.string.payment_action_cancel))
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.Delete,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
            },
            title = { Text(stringResource(R.string.payment_delete_dialog_title)) },
            text = {
                Text(
                    "${payment.name} · ${Formatters.currency(payment.amountCents)}\n\n" +
                        stringResource(R.string.payment_delete_dialog_message)
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        onDelete(payment.id)
                    }
                ) {
                    Text(
                        stringResource(R.string.payment_action_delete),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text(stringResource(R.string.payment_action_cancel))
                }
            }
        )
    }
}

@Composable
private fun DetailCell(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier.padding(16.dp)) {
        Text(
            text = label,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.labelSmall
        )
        Text(
            text = value,
            modifier = Modifier.padding(top = 8.dp),
            style = MaterialTheme.typography.titleSmall
        )
    }
}

private val FormColors = listOf(
    Color(0xFF6F5E7C),
    Color(0xFF426873),
    Color(0xFF356B5D),
    Color(0xFFA87532),
    Color(0xFFA94F47)
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PaymentFormScreen(
    payment: PaymentEntity?,
    defaultReminderDays: Int,
    isSaving: Boolean,
    onBack: () -> Unit,
    onSave: (PaymentEntity) -> Unit
) {
    val today = remember { LocalDate.now() }
    val resources = LocalResources.current
    val isEdit = payment != null
    var name by rememberSaveable { mutableStateOf(payment?.name.orEmpty()) }
    var amount by rememberSaveable {
        mutableStateOf(payment?.amountCents?.let(Formatters::decimal).orEmpty())
    }
    var category by rememberSaveable { mutableStateOf(payment?.category ?: "Casa") }
    var recurrenceName by rememberSaveable {
        mutableStateOf(payment?.recurrence ?: Recurrence.MONTHLY.storageValue)
    }
    var dueDateEpochDay by rememberSaveable {
        mutableLongStateOf(payment?.firstDueDateEpochDay ?: today.toEpochDay())
    }
    var reminderDays by rememberSaveable {
        mutableIntStateOf(payment?.reminderDays ?: defaultReminderDays)
    }
    var remindersEnabled by rememberSaveable {
        mutableStateOf(payment?.remindersEnabled ?: true)
    }
    var colorIndex by rememberSaveable { mutableIntStateOf(payment?.colorIndex ?: 0) }
    var notes by rememberSaveable { mutableStateOf(payment?.notes.orEmpty()) }
    var isActive by rememberSaveable { mutableStateOf(payment?.isActive ?: true) }
    var recurrenceMenuExpanded by remember { mutableStateOf(false) }
    var reminderMenuExpanded by remember { mutableStateOf(false) }
    var showDatePicker by rememberSaveable { mutableStateOf(false) }
    var validationError by rememberSaveable { mutableStateOf<String?>(null) }

    val recurrence = Recurrence.fromStorage(recurrenceName)
    val dueDate = LocalDate.ofEpochDay(dueDateEpochDay)
    val categories = listOf("Casa", "Svago", "Auto", "Salute", "Lavoro", "Altro")

    fun save() {
        if (isSaving) return
        val amountCents = Formatters.parseAmount(amount)
        validationError = when {
            name.isBlank() -> resources.getString(R.string.payment_error_name)
            amountCents == null -> resources.getString(R.string.payment_error_amount)
            else -> null
        }
        if (validationError == null && amountCents != null) {
            onSave(
                PaymentEntity(
                    id = payment?.id ?: 0,
                    name = name.trim(),
                    amountCents = amountCents,
                    category = category,
                    recurrence = recurrence.storageValue,
                    firstDueDateEpochDay = dueDateEpochDay,
                    reminderDays = reminderDays,
                    remindersEnabled = remindersEnabled,
                    colorIndex = colorIndex,
                    notes = notes.trim(),
                    isActive = isActive,
                    createdAtEpochDay = payment?.createdAtEpochDay ?: today.toEpochDay(),
                    pausedAtEpochDay = payment?.pausedAtEpochDay,
                    importedThroughEpochDay = payment?.importedThroughEpochDay,
                    firstDueDateEstimated = payment != null &&
                        payment.firstDueDateEstimated &&
                        payment.firstDueDateEpochDay == dueDateEpochDay
                )
            )
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        DetailTopBar(
            title = if (isEdit) {
                stringResource(R.string.payment_form_edit_title)
            } else {
                stringResource(R.string.payment_form_new_title)
            },
            onBack = onBack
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
                            imageVector = if (isEdit) Icons.Rounded.Edit else Icons.Rounded.Add,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isEdit) {
                                stringResource(R.string.payment_form_edit_heading)
                            } else {
                                stringResource(R.string.payment_form_new_heading)
                            },
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = stringResource(R.string.payment_form_subtitle),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            item {
                AppCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text(stringResource(R.string.payment_form_name_label)) },
                            placeholder = { Text(stringResource(R.string.payment_form_name_placeholder)) },
                            singleLine = true,
                            isError = validationError != null && name.isBlank()
                        )
                        OutlinedTextField(
                            value = amount,
                            onValueChange = { amount = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text(stringResource(R.string.payment_form_amount_label)) },
                            placeholder = { Text(stringResource(R.string.payment_form_amount_placeholder)) },
                            prefix = { Text("€ ") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            isError = validationError != null && Formatters.parseAmount(amount) == null
                        )
                        Text(
                            text = stringResource(R.string.payment_form_category_label),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.labelMedium
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            categories.forEach { item ->
                                FilterPill(
                                    label = categoryLabel(item),
                                    selected = category == item,
                                    onClick = { category = item }
                                )
                            }
                        }
                    }
                }
            }

            item {
                AppCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            SelectorField(
                                label = stringResource(R.string.payment_frequency_label),
                                value = recurrenceLabel(recurrence),
                                onClick = { recurrenceMenuExpanded = true }
                            )
                            DropdownMenu(
                                expanded = recurrenceMenuExpanded,
                                onDismissRequest = { recurrenceMenuExpanded = false }
                            ) {
                                Recurrence.entries.forEach { item ->
                                    DropdownMenuItem(
                                        text = { Text(recurrenceLabel(item)) },
                                        onClick = {
                                            recurrenceName = item.storageValue
                                            recurrenceMenuExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                        SelectorField(
                            label = stringResource(R.string.payment_form_next_due_label),
                            value = Formatters.longDate(dueDate),
                            onClick = { showDatePicker = true },
                            modifier = Modifier.padding(top = 16.dp)
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Notifications,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.payment_reminder_label),
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = stringResource(R.string.payment_form_reminder_hint),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                            Switch(
                                checked = remindersEnabled,
                                onCheckedChange = { remindersEnabled = it }
                            )
                        }
                        if (remindersEnabled) {
                            Box(modifier = Modifier.fillMaxWidth()) {
                                SelectorField(
                                    label = stringResource(R.string.payment_form_reminder_advance_label),
                                    value = if (reminderDays == 0) {
                                        stringResource(R.string.payment_reminder_same_day)
                                    } else {
                                        pluralStringResource(
                                            R.plurals.payment_reminder_days_before,
                                            reminderDays,
                                            reminderDays
                                        )
                                    },
                                    onClick = { reminderMenuExpanded = true }
                                )
                                DropdownMenu(
                                    expanded = reminderMenuExpanded,
                                    onDismissRequest = { reminderMenuExpanded = false }
                                ) {
                                    listOf(0, 1, 3, 7, 15).forEach { days ->
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    if (days == 0) {
                                                        stringResource(R.string.payment_reminder_same_day)
                                                    } else {
                                                        pluralStringResource(
                                                            R.plurals.payment_reminder_days_before,
                                                            days,
                                                            days
                                                        )
                                                    }
                                                )
                                            },
                                            onClick = {
                                                reminderDays = days
                                                reminderMenuExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                AppCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = stringResource(R.string.payment_form_color_label),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.labelMedium
                        )
                        FlowRow(
                            modifier = Modifier.padding(top = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            FormColors.forEachIndexed { index, color ->
                                val colorDescription =
                                    stringResource(R.string.payment_color_description, index + 1)
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .border(
                                            width = if (colorIndex == index) 2.dp else 1.dp,
                                            color = if (colorIndex == index) {
                                                MaterialTheme.colorScheme.onSurface
                                            } else {
                                                MaterialTheme.colorScheme.outline
                                            },
                                            shape = CircleShape
                                        )
                                        .padding(4.dp)
                                        .clip(CircleShape)
                                        .background(color)
                                        .clickable { colorIndex = index }
                                        .semantics { contentDescription = colorDescription }
                                )
                            }
                        }
                        OutlinedTextField(
                            value = notes,
                            onValueChange = { notes = it },
                            modifier = Modifier
                                .padding(top = 16.dp)
                                .fillMaxWidth(),
                            label = { Text(stringResource(R.string.payment_form_notes_label)) },
                            placeholder = { Text(stringResource(R.string.payment_form_notes_placeholder)) },
                            minLines = 3,
                            maxLines = 5
                        )
                        if (isEdit) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.payment_form_active_label),
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = stringResource(R.string.payment_form_active_hint),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                                Switch(checked = isActive, onCheckedChange = { isActive = it })
                            }
                        }
                    }
                }
            }

            if (validationError != null) {
                item {
                    Text(
                        text = validationError.orEmpty(),
                        modifier = Modifier.padding(top = 12.dp),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }

        Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 0.dp) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SecondaryButton(
                    text = stringResource(R.string.payment_action_cancel),
                    onClick = onBack,
                    modifier = Modifier.weight(0.75f)
                )
                PrimaryButton(
                    text = if (isSaving) {
                        stringResource(R.string.payment_form_saving)
                    } else {
                        stringResource(R.string.payment_form_save)
                    },
                    onClick = ::save,
                    modifier = Modifier.weight(1.25f),
                    enabled = !isSaving,
                    icon = Icons.Rounded.Check
                )
            }
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = dueDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            dueDateEpochDay = Instant.ofEpochMilli(millis)
                                .atZone(ZoneOffset.UTC)
                                .toLocalDate()
                                .toEpochDay()
                        }
                        showDatePicker = false
                    }
                ) {
                    Text(stringResource(R.string.payment_action_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(stringResource(R.string.payment_action_cancel))
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}
