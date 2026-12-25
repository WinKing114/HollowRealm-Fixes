# Changelog

All notable changes to HollowRealm Core (formerly HollowRealm Fixes / HR Fixes). These are player-facing notes; class names, tests, artifact hashes and verification scope are in [docs/CHANGELOG-TECHNICAL.md](docs/CHANGELOG-TECHNICAL.md).

## [2.7.0] - 2026-12-25

Renames the mod display title to HollowRealm Core, absorbs the standalone Enigmatic brewing compatibility fix and Critters shipwreck clam repair, and adds targeted compatibility fixes for Goety Refresh, ROACW, Featurify, Balm, and FastJEI 2.5.

### Added

- **Enigmatic brewing compatibility**: Merges the standalone `hr-brew-compat` fixes for Enigmatic Legacy `2.30.1` + Enigmatic Addons `1.2.7` so brewing recipes register in the expected order and match `EnigmaticPotion` NBT tags exactly. Yields automatically if the legacy standalone `hr_brew_compat` patch is temporarily co-installed.
- **Critters shipwreck clam repair**: Takes over the Critters and Companions `2.3.5` clam loot-condition repair from HollowRealm Tweaks (`hollowrealm_performance_compat:data_fixes`), leaving higher-priority custom datapacks and legacy Tweaks owners untouched.
- **Goety Refresh overlay pack**: Fixes the overlay resource pack root in Goety Refresh `m1.14-hotfix-2` on the client so overlay models, textures, and language assets load cleanly.
- **ROACW empty block tag**: Neutralizes only ROACW `1.2.4`'s zero-byte `minecraft:needs_iron_tool` block tag contribution without altering other tag entries or pack merge order.
- **Featurify preload guards**: Registers native Twilight Forest `4.3.2508` commands inside Featurify `2.0.17`'s temporary client preload dispatcher and guards Balm `7.3.44`'s temporary preload null-server lookup without changing normal world generation.

### Changed

- **Display name**: Renamed to **HollowRealm Core** while keeping mod ID `hollowrealm_performance_compat` unchanged (replace old HollowRealm Fixes instead of co-installing).
- **Jade, JEI, and Iron's Spellbooks version coverage**: Extends audited compatibility checks to cover Jade `11.13.4+forge` (alongside `11.13.3+forge`), JEI `15.56.0.205` runtime leak cleanup (alongside `15.75.0.244`), Iron's Spellbooks `1.20.1-3.16.5` Arcane Anvil JEI compaction (preserving focused single-scroll lookups alongside `1.20.1-3.16.4`), and FastJEI `2.4` / `2.5` against JEI `15.75.0.244` (leaving FastJEI `2.5` × JEI `15.56.0.205` untouched).
- **Verification scope**: Offline reproducible Java 17 build and 50/50 JUnit 5 unit tests pass against audited dependency inputs; isolated client and dedicated-server runtime verification for updated targets is tracked separately by QA.

## [2.6.0] - 2026-12-06

This update restores Covenant of the Seven event handlers when RevelationFix strips their registration and keeps Esotera's screens within the available GUI space.

- **Covenant of the Seven** — Restores gameplay event handlers through Forge when the affected mods are present. The concept-holder screen still needs a separate fix in the affected setup.
- **Esotera** — Reduces the GUI scale for affected screens when space is tight. The previous scale is restored when the screen closes.
- **KeyBind Bundles** — Copies a pack-provided default only when the player's preset file is missing.
- **Windows IME** — Removes the built-in input method integration from 2.4.0.
- **Verification** — Minecraft 1.20.1 / Forge 47.4.29. The HollowRealm client started, entered a world, saved and exited. Dedicated server and multiplayer are pending.

## [2.4.0] - 2026-11-28

Input methods are now configurable, Chinese input works in exclusive fullscreen, and the structure-overlap fix covers a newer Collections of Optimizations.

### Added

