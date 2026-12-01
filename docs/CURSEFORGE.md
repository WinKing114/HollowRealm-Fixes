<!-- 自动生成：正本是同目录的 CURSEFORGE.html，改文案请改 HTML 再跑
     python tools/cf_html_to_md.py 重新生成本文件。不要手改这里。 -->

![Minecraft 1.20.1](https://img.shields.io/badge/Minecraft-1.20.1-5b9c51?style=flat)
  ![Forge 47.x](https://img.shields.io/badge/Forge-47.x-5b9c51?style=flat)
  ![Client and server](https://img.shields.io/badge/Side-Both-5b9c51?style=flat)
  ![MIT License](https://img.shields.io/badge/License-MIT-5b9c51?style=flat)

**HollowRealm Fixes repairs the crashes, broken mod integrations and keyboard input problems that show up when HollowRealm's mods run together.** It is built for that pack, and any 1.20.1 Forge setup running the same mods gets the same fixes. Recipes, loot, quests and balance stay exactly as they are.

## What it fixes

These problems do not come from one broken mod. They come from specific mods meeting each other inside one pack: a loot table filled by a dispenser instead of a player, a reload clearing a list that combat is still reading, two mods patching the same rendering code. Each entry below is a patch for one of those meetings, and it does nothing unless both sides are present.

- **Input method focus** — A Windows input method attached to the game window used to swallow your movement keys outside chat. It now attaches only while a text field has focus, switches to English when you type `/`, and Right Shift forces it on when you need it.
- **Chinese input in fullscreen** — Exclusive fullscreen hides the system candidate window, so you cannot pick a character. With the in-game overlay on, the mod draws the text you are composing and a numbered candidate list beside the caret.
- **Loot without a player** — Celestweaks expected a player when it filled a loot table, so a dispenser doing the same thing crashed the server. That lookup is optional now and the table fills normally.
- **Apotheosis socketing in JEI** — Socketing recipes had no JEI page, so you could not look up which gem goes with which gear. They now appear in JEI with the base item, the gem and the result linked.
- **Chat line spacing** — At the smallest spacing values the chat line height rounded down to zero and the next chat frame divided by zero, crashing the game. Those values are now caught before the division.
- **Goety focus cooldowns** — With nothing on cooldown, Goety still rebuilt a string from item data for every hotbar and inventory slot, every frame. The check now stops before that work.
- **FancyMenu world rendering** — FancyMenu tracked every matrix push and pop for its UI layouts, including while the 3D world was drawing. That tracking now switches off during world rendering and stays on for menus, HUD and screens.
- **L2 Hostility and KubeJS reloads** — A KubeJS reload could clear L2 Hostility's attack listeners while combat was reading them, crashing the game. The clear now runs under the same lock as combat.
- **Lodestone tooltips** — A background tooltip build and the render thread could read the same attribute map at the same time. They now take turns.
- **Illage and Spillage projectiles** — Its bone and axe projectiles are not living entities, so every throw wrote an attribute warning to the log. Those warnings are gone.
- **Collections of Optimizations with Structurify** — Collections of Optimizations patches Structurify's structure-overlap check, and its own toggle does not cover the Structurify builds in use. This mod disables only that one patch when the pair is installed.

## Compatibility and safety

Every mod this project patches is optional. Before a patch applies, it checks that its target mod is installed and is the build the patch was written for. If the target is missing, or a mod update changed it, the patch skips itself and writes one line to the log. The game starts either way: a skipped patch costs you that one fix, never a crash.

You can install it on the client, on the server, or on both. The input method and JEI fixes run on the client and skip themselves on a dedicated server, so a server install stays quiet about them. The loot, listener and attribute fixes also run on the server if you install it there.

If the separate IMBlocker mod is installed, this mod detects it and stands down instead of hooking the same methods twice. Nothing here edits recipes, loot tables, quests or balance, so it cannot change how the pack plays.

## Installation

Minecraft 1.20.1, Forge 47.x, Java 17. Put the jar in `mods/` on the client, and in `mods/` on the server as well if you want the server-side fixes there.

Keep one copy. Older HR Fixes jars use the same mod, so delete them before adding this one, or Forge will refuse to load both.

Input method settings are read from `config/hollowrealm-ime.json`, which is written with defaults on first launch. With Cloth Config installed you can edit the same settings from the mod list instead of the file.

## Links

Version-by-version changes are on the [releases page](https://github.com/WinKing114/HollowRealm-Fixes/releases), and the source is on [GitHub](https://github.com/WinKing114/HollowRealm-Fixes). If a patch skips itself or something still breaks, open an issue on [GitHub Issues](https://github.com/WinKing114/HollowRealm-Fixes/issues) with your `latest.log`, your Forge version and the versions of the mods involved.

## License

Licensed under the **MIT License**, both in the repository and inside the jar. This is an independent third-party compatibility project and is not affiliated with the authors of the patched mods.
