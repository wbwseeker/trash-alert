package app.trashalert.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.trashalert.R
import app.trashalert.data.PickupType
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditDateScreen(
    viewModel: PickupViewModel,
    dateId: String?,
    onDone: () -> Unit,
) {
    val types by viewModel.types.collectAsState()
    val allDates by viewModel.allDates.collectAsState()
    val existing = dateId?.let { id -> allDates.firstOrNull { it.dateId == id } }

    var selectedDate by remember(existing) { mutableStateOf(existing?.date ?: LocalDate.now()) }
    var selectedTypeId by remember(existing, types) {
        mutableStateOf(existing?.typeId ?: types.firstOrNull()?.id)
    }
    var showDatePicker by remember { mutableStateOf(false) }
    var typeMenuExpanded by remember { mutableStateOf(false) }
    var showDuplicateError by remember { mutableStateOf(false) }

    LaunchedEffect(types) {
        if (selectedTypeId == null) selectedTypeId = types.firstOrNull()?.id
    }

    Column(modifier = Modifier.padding(24.dp)) {
        Text(
            text = stringResource(if (dateId == null) R.string.add_date_title else R.string.edit_date_title),
            style = MaterialTheme.typography.headlineSmall,
        )

        Spacer(modifier = Modifier.padding(top = 16.dp))

        val formatter = DateTimeFormatter.ofPattern("d. MMMM yyyy", Locale.getDefault())
        OutlinedTextField(
            value = selectedDate.format(formatter),
            onValueChange = {},
            readOnly = true,
            label = { Text(stringResource(R.string.label_date)) },
            modifier = Modifier.fillMaxWidth(),
            trailingIcon = {
                TextButton(onClick = { showDatePicker = true }) { Text(stringResource(R.string.pick_date)) }
            },
        )

        Spacer(modifier = Modifier.padding(top = 16.dp))

        if (types.isEmpty()) {
            Text(text = stringResource(R.string.no_types_hint))
        } else {
            val selectedType = types.firstOrNull { it.id == selectedTypeId }
            ExposedDropdownMenuBox(expanded = typeMenuExpanded, onExpandedChange = { typeMenuExpanded = it }) {
                OutlinedTextField(
                    value = selectedType?.name ?: "",
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(stringResource(R.string.label_type)) },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = typeMenuExpanded) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
                )
                ExposedDropdownMenu(
                    expanded = typeMenuExpanded,
                    onDismissRequest = { typeMenuExpanded = false },
                ) {
                    types.forEach { type: PickupType ->
                        DropdownMenuItem(
                            text = { Text(type.name) },
                            onClick = {
                                selectedTypeId = type.id
                                typeMenuExpanded = false
                            },
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.padding(top = 24.dp))

        Row {
            TextButton(onClick = onDone) { Text(stringResource(R.string.cancel)) }
            Spacer(modifier = Modifier.padding(start = 8.dp))
            Button(
                enabled = selectedTypeId != null,
                onClick = {
                    val typeId = selectedTypeId ?: return@Button
                    val onResult: (Boolean) -> Unit = { success ->
                        if (success) onDone() else showDuplicateError = true
                    }
                    if (dateId == null) {
                        viewModel.addDate(typeId, selectedDate, onResult)
                    } else {
                        viewModel.updateDate(dateId, typeId, selectedDate, onResult)
                    }
                },
            ) { Text(stringResource(R.string.save)) }
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = selectedDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        selectedDate = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                    }
                    showDatePicker = false
                }) { Text(stringResource(R.string.save)) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text(stringResource(R.string.cancel)) }
            },
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showDuplicateError) {
        AlertDialog(
            onDismissRequest = { showDuplicateError = false },
            text = { Text(stringResource(R.string.date_already_exists)) },
            confirmButton = {
                TextButton(onClick = { showDuplicateError = false }) { Text(stringResource(R.string.ok)) }
            },
        )
    }
}
