package dev.rosewood.rosestacker.console.engine

import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

object StackEngine {

    private val uidCounter = AtomicInteger(100)

    fun nextId(prefix: String): String = "$prefix-${uidCounter.incrementAndGet()}"

    fun createInitialWorldState(): WorldState = WorldState(
        ticks = 0,
        environment = WorldEnvironment(),
        entities = listOf(
            StackedEntityRecord("ent-1", "ZOMBIE", 42, WorldCoords(12, 64, 14), stackable = true, hasAi = true, fromSpawner = true),
            StackedEntityRecord("ent-2", "ZOMBIE", 14, WorldCoords(15, 64, 16), stackable = true, hasAi = true, fromSpawner = true),
            StackedEntityRecord("ent-3", "IRON_GOLEM", 28, WorldCoords(-8, 64, 10), stackable = true, hasAi = false, fromSpawner = true),
            StackedEntityRecord("ent-4", "BLAZE", 64, WorldCoords(24, 68, -6), stackable = true, hasAi = false, fromSpawner = true),
            StackedEntityRecord("ent-5", "COW", 18, WorldCoords(-16, 64, -12), stackable = true, hasAi = true, fromSpawner = false),
            StackedEntityRecord(
                "ent-6",
                "SKELETON",
                9,
                WorldCoords(10, 64, -14),
                stackable = true,
                hasAi = true,
                fromSpawner = true,
                customName = "Dungeon Archer",
                hasCustomEquipment = true,
            ),
        ),
        items = listOf(
            StackedItemRecord("itm-1", "ROTTEN_FLESH", 320, WorldCoords(13, 64, 15), 5400),
            StackedItemRecord("itm-2", "IRON_INGOT", 184, WorldCoords(-7, 64, 10), 5820),
            StackedItemRecord("itm-3", "BLAZE_ROD", 96, WorldCoords(24, 68, -5), 4950),
        ),
        blocks = listOf(
            StackedBlockRecord("blk-1", "DIAMOND_BLOCK", 64, WorldCoords(0, 64, 0)),
            StackedBlockRecord("blk-2", "BEACON", 16, WorldCoords(2, 64, 0)),
        ),
        spawners = listOf(
            StackedSpawnerRecord("spw-1", "ZOMBIE", 12, WorldCoords(12, 65, 14), placedByPlayer = true, ticksUntilSpawn = 120, totalSpawned = 480),
            StackedSpawnerRecord("spw-2", "BLAZE", 8, WorldCoords(24, 67, -6), placedByPlayer = true, ticksUntilSpawn = 260, totalSpawned = 292),
            StackedSpawnerRecord("spw-3", "COW", 4, WorldCoords(-16, 65, -12), placedByPlayer = true, ticksUntilSpawn = 180, totalSpawned = 84),
        ),
        eventLog = listOf(
            SimulationLogEntry(
                id = "log-1",
                tick = 0,
                category = LogCategory.SPAWN,
                message = "Initialized world with 6 entity stacks, 3 spawner stacks, 2 block stacks, and 3 item stacks.",
            )
        ),
        commandHistory = listOf(
            CommandEntry(
                id = "cmd-0",
                command = "/rs stats",
                ok = true,
                lines = listOf(
                    "Current Plugin Stats:",
                    "6 loaded entity stacks, totaling 175 entities.",
                    "3 loaded item stacks, totaling 600 items.",
                    "2 loaded block stacks, totaling 80 blocks.",
                    "3 loaded spawner stacks, totaling 24 spawners.",
                ),
            )
        ),
    )

    fun parseMultikillBound(raw: String): MultikillBound {
        val trimmed = raw.trim()
        val percentage = trimmed.endsWith("%")
        val numericStr = if (percentage) trimmed.dropLast(1) else trimmed
        val parsed = numericStr.toIntOrNull()
        return if (parsed == null || parsed < 1) {
            MultikillBound(1, false)
        } else {
            MultikillBound(parsed, percentage)
        }
    }

    fun resolveMultikillBound(bound: MultikillBound, stackSize: Int): Int {
        val raw = if (bound.percentage) {
            (stackSize * (bound.value / 100.0)).roundToInt()
        } else {
            bound.value
        }
        return max(1, raw)
    }

    fun computeMultikillAmount(
        stackSize: Int,
        expression: String,
        randomUnit: Double = 0.5,
    ): Int {
        if (stackSize <= 1) return 1
        val trimmed = expression.trim()
        val dashIdx = trimmed.indexOf('-')
        if (dashIdx == -1) {
            val bound = parseMultikillBound(trimmed)
            return min(stackSize, resolveMultikillBound(bound, stackSize))
        }
        val left = parseMultikillBound(trimmed.substring(0, dashIdx))
        val right = parseMultikillBound(trimmed.substring(dashIdx + 1))
        val minVal = resolveMultikillBound(left, stackSize)
        val maxVal = resolveMultikillBound(right, stackSize)
        val low = min(minVal, maxVal)
        val high = max(minVal, maxVal)
        val clamped = randomUnit.coerceIn(0.0, 1.0)
        val chosen = low + ((high - low) * clamped).roundToInt()
        return chosen.coerceIn(1, stackSize)
    }

