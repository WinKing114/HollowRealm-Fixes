# HollowRealm Fixes

<img alt="Minecraft 1.20.1" src="https://img.shields.io/badge/Minecraft-1.20.1-5b9c51?style=flat"> <img alt="Forge 47.x" src="https://img.shields.io/badge/Forge-47.x-5b9c51?style=flat"> <a href="https://github.com/WinKing114/HollowRealm-Fixes"><img alt="GitHub source" src="https://img.shields.io/badge/GitHub-Source-5b9c51?style=flat"></a> <a href="https://www.curseforge.com/minecraft/mc-mods/hollowrealm-fixes"><img alt="CurseForge project" src="https://img.shields.io/badge/CurseForge-Project-5b9c51?style=flat"></a>

HollowRealm Fixes patches the crashes, broken integrations and input problems that HollowRealm's mod set produces on Minecraft 1.20.1 with Forge. It leaves recipes, loot, quests and balance alone. Every patch checks the mod it targets and skips itself when that mod is missing or is not the build it was written against, so an updated mod costs one log line instead of a failed start.

- **Input method focus**: An IME attached to the game window eats movement keys outside chat. The mod attaches it only for focused text fields, switches to English on `/`, and Right Shift overrides.
- **Chinese input in fullscreen**: Exclusive fullscreen hides the system candidate window, so you cannot pick a character. With `enableIngameIME` on, the mod draws the composition and candidates beside the caret.
- **Loot tables filled without a player**: Celestweaks reads `THIS_ENTITY` as a required loot parameter, so a dispenser filling a table throws `NoSuchElementException`. The guard makes that lookup optional.
- **Apotheosis socketing in JEI**: Socketing recipes have no JEI category extension, so their example gear and gems are missing. The mod registers the extension and links base, gem and output.
- **Chat line spacing**: At the lowest spacing values the line height rounds to zero and the next chat render divides by zero. The guard replaces those values with `0.0`.
- **Goety focus cooldowns**: With no cooldown active, every hotbar and GUI slot still rebuilds a string from the item's NBT each frame. The guard returns before that work.
- **FancyMenu world rendering**: FancyMenu tracks every `PoseStack` push, pop, translate and scale for its UI layouts, including during 3D world rendering. The guard turns that tracking off while the world renders.
- **L2 Hostility and KubeJS reloads**: A KubeJS reload clears L2 Hostility's attack listeners while combat code iterates them. The mod runs that clear under the same lock.
- **Lodestone tooltips**: A background tooltip build and the render thread can walk the same attribute map at once. The callback is `synchronized` so they take turns.
- **Illage and Spillage projectiles**: Its bone and axe projectiles are not living entities, so every spawn logs an attribute validation warning. The mod cancels that check for those two ids.
- **Collections of Optimizations with Structurify**: CoO patches Structurify's structure-overlap check, and its own toggle does not cover audited Structurify builds. A guarded coremod disables only that mixin.

## Installation

Minecraft 1.20.1, Forge 47.x, Java 17. Put the JAR in `mods/` on the client, and on the server too if you want the loot, listener and attribute guards applied there; client-only patches skip on a dedicated server. Every patched mod is optional. Keep one JAR with mod ID `hollowrealm_performance_compat` and remove older `hr-fixes-*.jar` files. Input method settings are read from `config/hollowrealm-ime.json`, or edited in the Cloth Config screen when Cloth Config is installed.

[CurseForge](https://www.curseforge.com/minecraft/mc-mods/hollowrealm-fixes) | [Changelog](CHANGELOG.md) | [Issues](https://github.com/WinKing114/HollowRealm-Fixes/issues)

<a href="https://www.paypal.com/cgi-bin/webscr?cmd=_donations&amp;business=dubole114@gmail.com"><img alt="Donate via PayPal" src="https://img.shields.io/badge/PayPal-Donate-5b9c51?style=flat"></a>
