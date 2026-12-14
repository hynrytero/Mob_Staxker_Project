package dev.rosewood.rosestacker.console.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.rosewood.rosestacker.console.engine.DamageMode
import dev.rosewood.rosestacker.console.engine.EntityCatalog
import dev.rosewood.rosestacker.console.engine.EntityMetadata
import dev.rosewood.rosestacker.console.engine.FluidType
import dev.rosewood.rosestacker.console.engine.RoseStackerConfig
import dev.rosewood.rosestacker.console.engine.StackEngine
import dev.rosewood.rosestacker.console.engine.StackedBlockRecord
import dev.rosewood.rosestacker.console.engine.StackedEntityRecord
import dev.rosewood.rosestacker.console.engine.StackedItemRecord
import dev.rosewood.rosestacker.console.engine.StackedSpawnerRecord
import dev.rosewood.rosestacker.console.engine.WorldEnvironment
import dev.rosewood.rosestacker.console.engine.WorldState
import kotlin.math.roundToInt

private enum class StackTab(val label: String) {
    ENTITIES("Entities"),
    SPAWNERS("Spawners"),
    BLOCKS("Blocks"),
    ITEMS("Items"),
}

@Composable
fun WorldSimulatorScreen(
    world: WorldState,
    config: RoseStackerConfig,
    entityMap: Map<String, EntityMetadata>,
    isRunning: Boolean,
    onToggleRunning: () -> Unit,
    onStepTicks: (Int) -> Unit,
    onRunMergePass: () -> Unit,
    onResetWorld: () -> Unit,
    onUpdateEnvironment: (WorldEnvironment) -> Unit,
    onDamageEntity: (String, DamageMode, String) -> Unit,
    onSplitEntity: (String) -> Unit,
    onToggleEntityFlag: (String, String) -> Unit,
    onRemoveEntity: (String) -> Unit,
    onUpdateSpawnerSize: (String, Int) -> Unit,
    onToggleSpawnerPlaced: (String) -> Unit,
    onRemoveSpawner: (String) -> Unit,
    onUpdateBlockSize: (String, Int) -> Unit,
    onRemoveBlock: (String) -> Unit,
    onRemoveItem: (String) -> Unit,
    onOpenAddDialog: (AddStackKind) -> Unit,
) {
    var activeTab by remember { mutableStateOf(StackTab.ENTITIES) }
    var envExpanded by remember { mutableStateOf(false) }
    var selectedEntityId by remember { mutableStateOf(world.entities.firstOrNull()?.id) }
    var compareEntityId by remember { mutableStateOf(world.entities.getOrNull(1)?.id) }
    var selectedSpawnerId by remember { mutableStateOf(world.spawners.firstOrNull()?.id) }
    var damageCause by remember { mutableStateOf("ENTITY_ATTACK") }

    val stats = remember(world) { StackEngine.computeWorldStats(world) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // 2x2 Stats summary grid
        item(key = "stats") {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                color = SlateSurface,
                border = BorderStroke(1.dp, SlateBorder),
            ) {
                Column {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        MetricCell(
                            label = "Entity Stacks",
                            primary = stats.entityStacks.toString(),
                            secondary = "${stats.totalEntities} mobs",
                            modifier = Modifier.weight(1f),
                        )
                        MetricCell(
                            label = "Spawner Stacks",
                            primary = stats.spawnerStacks.toString(),
                            secondary = "${stats.totalSpawners} spawners",
                            modifier = Modifier.weight(1f),
                        )
                    }
                    HorizontalDivider(color = SlateBorder)
                    Row(modifier = Modifier.fillMaxWidth()) {
                        MetricCell(
                            label = "Items & Blocks",
                            primary = (stats.itemStacks + stats.blockStacks).toString(),
                            secondary = "${stats.totalItems + stats.totalBlocks} total",
                            modifier = Modifier.weight(1f),
                        )
                        MetricCell(
                            label = "Load Reduction",
                            primary = "${stats.reductionPercent}%",
                            secondary = "Tick ${world.ticks}",
                            highlightEmerald = true,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }

        // Simulation toolbar
        item(key = "controls") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = onToggleRunning,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isRunning) SlateInk else RosePrimary,
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                ) {
                    Icon(
                        imageVector = if (isRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.padding(end = 4.dp),
                    )
                    Text(if (isRunning) "Pause" else "Run Loop")
                }

                OutlinedButton(
                    onClick = { onStepTicks(20) },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    Icon(Icons.Default.FastForward, contentDescription = null, modifier = Modifier.padding(end = 4.dp))
                    Text("+20t")
                }

                OutlinedButton(
                    onClick = { onStepTicks(140) },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    Text("+140t")
                }

                OutlinedButton(
                    onClick = onRunMergePass,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    Icon(Icons.Default.Layers, contentDescription = null, modifier = Modifier.padding(end = 4.dp))
                    Text("Merge")
                }

                TextButton(onClick = onResetWorld) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.padding(end = 4.dp))
                    Text("Reset")
                }
            }
        }

        // Collapsible Environment Bar (for Spawner Condition Diagnostics)
        item(key = "environment") {
            EnvironmentCard(
                env = world.environment,
                expanded = envExpanded,
                onToggleExpanded = { envExpanded = !envExpanded },
                onUpdate = onUpdateEnvironment,
            )
        }

        // Stack type segmented tabs
        item(key = "tabs") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                val counts = mapOf(
                    StackTab.ENTITIES to world.entities.size,
                    StackTab.SPAWNERS to world.spawners.size,
                    StackTab.BLOCKS to world.blocks.size,
                    StackTab.ITEMS to world.items.size,
                )
                StackTab.entries.forEach { tab ->
                    val selected = tab == activeTab
                    Surface(
                        onClick = { activeTab = tab },
                        modifier = Modifier.weight(1f),
                        shape = MaterialTheme.shapes.small,
                        color = if (selected) SlateInk else SlateSurface,
                        border = BorderStroke(1.dp, if (selected) SlateInk else SlateBorder),
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "${tab.label} (${counts[tab] ?: 0})",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (selected) SlateSurface else SlateInk,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }

        // Active Tab Content
        when (activeTab) {
            StackTab.ENTITIES -> {
                if (world.entities.isEmpty()) {
                    item(key = "empty-entities") {
                        EmptyStackNotice(
                            title = "No loaded entity stacks",
                            subtitle = "Spawn a mob stack or advance ticks on an active spawner.",
                            actionLabel = "Spawn Entity Stack",
                            onAction = { onOpenAddDialog(AddStackKind.ENTITY) },
                        )
                    }
                } else {
                    items(world.entities, key = { it.id }) { entity ->
                        val isSelected = (selectedEntityId ?: world.entities.first().id) == entity.id
                        EntityStackCard(
                            entity = entity,
                            allEntities = world.entities,
                            config = config,
                            isSelected = isSelected,
                            compareEntityId = compareEntityId,
                            damageCause = damageCause,
                            onSelect = { selectedEntityId = entity.id },
                            onSelectCompare = { compareEntityId = it },
                            onChangeDamageCause = { damageCause = it },
                            onDamage = { mode -> onDamageEntity(entity.id, mode, damageCause) },
                            onSplit = { onSplitEntity(entity.id) },
                            onToggleFlag = { flag -> onToggleEntityFlag(entity.id, flag) },
                            onRemove = { onRemoveEntity(entity.id) },
                        )
                    }
                }
            }

            StackTab.SPAWNERS -> {
                if (world.spawners.isEmpty()) {
                    item(key = "empty-spawners") {
                        EmptyStackNotice(
                            title = "No loaded spawner stacks",
                            subtitle = "Place a stacked spawner to inspect live spawn condition tags.",
                            actionLabel = "Place Spawner Stack",
                            onAction = { onOpenAddDialog(AddStackKind.SPAWNER) },
                        )
                    }
                } else {
                    items(world.spawners, key = { it.id }) { spawner ->
                        val isSelected = (selectedSpawnerId ?: world.spawners.first().id) == spawner.id
                        val nearbyCount = world.entities.count { it.entityType == spawner.entityType }
                        val evaluations = StackEngine.evaluateSpawnConditions(
                            spawner.entityType,
                            entityMap,
                            world.environment,
                            spawner.placedByPlayer,
                            nearbyCount,
                            config,
                        )
                        SpawnerStackCard(
                            spawner = spawner,
                            config = config,
                            env = world.environment,
                            evaluations = evaluations,
                            isSelected = isSelected,
                            onSelect = { selectedSpawnerId = spawner.id },
                            onUpdateSize = { delta -> onUpdateSpawnerSize(spawner.id, delta) },
                            onTogglePlaced = { onToggleSpawnerPlaced(spawner.id) },
                            onRemove = { onRemoveSpawner(spawner.id) },
                        )
                    }
                }
            }

            StackTab.BLOCKS -> {
                if (world.blocks.isEmpty()) {
                    item(key = "empty-blocks") {
                        EmptyStackNotice(
                            title = "No stacked blocks",
                            subtitle = "Place a Diamond Block or Beacon stack to manage block stacking.",
                            actionLabel = "Place Block Stack",
                            onAction = { onOpenAddDialog(AddStackKind.BLOCK) },
                        )
                    }
                } else {
                    items(world.blocks, key = { it.id }) { block ->
                        BlockStackCard(
                            block = block,
                            config = config,
                            onUpdateSize = { delta -> onUpdateBlockSize(block.id, delta) },
                            onRemove = { onRemoveBlock(block.id) },
                        )
                    }
                }
            }

            StackTab.ITEMS -> {
                if (world.items.isEmpty()) {
                    item(key = "empty-items") {
                        EmptyStackNotice(
                            title = "No stacked ground items",
                            subtitle = "Kill a mob stack or drop an item to inspect ground item stacking.",
                            actionLabel = "Drop Item Stack",
                            onAction = { onOpenAddDialog(AddStackKind.ITEM) },
                        )
                    }
                } else {
                    items(world.items, key = { it.id }) { item ->
                        ItemStackCard(
                            item = item,
                            config = config,
                            onRemove = { onRemoveItem(item.id) },
                        )
                    }
                }
            }
        }

        // Recent Event Log
        item(key = "event-log") {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                color = SlateSurface,
                border = BorderStroke(1.dp, SlateBorder),
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "Recent Stacking Events",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = SlateInk,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    world.eventLog.take(6).forEachIndexed { idx, entry ->
                        if (idx > 0) HorizontalDivider(color = SlateSurfaceAlt, modifier = Modifier.padding(vertical = 6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "t+${entry.tick}",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                                color = SlateSubtle,
                            )
                            Text(
                                text = entry.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = SlateInk,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricCell(
    label: String,
    primary: String,
    secondary: String,
    highlightEmerald: Boolean = false,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.padding(14.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = SlateMuted,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = primary,
                style = MaterialTheme.typography.titleLarge,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                color = if (highlightEmerald) EmeraldText else SlateInk,
            )
            Text(
                text = secondary,
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
                color = SlateMuted,
                modifier = Modifier.padding(bottom = 3.dp),
            )
        }
    }
}

@Composable
private fun EnvironmentCard(
    env: WorldEnvironment,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    onUpdate: (WorldEnvironment) -> Unit,
) {
    var blockMenuOpen by remember { mutableStateOf(false) }
    var fluidMenuOpen by remember { mutableStateOf(false) }
    var biomeMenuOpen by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = SlateSurface,
        border = BorderStroke(1.dp, SlateBorder),
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "World Environment",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = SlateInk,
                    )
                    Text(
                        text = "Light ${env.lightLevel} · Y=${env.yAxis} · ${EntityCatalog.formatEnumLabel(env.groundBlock)} · ${env.fluid.label}",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        color = SlateMuted,
                    )
                }
                IconButton(onClick = onToggleExpanded) {
                    Icon(
                        imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = if (expanded) "Collapse environment" else "Expand environment",
                    )
                }
            }

            if (expanded) {
                HorizontalDivider(color = SlateBorder, modifier = Modifier.padding(vertical = 8.dp))

                Text(
                    text = "Light Level: ${env.lightLevel} (Darkness < 8, Lightness >= 8)",
                    style = MaterialTheme.typography.labelSmall,
                    color = SlateMuted,
                )
                Slider(
                    value = env.lightLevel.toFloat(),
                    onValueChange = { onUpdate(env.copy(lightLevel = it.roundToInt())) },
                    valueRange = 0f..15f,
                    steps = 14,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Y-Axis: ${env.yAxis} (Sea 63)",
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                        color = SlateInk,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(
                            onClick = { onUpdate(env.copy(yAxis = (env.yAxis - 16).coerceAtLeast(-64))) },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        ) { Text("-16") }
                        OutlinedButton(
                            onClick = { onUpdate(env.copy(yAxis = (env.yAxis + 16).coerceAtMost(320))) },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        ) { Text("+16") }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        OutlinedButton(
                            onClick = { blockMenuOpen = true },
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                        ) {
                            Text(EntityCatalog.formatEnumLabel(env.groundBlock), maxLines = 1)
                        }
                        DropdownMenu(expanded = blockMenuOpen, onDismissRequest = { blockMenuOpen = false }) {
                            EntityCatalog.GROUND_BLOCKS.forEach { blk ->
                                DropdownMenuItem(
                                    text = { Text(EntityCatalog.formatEnumLabel(blk)) },
                                    onClick = {
                                        onUpdate(env.copy(groundBlock = blk))
                                        blockMenuOpen = false
                                    },
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f)) {
                        OutlinedButton(
                            onClick = { fluidMenuOpen = true },
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                        ) {
                            Text(env.fluid.label, maxLines = 1)
                        }
                        DropdownMenu(expanded = fluidMenuOpen, onDismissRequest = { fluidMenuOpen = false }) {
                            FluidType.entries.forEach { fl ->
                                DropdownMenuItem(
                                    text = { Text(fl.label) },
                                    onClick = {
                                        onUpdate(env.copy(fluid = fl))
                                        fluidMenuOpen = false
                                    },
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f)) {
                        OutlinedButton(
                            onClick = { biomeMenuOpen = true },
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                        ) {
                            Text(EntityCatalog.formatEnumLabel(env.biome), maxLines = 1)
                        }
                        DropdownMenu(expanded = biomeMenuOpen, onDismissRequest = { biomeMenuOpen = false }) {
                            EntityCatalog.BIOMES.forEach { biome ->
                                DropdownMenuItem(
                                    text = { Text(EntityCatalog.formatEnumLabel(biome)) },
                                    onClick = {
                                        onUpdate(env.copy(biome = biome))
                                        biomeMenuOpen = false
                                    },
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Player in Activation Range", style = MaterialTheme.typography.bodySmall, color = SlateInk)
                    Switch(
                        checked = env.playerNearby,
                        onCheckedChange = { onUpdate(env.copy(playerNearby = it)) },
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Redstone Powered", style = MaterialTheme.typography.bodySmall, color = SlateInk)
                    Switch(
                        checked = env.redstonePowered,
                        onCheckedChange = { onUpdate(env.copy(redstonePowered = it)) },
                    )
                }
            }
        }
    }
}

@Composable
private fun EntityStackCard(
    entity: StackedEntityRecord,
    allEntities: List<StackedEntityRecord>,
    config: RoseStackerConfig,
    isSelected: Boolean,
    compareEntityId: String?,
    damageCause: String,
    onSelect: () -> Unit,
    onSelectCompare: (String) -> Unit,
    onChangeDamageCause: (String) -> Unit,
    onDamage: (DamageMode) -> Unit,
    onSplit: () -> Unit,
    onToggleFlag: (String) -> Unit,
    onRemove: () -> Unit,
) {
    val chunk = StackEngine.getChunkCoords(entity.coords)
    val multikillPreview = StackEngine.computeMultikillAmount(entity.size, config.entityMultikillAmount, 0.5)
    var causeMenuOpen by remember { mutableStateOf(false) }
    var compareMenuOpen by remember { mutableStateOf(false) }

    val otherEntities = allEntities.filter { it.id != entity.id }
    val compareTarget = otherEntities.find { it.id == compareEntityId } ?: otherEntities.firstOrNull()
    val comparison = compareTarget?.let { StackEngine.compareEntityStacks(entity, it, config) }

    Surface(
        onClick = onSelect,
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = SlateSurface,
        border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, if (isSelected) RosePrimary else SlateBorder),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = StackEngine.formatDisplayTag(
                            config.entityDisplayTemplate,
                            mapOf(
                                "amount" to entity.size.toString(),
                                "name" to EntityCatalog.formatEnumLabel(entity.entityType),
                            ),
                        ),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = SlateInk,
                    )
                    Text(
                        text = "${entity.id} · (${entity.coords.x}, ${entity.coords.y}, ${entity.coords.z}) · Chunk ${chunk.first},${chunk.second}",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        color = SlateMuted,
                    )
                }
                Text(
                    text = "${entity.size}/${config.entityMaxStackSize}",
                    style = MaterialTheme.typography.labelMedium,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.SemiBold,
                    color = SlateInk,
                )
            }

            if (isSelected) {
                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = SlateBorder)
                Spacer(modifier = Modifier.height(10.dp))

                // Damage cause & Combat Actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Death & Multikill", style = MaterialTheme.typography.labelLarge, color = SlateInk)
                    Box {
                        TextButton(onClick = { causeMenuOpen = true }) {
                            Text("Cause: $damageCause", fontFamily = FontFamily.Monospace)
                        }
                        DropdownMenu(expanded = causeMenuOpen, onDismissRequest = { causeMenuOpen = false }) {
                            EntityCatalog.DAMAGE_CAUSES.forEach { cause ->
                                DropdownMenuItem(
                                    text = { Text(cause, fontFamily = FontFamily.Monospace) },
                                    onClick = {
                                        onChangeDamageCause(cause)
                                        causeMenuOpen = false
                                    },
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = { onDamage(DamageMode.SINGLE) },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    ) {
                        Text("Kill 1")
                    }
                    Button(
                        onClick = { onDamage(DamageMode.MULTIKILL) },
                        enabled = config.entityMultikillEnabled,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        Text("Multikill (~$multikillPreview)")
                    }
                    OutlinedButton(
                        onClick = { onDamage(DamageMode.ENTIRE) },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    ) {
                        Text("Kill All")
                    }
                    OutlinedButton(
                        onClick = onSplit,
                        enabled = entity.size > 1,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    ) {
                        Icon(Icons.Default.ContentCut, contentDescription = null, modifier = Modifier.padding(end = 4.dp))
                        Text("Split 1")
                    }
                    IconButton(onClick = onRemove) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = "Remove stack", tint = CrimsonText)
                    }
                }

                // Flags
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = entity.stackable, onCheckedChange = { onToggleFlag("stackable") })
                        Text("Stackable", style = MaterialTheme.typography.labelSmall)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = entity.hasAi, onCheckedChange = { onToggleFlag("hasAi") })
                        Text("AI", style = MaterialTheme.typography.labelSmall)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = entity.hasCustomEquipment, onCheckedChange = { onToggleFlag("equipment") })
                        Text("Equipped", style = MaterialTheme.typography.labelSmall)
                    }
                }

                // Stack Tool Comparator
                if (compareTarget != null && comparison != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    HorizontalDivider(color = SlateBorder)
                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Default.CompareArrows, contentDescription = null, tint = SlateMuted)
                            Text("Stack Tool", style = MaterialTheme.typography.labelLarge, color = SlateInk)
                        }
                        Box {
                            TextButton(onClick = { compareMenuOpen = true }) {
                                Text(
                                    text = "vs ${compareTarget.id} (${EntityCatalog.formatEnumLabel(compareTarget.entityType)})",
                                    maxLines = 1,
                                )
                            }
                            DropdownMenu(expanded = compareMenuOpen, onDismissRequest = { compareMenuOpen = false }) {
                                otherEntities.forEach { other ->
                                    DropdownMenuItem(
                                        text = { Text("${other.id} — ${other.size}x ${EntityCatalog.formatEnumLabel(other.entityType)}") },
                                        onClick = {
                                            onSelectCompare(other.id)
                                            compareMenuOpen = false
                                        },
                                    )
                                }
                            }
                        }
                    }

                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.small,
                        color = if (comparison.canStack) EmeraldSurface else CrimsonSurface,
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = if (comparison.canStack) "Compatible" else "Blocked (${comparison.reasonCode.name})",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (comparison.canStack) EmeraldText else CrimsonText,
                            )
                            Text(
                                text = comparison.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = SlateInk,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SpawnerStackCard(
    spawner: StackedSpawnerRecord,
    config: RoseStackerConfig,
    env: WorldEnvironment,
    evaluations: List<dev.rosewood.rosestacker.console.engine.ConditionEvaluation>,
    isSelected: Boolean,
    onSelect: () -> Unit,
    onUpdateSize: (Int) -> Unit,
    onTogglePlaced: () -> Unit,
    onRemove: () -> Unit,
) {
    val failedCount = evaluations.count { !it.passed }
    val poweredBlocked = config.spawnerDeactivateWhenPowered && env.redstonePowered
    val active = failedCount == 0 && !poweredBlocked && env.playerNearby

    Surface(
        onClick = onSelect,
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = SlateSurface,
        border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, if (isSelected) RosePrimary else SlateBorder),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${spawner.size}x ${EntityCatalog.formatEnumLabel(spawner.entityType)} Spawner",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = SlateInk,
                    )
                    Text(
                        text = "Next: ${spawner.ticksUntilSpawn}t (${StackEngine.formatTicksAsTime(spawner.ticksUntilSpawn)}) · Total: ${spawner.totalSpawned}",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        color = SlateMuted,
                    )
                }
                Text(
                    text = when {
                        active -> "Ready"
                        poweredBlocked -> "Redstone Off"
                        !env.playerNearby -> "No Player"
                        else -> "$failedCount Failed"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = when {
                        active -> EmeraldText
                        poweredBlocked || !env.playerNearby -> AmberText
                        else -> CrimsonText
                    },
                )
            }

            if (isSelected) {
                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = SlateBorder)
                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedButton(onClick = { onUpdateSize(1) }, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)) {
                        Text("+1")
                    }
                    OutlinedButton(onClick = { onUpdateSize(4) }, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)) {
                        Text("+4")
                    }
                    OutlinedButton(
                        onClick = { onUpdateSize(-1) },
                        enabled = spawner.size > 1,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    ) {
                        Text("-1")
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    Checkbox(checked = spawner.placedByPlayer, onCheckedChange = { onTogglePlaced() })
                    Text("Player", style = MaterialTheme.typography.labelSmall)
                    IconButton(onClick = onRemove) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = "Remove spawner", tint = CrimsonText)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Spawn Condition Diagnostics",
                    style = MaterialTheme.typography.labelLarge,
                    color = SlateInk,
                )
                Spacer(modifier = Modifier.height(6.dp))

                evaluations.forEach { ev ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(ev.label, style = MaterialTheme.typography.bodySmall, color = SlateInk)
                            if (!ev.passed) {
                                Text(ev.failureMessage, style = MaterialTheme.typography.labelSmall, color = CrimsonText)
                            }
                        }
                        Text(
                            text = if (ev.passed) "Pass" else "Fail",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (ev.passed) EmeraldText else CrimsonText,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BlockStackCard(
    block: StackedBlockRecord,
    config: RoseStackerConfig,
    onUpdateSize: (Int) -> Unit,
    onRemove: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = SlateSurface,
        border = BorderStroke(1.dp, SlateBorder),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "${block.size}x ${EntityCatalog.formatEnumLabel(block.material)}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = SlateInk,
                    )
                    Text(
                        text = "${block.id} · (${block.coords.x}, ${block.coords.y}, ${block.coords.z}) · Max ${config.blockMaxStackSize}",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        color = SlateMuted,
                    )
                }
                IconButton(onClick = onRemove) {
                    Icon(Icons.Default.DeleteOutline, contentDescription = "Destroy block stack", tint = CrimsonText)
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { onUpdateSize(1) }, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)) {
                    Text("+1")
                }
                OutlinedButton(onClick = { onUpdateSize(64) }, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)) {
                    Text("+64")
                }
                OutlinedButton(
                    onClick = { onUpdateSize(-1) },
                    enabled = block.size > 1,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                ) {
                    Text("-1")
                }
            }
        }
    }
}

@Composable
private fun ItemStackCard(
    item: StackedItemRecord,
    config: RoseStackerConfig,
    onRemove: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = SlateSurface,
        border = BorderStroke(1.dp, SlateBorder),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${item.size}x ${EntityCatalog.formatEnumLabel(item.material)}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = SlateInk,
                )
                Text(
                    text = "Despawn: ${StackEngine.formatTicksAsTime(item.despawnTicksRemaining)} · Max ${config.itemMaxStackSize}",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    color = SlateMuted,
                )
            }
            IconButton(onClick = onRemove) {
                Icon(Icons.Default.DeleteOutline, contentDescription = "Clear item stack", tint = CrimsonText)
            }
        }
    }
}

@Composable
private fun EmptyStackNotice(
    title: String,
    subtitle: String,
    actionLabel: String,
    onAction: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = SlateSurface,
        border = BorderStroke(1.dp, SlateBorder),
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = SlateInk)
            Spacer(modifier = Modifier.height(4.dp))
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = SlateMuted)
            Spacer(modifier = Modifier.height(12.dp))
            Button(onClick = onAction) { Text(actionLabel) }
        }
    }
}