    fun getChunkCoords(coords: WorldCoords): Pair<Int, Int> =
        Pair(floor(coords.x / 16.0).toInt(), floor(coords.z / 16.0).toInt())

    fun distance3D(a: WorldCoords, b: WorldCoords): Double {
        val dx = (a.x - b.x).toDouble()
        val dy = (a.y - b.y).toDouble()
        val dz = (a.z - b.z).toDouble()
        return sqrt(dx * dx + dy * dy + dz * dz)
    }

    fun compareEntityStacks(
        a: StackedEntityRecord,
        b: StackedEntityRecord,
        config: RoseStackerConfig,
    ): StackComparisonResult {
        if (a.id == b.id) {
            return StackComparisonResult(false, ComparisonReasonCode.SAME_STACK, "Cannot stack an entity with itself.")
        }
        if (a.entityType != b.entityType) {
            return StackComparisonResult(
                false,
                ComparisonReasonCode.DIFFERENT_TYPE,
                "Entity types differ (${EntityCatalog.formatEnumLabel(a.entityType)} vs ${EntityCatalog.formatEnumLabel(b.entityType)}).",
            )
        }
        if (!a.stackable || !b.stackable) {
            return StackComparisonResult(
                false,
                ComparisonReasonCode.UNSTACKABLE,
                "One or both entities are marked as unstackable.",
            )
        }
        if (config.entityOnlyStackFromSpawners && (!a.fromSpawner || !b.fromSpawner)) {
            return StackComparisonResult(
                false,
                ComparisonReasonCode.NOT_FROM_SPAWNER,
                "Only entities spawned from spawners are allowed to stack.",
            )
        }
        if (config.entityDontStackCustomNamed && (a.customName != null || b.customName != null)) {
            return StackComparisonResult(
                false,
                ComparisonReasonCode.CUSTOM_NAME_LOCKED,
                "Custom-named entities cannot stack under current config.",
            )
        }
        if (config.entityDontStackIfHasEquipment && (a.hasCustomEquipment || b.hasCustomEquipment)) {
            return StackComparisonResult(
                false,
                ComparisonReasonCode.EQUIPMENT_LOCKED,
                "Entities carrying non-standard equipment are blocked from stacking.",
            )
        }
        if (a.size >= config.entityMaxStackSize && b.size >= config.entityMaxStackSize) {
            return StackComparisonResult(
                false,
                ComparisonReasonCode.EXCEEDS_MAX_STACK_SIZE,
                "Both stacks are already at max stack size (${config.entityMaxStackSize}).",
            )
        }

        if (config.entityMergeEntireChunk) {
            val chunkA = getChunkCoords(a.coords)
            val chunkB = getChunkCoords(b.coords)
            if (chunkA != chunkB) {
                return StackComparisonResult(
                    false,
                    ComparisonReasonCode.OUT_OF_MERGE_RADIUS,
                    "Entities are in different chunks (${chunkA.first},${chunkA.second} vs ${chunkB.first},${chunkB.second}).",
                )
            }
        } else {
            val dist = distance3D(a.coords, b.coords)
            if (dist > config.entityMergeRadius) {
                return StackComparisonResult(
                    false,
                    ComparisonReasonCode.OUT_OF_MERGE_RADIUS,
                    "Distance (${"%.1f".format(dist)} blocks) exceeds merge-radius (${config.entityMergeRadius}).",
                )
            }
        }

        return StackComparisonResult(true, ComparisonReasonCode.COMPATIBLE, "Entity #1 can stack with Entity #2.")
    }

