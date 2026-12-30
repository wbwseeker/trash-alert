package app.trashalert.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.trashalert.R
import app.trashalert.data.PickupType

@Composable
fun AddEditTypeScreen(
    viewModel: PickupViewModel,
    typeId: String?,
    onDone: () -> Unit,
) {
    val types by viewModel.types.collectAsState()
    val existing = typeId?.let { id -> types.firstOrNull { it.id == id } }

    var name by remember(existing) { mutableStateOf(existing?.name ?: "") }
    var requiresPutOut by remember(existing) { mutableStateOf(existing?.requiresPutOut ?: true) }
    var selectedColor by remember(existing) { mutableStateOf(existing?.color ?: defaultTypeColor) }

    Column(modifier = Modifier.padding(24.dp)) {
        Text(
            text = stringResource(if (typeId == null) R.string.add_type_title else R.string.edit_type_title),
            style = MaterialTheme.typography.headlineSmall,
        )

        Spacer(modifier = Modifier.padding(top = 16.dp))

        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text(stringResource(R.string.label_name)) },
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(modifier = Modifier.padding(top = 16.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = requiresPutOut, onCheckedChange = { requiresPutOut = it })
            Text(stringResource(R.string.label_requires_put_out))
        }

        Spacer(modifier = Modifier.padding(top = 16.dp))

        Text(text = stringResource(R.string.label_color), style = MaterialTheme.typography.labelLarge)
        Spacer(modifier = Modifier.padding(top = 8.dp))
        FlowRow {
            typeColorPalette.forEach { colorArgb ->
                ColorSwatch(
                    colorArgb = colorArgb,
                    selected = colorArgb == selectedColor,
                    onClick = { selectedColor = colorArgb },
                )
            }
        }

        Spacer(modifier = Modifier.padding(top = 24.dp))

        Row {
            TextButton(onClick = onDone) { Text(stringResource(R.string.cancel)) }
            Spacer(modifier = Modifier.padding(start = 8.dp))
            Button(
                enabled = name.isNotBlank(),
                onClick = {
                    if (typeId == null) {
                        viewModel.addType(name.trim(), requiresPutOut, selectedColor)
                    } else {
                        viewModel.updateType(
                            PickupType(id = typeId, name = name.trim(), requiresPutOut = requiresPutOut, color = selectedColor),
                        )
                    }
                    onDone()
                },
            ) { Text(stringResource(R.string.save)) }
        }
    }
}

@Composable
private fun ColorSwatch(colorArgb: Int, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .padding(6.dp)
            .size(40.dp)
            .clip(CircleShape)
            .background(Color(colorArgb))
            .border(
                width = if (selected) 3.dp else 0.dp,
                color = MaterialTheme.colorScheme.onSurface,
                shape = CircleShape,
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (selected) {
            Icon(Icons.Filled.Check, contentDescription = null, tint = Color.White)
        }
    }
}
