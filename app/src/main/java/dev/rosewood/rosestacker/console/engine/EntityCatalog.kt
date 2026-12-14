package dev.rosewood.rosestacker.console.engine

data class ConditionTagInfo(
    val label: String,
    val description: String,
    val invalidMessage: String,
)

object EntityCatalog {

    val CONDITION_TAG_META: Map<String, ConditionTagInfo> = mapOf(
        "above-sea-level" to ConditionTagInfo(
            "Above Sea Level",
            "Spawn area must be above sea level (Y > 63)",
            "No spawn area above sea level",
        ),
        "above-y-axis" to ConditionTagInfo(
            "Above Y-Axis",
            "Spawn area must be above the given y-axis",
            "No spawn area above required Y-Axis",
        ),
        "air" to ConditionTagInfo(
            "Open Air",
            "Spawn area must have air blocks available",
            "No large enough air spaces available",
        ),
        "below-sea-level" to ConditionTagInfo(
            "Below Sea Level",
            "Spawn area must be below sea level (Y < 63)",
            "No spawn area below sea level",
        ),
        "below-y-axis" to ConditionTagInfo(
            "Below Y-Axis",
            "Spawn area must be below the given y-axis",
            "No spawn area below required Y-Axis",
        ),
        "biome" to ConditionTagInfo(
            "Biome",
            "Spawn area must be in one of the given biomes",
            "Incorrect biome",
        ),
        "block" to ConditionTagInfo(
            "Spawn Block",
            "Spawn area must be on one of the given blocks",
            "No valid spawn blocks",
        ),
        "block-exception" to ConditionTagInfo(
            "Spawn Block Exception",
            "Spawn area must not be on one of the excluded blocks",
            "Excluded spawn blocks",
        ),
        "darkness" to ConditionTagInfo(
            "Low Light Level",
            "Spawn area must be below light level 8",
            "Area is too bright",
        ),
        "total-darkness" to ConditionTagInfo(
            "Total Darkness",
            "Spawn area must have light level 0",
            "Area must have no light",
        ),
        "fluid" to ConditionTagInfo(
            "Requires Fluid",
            "Spawn area must be inside water or lava",
            "No nearby fluid",
        ),
        "lightness" to ConditionTagInfo(
            "High Light Level",
            "Spawn area must be at or above light level 8",
            "Area is too dark",
        ),
        "max-nearby-entities" to ConditionTagInfo(
            "Max Nearby Entities",
            "Spawn area must have fewer than the max nearby entities",
            "Too many nearby entities",
        ),
        "no-skylight-access" to ConditionTagInfo(
            "No Skylight Access",
            "Spawn area must have no direct sky access",
            "No spawn blocks without skylight access",
        ),
        "on-ground" to ConditionTagInfo(
            "On Ground",
            "Spawn area must have a solid ground block beneath it",
            "No solid ground nearby",
        ),
        "skylight-access" to ConditionTagInfo(
            "Skylight Access",
            "Spawn area must have direct skylight access",
            "No spawn blocks with skylight access",
        ),
        "not-player-placed" to ConditionTagInfo(
            "Player Placed",
            "Spawner must be placed by a player",
            "Must be placed by a player",
        ),
    )

    val STACKABLE_BLOCKS = listOf(
        "DIAMOND_BLOCK",
        "EMERALD_BLOCK",
        "GOLD_BLOCK",
        "IRON_BLOCK",
        "NETHERITE_BLOCK",
        "BEACON",
        "OBSIDIAN",
        "SPONGE",
        "ANCIENT_DEBRIS",
        "LAPIS_BLOCK",
    )

    val STACKABLE_ITEMS = listOf(
        "ROTTEN_FLESH",
        "BONE",
        "BLAZE_ROD",
        "ENDER_PEARL",
        "GUNPOWDER",
        "IRON_INGOT",
        "GOLD_NUGGET",
        "STRING",
        "SLIME_BALL",
        "DIAMOND",
        "LEATHER",
        "BEEF",
        "EMERALD",
    )

    val GROUND_BLOCKS = listOf(
        "grass_block",
        "stone",
        "sand",
        "red_sand",
        "mycelium",
        "mud",
        "coarse_dirt",
        "nether_wart_block",
        "netherrack",
        "ice",
        "snow",
        "air",
    )

    val BIOMES = listOf(
        "plains",
        "desert",
        "ocean",
        "deep_ocean",
        "nether_wastes",
        "swamp",
        "forest",
        "taiga",
        "mushroom_fields",
    )

