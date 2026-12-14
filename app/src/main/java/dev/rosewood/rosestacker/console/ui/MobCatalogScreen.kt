package dev.rosewood.rosestacker.console.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.rosewood.rosestacker.console.engine.EntityCatalog
import dev.rosewood.rosestacker.console.engine.EntityMetadata

private enum class MobCategoryFilter(val label: String) {
    ALL("All"),
    MONSTER("Monsters"),
    ANIMAL("Animals"),
    WATER("Aquatic"),
    MISC("Misc"),
}

@Composable
fun MobCatalogScreen(
    catalog: List<EntityMetadata>,
    onQuickPlaceSpawner: (String) -> Unit,
    onQuickSpawnEntity: (String) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(MobCategoryFilter.ALL) }

    val filtered = remember(catalog, query, category) {
        val q = query.trim().lowercase()
        catalog.filter { mob ->
            val matchesQuery = q.isEmpty() ||
                mob.displayName.lowercase().contains(q) ||
                mob.id.lowercase().contains(q) ||
                mob.defaultSpawnRequirements.any { it.lowercase().contains(q) }

            val matchesCategory = when (category) {
                MobCategoryFilter.ALL -> true
                MobCategoryFilter.MONSTER -> mob.spawnCategory == "MONSTER"
                MobCategoryFilter.ANIMAL -> mob.spawnCategory == "ANIMAL"
                MobCategoryFilter.WATER -> mob.spawnCategory.startsWith("WATER") || mob.spawnCategory == "AXOLOTL"
                MobCategoryFilter.MISC -> mob.spawnCategory == "MISC" || mob.spawnCategory == "AMBIENT"
            }

            matchesQuery && matchesCategory
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
    ) {
        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = SlateMuted) },
            placeholder = { Text("Search mobs or spawn tags (e.g. Axolotl, water)...") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            MobCategoryFilter.entries.forEach { option ->
                val selected = option == category
                Surface(
                    onClick = { category = option },
                    shape = MaterialTheme.shapes.small,
                    color = if (selected) RosePrimary else SlateSurface,
                    border = BorderStroke(1.dp, if (selected) RosePrimary else SlateBorder),
                ) {
                    Text(
                        text = option.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selected) SlateSurface else SlateInk,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = "Showing ${filtered.size} of ${catalog.size} entities from entity_data.json",
            style = MaterialTheme.typography.labelSmall,
            fontFamily = FontFamily.Monospace,
            color = SlateMuted,
        )

        Spacer(modifier = Modifier.height(8.dp))

        if (filtered.isEmpty()) {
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
                    Text(
                        text = "No matching entities",
                        style = MaterialTheme.typography.titleSmall,
                        color = SlateInk,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    TextButton(
                        onClick = {
                            query = ""
                            category = MobCategoryFilter.ALL
                        }
                    ) {
                        Text("Clear Filters")
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(filtered, key = { it.id }) { mob ->
                    MobCatalogCard(
                        mob = mob,
                        onPlaceSpawner = { onQuickPlaceSpawner(mob.id) },
                        onSpawnEntity = { onQuickSpawnEntity(mob.id) },
                    )
                }
            }
        }
    }
}

@Composable
private fun MobCatalogCard(
    mob: EntityMetadata,
    onPlaceSpawner: () -> Unit,
    onSpawnEntity: () -> Unit,
) {
    val movement = when {
        mob.isFlyingMob -> "Flying"
        mob.isSwimmingMob -> "Swimming"
        else -> "Ground"
    }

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
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = mob.displayName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = SlateInk,
                    )
                    Text(
                        text = "${mob.id} · ${EntityCatalog.formatEnumLabel(mob.spawnCategory)} · $movement",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        color = SlateMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = if (mob.defaultSpawnRequirements.isNotEmpty()) {
                    "Conditions: ${mob.defaultSpawnRequirements.joinToString(" · ")}"
                } else {
                    "Conditions: None (always valid)"
                },
                style = MaterialTheme.typography.bodySmall,
                fontFamily = if (mob.defaultSpawnRequirements.isNotEmpty()) FontFamily.Monospace else FontFamily.Default,
                color = SlateInk,
            )

            if (mob.breedingMaterials.isNotEmpty()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Breeding: ${mob.breedingMaterials.take(4).joinToString(", ") { EntityCatalog.formatEnumLabel(it) }}",
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            } else if (mob.standardEquipment.isNotEmpty()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Standard Gear: ${mob.standardEquipment.joinToString(", ") { EntityCatalog.formatEnumLabel(it) }}",
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateMuted,
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = SlateBorder)
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onPlaceSpawner,
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.padding(end = 4.dp))
                    Text("Spawner", maxLines = 1)
                }
                OutlinedButton(
                    onClick = onSpawnEntity,
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.padding(end = 4.dp))
                    Text("Entity Stack", maxLines = 1)
                }
            }
        }
    }
}
