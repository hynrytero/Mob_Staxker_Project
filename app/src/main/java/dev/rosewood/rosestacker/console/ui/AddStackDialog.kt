package dev.rosewood.rosestacker.console.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import dev.rosewood.rosestacker.console.engine.EntityCatalog
import dev.rosewood.rosestacker.console.engine.EntityMetadata
import dev.rosewood.rosestacker.console.engine.RoseStackerConfig

enum class AddStackKind(val label: String) {
    ENTITY("Entity"),
    SPAWNER("Spawner"),
    BLOCK("Block"),
    ITEM("Item"),
}

data class AddStackRequest(
    val kind: AddStackKind,
    val typeId: String,
    val size: Int,
    val x: Int,
    val y: Int,
    val z: Int,
    val customName: String?,
    val placedByPlayer: Boolean,
)

@Composable
fun AddStackDialog(
    initialKind: AddStackKind,
    catalog: List<EntityMetadata>,
    config: RoseStackerConfig,
    onDismiss: () -> Unit,
    onConfirm: (AddStackRequest) -> Unit,
) {
    var kind by remember { mutableStateOf(initialKind) }
    var selectedEntity by remember { mutableStateOf("ZOMBIE") }
    var selectedBlock by remember { mutableStateOf(EntityCatalog.STACKABLE_BLOCKS.first()) }
    var selectedItem by remember { mutableStateOf(EntityCatalog.STACKABLE_ITEMS.first()) }
    var sizeText by remember {
        mutableStateOf(
            when (initialKind) {
                AddStackKind.SPAWNER -> "4"
                AddStackKind.BLOCK -> "32"
                AddStackKind.ITEM -> "64"
                AddStackKind.ENTITY -> "16"
            }
        )
    }
    var xText by remember { mutableStateOf("12") }
    var yText by remember { mutableStateOf("64") }
    var zText by remember { mutableStateOf("14") }
    var customName by remember { mutableStateOf("") }
    var placedByPlayer by remember { mutableStateOf(true) }
    var typeMenuOpen by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val maxLimit = when (kind) {
        AddStackKind.ENTITY -> config.entityMaxStackSize
        AddStackKind.SPAWNER -> config.spawnerMaxStackSize
        AddStackKind.BLOCK -> config.blockMaxStackSize
        AddStackKind.ITEM -> config.itemMaxStackSize
    }

    val activeTypeLabel = when (kind) {
        AddStackKind.BLOCK -> EntityCatalog.formatEnumLabel(selectedBlock)
        AddStackKind.ITEM -> EntityCatalog.formatEnumLabel(selectedItem)
        else -> EntityCatalog.formatEnumLabel(selectedEntity)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SlateSurface,
        title = {
            Text(
                text = "Add Stack to World",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = SlateInk,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    AddStackKind.entries.forEach { option ->
                        val selected = option == kind
                        Surface(
                            onClick = {
                                kind = option
                                errorMessage = null
                            },
                            modifier = Modifier.weight(1f),
                            shape = MaterialTheme.shapes.small,
                            color = if (selected) RosePrimaryContainer else SlateSurfaceAlt,
                            border = BorderStroke(
                                1.dp,
                                if (selected) RosePrimary else SlateBorder,
                            ),
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = option.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (selected) RoseOnPrimaryContainer else SlateInk,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }

                Box {
                    OutlinedButton(
                        onClick = { typeMenuOpen = true },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "Type: $activeTypeLabel",
                            maxLines = 1,
                        )
                    }
                    DropdownMenu(
                        expanded = typeMenuOpen,
                        onDismissRequest = { typeMenuOpen = false },
                    ) {
                        when (kind) {
                            AddStackKind.BLOCK -> EntityCatalog.STACKABLE_BLOCKS.forEach { blk ->
                                DropdownMenuItem(
                                    text = { Text(EntityCatalog.formatEnumLabel(blk)) },
                                    onClick = {
                                        selectedBlock = blk
                                        typeMenuOpen = false
                                    },
                                )
                            }
                            AddStackKind.ITEM -> EntityCatalog.STACKABLE_ITEMS.forEach { itm ->
                                DropdownMenuItem(
                                    text = { Text(EntityCatalog.formatEnumLabel(itm)) },
                                    onClick = {
                                        selectedItem = itm
                                        typeMenuOpen = false
                                    },
                                )
                            }
                            else -> catalog.take(40).forEach { mob ->
                                DropdownMenuItem(
                                    text = { Text(mob.displayName) },
                                    onClick = {
                                        selectedEntity = mob.id
                                        typeMenuOpen = false
                                    },
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = sizeText,
                    onValueChange = {
                        sizeText = it
                        errorMessage = null
                    },
                    label = { Text("Stack Size (max $maxLimit)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                    modifier = Modifier.fillMaxWidth(),
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = xText,
                        onValueChange = { xText = it },
                        label = { Text("X") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = yText,
                        onValueChange = { yText = it },
                        label = { Text("Y") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = zText,
                        onValueChange = { zText = it },
                        label = { Text("Z") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                    )
                }

                if (kind == AddStackKind.ENTITY) {
                    OutlinedTextField(
                        value = customName,
                        onValueChange = { customName = it },
                        label = { Text("Custom Name (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                if (kind == AddStackKind.SPAWNER) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = placedByPlayer,
                            onCheckedChange = { placedByPlayer = it },
                        )
                        Text(
                            text = "Placed by player",
                            style = MaterialTheme.typography.bodySmall,
                            color = SlateInk,
                        )
                    }
                }

                if (errorMessage != null) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = errorMessage!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = CrimsonText,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val parsedSize = sizeText.toIntOrNull()
                    if (parsedSize == null || parsedSize < 1) {
                        errorMessage = "Stack size must be at least 1."
                        return@Button
                    }
                    if (parsedSize > maxLimit) {
                        errorMessage = "Stack size exceeds configured max ($maxLimit)."
                        return@Button
                    }
                    val chosenType = when (kind) {
                        AddStackKind.BLOCK -> selectedBlock
                        AddStackKind.ITEM -> selectedItem
                        else -> selectedEntity
                    }
                    onConfirm(
                        AddStackRequest(
                            kind = kind,
                            typeId = chosenType,
                            size = parsedSize,
                            x = xText.toIntOrNull() ?: 0,
                            y = yText.toIntOrNull() ?: 64,
                            z = zText.toIntOrNull() ?: 0,
                            customName = customName.trim().ifEmpty { null },
                            placedByPlayer = placedByPlayer,
                        )
                    )
                },
            ) {
                Text("Create Stack")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}
