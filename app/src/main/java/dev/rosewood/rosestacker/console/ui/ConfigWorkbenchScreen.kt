package dev.rosewood.rosestacker.console.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import dev.rosewood.rosestacker.console.engine.EntityDataStorageType
import dev.rosewood.rosestacker.console.engine.RoseStackerConfig
import dev.rosewood.rosestacker.console.engine.StackEngine

@Composable
fun ConfigWorkbenchScreen(
    config: RoseStackerConfig,
    onUpdateConfig: (RoseStackerConfig) -> Unit,
    onResetConfig: () -> Unit,
) {
    val clipboard = LocalClipboardManager.current
    var copiedBanner by remember { mutableStateOf(false) }
    val yamlPreview = remember(config) { StackEngine.generateConfigYaml(config) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Entity & Multikill settings
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
            color = SlateSurface,
            border = BorderStroke(1.dp, SlateBorder),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Entity & Multikill Settings",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = SlateInk,
                    )
                    TextButton(onClick = onResetConfig) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.padding(end = 4.dp))
                        Text("Reset")
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = config.entityMaxStackSize.toString(),
                        onValueChange = { v ->
                            v.toIntOrNull()?.let { num ->
                                if (num >= 2) onUpdateConfig(config.copy(entityMaxStackSize = num))
                            }
                        },
                        label = { Text("Max Entity Stack") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = config.entityMergeRadius.toString(),
                        onValueChange = { v ->
                            v.toIntOrNull()?.let { num ->
                                if (num >= 1) onUpdateConfig(config.copy(entityMergeRadius = num))
                            }
                        },
                        label = { Text("Merge Radius") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = config.entityMultikillAmount,
                        onValueChange = { onUpdateConfig(config.copy(entityMultikillAmount = it)) },
                        label = { Text("Multikill Rule") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = config.stackFrequency.toString(),
                        onValueChange = { v ->
                            v.toIntOrNull()?.let { num ->
                                if (num >= 1) onUpdateConfig(config.copy(stackFrequency = num))
                            }
                        },
                        label = { Text("Stack Ticks") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                    )
                }

                // Storage Type selector
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Storage Mode:",
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateMuted,
                    )
                    EntityDataStorageType.entries.forEach { storage ->
                        val active = config.entityDataStorageType == storage
                        Surface(
                            onClick = { onUpdateConfig(config.copy(entityDataStorageType = storage)) },
                            shape = MaterialTheme.shapes.small,
                            color = if (active) RosePrimaryContainer else SlateSurfaceAlt,
                            border = BorderStroke(1.dp, if (active) RosePrimary else SlateBorder),
                        ) {
                            Text(
                                text = storage.name,
                                style = MaterialTheme.typography.labelMedium,
                                fontFamily = FontFamily.Monospace,
                                color = if (active) RoseOnPrimaryContainer else SlateInk,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            )
                        }
                    }
                }

                HorizontalDivider(color = SlateBorder)

                ConfigToggleRow(
                    label = "Enable Multikill",
                    checked = config.entityMultikillEnabled,
                    onCheckedChange = { onUpdateConfig(config.copy(entityMultikillEnabled = it)) },
                )
                ConfigToggleRow(
                    label = "Merge Entire Chunk",
                    checked = config.entityMergeEntireChunk,
                    onCheckedChange = { onUpdateConfig(config.copy(entityMergeEntireChunk = it)) },
                )
                ConfigToggleRow(
                    label = "Block Stacking Equipped Mobs",
                    checked = config.entityDontStackIfHasEquipment,
                    onCheckedChange = { onUpdateConfig(config.copy(entityDontStackIfHasEquipment = it)) },
                )
                ConfigToggleRow(
                    label = "Block Stacking Custom-Named Mobs",
                    checked = config.entityDontStackCustomNamed,
                    onCheckedChange = { onUpdateConfig(config.copy(entityDontStackCustomNamed = it)) },
                )
                ConfigToggleRow(
                    label = "Only Stack Spawner Mobs",
                    checked = config.entityOnlyStackFromSpawners,
                    onCheckedChange = { onUpdateConfig(config.copy(entityOnlyStackFromSpawners = it)) },
                )
            }
        }

        // Spawner, Item & Block Settings
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
            color = SlateSurface,
            border = BorderStroke(1.dp, SlateBorder),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "Spawner, Item & Block Settings",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = SlateInk,
                )

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = config.spawnerMaxStackSize.toString(),
                        onValueChange = { v ->
                            v.toIntOrNull()?.let { num ->
                                if (num >= 1) onUpdateConfig(config.copy(spawnerMaxStackSize = num))
                            }
                        },
                        label = { Text("Max Spawners") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = config.spawnerSpawnCountMultiplier.toString(),
                        onValueChange = { v ->
                            v.toIntOrNull()?.let { num ->
                                if (num >= 1) onUpdateConfig(config.copy(spawnerSpawnCountMultiplier = num))
                            }
                        },
                        label = { Text("Spawn Multiplier") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                    )
                }

                ConfigToggleRow(
                    label = "Spawn Directly Into Nearby Stacks",
                    checked = config.spawnerSpawnIntoNearbyStacks,
                    onCheckedChange = { onUpdateConfig(config.copy(spawnerSpawnIntoNearbyStacks = it)) },
                )
                ConfigToggleRow(
                    label = "Deactivate Spawners When Redstone Powered",
                    checked = config.spawnerDeactivateWhenPowered,
                    onCheckedChange = { onUpdateConfig(config.copy(spawnerDeactivateWhenPowered = it)) },
                )
                ConfigToggleRow(
                    label = "Only Spawn From Player-Placed Spawners",
                    checked = config.spawnerSpawnOnlyPlayerPlaced,
                    onCheckedChange = { onUpdateConfig(config.copy(spawnerSpawnOnlyPlayerPlaced = it)) },
                )
                ConfigToggleRow(
                    label = "Disable AI For Spawner Mobs",
                    checked = config.spawnerDisableMobAi,
                    onCheckedChange = { onUpdateConfig(config.copy(spawnerDisableMobAi = it)) },
                )
            }
        }

        // Live config.yml Preview
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
            color = SlateSurface,
            border = BorderStroke(1.dp, SlateBorder),
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "config.yml",
                        style = MaterialTheme.typography.titleSmall,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.SemiBold,
                        color = SlateInk,
                    )
                    OutlinedButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(yamlPreview))
                            copiedBanner = true
                        }
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.padding(end = 6.dp))
                        Text(if (copiedBanner) "Copied" else "Copy YAML")
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.small,
                    color = SlateSurfaceAlt,
                    border = BorderStroke(1.dp, SlateBorder),
                ) {
                    Text(
                        text = yamlPreview,
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                        color = SlateInk,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ConfigToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = SlateInk,
            modifier = Modifier.weight(1f).padding(end = 12.dp),
        )
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