    fun evaluateSpawnConditions(
        entityType: String,
        entityMap: Map<String, EntityMetadata>,
        env: WorldEnvironment,
        placedByPlayer: Boolean,
        nearbyEntityCount: Int,
        config: RoseStackerConfig,
    ): List<ConditionEvaluation> {
        val requirements = entityMap[entityType]?.defaultSpawnRequirements ?: emptyList()
        val results = ArrayList<ConditionEvaluation>()

        if (config.spawnerSpawnOnlyPlayerPlaced) {
            val info = EntityCatalog.CONDITION_TAG_META.getValue("not-player-placed")
            results.add(
                ConditionEvaluation(
                    tag = "not-player-placed",
                    prefix = "not-player-placed",
                    label = info.label,
                    passed = placedByPlayer,
                    failureMessage = info.invalidMessage,
                )
            )
        }

        val hasExplicitNearby = requirements.any { it.startsWith("max-nearby-entities:") }
        if (!hasExplicitNearby) {
            val info = EntityCatalog.CONDITION_TAG_META.getValue("max-nearby-entities")
            results.add(
                ConditionEvaluation(
                    tag = "max-nearby-entities:${config.spawnerMaxNearbyEntities}",
                    prefix = "max-nearby-entities",
                    label = "${info.label} (${config.spawnerMaxNearbyEntities})",
                    passed = nearbyEntityCount < config.spawnerMaxNearbyEntities,
                    failureMessage = "${info.invalidMessage} ($nearbyEntityCount/${config.spawnerMaxNearbyEntities})",
                )
            )
        }

        for (tag in requirements) {
            val colonIdx = tag.indexOf(':')
            val prefix = if (colonIdx == -1) tag else tag.substring(0, colonIdx)
            val param = if (colonIdx == -1) "" else tag.substring(colonIdx + 1)
            val info = EntityCatalog.CONDITION_TAG_META[prefix]
                ?: ConditionTagInfo(prefix, tag, "Condition failed: $tag")

            val passed = when (prefix) {
                "darkness" -> env.lightLevel < 8
                "total-darkness" -> env.lightLevel == 0
                "lightness" -> env.lightLevel >= 8
                "above-sea-level" -> env.yAxis > env.seaLevel
                "below-sea-level" -> env.yAxis < env.seaLevel
                "above-y-axis" -> param.toIntOrNull()?.let { env.yAxis > it } ?: true
                "below-y-axis" -> param.toIntOrNull()?.let { env.yAxis < it } ?: true
                "fluid" -> param.split(",").map { it.trim().lowercase() }.contains(env.fluid.id)
                "block" -> param.split(",").map { it.trim().lowercase() }.contains(env.groundBlock.lowercase())
                "block-exception" -> !param.split(",").map { it.trim().lowercase() }.contains(env.groundBlock.lowercase())
                "biome" -> param.split(",").map { it.trim().lowercase() }.contains(env.biome.lowercase())
                "on-ground" -> env.groundBlock != "air" && env.fluid == FluidType.NONE
                "air" -> env.airSpaceAvailable
                "skylight-access" -> env.skylightAccess
                "no-skylight-access" -> !env.skylightAccess
                "max-nearby-entities" -> param.toIntOrNull()?.let { nearbyEntityCount < it } ?: true
                else -> true
            }

            results.add(
                ConditionEvaluation(
                    tag = tag,
                    prefix = prefix,
                    label = if (param.isNotEmpty()) "${info.label}: $param" else info.label,
                    passed = passed,
                    failureMessage = info.invalidMessage,
                )
            )
        }

        return results
    }

    fun formatTicksAsTime(ticks: Int): String {
        val seconds = max(0, (ticks / 20.0).roundToInt())
        val mins = seconds / 60
        val secs = seconds % 60
        return if (mins > 0) "${mins}m ${secs}s" else "${secs}s"
    }

    fun formatDisplayTag(template: String, placeholders: Map<String, String>): String {
        var result = template
        for ((k, v) in placeholders) {
            result = result.replace("%$k%", v)
        }
        return result
    }

    fun mergeEntityStacksPass(
        entities: List<StackedEntityRecord>,
        config: RoseStackerConfig,
        tick: Int,
    ): Pair<List<StackedEntityRecord>, List<SimulationLogEntry>> {
        if (!config.entityStackingEnabled) return Pair(entities, emptyList())

        val working = entities.toMutableList()
        val removed = HashSet<String>()
        val logs = ArrayList<SimulationLogEntry>()

        for (i in working.indices) {
            if (working[i].id in removed) continue
            for (j in (i + 1) until working.size) {
                if (working[j].id in removed) continue
                val target = working[i]
                val candidate = working[j]
                val cmp = compareEntityStacks(target, candidate, config)
                if (!cmp.canStack) continue

                val capacity = config.entityMaxStackSize - target.size
                if (capacity <= 0) continue
                if (target.size + candidate.size < config.entityMinStackSize) continue

                val moved = min(capacity, candidate.size)
                working[i] = target.copy(size = target.size + moved)
                val newCandSize = candidate.size - moved
                if (newCandSize <= 0) {
                    removed.add(candidate.id)
                } else {
                    working[j] = candidate.copy(size = newCandSize)
                }

                logs.add(
                    SimulationLogEntry(
                        id = nextId("log"),
                        tick = tick,
                        category = LogCategory.MERGE,
                        message = "Merged ${moved}x ${EntityCatalog.formatEnumLabel(target.entityType)} into ${target.id} (now ${working[i].size}x).",
                    )
                )
            }
        }

        return Pair(working.filterNot { it.id in removed }, logs)
    }