    val MOB_DEFAULT_LOOT = mapOf(
        "ZOMBIE" to "ROTTEN_FLESH",
        "SKELETON" to "BONE",
        "BLAZE" to "BLAZE_ROD",
        "ENDERMAN" to "ENDER_PEARL",
        "CREEPER" to "GUNPOWDER",
        "IRON_GOLEM" to "IRON_INGOT",
        "ZOMBIFIED_PIGLIN" to "GOLD_NUGGET",
        "SPIDER" to "STRING",
        "SLIME" to "SLIME_BALL",
        "COW" to "LEATHER",
        "PIG" to "BEEF",
        "VINDICATOR" to "EMERALD",
    )

    val DAMAGE_CAUSES = listOf(
        "ENTITY_ATTACK",
        "FALL",
        "LAVA",
        "FIRE",
        "DROWNING",
        "SUFFOCATION",
        "CRAMMING",
        "MAGIC",
    )

    fun formatEnumLabel(raw: String): String =
        raw.lowercase()
            .split("_")
            .filter { it.isNotEmpty() }
            .joinToString(" ") { part ->
                part.replaceFirstChar { it.uppercaseChar() }
            }

    /**
     * Pure-Kotlin parser for RoseStacker's entity_data.json (works on both Android and JVM tests).
     */
    @Suppress("UNCHECKED_CAST")
    fun parseEntityDataJson(json: String): List<EntityMetadata> {
        val root = SimpleJsonParser(json).parseValue() as? Map<String, Any?> ?: return emptyList()
        return root.entries.mapNotNull { (id, rawVal) ->
            val obj = rawVal as? Map<String, Any?> ?: return@mapNotNull null
            EntityMetadata(
                id = id,
                displayName = formatEnumLabel(id),
                isSwimmingMob = obj["is_swimming_mob"] as? Boolean ?: false,
                isFlyingMob = obj["is_flying_mob"] as? Boolean ?: false,
                spawnEggMaterial = obj["spawn_egg_material"] as? String,
                defaultSpawnRequirements = (obj["default_spawn_requirements"] as? List<*>)
                    ?.mapNotNull { it as? String } ?: emptyList(),
                breedingMaterials = (obj["breeding_materials"] as? List<*>)
                    ?.mapNotNull { it as? String } ?: emptyList(),
                spawnCategory = obj["spawn_category"] as? String ?: "MISC",
                standardEquipment = (obj["standard_equipment"] as? List<*>)
                    ?.mapNotNull { it as? String } ?: emptyList(),
            )
        }.sortedBy { it.displayName }
    }
}

private class SimpleJsonParser(private val text: String) {
    private var idx = 0

    fun parseValue(): Any? {
        skipWs()
        if (idx >= text.length) return null
        return when (text[idx]) {
            '{' -> parseObject()
            '[' -> parseArray()
            '"' -> parseString()
            't' -> { idx += 4; true }
            'f' -> { idx += 5; false }
            'n' -> { idx += 4; null }
            else -> parseNumber()
        }
    }

    private fun parseObject(): Map<String, Any?> {
        val map = LinkedHashMap<String, Any?>()
        idx++ // '{'
        skipWs()
        if (idx < text.length && text[idx] == '}') {
            idx++
            return map
        }
        while (idx < text.length) {
            skipWs()
            val key = parseString()
            skipWs()
            if (idx < text.length && text[idx] == ':') idx++
            val value = parseValue()
            map[key] = value
            skipWs()
            if (idx < text.length && text[idx] == ',') {
                idx++
            } else if (idx < text.length && text[idx] == '}') {
                idx++
                break
            } else {
                break
            }
        }
        return map
    }

    private fun parseArray(): List<Any?> {
        val list = ArrayList<Any?>()
        idx++ // '['
        skipWs()
        if (idx < text.length && text[idx] == ']') {
            idx++
            return list
        }
        while (idx < text.length) {
            list.add(parseValue())
            skipWs()
            if (idx < text.length && text[idx] == ',') {
                idx++
            } else if (idx < text.length && text[idx] == ']') {
                idx++
                break
            } else {
                break
            }
        }
        return list
    }

    private fun parseString(): String {
        idx++ // opening '"'
        val sb = StringBuilder()
        while (idx < text.length) {
            val ch = text[idx++]
            if (ch == '"') break
            if (ch == '\\' && idx < text.length) {
                val esc = text[idx++]
                when (esc) {
                    '"', '\\', '/' -> sb.append(esc)
                    'n' -> sb.append('\n')
                    'r' -> sb.append('\r')
                    't' -> sb.append('\t')
                    else -> sb.append(esc)
                }
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    private fun parseNumber(): Number {
        val start = idx
        while (idx < text.length && (text[idx].isDigit() || text[idx] in ".-+eE")) {
            idx++
        }
        val slice = text.substring(start, idx)
        return slice.toLongOrNull() ?: slice.toDoubleOrNull() ?: 0
    }

    private fun skipWs() {
        while (idx < text.length && text[idx].isWhitespace()) idx++
    }
}
