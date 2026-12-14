package dev.rosewood.rosestacker.console.engine

enum class EntityDataStorageType {
    NBT,
    SIMPLE,
}

enum class FluidType(val id: String, val label: String) {
    NONE("none", "None (Air)"),
    WATER("water", "Water"),
    LAVA("lava", "Lava"),
}

enum class DamageMode {
    SINGLE,
    MULTIKILL,
    ENTIRE,
}

enum class ComparisonReasonCode {
    COMPATIBLE,
    SAME_STACK,
    DIFFERENT_TYPE,
    UNSTACKABLE,
    EXCEEDS_MAX_STACK_SIZE,
    OUT_OF_MERGE_RADIUS,
    CUSTOM_NAME_LOCKED,
    EQUIPMENT_LOCKED,
    NOT_FROM_SPAWNER,
}

enum class LogCategory(val label: String) {
    SPAWN("Spawn"),
    MERGE("Merge"),
    KILL("Kill"),
    COMMAND("Command"),
    SPLIT("Split"),
}

data class EntityMetadata(
    val id: String,
    val displayName: String,
    val isSwimmingMob: Boolean,
    val isFlyingMob: Boolean,
    val spawnEggMaterial: String?,
    val defaultSpawnRequirements: List<String>,
    val breedingMaterials: List<String>,
    val spawnCategory: String,
    val standardEquipment: List<String>,
)

data class RoseStackerConfig(
    val stackFrequency: Int = 100,
    val unstackFrequency: Int = 50,
    val itemStackFrequency: Int = 20,
    val nametagUpdateFrequency: Int = 30,
    val hologramUpdateFrequency: Int = 20,
    val autosaveFrequencyMinutes: Int = 15,

    val entityStackingEnabled: Boolean = true,
    val entityDataStorageType: EntityDataStorageType = EntityDataStorageType.NBT,
    val entityInstantStack: Boolean = true,
    val entityMinStackSize: Int = 2,
    val entityMaxStackSize: Int = 128,
    val entityMergeRadius: Int = 5,
    val entityMergeEntireChunk: Boolean = false,
    val entityDisplayTags: Boolean = true,
    val entityKillEntireStackOnDeath: Boolean = false,
    val entityKillEntireStackConditions: List<String> = listOf("FALL"),
    val entityMultikillEnabled: Boolean = true,
    val entityMultikillAmount: String = "5-20%",
    val entityMultikillPlayerOnly: Boolean = false,
    val entityLootApproximationEnabled: Boolean = true,
    val entityLootApproximationThreshold: Int = 2048,
    val entityLootApproximationAmount: Int = 256,
    val entityDontStackCustomNamed: Boolean = false,
    val entityDontStackIfHasEquipment: Boolean = true,
    val entityOnlyStackFromSpawners: Boolean = false,
    val entityRequireLineOfSight: Boolean = true,

    val itemStackingEnabled: Boolean = true,
    val itemInstantStack: Boolean = true,
    val itemMaxStackSize: Int = 1024,
    val itemMergeRadius: Double = 2.5,
    val itemDisplayTags: Boolean = true,
    val itemResetDespawnTimerOnMerge: Boolean = true,

    val blockStackingEnabled: Boolean = true,
    val blockMaxStackSize: Int = 2048,
    val blockDisplayTags: Boolean = true,
    val blockExplosionProtection: Boolean = true,
    val blockBreakEntireStackWhileSneaking: Boolean = true,

    val spawnerStackingEnabled: Boolean = true,
    val spawnerMaxStackSize: Int = 32,
    val spawnerSpawnAsync: Boolean = true,
    val spawnerDisplayTags: Boolean = true,
    val spawnerDisableMobAi: Boolean = false,
    val spawnerDeactivateWhenPowered: Boolean = false,
    val spawnerSilkTouchRequired: Boolean = false,
    val spawnerSilkTouchChance: Int = 100,
    val spawnerSpawnCountMultiplier: Int = 4,
    val spawnerSpawnCountRandomized: Boolean = true,
    val spawnerSpawnDelayMinimum: Int = 200,
    val spawnerSpawnDelayMaximum: Int = 800,
    val spawnerMaxNearbyEntities: Int = 6,
    val spawnerPlayerActivationRange: Int = 16,
    val spawnerSpawnRange: Int = 4,
    val spawnerSpawnIntoNearbyStacks: Boolean = true,
    val spawnerSpawnOnlyPlayerPlaced: Boolean = false,

    val entityDisplayTemplate: String = "%amount%x %name%",
    val itemDisplayTemplate: String = "%amount%x %name%",
    val blockDisplayTemplate: String = "%amount%x %name%",
    val spawnerDisplayTemplate: String = "%amount%x %name% (%time_remaining%)",
)

data class WorldCoords(
    val x: Int,
    val y: Int,
    val z: Int,
)

data class StackedEntityRecord(
    val id: String,
    val entityType: String,
    val size: Int,
    val coords: WorldCoords,
    val stackable: Boolean = true,
    val hasAi: Boolean = true,
    val fromSpawner: Boolean = true,
    val customName: String? = null,
    val hasCustomEquipment: Boolean = false,
)

data class StackedItemRecord(
    val id: String,
    val material: String,
    val size: Int,
    val coords: WorldCoords,
    val despawnTicksRemaining: Int = 6000,
)

data class StackedBlockRecord(
    val id: String,
    val material: String,
    val size: Int,
    val coords: WorldCoords,
)

data class StackedSpawnerRecord(
    val id: String,
    val entityType: String,
    val size: Int,
    val coords: WorldCoords,
    val placedByPlayer: Boolean = true,
    val ticksUntilSpawn: Int = 200,
    val totalSpawned: Int = 0,
    val lastInvalidConditions: List<String> = emptyList(),
)

data class WorldEnvironment(
    val worldName: String = "world",
    val lightLevel: Int = 4,
    val yAxis: Int = 64,
    val seaLevel: Int = 63,
    val groundBlock: String = "grass_block",
    val fluid: FluidType = FluidType.NONE,
    val biome: String = "plains",
    val skylightAccess: Boolean = true,
    val airSpaceAvailable: Boolean = true,
    val redstonePowered: Boolean = false,
    val playerNearby: Boolean = true,
)

data class ConditionEvaluation(
    val tag: String,
    val prefix: String,
    val label: String,
    val passed: Boolean,
    val failureMessage: String,
)

data class StackComparisonResult(
    val canStack: Boolean,
    val reasonCode: ComparisonReasonCode,
    val message: String,
)

data class SimulationLogEntry(
    val id: String,
    val tick: Int,
    val category: LogCategory,
    val message: String,
)

data class CommandEntry(
    val id: String,
    val command: String,
    val lines: List<String>,
    val ok: Boolean,
)

data class WorldStats(
    val entityStacks: Int,
    val totalEntities: Int,
    val itemStacks: Int,
    val totalItems: Int,
    val blockStacks: Int,
    val totalBlocks: Int,
    val spawnerStacks: Int,
    val totalSpawners: Int,
    val reductionPercent: Double,
)

data class WorldState(
    val ticks: Int = 0,
    val environment: WorldEnvironment = WorldEnvironment(),
    val entities: List<StackedEntityRecord> = emptyList(),
    val items: List<StackedItemRecord> = emptyList(),
    val blocks: List<StackedBlockRecord> = emptyList(),
    val spawners: List<StackedSpawnerRecord> = emptyList(),
    val eventLog: List<SimulationLogEntry> = emptyList(),
    val commandHistory: List<CommandEntry> = emptyList(),
)

data class MultikillBound(
    val value: Int,
    val percentage: Boolean,
)