- **Settings**: input method handling now has its own config, written to `config/hollowrealm-ime.json` on first launch. It holds the screen allow and block lists, the English behaviour, the command prefix and the unlock key, and Cloth Config users get an in-game screen in English and Chinese.
- **In-game input display**: with the overlay on, the text you are composing and a numbered candidate list are drawn beside the caret, so Chinese input works in exclusive fullscreen where the system candidate window cannot appear.
- **Right Shift unlock**: Right Shift forces the input method on inside any screen, whatever the allow and block lists say. It clears when the screen closes.
- **Caret and scale**: composition and candidate windows now open at the caret, and composition text uses the GUI line height, so it follows your GUI scale instead of staying at the system font size.
- **Command prefix**: typing `/` switches to English on the same keystroke, not the next one.

### Fixed

- **English mode**: when English is handled by detaching the input method, or the conversion API is off, the input method now actually detaches instead of staying in Chinese.

## [2.3.0] - 2026-11-28

Internal build, not published to CurseForge: the first version with the Windows input method guard.

### Added

- **Input method focus**: the input method now attaches only while a text field has focus and detaches otherwise, so movement keys work again outside chat. This build has no settings file, overlay or unlock key yet.
- **Illage and Spillage log spam**: its bone and axe projectiles are not living entities, so every throw wrote an attribute warning. One session logged 768 of those lines; now it logs none.

### Changed

- **Double-patched world rendering**: when Collections of Optimizations ships its own world-rendering patch, this mod stands down so the same code is not patched twice. CoO 6.0.6 joins the checked list.

## [2.2.1] - 2026-11-26

Fixes a crash when opening Lootr chests.

### Fixed

- **Lootr chests**: opening a Lootr chest or filling its loot crashed the game with a missing method error, because the mod called a method by the wrong internal name. It now calls the right one.
- **Checked before patching**: the loot patch now checks the method it needs against the game's own classes first and skips itself if it does not match, so the same mismatch cannot come back.

## [2.2.0] - 2026-11-26

Stops dispensers from crashing the server when they fill a loot table, and keeps the FancyMenu fix working after the FancyMenu 3.11.0 update.

### Fixed

- **Dispenser loot**: a dispenser or another non-player block filling a loot table crashed the server, because Celestweaks required a player that was not there. That lookup is optional now and the table fills normally.
- **FancyMenu 3.11.0**: the world-rendering fix now covers FancyMenu 3.11.0, so the saving keeps applying after that update.

## [2.1.0] - 2026-11-21

Cuts the per-frame cost of Goety cooldown checks and FancyMenu world rendering.

### Changed

- **Goety cooldowns**: with nothing on cooldown, Goety still rebuilt a string from item data for every hotbar and inventory slot, every frame. The check now stops before that work, which removes about 51 MB/s of allocation and 3.6% of render thread time.
- **Goety item checks**: cooldown checks for items, not just for stacks, now also stop early when nothing is on cooldown.
- **Goety capability lookups**: looking up a capability on a player or a mob no longer creates a throwaway object when it has none, and two duplicate lookups per check became one.
- **FancyMenu world rendering**: FancyMenu tracked every matrix push and pop for its UI layouts even while the 3D world drew, about 20 MB/s of allocation and 3.0% of render thread time. That tracking now stops during world rendering and resumes for menus, HUD and screens.

## [2.0.1] - 2026-11-19

A clean rebuild, with a tighter chat line-spacing fix and a faster JEI socketing page.

### Changed

- **JEI socketing page**: the page now builds its item lists once and reuses them, about 20 times faster on a cache hit than rebuilding them for every slot.
- **Clean rebuild**: the mod was rebuilt from full source with a reproducible build, so the jar can be rebuilt from the source in the repository.

### Fixed

- **Chat line spacing**: the guard missed a few odd spacing values, including negative values between -1.0 and 0 and values that are not finite numbers. Those are covered now.
- **Apotheosis adventure module**: the JEI socketing page now skips itself cleanly when Apotheosis's adventure module is off, instead of showing a broken page.

## [2.0.0] - 2026-11-15

Renamed from HR Fixes to HollowRealm Fixes, with four patches that no longer did anything removed.