    fun mergeItemStacksPass(
        items: List<StackedItemRecord>,
        config: RoseStackerConfig,
        tick: Int,
    ): Pair<List<StackedItemRecord>, List<SimulationLogEntry>> {
        if (!config.itemStackingEnabled) return Pair(items, emptyList())

        val working = items.toMutableList()
        val removed = HashSet<String>()
        val logs = ArrayList<SimulationLogEntry>()

        for (i in working.indices) {
            if (working[i].id in removed) continue
            for (j in (i + 1) until working.size) {
                if (working[j].id in removed) continue
                val target = working[i]
                val candidate = working[j]
                if (target.material != candidate.material) continue
                if (distance3D(target.coords, candidate.coords) > config.itemMergeRadius) continue

                val capacity = config.itemMaxStackSize - target.size
                if (capacity <= 0) continue

                val moved = min(capacity, candidate.size)
                working[i] = target.copy(
                    size = target.size + moved,
                    despawnTicksRemaining = if (config.itemResetDespawnTimerOnMerge) 6000 else target.despawnTicksRemaining,
                )
                val rem = candidate.size - moved
                if (rem <= 0) removed.add(candidate.id) else working[j] = candidate.copy(size = rem)

                logs.add(
                    SimulationLogEntry(
                        id = nextId("log"),
                        tick = tick,
                        category = LogCategory.MERGE,
                        message = "Stacked ${moved}x ${EntityCatalog.formatEnumLabel(target.material)} (now ${working[i].size}x).",
                    )
                )
            }
        }

        return Pair(working.filterNot { it.id in removed }, logs)
    }

    fun advanceWorldTicks(
        state: WorldState,
        config: RoseStackerConfig,
        entityMap: Map<String, EntityMetadata>,
        deltaTicks: Int,
        randomFn: () -> Double = { Math.random() },
    ): WorldState {
        val nextTick = state.ticks + deltaTicks
        val newLogs = ArrayList<SimulationLogEntry>()
        var entities = state.entities.toMutableList()
        var items = state.items
            .map { it.copy(despawnTicksRemaining = it.despawnTicksRemaining - deltaTicks) }
            .filter { it.despawnTicksRemaining > 0 }

        val spawners = state.spawners.map { spawner ->
            if (!config.spawnerStackingEnabled) return@map spawner

            val nearbyCount = entities.count {
                it.entityType == spawner.entityType &&
                    distance3D(it.coords, spawner.coords) <= config.spawnerSpawnRange + 4
            }
            val evaluations = evaluateSpawnConditions(
                spawner.entityType,
                entityMap,
                state.environment,
                spawner.placedByPlayer,
                nearbyCount,
                config,
            )
            val invalid = evaluations.filterNot { it.passed }.map { it.prefix }

            val poweredBlocked = config.spawnerDeactivateWhenPowered && state.environment.redstonePowered
            if (poweredBlocked || !state.environment.playerNearby) {
                return@map spawner.copy(lastInvalidConditions = invalid)
            }

            var ticksLeft = spawner.ticksUntilSpawn - deltaTicks
            var totalSpawned = spawner.totalSpawned

            if (ticksLeft <= 0) {
                val minD = max(20, config.spawnerSpawnDelayMinimum)
                val maxD = max(minD, config.spawnerSpawnDelayMaximum)
                ticksLeft = minD + ((maxD - minD) * randomFn()).roundToInt()

                if (invalid.isEmpty()) {
                    val maxSpawn = max(1, spawner.size * max(1, config.spawnerSpawnCountMultiplier))
                    val spawnAmount = if (config.spawnerSpawnCountRandomized) {
                        max(spawner.size, (spawner.size + (maxSpawn - spawner.size) * randomFn()).roundToInt())
                    } else {
                        maxSpawn
                    }
                    totalSpawned += spawnAmount

                    var mergedIntoExisting = false
                    if (config.spawnerSpawnIntoNearbyStacks && config.entityStackingEnabled) {
                        val nearbyIdx = entities.indexOfFirst {
                            it.entityType == spawner.entityType &&
                                it.stackable &&
                                it.size < config.entityMaxStackSize &&
                                distance3D(it.coords, spawner.coords) <= config.spawnerSpawnRange + config.entityMergeRadius
                        }
                        if (nearbyIdx != -1) {
                            val nearby = entities[nearbyIdx]
                            val room = config.entityMaxStackSize - nearby.size
                            val added = min(room, spawnAmount)
                            entities[nearbyIdx] = nearby.copy(size = nearby.size + added)
                            val overflow = spawnAmount - added
                            if (overflow > 0) {
                                entities.add(
                                    StackedEntityRecord(
                                        id = nextId("ent"),
                                        entityType = spawner.entityType,
                                        size = min(config.entityMaxStackSize, overflow),
                                        coords = spawner.coords,
                                        stackable = true,
                                        hasAi = !config.spawnerDisableMobAi,
                                        fromSpawner = true,
                                    )
                                )
                            }
                            mergedIntoExisting = true
                        }
                    }

                    if (!mergedIntoExisting) {
                        entities.add(
                            StackedEntityRecord(
                                id = nextId("ent"),
                                entityType = spawner.entityType,
                                size = min(config.entityMaxStackSize, spawnAmount),
                                coords = spawner.coords,
                                stackable = true,
                                hasAi = !config.spawnerDisableMobAi,
                                fromSpawner = true,
                            )
                        )
                    }

                    newLogs.add(
                        SimulationLogEntry(
                            id = nextId("log"),
                            tick = nextTick,
                            category = LogCategory.SPAWN,
                            message = "${spawner.size}x ${EntityCatalog.formatEnumLabel(spawner.entityType)} Spawner spawned $spawnAmount mobs.",
                        )
                    )
                }
            }

            spawner.copy(
                ticksUntilSpawn = ticksLeft,
                totalSpawned = totalSpawned,
                lastInvalidConditions = invalid,
            )
        }

        val freq = max(1, config.stackFrequency)
        if ((state.ticks / freq) < (nextTick / freq)) {
            val (mergedEntities, mergeLogs) = mergeEntityStacksPass(entities, config, nextTick)
            entities = mergedEntities.toMutableList()
            newLogs.addAll(mergeLogs)
        }

        val itemFreq = max(1, config.itemStackFrequency)
        if ((state.ticks / itemFreq) < (nextTick / itemFreq)) {
            val (mergedItems, itemLogs) = mergeItemStacksPass(items, config, nextTick)
            items = mergedItems
            newLogs.addAll(itemLogs)
        }

        return state.copy(
            ticks = nextTick,
            entities = entities,
            items = items,
            spawners = spawners,
            eventLog = (newLogs + state.eventLog).take(60),
        )
    }

