# RoseStacker Console (Android)

An interactive Android (Kotlin + Jetpack Compose) simulation console, spawner condition tester, entity catalog, and `config.yml` workbench built from the RoseStacker Minecraft plugin's core rules and `entity_data.json` dataset.

## Features

- **World Stack Simulator**: Simulate stacked entities, spawners, blocks, and ground items with live tick loops, merge-radius/chunk merging, multikill (`5`, `25%`, `5-50%`) and kill-entire-stack damage causes, loot approximation thresholds, and the Stack Tool compatibility comparator.
- **Spawner Spawn Condition Diagnostics**: Live evaluation of RoseStacker's 16 spawn condition tags (`darkness`, `total-darkness`, `lightness`, `fluid`, `block`, `block-exception`, `above-sea-level`, `below-sea-level`, `above-y-axis`, `below-y-axis`, `biome`, `on-ground`, `air`, `skylight-access`, `no-skylight-access`, `max-nearby-entities`) against interactive world environment controls.
- **Entity Registry (`entity_data.json`)**: Searchable catalog of all 75+ Minecraft entities shipped with RoseStacker.
- **Configuration & YAML Generator**: Live editor for RoseStacker settings with instant `config.yml` preview and clipboard copy.
- **Command Console (`/rs`)**: Interactive emulator supporting `/rs help`, `/rs stats`, `/rs give`, `/rs clearall`, `/rs stacktool`, and `/rs reload`.

## Build & Test

```bash
gradle testDebugUnitTest assembleDebug
```