### Changed

- **New name**: the mod is now called HollowRealm Fixes. The name on the mod list changes; the code is the same as the pre-rename build, minus the four patches below.
- **Four patches removed**: the Goety Awaken, Goety Ominous, Eternal Starlight and Quest Enhance panel patches were inactive or untested, so they are gone. Nothing you could see in game changes.
- **Everything else stays**: the L2 Hostility / KubeJS, Apotheosis / JEI, Lodestone tooltip and chat line-height patches remain, and so does the Collections of Optimizations structure-overlap fix.

## [1.2.0] - 2026-11-03

Adds the chat line-spacing crash fix and the L2 Hostility / KubeJS reload fix.

### Added

- **Chat line spacing**: with the lowest spacing values the chat line height rounded down to zero and the next chat frame divided by zero, crashing the game. Those values are now caught before the division.
- **L2 Hostility and KubeJS**: a KubeJS reload could clear L2 Hostility's attack listeners while combat was reading them. The clear now runs under the same lock as combat.

### Changed

- **Compatibility checks**: every patch still checks the target mod's version and build before it applies.

## [1.1.4] - 2026-10-31

Clearer patch logging, plus smaller passes on the tooltip fix and the JEI socketing cache.

### Changed

- **Patch log**: each patch now writes one clear line saying whether it applied or skipped, which makes a support log easy to read.
- **Tooltip fix timing**: the Lodestone tooltip fix now installs its synchronization at the right point in loading, so it applies reliably.
- **JEI socketing cache**: the socketing page reuses its example items instead of rebuilding them.
- **Nothing removed**: every earlier patch is still here, and so is the Collections of Optimizations / Structurify workaround.

## [1.1.3-rc.1] - 2026-10-24

Adds the Lodestone tooltip fix.

### Added

- **Lodestone tooltips**: a background tooltip build and the render thread could read the same attribute map at the same time. They now take turns, so the two no longer collide while a tooltip is being built.

### Changed

- **Nothing removed**: every earlier patch is still here, and so is the Collections of Optimizations / Structurify workaround.

## [1.1.2-rc.1] - 2026-10-18

No new patches: this build changes how the mod checks a target mod before applying one.

### Changed

- **Stricter checks**: the mod checks a target mod more carefully before a patch applies, so a build that does not match results in a skipped patch and one log line.
- **Same patches**: the six patches from the previous build are unchanged: Eternal Starlight attachment, Goety Awaken worldgen, Goety Ominous worldgen, FTB Quests / Quest Enhance panel, and the two Apotheosis / JEI socketing patches.

## [1.1.1-rc.1] - 2026-10-13

Patches now check the target mod before applying, instead of requiring a fixed mod list at load.

### Added

- **Compatibility checks**: each patch checks that its target mod is present and is the right build before it applies, instead of locking the whole mod to one exact set of mods at startup.

### Changed

- **Wider Forge range**: the mod accepts Forge 47.4.16 and later in the 47.x line, instead of one exact build.
- **Not yet covered**: the Collections of Optimizations 4.8 pairing with Structurify was not covered in this build. The workaround itself stays in place.

## [1.1.0] - 2026-10-12

Apotheosis socketing recipes now show up in JEI, and empty FTB Quests panels get handled.

### Added

- **Apotheosis socketing in JEI**: socketing recipes now appear in JEI with their example gear and gems, and the base item, gem and result are linked.
- **Quest panels**: FTB Quests / Quest Enhance panels that open empty are now handled by the mod.
- **CoO and Structurify**: the workaround for the structure-overlap conflict now also covers the Collections of Optimizations 4.6 and 6.5 builds.

## [1.0.0-rc.1] - 2026-10-11

The first published build.

### Added

- **Eternal Starlight**: client-side attachment handling for the mod is patched.
- **Goety worldgen**: Goety Awaken and Goety Ominous get random-source patches for their world generation.
- **CoO and Structurify**: a workaround that disables only the conflicting structure-overlap patch when Collections of Optimizations runs with Structurify.