    fun damageEntityStack(
        state: WorldState,
        config: RoseStackerConfig,
        stackId: String,
        mode: DamageMode,
        damageCause: String = "ENTITY_ATTACK",
        randomUnit: Double = 0.5,
    ): WorldState {
        val target = state.entities.find { it.id == stackId } ?: return state

        val killEntireByCause = config.entityKillEntireStackOnDeath ||
            config.entityKillEntireStackConditions.contains(damageCause)

        val rawKillCount = when {
            mode == DamageMode.ENTIRE || killEntireByCause -> target.size
            mode == DamageMode.MULTIKILL && config.entityMultikillEnabled ->
                computeMultikillAmount(target.size, config.entityMultikillAmount, randomUnit)
            else -> 1
        }
        val killCount = rawKillCount.coerceIn(1, target.size)
        val remaining = target.size - killCount
        val usedApproximation = config.entityLootApproximationEnabled &&
            killCount >= config.entityLootApproximationThreshold

        val lootMaterial = EntityCatalog.MOB_DEFAULT_LOOT[target.entityType] ?: "ROTTEN_FLESH"
        val lootDropped = max(1, (killCount * 1.25).roundToInt())

        val nextEntities = if (remaining > 0) {
            state.entities.map { if (it.id == stackId) it.copy(size = remaining) else it }
        } else {
            state.entities.filterNot { it.id == stackId }
        }

        var nextItems = state.items
        if (config.itemStackingEnabled) {
            val existing = nextItems.find {
                it.material == lootMaterial &&
                    it.size < config.itemMaxStackSize &&
                    distance3D(it.coords, target.coords) <= config.itemMergeRadius + 2.0
            }
            nextItems = if (existing != null) {
                val add = min(config.itemMaxStackSize - existing.size, lootDropped)
                nextItems.map {
                    if (it.id == existing.id) {
                        it.copy(
                            size = it.size + add,
                            despawnTicksRemaining = if (config.itemResetDespawnTimerOnMerge) 6000 else it.despawnTicksRemaining,
                        )
                    } else it
                }
            } else {
                listOf(
                    StackedItemRecord(
                        id = nextId("itm"),
                        material = lootMaterial,
                        size = min(config.itemMaxStackSize, lootDropped),
                        coords = target.coords,
                        despawnTicksRemaining = 6000,
                    )
                ) + nextItems
            }
        }

        val approxNote = if (usedApproximation) {
            " (loot approximated via ${config.entityLootApproximationAmount} rolls)"
        } else ""

        val logEntry = SimulationLogEntry(
            id = nextId("log"),
            tick = state.ticks,
            category = LogCategory.KILL,
            message = "Killed ${killCount}x ${EntityCatalog.formatEnumLabel(target.entityType)} via $damageCause -> dropped ${lootDropped}x ${EntityCatalog.formatEnumLabel(lootMaterial)}$approxNote.",
        )

        return state.copy(
            entities = nextEntities,
            items = nextItems,
            eventLog = (listOf(logEntry) + state.eventLog).take(60),
        )
    }

