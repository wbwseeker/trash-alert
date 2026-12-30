package app.trashalert.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.trashalert.R
import app.trashalert.data.PickupType

@Composable
fun ManageTypesScreen(
    viewModel: PickupViewModel,
    onAddType: () -> Unit,
    onEditType: (String) -> Unit,
) {
    val types by viewModel.types.collectAsState()
    var blockedDeleteMessage by remember { mutableStateOf(false) }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            FloatingActionButton(onClick = onAddType) {
                Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.add_type))
            }
        },
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            if (types.isEmpty()) {
                Text(
                    text = stringResource(R.string.types_empty),
                    modifier = Modifier.padding(24.dp).align(Alignment.Center),
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(types, key = { it.id }) { type ->
                        TypeRow(
                            type = type,
                            onClick = { onEditType(type.id) },
                            onDelete = {
                                viewModel.deleteType(type) { blockedDeleteMessage = true }
                            },
                        )
                    }
                }
            }
        }
    }

    if (blockedDeleteMessage) {
        AlertDialog(
            onDismissRequest = { blockedDeleteMessage = false },
            confirmButton = {
                TextButton(onClick = { blockedDeleteMessage = false }) { Text(stringResource(R.string.ok)) }
            },
            text = { Text(stringResource(R.string.delete_type_in_use)) },
        )
    }
}

@Composable
private fun TypeRow(type: PickupType, onClick: () -> Unit, onDelete: () -> Unit) {
    var showDeleteConfirm by remember { mutableStateOf(false) }

    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ColorDot(colorArgb = type.color, modifier = Modifier.padding(end = 12.dp))
                Column {
                    Text(text = type.name, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = stringResource(
                            if (type.requiresPutOut) R.string.put_out_yes else R.string.put_out_no,
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
            IconButton(onClick = { showDeleteConfirm = true }) {
                Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.delete))
            }
        }
    }

    if (showDeleteConfirm) {
        DeleteConfirmDialog(
            title = stringResource(R.string.delete_type_confirm_title),
            text = stringResource(R.string.delete_type_confirm_text),
            onConfirm = {
                showDeleteConfirm = false
                onDelete()
            },
            onDismiss = { showDeleteConfirm = false },
        )
    }
}
