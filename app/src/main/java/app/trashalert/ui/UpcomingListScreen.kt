package app.trashalert.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.foundation.background
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.trashalert.R
import app.trashalert.data.CsvImportOutcome
import app.trashalert.data.PickupWithType
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun UpcomingListScreen(
    viewModel: PickupViewModel,
    onAddDate: () -> Unit,
    onEditDate: (String) -> Unit,
) {
    val upcoming by viewModel.upcoming.collectAsState()
    val allDates by viewModel.allDates.collectAsState()
    var showAll by remember { mutableStateOf(false) }
    val displayed = if (showAll) allDates else upcoming

    var showFormatDialog by remember { mutableStateOf(false) }
    var importResult by remember { mutableStateOf<CsvImportOutcome?>(null) }
    var importReadFailed by remember { mutableStateOf(false) }

    val filePickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            viewModel.importCsv(uri) { result ->
                if (result == null) importReadFailed = true else importResult = result
            }
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            FloatingActionButton(onClick = onAddDate) {
                Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.upcoming_add_date))
            }
        },
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = { showFormatDialog = true }) {
                    Icon(Icons.Filled.UploadFile, contentDescription = stringResource(R.string.csv_import_action))
                }
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = stringResource(R.string.upcoming_show_all),
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(end = 8.dp),
                )
                Switch(checked = showAll, onCheckedChange = { showAll = it })
            }
            Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
                if (displayed.isEmpty()) {
                    Text(
                        text = stringResource(R.string.upcoming_empty),
                        modifier = Modifier.padding(24.dp).align(Alignment.Center),
                    )
                } else {
                    val grouped = displayed.groupBy { YearMonth.from(it.date) }
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        grouped.forEach { (yearMonth, pickups) ->
                            item(key = "header-$yearMonth") {
                                MonthHeader(yearMonth)
                            }
                            items(pickups, key = { it.dateId }) { pickup ->
                                PickupRow(
                                    pickup = pickup,
                                    onClick = { onEditDate(pickup.dateId) },
                                    onDelete = { viewModel.deleteDate(pickup) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showFormatDialog) {
        AlertDialog(
            onDismissRequest = { showFormatDialog = false },
            title = { Text(stringResource(R.string.csv_import_title)) },
            text = { Text(stringResource(R.string.csv_import_format_hint)) },
            confirmButton = {
                TextButton(onClick = {
                    showFormatDialog = false
                    filePickerLauncher.launch(arrayOf("*/*"))
                }) { Text(stringResource(R.string.csv_import_pick_file)) }
            },
            dismissButton = {
                TextButton(onClick = { showFormatDialog = false }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }

    if (importReadFailed) {
        AlertDialog(
            onDismissRequest = { importReadFailed = false },
            title = { Text(stringResource(R.string.csv_import_title)) },
            text = { Text(stringResource(R.string.csv_import_read_failed)) },
            confirmButton = {
                TextButton(onClick = { importReadFailed = false }) { Text(stringResource(R.string.ok)) }
            },
        )
    }

    importResult?.let { result ->
        AlertDialog(
            onDismissRequest = { importResult = null },
            title = { Text(stringResource(R.string.csv_import_result_title)) },
            text = {
                Column {
                    Text(stringResource(R.string.csv_import_result_summary, result.insertedCount))
                    if (result.skippedDuplicates > 0) {
                        Text(
                            text = stringResource(R.string.csv_import_skipped_duplicates, result.skippedDuplicates),
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                    if (result.errors.isNotEmpty()) {
                        Spacer(modifier = Modifier.padding(top = 12.dp))
                        Text(
                            text = stringResource(R.string.csv_import_errors_header),
                            style = MaterialTheme.typography.titleSmall,
                        )
                        result.errors.forEach { error ->
                            Text(
                                text = stringResource(R.string.csv_import_error_line, error.lineNumber, error.reason),
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(top = 4.dp),
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { importResult = null }) { Text(stringResource(R.string.ok)) }
            },
        )
    }
}

@Composable
private fun MonthHeader(yearMonth: YearMonth) {
    val label = "${yearMonth.month.getDisplayName(TextStyle.FULL, Locale.getDefault())} ${yearMonth.year}"
    Text(
        text = label,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 8.dp, bottom = 4.dp),
    )
}

@Composable
private fun PickupRow(pickup: PickupWithType, onClick: () -> Unit, onDelete: () -> Unit) {
    val formatter = DateTimeFormatter.ofPattern("d. MMMM yyyy", Locale.getDefault())
    val weekday = pickup.date.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.getDefault())
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val isDark = isSystemInDarkTheme()
    val base = Color(pickup.color)
    val blendBase = if (isDark) Color(0xFF2E2E2E) else Color.White
    val cardBrush = Brush.linearGradient(
        colors = listOf(
            lerp(blendBase, base, if (isDark) 0.6f else 0.6f),
            lerp(blendBase, base, if (isDark) 0.35f else 0.22f),
        ),
    )
    val onCardColor = if (isDark) Color.White else Color.Black

    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
    ) {
        CompositionLocalProvider(LocalContentColor provides onCardColor) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.medium)
                    .background(cardBrush)
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Text(text = "$weekday, ${pickup.date.format(formatter)}", style = MaterialTheme.typography.titleMedium)
                    Text(text = pickup.typeName, style = MaterialTheme.typography.bodyMedium)
                    if (pickup.requiresPutOut) {
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = if (isDark) Color.White.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.6f),
                            modifier = Modifier.padding(top = 4.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.put_out_yes),
                                style = MaterialTheme.typography.labelMedium,
                                color = onCardColor,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
                IconButton(onClick = { showDeleteConfirm = true }) {
                    Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.delete))
                }
            }
        }
    }

    if (showDeleteConfirm) {
        DeleteConfirmDialog(
            title = stringResource(R.string.delete_date_confirm_title),
            text = stringResource(R.string.delete_date_confirm_text),
            onConfirm = {
                showDeleteConfirm = false
                onDelete()
            },
            onDismiss = { showDeleteConfirm = false },
        )
    }
}