    fun splitEntityStack(state: WorldState, stackId: String): WorldState {
        val target = state.entities.find { it.id == stackId } ?: return state
        if (target.size <= 1) return state

        val updated = state.entities.map {
            if (it.id == stackId) it.copy(size = it.size - 1) else it
        }
        val splitOff = target.copy(
            id = nextId("ent"),
            size = 1,
            coords = target.coords.copy(x = target.coords.x + 2),
        )
        val logEntry = SimulationLogEntry(
            id = nextId("log"),
            tick = state.ticks,
            category = LogCategory.SPLIT,
            message = "Split 1x ${EntityCatalog.formatEnumLabel(target.entityType)} off ${target.id} into ${splitOff.id}.",
        )
        return state.copy(
            entities = updated + splitOff,
            eventLog = (listOf(logEntry) + state.eventLog).take(60),
        )
    }

    fun computeWorldStats(state: WorldState): WorldStats {
        val totalEntities = state.entities.sumOf { it.size }
        val totalItems = state.items.sumOf { it.size }
        val totalBlocks = state.blocks.sumOf { it.size }
        val totalSpawners = state.spawners.sumOf { it.size }

        val loadedObjects = state.entities.size + state.items.size
        val logicalObjects = totalEntities + totalItems
        val reduction = if (logicalObjects > 0) {
            max(0.0, (((logicalObjects - loadedObjects).toDouble() / logicalObjects) * 1000.0).roundToInt() / 10.0)
        } else 0.0

        return WorldStats(
            entityStacks = state.entities.size,
            totalEntities = totalEntities,
            itemStacks = state.items.size,
            totalItems = totalItems,
            blockStacks = state.blocks.size,
            totalBlocks = totalBlocks,
            spawnerStacks = state.spawners.size,
            totalSpawners = totalSpawners,
            reductionPercent = reduction,
        )
    }

