package dev.rosewood.rosestacker.console

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.rosewood.rosestacker.console.engine.EntityCatalog
import dev.rosewood.rosestacker.console.engine.EntityMetadata
import dev.rosewood.rosestacker.console.engine.LogCategory
import dev.rosewood.rosestacker.console.engine.RoseStackerConfig
import dev.rosewood.rosestacker.console.engine.SimulationLogEntry
import dev.rosewood.rosestacker.console.engine.StackEngine
import dev.rosewood.rosestacker.console.engine.StackedBlockRecord
import dev.rosewood.rosestacker.console.engine.StackedEntityRecord
import dev.rosewood.rosestacker.console.engine.StackedItemRecord
import dev.rosewood.rosestacker.console.engine.StackedSpawnerRecord
import dev.rosewood.rosestacker.console.engine.WorldCoords
import dev.rosewood.rosestacker.console.ui.AddStackDialog
import dev.rosewood.rosestacker.console.ui.AddStackKind
import dev.rosewood.rosestacker.console.ui.AddStackRequest
import dev.rosewood.rosestacker.console.ui.CommandConsoleScreen
import dev.rosewood.rosestacker.console.ui.ConfigWorkbenchScreen
import dev.rosewood.rosestacker.console.ui.MobCatalogScreen
import dev.rosewood.rosestacker.console.ui.RoseStackerTheme
import dev.rosewood.rosestacker.console.ui.SlateCanvas
import dev.rosewood.rosestacker.console.ui.SlateInk
import dev.rosewood.rosestacker.console.ui.SlateSurface
import dev.rosewood.rosestacker.console.ui.WorldSimulatorScreen
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val rawJson = assets.open("entity_data.json").bufferedReader().use { it.readText() }
        val catalog = EntityCatalog.parseEntityDataJson(rawJson)

        setContent {
            RoseStackerTheme {
                RoseStackerApp(catalog = catalog)
            }
        }
    }
}

