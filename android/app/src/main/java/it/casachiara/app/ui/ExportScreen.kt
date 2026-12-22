package it.casachiara.app.ui

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Receipt
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TriStateCheckbox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import it.casachiara.app.R
import it.casachiara.app.util.Formatters
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun ExportScreen(
    monthFilter: String,
    state: SpesaFissaUiState,
    pendingCsv: String?,
    onPendingCsvChange: (String?) -> Unit,
    onBack: () -> Unit,
    onImport: () -> Unit,
    onCreateCsv: suspend (Set<YearMonth>) -> String
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    val currentMonth = remember { YearMonth.now() }
    val initialPeriod = remember(monthFilter) {
        if (monthFilter == "all") null else runCatching { YearMonth.parse(monthFilter) }.getOrNull()
    }
    var selectedKeys by rememberSaveable(monthFilter) {
        mutableStateOf(
            (initialPeriod ?: currentMonth).let { setOf(it.toString()) }
        )
    }
    var expandedYear by rememberSaveable { mutableStateOf<String?>(currentMonth.year.toString()) }
    var exportInProgress by remember { mutableStateOf(false) }

    val selectedPeriods = selectedKeys.mapNotNullTo(mutableSetOf()) { key ->
        runCatching { YearMonth.parse(key) }.getOrNull()
    }
    val dataYears = remember(state) {
        state.occurrences.mapTo(mutableSetOf()) { occurrence ->
            LocalDate.ofEpochDay(occurrence.dueDateEpochDay).year
        }
    }
    val years = remember(dataYears, selectedKeys) {
        (dataYears + currentMonth.year + selectedPeriods.map { it.year })
            .distinct()
            .sortedDescending()
    }
    val allPeriods = years.flatMap { year -> (1..12).map { month -> YearMonth.of(year, month) } }

    val fileLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        val content = pendingCsv
        onPendingCsvChange(null)
        if (uri == null || content == null) {
            exportInProgress = false
            if (uri != null && content == null) {
                Toast.makeText(
                    context,
                    resources.getString(R.string.export_error_content_unavailable),
                    Toast.LENGTH_LONG
                ).show()
            }
            return@rememberLauncherForActivityResult
        }

        scope.launch {
            val error = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { output ->
                        output.write(content.toByteArray(Charsets.UTF_8))
                    } ?: error(resources.getString(R.string.export_error_cannot_open_file))
                }.exceptionOrNull()
            }
            exportInProgress = false
            Toast.makeText(
                context,
                if (error == null) {
                    resources.getString(R.string.export_success_saved)
                } else {
                    resources.getString(R.string.export_error_failed, error.localizedMessage)
                },
                Toast.LENGTH_LONG
            ).show()
        }
    }

    fun updateSelection(periods: Set<YearMonth>) {
        selectedKeys = periods.map { it.toString() }.toSet()
    }

    fun startExport() {
        if (selectedPeriods.isEmpty() || exportInProgress) return
        exportInProgress = true
        scope.launch {
            try {
                val csv = onCreateCsv(selectedPeriods)
                val sorted = selectedPeriods.sorted()
                val fileName = if (sorted.size == 1) {
                    "spesafissa_${sorted.first()}.csv"
                } else {
                    "spesafissa_${sorted.first()}_${sorted.last()}.csv"
                }
                onPendingCsvChange(csv)
                fileLauncher.launch(fileName)
            } catch (error: Exception) {
                exportInProgress = false
                Toast.makeText(
                    context,
                    resources.getString(R.string.export_error_failed, error.localizedMessage),
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        DetailTopBar(title = stringResource(R.string.export_title), onBack = onBack)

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
                            imageVector = Icons.Rounded.Download,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = stringResource(R.string.export_choose_period_title), style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = stringResource(R.string.export_choose_period_subtitle),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            item {
                AppCard(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Receipt,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.export_single_file_title),
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = stringResource(R.string.export_single_file_description),
                                modifier = Modifier.padding(top = 4.dp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Surface(
                            modifier = Modifier.padding(start = 8.dp),
                            shape = RoundedCornerShape(9.dp),
                            color = MaterialTheme.colorScheme.surface
                        ) {
                            Text(
                                text = "CSV",
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                color = MaterialTheme.colorScheme.primary,
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }
            }

            item {
                SectionHeading(
                    eyebrow = stringResource(R.string.export_period_eyebrow),
                    title = stringResource(R.string.export_months_years_title),
                    modifier = Modifier.padding(top = 24.dp, bottom = 8.dp),
                    action = {
                        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer) {
                            Text(
                                text = pluralStringResource(
                                    R.plurals.export_selected_months_count,
                                    selectedPeriods.size,
                                    selectedPeriods.size
                                ),
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                color = MaterialTheme.colorScheme.primary,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TextAction(
                        text = stringResource(R.string.export_select_all),
                        onClick = { updateSelection(allPeriods.toSet()) }
                    )
                    TextAction(
                        text = stringResource(R.string.export_deselect),
                        onClick = { updateSelection(emptySet()) }
                    )
                }
            }

            years.forEach { year ->
                item(key = "export-year-$year") {
                    YearExportCard(
                        year = year,
                        selectedPeriods = selectedPeriods,
                        expanded = expandedYear == year.toString(),
                        onToggleExpanded = {
                            expandedYear = if (expandedYear == year.toString()) null else year.toString()
                        },
                        onToggleYear = {
                            val yearPeriods = (1..12).map { month -> YearMonth.of(year, month) }.toSet()
                            val selectedInYear = selectedPeriods.count { it.year == year }
                            updateSelection(
                                if (selectedInYear == 12) selectedPeriods - yearPeriods
                                else selectedPeriods + yearPeriods
                            )
                        },
                        onToggleMonth = { period ->
                            updateSelection(
                                if (period in selectedPeriods) selectedPeriods - period
                                else selectedPeriods + period
                            )
                        }
                    )
                }
            }

            item {
                LocalNote(
                    text = stringResource(R.string.export_years_note),
                    icon = Icons.Rounded.Info
                )
            }

            item {
                SecondaryButton(
                    text = stringResource(R.string.export_import_csv_button),
                    onClick = onImport,
                    modifier = Modifier
                        .padding(top = 12.dp)
                        .fillMaxWidth(),
                    icon = Icons.Rounded.Upload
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
                    text = stringResource(R.string.export_cancel),
                    onClick = onBack,
                    modifier = Modifier.weight(0.75f)
                )
                PrimaryButton(
                    text = if (selectedPeriods.isEmpty()) {
                        stringResource(R.string.export_button_select_month)
                    } else {
                        pluralStringResource(
                            R.plurals.export_button_export_months,
                            selectedPeriods.size,
                            selectedPeriods.size
                        )
                    },
                    onClick = ::startExport,
                    modifier = Modifier.weight(1.25f),
                    enabled = selectedPeriods.isNotEmpty() && !exportInProgress,
                    icon = Icons.Rounded.Download
                )
            }
        }
    }
}

@Composable
private fun YearExportCard(
    year: Int,
    selectedPeriods: Set<YearMonth>,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    onToggleYear: () -> Unit,
    onToggleMonth: (YearMonth) -> Unit
) {
    val yearPeriods = (1..12).map { month -> YearMonth.of(year, month) }
    val selectedInYear = yearPeriods.count { it in selectedPeriods }
    val toggleState = when (selectedInYear) {
        0 -> ToggleableState.Off
        12 -> ToggleableState.On
        else -> ToggleableState.Indeterminate
    }
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 90f else 0f,
        animationSpec = tween(220),
        label = "yearChevronRotation"
    )

    AppCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp)
    ) {
        Column {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TriStateCheckbox(state = toggleState, onClick = onToggleYear)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onToggleExpanded)
                        .padding(vertical = 8.dp)
                ) {
                    Text(text = year.toString(), style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = pluralStringResource(
                            R.plurals.export_year_selected_months,
                            selectedInYear,
                            selectedInYear
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clickable(onClick = onToggleExpanded),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = stringResource(
                            if (expanded) R.string.export_collapse_months else R.string.export_expand_months
                        ),
                        modifier = Modifier
                            .size(24.dp)
                            .rotate(chevronRotation),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(animationSpec = tween(240)) +
                    fadeIn(animationSpec = tween(180)),
                exit = shrinkVertically(animationSpec = tween(200)) +
                    fadeOut(animationSpec = tween(140))
            ) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                BoxWithConstraints(modifier = Modifier.padding(12.dp)) {
                    val columns = if (maxWidth < 360.dp) 2 else 3
                    Column {
                        yearPeriods.chunked(columns).forEach { rowPeriods ->
                            Row(
                                modifier = Modifier.padding(bottom = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                rowPeriods.forEach { period ->
                                    MonthCheckOption(
                                        period = period,
                                        selected = period in selectedPeriods,
                                        onToggle = { onToggleMonth(period) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                repeat(columns - rowPeriods.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthCheckOption(
    period: YearMonth,
    selected: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clickable(onClick = onToggle),
        shape = RoundedCornerShape(12.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = selected,
                onCheckedChange = null,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = Formatters.monthName(period),
                modifier = Modifier.padding(start = 6.dp),
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