    fun executeCommand(
        state: WorldState,
        config: RoseStackerConfig,
        entityMap: Map<String, EntityMetadata>,
        rawCommand: String,
    ): Pair<WorldState, CommandEntry> {
        val trimmed = rawCommand.trim()
        val normalized = if (trimmed.startsWith("/")) trimmed.drop(1) else trimmed
        val parts = normalized.split(Regex("\\s+")).filter { it.isNotEmpty() }

        if (parts.isEmpty()) {
            val entry = CommandEntry(
                nextId("cmd"),
                rawCommand,
                listOf("Enter a command such as /rs help, /rs stats, /rs give, or /rs clearall."),
                false,
            )
            return Pair(state, entry)
        }

        val root = parts[0].lowercase()
        if (root != "rs" && root != "rosestacker") {
            val entry = CommandEntry(
                nextId("cmd"),
                trimmed,
                listOf("Unknown command \"/$root\". Use /rs help for RoseStacker commands."),
                false,
            )
            return Pair(state.copy(commandHistory = (listOf(entry) + state.commandHistory).take(40)), entry)
        }

        val sub = parts.getOrNull(1)?.lowercase() ?: "help"
        var nextState = state
        var ok = true
        val lines: List<String>

        when (sub) {
            "help" -> {
                lines = listOf(
                    "Available RoseStacker Commands:",
                    " - /rs help — Displays the help menu",
                    " - /rs stats — Displays live stack and entity reduction statistics",
                    " - /rs give <block|spawner|entity> <player> <type> [stackSize]",
                    " - /rs clearall <entities|items|all> — Clears loaded stacks",
                    " - /rs stacktool — Explains the Stack Tool comparator",
                    " - /rs reload — Runs an immediate merge pass with current config",
                )
            }
            "stats" -> {
                val st = computeWorldStats(state)
                lines = listOf(
                    "Current Plugin Stats:",
                    "${st.entityStacks} loaded entity stacks, totaling ${st.totalEntities} entities.",
                    "${st.itemStacks} loaded item stacks, totaling ${st.totalItems} items.",
                    "${st.blockStacks} loaded block stacks, totaling ${st.totalBlocks} blocks.",
                    "${st.spawnerStacks} loaded spawner stacks, totaling ${st.totalSpawners} spawners.",
                    "Loaded object reduction: ${st.reductionPercent}% fewer world entities/items.",
                )
            }
            "clearall" -> {
                when (val target = parts.getOrNull(2)?.lowercase() ?: "all") {
                    "entities" -> {
                        val count = state.entities.size
                        nextState = state.copy(entities = emptyList())
                        lines = listOf("Cleared $count entity stacks.")
                    }
                    "items" -> {
                        val count = state.items.size
                        nextState = state.copy(items = emptyList())
                        lines = listOf("Cleared $count item stacks.")
                    }
                    "all" -> {
                        val eCount = state.entities.size
                        val iCount = state.items.size
                        nextState = state.copy(entities = emptyList(), items = emptyList())
                        lines = listOf("Cleared $eCount entity stacks and $iCount item stacks.")
                    }
                    else -> {
                        ok = false
                        lines = listOf("Invalid clearall target \"$target\". Use entities, items, or all.")
                    }
                }
            }
            "give" -> {
                val kind = parts.getOrNull(2)?.lowercase() ?: ""
                val player = parts.getOrNull(3) ?: ""
                val rawType = parts.getOrNull(4)?.uppercase() ?: ""
                val amount = parts.getOrNull(5)?.toIntOrNull() ?: 1

                if (kind.isEmpty() || player.isEmpty() || rawType.isEmpty() || amount < 1) {
                    ok = false
                    lines = listOf("Usage: /rs give <block|spawner|entity> <player> <type> [stackSize]")
                } else {
                    when (kind) {
                        "entity" -> {
                            if (rawType !in entityMap) {
                                ok = false
                                lines = listOf("Entity type [$rawType] does not exist in entity_data.json.")
                            } else if (amount > config.entityMaxStackSize) {
                                ok = false
                                lines = listOf("Amount $amount exceeds entity max-stack-size (${config.entityMaxStackSize}).")
                            } else {
                                val created = StackedEntityRecord(
                                    id = nextId("ent"),
                                    entityType = rawType,
                                    size = amount,
                                    coords = WorldCoords(4, state.environment.yAxis, 4),
                                    fromSpawner = false,
                                )
                                nextState = state.copy(entities = listOf(created) + state.entities)
                                lines = listOf("Gave $player [${amount}x ${EntityCatalog.formatEnumLabel(rawType)} Spawn Egg] -> spawned ${created.id}.")
                            }
                        }
                        "spawner" -> {
                            if (rawType !in entityMap) {
                                ok = false
                                lines = listOf("Spawner entity type [$rawType] does not exist in entity_data.json.")
                            } else if (amount > config.spawnerMaxStackSize) {
                                ok = false
                                lines = listOf("Amount $amount exceeds spawner max-stack-size (${config.spawnerMaxStackSize}).")
                            } else {
                                val created = StackedSpawnerRecord(
                                    id = nextId("spw"),
                                    entityType = rawType,
                                    size = amount,
                                    coords = WorldCoords(0, state.environment.yAxis, 6),
                                    placedByPlayer = true,
                                    ticksUntilSpawn = config.spawnerSpawnDelayMinimum,
                                )
                                nextState = state.copy(spawners = listOf(created) + state.spawners)
                                lines = listOf("Gave $player [${amount}x ${EntityCatalog.formatEnumLabel(rawType)} Spawner] -> placed ${created.id}.")
                            }
                        }
                        "block" -> {
                            if (rawType !in EntityCatalog.STACKABLE_BLOCKS) {
                                ok = false
                                lines = listOf("Material [$rawType] is not in the configured stackable blocks list.")
                            } else if (amount > config.blockMaxStackSize) {
                                ok = false
                                lines = listOf("Amount $amount exceeds block max-stack-size (${config.blockMaxStackSize}).")
                            } else {
                                val created = StackedBlockRecord(
                                    id = nextId("blk"),
                                    material = rawType,
                                    size = amount,
                                    coords = WorldCoords(-4, state.environment.yAxis, 2),
                                )
                                nextState = state.copy(blocks = listOf(created) + state.blocks)
                                lines = listOf("Gave $player [${amount}x ${EntityCatalog.formatEnumLabel(rawType)}] -> placed ${created.id}.")
                            }
                        }
                        else -> {
                            ok = false
                            lines = listOf("Usage: /rs give <block|spawner|entity> <player> <type> [stackSize]")
                        }
                    }
                }
            }
            "stacktool" -> {
                lines = listOf(
                    "You have been given the RoseStacker Stacking Tool.",
                    "Select any Entity stack in the World Simulator to compare compatibility with Entity #2.",
                )
            }
            "reload" -> {
                val (mergedEnt, entLogs) = mergeEntityStacksPass(state.entities, config, state.ticks)
                val (mergedItm, itmLogs) = mergeItemStacksPass(state.items, config, state.ticks)
                nextState = state.copy(entities = mergedEnt, items = mergedItm)
                lines = listOf(
                    "Plugin data, configuration, and locale settings reloaded.",
                    "Re-evaluated merges (${entLogs.size} entity merges, ${itmLogs.size} item merges).",
                )
            }
            else -> {
                ok = false
                lines = listOf("Invalid subcommand \"$sub\". Use /rs help for available commands.")
            }
        }

        val entry = CommandEntry(nextId("cmd"), trimmed, lines, ok)
        val logEntry = SimulationLogEntry(
            id = nextId("log"),
            tick = state.ticks,
            category = LogCategory.COMMAND,
            message = "$trimmed -> ${lines.first()}",
        )
        nextState = nextState.copy(
            commandHistory = (listOf(entry) + nextState.commandHistory).take(40),
            eventLog = (listOf(logEntry) + nextState.eventLog).take(60),
        )
        return Pair(nextState, entry)
    }

