# HollowRealm Fixes

<img alt="Minecraft 1.20.1" src="https://img.shields.io/badge/Minecraft-1.20.1-5b9c51?style=flat"> <img alt="Forge 47.x" src="https://img.shields.io/badge/Forge-47.x-5b9c51?style=flat"> <a href="https://github.com/WinKing114/HollowRealm-Fixes"><img alt="GitHub source" src="https://img.shields.io/badge/GitHub-Source-5b9c51?style=flat"></a> <a href="https://www.curseforge.com/minecraft/mc-mods/hollowrealm-fixes"><img alt="CurseForge project" src="https://img.shields.io/badge/CurseForge-Project-5b9c51?style=flat"></a>

HollowRealm Fixes repairs the crashes, broken mod integrations and keyboard input problems that only appear once HollowRealm's mods run together on Minecraft 1.20.1 with Forge. It leaves recipes, loot, quests and balance alone.

## What it fixes

- **Input method focus**: A Windows input method attached to the game window used to swallow your movement keys outside chat. It now attaches only while a text field has focus, switches to English when you type `/`, and Right Shift forces it on when you need it.
- **Chinese input in fullscreen**: Exclusive fullscreen hides the system candidate window, so you cannot pick a character. With the in-game overlay turned on, the mod draws the text you are composing and a numbered candidate list beside the caret.
- **Loot without a player**: Celestweaks expected a player when it filled a loot table, so a dispenser doing the same thing crashed the server. That lookup is now optional and the table fills normally.
- **Apotheosis socketing in JEI**: Socketing recipes had no JEI page, so you could not look up which gem goes with which gear. They now appear in JEI with the base item, the gem and the result linked.
- **Chat line spacing**: At the smallest spacing values the chat line height rounded down to zero and the next chat frame divided by zero, crashing the game. Those values are now caught before the division.
- **Goety focus cooldowns**: With nothing on cooldown, Goety still rebuilt a string from item data for every hotbar and inventory slot, every frame. The check now stops before that work.
- **FancyMenu world rendering**: FancyMenu tracked every matrix push and pop for its UI layouts, including while the 3D world was drawing. That tracking now switches off during world rendering and stays on for menus, HUD and screens.
- **L2 Hostility and KubeJS**: A KubeJS reload could clear L2 Hostility's attack listeners while combat was reading them, crashing the game. The clear now runs under the same lock as combat.
- **Lodestone tooltips**: A background tooltip build and the render thread could read the same attribute map at the same time. They now take turns.
- **Illage and Spillage projectiles**: Its bone and axe projectiles are not living entities, so every throw wrote an attribute warning to the log. Those warnings are gone.
- **Collections of Optimizations with Structurify**: CoO patches Structurify's structure-overlap check, and its own toggle does not cover the Structurify builds in use. The mod now disables only that one patch when the pair is installed.

## Compatibility and safety

Every mod this project patches is optional. Before a patch applies, it checks that its target mod is installed and is the build the patch was written for. If the target is missing, or a mod update changed it, the patch skips itself and writes one line to the log. The game starts either way: a skipped patch costs you that one fix, never a crash.

You can install it on the client, on the server, or on both. The input method and JEI fixes run on the client and skip themselves on a dedicated server; the loot, listener and attribute fixes also run on the server if you install it there.

If the separate IMBlocker mod is installed, this mod detects it and stands down instead of hooking the same methods twice.

## Installation

Minecraft 1.20.1, Forge 47.x, Java 17.

Put the jar in `mods/`. Keep one copy: delete any older HR Fixes jar first, since Forge will not load two copies of the same mod.

Input method settings are read from `config/hollowrealm-ime.json`, which is written with defaults on first launch. With Cloth Config installed you can edit the same settings in game.

## Links

[CurseForge](https://www.curseforge.com/minecraft/mc-mods/hollowrealm-fixes) | [Changelog](CHANGELOG.md) | [Technical changelog](docs/CHANGELOG-TECHNICAL.md) | [Issues](https://github.com/WinKing114/HollowRealm-Fixes/issues)

<a href="https://www.paypal.com/cgi-bin/webscr?cmd=_donations&amp;business=dubole114@gmail.com"><img alt="Donate via PayPal" src="https://img.shields.io/badge/PayPal-Donate-5b9c51?style=flat"></a>
