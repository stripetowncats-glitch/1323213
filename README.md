# The Abyss — Paper Plugin

**The Abyss** is a Paper server plugin for Minecraft Java **1.21.11**. It is a server plugin, not a Fabric/NeoForge client mod. Players join using an ordinary Minecraft client; no client mod or separate resource pack is required for the plugin's included features.

## Features

- A custom `theabyss:deep_ocean` dimension, supplied as a datapack embedded inside the plugin JAR.
- Build range from **Y=-320 to Y=63**. The seabed is shaped with deep ridges and trenches, with the broad seafloor centered around the lower part of the world so the Y=-240 Leviathan zone has actual water volume above the floor.
- A **5,000 × 5,000 block** world border centered at X=1000, Z=1000.
- The ocean is a separate custom dimension (it does not replace the Overworld at X=1000, Z=1000). Enter with `/abyss spawn` or `/abyss enter`; `/abyss return` leaves it. Teleporting or moving to Overworld X=1000, Z=1000 triggers entry automatically, at any Y level.
- Four craftable Deep Diver armor pieces. A full set grants Water Breathing and Dolphin's Grace while the player is underwater.
- Darkness effects at depth.
- Five deep-seabed research stations/laboratories with written books containing logs and lore.
- Depth-based creatures: harmless Drifters and Lantern Rays, curious/watching Trench Stalkers, and a large Leviathan that only hunts when both it and its target are at Y=-240 or lower and within 13 blocks.

## Paper plugin limitations

Paper plugins cannot add client-side entity renderers or custom geometry like a Fabric/NeoForge mod. This plugin represents creatures using scaled vanilla models (squid, glow squid, guardian, elder guardian) and the suit as dyed leather armor with custom names/lore and plugin data. Custom creature textures and bespoke armor models are not included. No resource pack is needed for the included vanilla-model implementation.

The custom dimension is loaded through Paper's embedded-datapack discovery API and plugin bootstrapper. Paper documents this API as experimental, so keep the server on Paper 1.21.11 and back up your world before testing. See the official Paper docs: https://docs.papermc.io/paper/dev/lifecycle/datapacks/ and https://docs.papermc.io/paper/dev/getting-started/paper-plugins/.

## Requirements

- Paper **1.21.11** (not Spigot or a Bukkit-only server).
- Java **21**.

## Build the JAR on GitHub

1. Download and extract this project ZIP on your computer.
2. Create a new GitHub repository.
3. Open the extracted `TheAbyss-Paper` folder. Upload the **contents inside that folder** to the root of your GitHub repository. The repository root must directly contain `build.gradle`, `settings.gradle`, `src/`, and `.github/`. Do **not** upload this source ZIP as a single file.
4. Commit the upload. The included `.github/workflows/build.yml` automatically starts a build.
5. In GitHub, open **Actions**, then the latest **Build The Abyss Paper Plugin** run.
6. When it succeeds, download the artifact named `TheAbyss-Paper-1.0.0`. Extract the artifact ZIP to get `TheAbyss-Paper-1.0.0.jar`.

The workflow builds the source directly. It does not try to unzip another source archive, so the earlier “cannot find or open ZIP” issue does not apply.

## Install on your Paper server

1. Stop the server and back up the server world.
2. Put `TheAbyss-Paper-1.0.0.jar` in the server's `plugins/` folder.
3. Start the server. Paper should discover and enable the embedded datapack during startup; the plugin then creates/loads the custom dimension.
4. Check the console for `The Abyss is ready` and confirm the minimum height is `-320`.
5. Use `/abyss spawn` (or `/abyss enter`) to enter the separate ocean dimension. The ocean is not visible by simply teleporting to X=1000, Z=1000 in the Overworld. Automatic entry triggers when moving to Overworld X=1000, Z=1000 at Y>=30. Use `/abyss return` to leave.
6. If the dimension did not load, inspect earlier datapack/registry messages in the console and use `/abyss setup` after addressing them.

## Diving suit recipes

Craft in a crafting table. `L` = leather, `C` = copper ingot, `G` = glass pane.

- Helmet: `LCL / LGL / C C`
- Chestplate: `LCL / CLC / LLL`
- Leggings: `LLL / L L / L L`
- Boots: `L L / C C`

## Commands

- `/abyss spawn` — teleport to the ocean spawn in the custom dimension.
- `/abyss enter` — same as `/abyss spawn`.
- `/abyss return` — return to the Overworld.
- `/abyss setup` — retry loading/creating the custom dimension and report its height.
- `/abyss status` — show whether the dimension loaded, its height range, and the block at the water spawn.
- `/abyss info` — show basic directions.

## Source layout

- `src/main/java/com/theabyss/` — Paper plugin logic.
- `src/main/resources/paper-plugin.yml` — Paper plugin descriptor and bootstrapper declaration.
- `src/main/resources/pack/` — embedded datapack defining the deep ocean dimension and world generation.
- `.github/workflows/build.yml` — GitHub Actions build workflow.

This archive is the source project, **not a precompiled or in-game-tested JAR**. GitHub Actions must complete successfully before installing it. The plugin's world-generation datapack also needs a live Paper 1.21.11 test before it can be considered fully verified.