    fun generateConfigYaml(config: RoseStackerConfig): String {
        val killConditions = if (config.entityKillEntireStackConditions.isNotEmpty()) {
            config.entityKillEntireStackConditions.joinToString("\n") { "    - $it" }
        } else {
            "    []"
        }

        return """
            # RoseStacker Configuration
            # Generated from RoseStacker Console

            stack-frequency: ${config.stackFrequency}
            unstack-frequency: ${config.unstackFrequency}
            item-stack-frequency: ${config.itemStackFrequency}
            nametag-update-frequency: ${config.nametagUpdateFrequency}
            hologram-update-frequency: ${config.hologramUpdateFrequency}
            autosave-frequency: ${config.autosaveFrequencyMinutes}

            global-entity-settings:
              stacking-enabled: ${config.entityStackingEnabled}
              data-storage-type: ${config.entityDataStorageType.name}
              instant-stack: ${config.entityInstantStack}
              min-stack-size: ${config.entityMinStackSize}
              max-stack-size: ${config.entityMaxStackSize}
              merge-radius: ${config.entityMergeRadius}
              merge-entire-chunk: ${config.entityMergeEntireChunk}
              display-tags: ${config.entityDisplayTags}
              kill-entire-stack-on-death: ${config.entityKillEntireStackOnDeath}
              kill-entire-stack-on-death-conditions:
            $killConditions
              multikill-options:
                multikill-enabled: ${config.entityMultikillEnabled}
                multikill-amount: '${config.entityMultikillAmount}'
                multikill-player-only: ${config.entityMultikillPlayerOnly}
              loot-approximation-options:
                approximation-enabled: ${config.entityLootApproximationEnabled}
                approximation-threshold: ${config.entityLootApproximationThreshold}
                approximation-amount: ${config.entityLootApproximationAmount}
              dont-stack-custom-named: ${config.entityDontStackCustomNamed}
              dont-stack-if-has-equipment: ${config.entityDontStackIfHasEquipment}
              only-stack-from-spawners: ${config.entityOnlyStackFromSpawners}

            global-item-settings:
              stacking-enabled: ${config.itemStackingEnabled}
              max-stack-size: ${config.itemMaxStackSize}
              merge-radius: ${config.itemMergeRadius}
              reset-despawn-timer-on-merge: ${config.itemResetDespawnTimerOnMerge}

            global-block-settings:
              stacking-enabled: ${config.blockStackingEnabled}
              max-stack-size: ${config.blockMaxStackSize}
              explosion-protection: ${config.blockExplosionProtection}

            global-spawner-settings:
              stacking-enabled: ${config.spawnerStackingEnabled}
              max-stack-size: ${config.spawnerMaxStackSize}
              disable-mob-ai: ${config.spawnerDisableMobAi}
              deactivate-when-powered: ${config.spawnerDeactivateWhenPowered}
              silk-touch-required: ${config.spawnerSilkTouchRequired}
              silk-touch-chance: ${config.spawnerSilkTouchChance}
              spawn-count-stack-size-multiplier: ${config.spawnerSpawnCountMultiplier}
              spawn-count-stack-size-randomized: ${config.spawnerSpawnCountRandomized}
              spawn-delay-minimum: ${config.spawnerSpawnDelayMinimum}
              spawn-delay-maximum: ${config.spawnerSpawnDelayMaximum}
              spawn-max-nearby-entities: ${config.spawnerMaxNearbyEntities}
              spawn-into-nearby-stacks: ${config.spawnerSpawnIntoNearbyStacks}
              spawn-only-player-placed: ${config.spawnerSpawnOnlyPlayerPlaced}
        """.trimIndent()
    }
}
