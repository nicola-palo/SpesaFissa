package it.casachiara.app.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import it.casachiara.app.R
import it.casachiara.app.data.CsvImportSummary

@Composable
fun ImportScreen(
    isImporting: Boolean,
    result: CsvImportSummary?,
    onImport: (Uri) -> Unit,
    onClearResult: () -> Unit,
    onBack: () -> Unit
) {
    val fileLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onImport(uri)
    }

    LaunchedEffect(Unit) {
        onClearResult()
    }

    Column(modifier = Modifier.fillMaxSize()) {
        DetailTopBar(title = stringResource(R.string.import_title), onBack = onBack)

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
                        androidx.compose.material3.Icon(
                            imageVector = Icons.Rounded.Upload,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.import_restore_backup_title),
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = stringResource(R.string.import_restore_backup_subtitle),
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
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.import_how_it_works_title),
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = stringResource(R.string.import_how_it_works_body),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            if (result != null) {
                item {
                    ImportResultCard(summary = result)
                }
            }

            item {
                LocalNote(
                    text = stringResource(R.string.import_local_note),
                    icon = Icons.Rounded.Info
                )
            }
        }

        Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 0.dp) {
            Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
                PrimaryButton(
                    text = if (isImporting) {
                        stringResource(R.string.import_in_progress)
                    } else {
                        stringResource(R.string.import_choose_file)
                    },
                    onClick = {
                        fileLauncher.launch(
                            arrayOf(
                                "text/csv",
                                "text/comma-separated-values",
                                "application/vnd.ms-excel",
                                "text/plain",
                                "application/octet-stream"
                            )
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !isImporting,
                    icon = Icons.Rounded.Upload
                )
            }
        }
    }
}

@Composable
private fun ImportResultCard(summary: CsvImportSummary) {
    AppCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 16.dp),
        color = MaterialTheme.colorScheme.primaryContainer
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.Top) {
            androidx.compose.material3.Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = stringResource(R.string.import_result_title),
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    text = listOf(
                        pluralStringResource(
                            R.plurals.import_result_payments_added,
                            summary.paymentsAdded,
                            summary.paymentsAdded
                        ),
                        pluralStringResource(
                            R.plurals.import_result_payments_merged,
                            summary.paymentsMerged,
                            summary.paymentsMerged
                        ),
                        pluralStringResource(
                            R.plurals.import_result_occurrences_added,
                            summary.occurrencesAdded,
                            summary.occurrencesAdded
                        ),
                        pluralStringResource(
                            R.plurals.import_result_occurrences_updated,
                            summary.occurrencesUpdated,
                            summary.occurrencesUpdated
                        ),
                        pluralStringResource(
                            R.plurals.import_result_duplicates_skipped,
                            summary.duplicatesSkipped,
                            summary.duplicatesSkipped
                        )
                    ).joinToString("\n"),
                    modifier = Modifier.padding(top = 6.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}
