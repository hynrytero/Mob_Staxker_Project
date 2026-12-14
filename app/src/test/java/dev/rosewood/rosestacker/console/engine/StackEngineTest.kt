package dev.rosewood.rosestacker.console.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class StackEngineTest {

    private fun loadCatalogMap(): Map<String, EntityMetadata> {
        val assetFile = File("src/main/assets/entity_data.json")
        val json = assetFile.readText()
        return EntityCatalog.parseEntityDataJson(json).associateBy { it.id }
    }

    @Test
    fun entityDataJsonLoadsCompleteCatalog() {
        val catalog = loadCatalogMap()
        assertTrue("Expected 60+ entities, got ${catalog.size}", catalog.size >= 60)
        val axolotl = catalog["AXOLOTL"]
        assertNotNull(axolotl)
        assertTrue(axolotl!!.isSwimmingMob)
        assertEquals(listOf("fluid:water", "below-sea-level", "darkness"), axolotl.defaultSpawnRequirements)
    }

    @Test
    fun multikillBoundParsesFixedPercentageAndRanges() {
        assertEquals(MultikillBound(5, false), StackEngine.parseMultikillBound("5"))
        assertEquals(MultikillBound(25, true), StackEngine.parseMultikillBound("25%"))
        assertEquals(MultikillBound(1, false), StackEngine.parseMultikillBound("bad"))

        assertEquals(10, StackEngine.computeMultikillAmount(100, "10"))
        assertEquals(25, StackEngine.computeMultikillAmount(100, "25%"))
        assertEquals(10, StackEngine.computeMultikillAmount(100, "10-50%", 0.0))
        assertEquals(50, StackEngine.computeMultikillAmount(100, "10-50%", 1.0))
        assertEquals(30, StackEngine.computeMultikillAmount(100, "10-50%", 0.5))
    }

    @Test
    fun evaluateSpawnConditionsValidatesEnvironment() {
        val catalog = loadCatalogMap()
        val config = RoseStackerConfig()

        val darkWaterCave = WorldEnvironment(
            lightLevel = 0,
            yAxis = 30,
            fluid = FluidType.WATER,
            groundBlock = "stone",
            biome = "ocean",
        )
        val pass = StackEngine.evaluateSpawnConditions("AXOLOTL", catalog, darkWaterCave, true, 1, config)
        assertTrue(pass.all { it.passed })

        val brightSurface = darkWaterCave.copy(lightLevel = 14, yAxis = 70, fluid = FluidType.NONE)
        val fail = StackEngine.evaluateSpawnConditions("AXOLOTL", catalog, brightSurface, true, 1, config)
        val failedPrefixes = fail.filterNot { it.passed }.map { it.prefix }
        assertTrue("fluid" in failedPrefixes)
        assertTrue("below-sea-level" in failedPrefixes)
        assertTrue("darkness" in failedPrefixes)
    }

    @Test
    fun compareEntityStacksDetectsCompatibilityAndReasons() {
        val world = StackEngine.createInitialWorldState()
        val config = RoseStackerConfig()
        val z1 = world.entities[0]
        val z2 = world.entities[1]
        val cow = world.entities[4]

        assertTrue(StackEngine.compareEntityStacks(z1, z2, config).canStack)
        assertEquals(
            ComparisonReasonCode.DIFFERENT_TYPE,
            StackEngine.compareEntityStacks(z1, cow, config).reasonCode,
        )
        assertEquals(
            ComparisonReasonCode.OUT_OF_MERGE_RADIUS,
            StackEngine.compareEntityStacks(z1, z2.copy(coords = WorldCoords(100, 64, 100)), config).reasonCode,
        )
        assertEquals(
            ComparisonReasonCode.EQUIPMENT_LOCKED,
            StackEngine.compareEntityStacks(z1, z2.copy(hasCustomEquipment = true), config).reasonCode,
        )
    }

    @Test
    fun advanceWorldTicksSpawnsMobsAndMergesStacks() {
        val catalog = loadCatalogMap()
        val world = StackEngine.createInitialWorldState()
        val config = RoseStackerConfig()

        val next = StackEngine.advanceWorldTicks(world, config, catalog, 140) { 0.5 }
        assertEquals(140, next.ticks)
        val zombieSpawner = next.spawners.find { it.id == "spw-1" }!!
        assertTrue(zombieSpawner.totalSpawned > 480)
        assertEquals(1, next.entities.count { it.entityType == "ZOMBIE" })
    }

    @Test
    fun damageAndSplitUpdateStacksAndDropLoot() {
        val world = StackEngine.createInitialWorldState()
        val config = RoseStackerConfig()

        val afterSplit = StackEngine.splitEntityStack(world, "ent-1")
        assertEquals(41, afterSplit.entities.find { it.id == "ent-1" }?.size)
        assertEquals(world.entities.size + 1, afterSplit.entities.size)

        val afterFall = StackEngine.damageEntityStack(afterSplit, config, "ent-1", DamageMode.SINGLE, "FALL")
        assertNull(afterFall.entities.find { it.id == "ent-1" })
    }

    @Test
    fun executeCommandHandlesStatsGiveAndClearall() {
        val catalog = loadCatalogMap()
        val world = StackEngine.createInitialWorldState()
        val config = RoseStackerConfig()

        val (_, statsEntry) = StackEngine.executeCommand(world, config, catalog, "/rs stats")
        assertTrue(statsEntry.ok)
        assertTrue(statsEntry.lines.any { it.contains("loaded entity stacks") })

        val (afterGive, giveEntry) = StackEngine.executeCommand(world, config, catalog, "/rs give spawner Steve CREEPER 6")
        assertTrue(giveEntry.ok)
        assertEquals(world.spawners.size + 1, afterGive.spawners.size)

        val (afterClear, clearEntry) = StackEngine.executeCommand(afterGive, config, catalog, "/rs clearall entities")
        assertTrue(clearEntry.ok)
        assertEquals(0, afterClear.entities.size)

        val (_, invalidEntry) = StackEngine.executeCommand(world, config, catalog, "/rs unknowncmd")
        assertFalse(invalidEntry.ok)
    }

    @Test
    fun generateConfigYamlOutputsRoseStackerKeys() {
        val yaml = StackEngine.generateConfigYaml(RoseStackerConfig())
        assertTrue(yaml.contains("global-entity-settings:"))
        assertTrue(yaml.contains("max-stack-size: 128"))
        assertTrue(yaml.contains("multikill-amount: '5-20%'"))
        assertTrue(yaml.contains("spawn-count-stack-size-multiplier: 4"))
    }
}