private enum class ConsoleTab(val label: String, val icon: ImageVector) {
    WORLD("World", Icons.Default.Layers),
    CATALOG("Catalog", Icons.Default.MenuBook),
    CONFIG("Config", Icons.Default.Tune),
    CONSOLE("Console", Icons.Default.Terminal),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RoseStackerApp(catalog: List<EntityMetadata>) {
    val entityMap = remember(catalog) { catalog.associateBy { it.id } }

    var activeTab by remember { mutableStateOf(ConsoleTab.WORLD) }
    var config by remember { mutableStateOf(RoseStackerConfig()) }
    var world by remember { mutableStateOf(StackEngine.createInitialWorldState()) }
    var isRunning by remember { mutableStateOf(false) }
    var addDialogOpen by remember { mutableStateOf(false) }
    var addDialogKind by remember { mutableStateOf(AddStackKind.ENTITY) }

    LaunchedEffect(isRunning, config) {
        while (isRunning) {
            delay(700L)
            world = StackEngine.advanceWorldTicks(world, config, entityMap, 20)
        }
    }

    fun handleCreateStack(req: AddStackRequest) {
        val coords = WorldCoords(req.x, req.y, req.z)
        world = when (req.kind) {
            AddStackKind.ENTITY -> {
                val created = StackedEntityRecord(
                    id = StackEngine.nextId("ent"),
                    entityType = req.typeId,
                    size = req.size,
                    coords = coords,
                    hasAi = !config.spawnerDisableMobAi,
                    fromSpawner = false,
                    customName = req.customName,
                )
                world.copy(
                    entities = listOf(created) + world.entities,
                    eventLog = (listOf(
                        SimulationLogEntry(
                            StackEngine.nextId("log"),
                            world.ticks,
                            LogCategory.SPAWN,
                            "Spawned ${req.size}x ${EntityCatalog.formatEnumLabel(req.typeId)}.",
                        )
                    ) + world.eventLog).take(60),
                )
            }
            AddStackKind.SPAWNER -> {
                val created = StackedSpawnerRecord(
                    id = StackEngine.nextId("spw"),
                    entityType = req.typeId,
                    size = req.size,
                    coords = coords,
                    placedByPlayer = req.placedByPlayer,
                    ticksUntilSpawn = config.spawnerSpawnDelayMinimum,
                )
                world.copy(
                    spawners = listOf(created) + world.spawners,
                    eventLog = (listOf(
                        SimulationLogEntry(
                            StackEngine.nextId("log"),
                            world.ticks,
                            LogCategory.SPAWN,
                            "Placed ${req.size}x ${EntityCatalog.formatEnumLabel(req.typeId)} Spawner.",
                        )
                    ) + world.eventLog).take(60),
                )
            }
            AddStackKind.BLOCK -> {
                val created = StackedBlockRecord(
                    id = StackEngine.nextId("blk"),
                    material = req.typeId,
                    size = req.size,
                    coords = coords,
                )
                world.copy(
                    blocks = listOf(created) + world.blocks,
                    eventLog = (listOf(
                        SimulationLogEntry(
                            StackEngine.nextId("log"),
                            world.ticks,
                            LogCategory.SPAWN,
                            "Placed ${req.size}x ${EntityCatalog.formatEnumLabel(req.typeId)} block stack.",
                        )
                    ) + world.eventLog).take(60),
                )
            }
            AddStackKind.ITEM -> {
                val created = StackedItemRecord(
                    id = StackEngine.nextId("itm"),
                    material = req.typeId,
                    size = req.size,
                    coords = coords,
                )
                world.copy(
                    items = listOf(created) + world.items,
                    eventLog = (listOf(
                        SimulationLogEntry(
                            StackEngine.nextId("log"),
                            world.ticks,
                            LogCategory.SPAWN,
                            "Dropped ${req.size}x ${EntityCatalog.formatEnumLabel(req.typeId)}.",
                        )
                    ) + world.eventLog).take(60),
                )
            }
        }
        activeTab = ConsoleTab.WORLD
    }

    Scaffold(
        containerColor = SlateCanvas,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "RoseStacker · ${activeTab.label}",
                        fontWeight = FontWeight.Bold,
                        color = SlateInk,
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SlateSurface),
                actions = {
                    Button(
                        onClick = {
                            addDialogKind = AddStackKind.ENTITY
                            addDialogOpen = true
                        },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.padding(end = 12.dp),
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.padding(end = 4.dp))
                        Text("Add Stack")
                    }
                },
            )
        },
        bottomBar = {
            NavigationBar(containerColor = SlateSurface) {
                ConsoleTab.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = activeTab == tab,
                        onClick = { activeTab = tab },
                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                        label = { Text(tab.label) },
                    )
                }
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            when (activeTab) {
                ConsoleTab.WORLD -> WorldSimulatorScreen(
                    world = world,
                    config = config,
                    entityMap = entityMap,
                    isRunning = isRunning,
                    onToggleRunning = { isRunning = !isRunning },
                    onStepTicks = { ticks ->
                        world = StackEngine.advanceWorldTicks(world, config, entityMap, ticks)
                    },
                    onRunMergePass = {
                        val (mEnt, entLogs) = StackEngine.mergeEntityStacksPass(world.entities, config, world.ticks)
                        val (mItm, itmLogs) = StackEngine.mergeItemStacksPass(world.items, config, world.ticks)
                        world = world.copy(
                            entities = mEnt,
                            items = mItm,
                            eventLog = (entLogs + itmLogs + world.eventLog).take(60),
                        )
                    },
                    onResetWorld = {
                        isRunning = false
                        world = StackEngine.createInitialWorldState()
                    },
                    onUpdateEnvironment = { env -> world = world.copy(environment = env) },
                    onDamageEntity = { id, mode, cause ->
                        world = StackEngine.damageEntityStack(world, config, id, mode, cause)
                    },
                    onSplitEntity = { id ->
                        world = StackEngine.splitEntityStack(world, id)
                    },
                    onToggleEntityFlag = { id, flag ->
                        world = world.copy(
                            entities = world.entities.map { ent ->
                                if (ent.id != id) ent
                                else when (flag) {
                                    "stackable" -> ent.copy(stackable = !ent.stackable)
                                    "hasAi" -> ent.copy(hasAi = !ent.hasAi)
                                    "equipment" -> ent.copy(hasCustomEquipment = !ent.hasCustomEquipment)
                                    else -> ent
                                }
                            }
                        )
                    },
                    onRemoveEntity = { id ->
                        world = world.copy(entities = world.entities.filterNot { it.id == id })
                    },
                    onUpdateSpawnerSize = { id, delta ->
                        world = world.copy(
                            spawners = world.spawners.map { spw ->
                                if (spw.id == id) {
                                    spw.copy(size = (spw.size + delta).coerceIn(1, config.spawnerMaxStackSize))
                                } else spw
                            }
                        )
                    },
                    onToggleSpawnerPlaced = { id ->
                        world = world.copy(
                            spawners = world.spawners.map { spw ->
                                if (spw.id == id) spw.copy(placedByPlayer = !spw.placedByPlayer) else spw
                            }
                        )
                    },
                    onRemoveSpawner = { id ->
                        world = world.copy(spawners = world.spawners.filterNot { it.id == id })
                    },
                    onUpdateBlockSize = { id, delta ->
                        world = world.copy(
                            blocks = world.blocks.map { blk ->
                                if (blk.id == id) {
                                    blk.copy(size = (blk.size + delta).coerceIn(1, config.blockMaxStackSize))
                                } else blk
                            }
                        )
                    },
                    onRemoveBlock = { id ->
                        world = world.copy(blocks = world.blocks.filterNot { it.id == id })
                    },
                    onRemoveItem = { id ->
                        world = world.copy(items = world.items.filterNot { it.id == id })
                    },
                    onOpenAddDialog = { kind ->
                        addDialogKind = kind
                        addDialogOpen = true
                    },
                )

                ConsoleTab.CATALOG -> MobCatalogScreen(
                    catalog = catalog,
                    onQuickPlaceSpawner = { entityType ->
                        handleCreateStack(
                            AddStackRequest(
                                kind = AddStackKind.SPAWNER,
                                typeId = entityType,
                                size = 4,
                                x = 4,
                                y = world.environment.yAxis,
                                z = 4,
                                customName = null,
                                placedByPlayer = true,
                            )
                        )
                    },
                    onQuickSpawnEntity = { entityType ->
                        handleCreateStack(
                            AddStackRequest(
                                kind = AddStackKind.ENTITY,
                                typeId = entityType,
                                size = 16,
                                x = 8,
                                y = world.environment.yAxis,
                                z = 8,
                                customName = null,
                                placedByPlayer = true,
                            )
                        )
                    },
                )

                ConsoleTab.CONFIG -> ConfigWorkbenchScreen(
                    config = config,
                    onUpdateConfig = { config = it },
                    onResetConfig = { config = RoseStackerConfig() },
                )

                ConsoleTab.CONSOLE -> CommandConsoleScreen(
                    history = world.commandHistory,
                    onExecuteCommand = { cmd ->
                        world = StackEngine.executeCommand(world, config, entityMap, cmd).first
                    },
                )
            }
        }
    }

    if (addDialogOpen) {
        AddStackDialog(
            initialKind = addDialogKind,
            catalog = catalog,
            config = config,
            onDismiss = { addDialogOpen = false },
            onConfirm = { req ->
                handleCreateStack(req)
                addDialogOpen = false
            },
        )
    }
}
