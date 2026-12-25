> This file is the maintainer-facing engineering record for HollowRealm Core (formerly HollowRealm Fixes): class names, test names, artifact hashes and verification scope. Player-facing release notes are in [CHANGELOG.md](../CHANGELOG.md) at the repository root.

---

# Changelog

All notable changes to **HollowRealm Core** (formerly **HollowRealm Fixes** / **HR Fixes**, mod ID `hollowrealm_performance_compat`) are documented here using [Keep a Changelog](https://keepachangelog.com/en/1.1.0/) conventions. Historical entries (`1.0.0-rc.1` – `2.0.0`) were verified against published JAR binaries, Git commits/tags, and CurseForge file records.

## [2.7.0] - 2026-12-25

Display-name transition to **HollowRealm Core**, consolidation of Enigmatic brewing and Critters clam compatibility, four targeted boundary guards (Goety Refresh, ROACW, Featurify × Twilight Forest, Featurify × Balm), and FastJEI 2.5 × JEI 15.75 support.

### Added

- **Enigmatic brewing consolidation** (`DeferredEnigmaticAddonsMixin`, `ExactEnigmaticPotionInputMixin`): Gated all-or-nothing on Enigmatic Legacy `2.30.1` + Enigmatic Addons `1.2.7` bytecode fingerprints; defers `EnigmaticAddons` recipe registration until after parallel setup workers and filters `AddonBrewingRecipe` potion inputs by `EnigmaticPotion` NBT without mutating `Ingredient`. Yields both Mixins when legacy `hr_brew_compat` is co-installed.
- **Critters clam repair migration** (`CoreDataFixesEffectiveResourcesMixin`, `CoreDataFixes`, pack `hollowrealm_performance_compat:data_fixes`): Rewrites the three `neoforge:loot_table_id` entries in audited `crittersandcompanions:loot_modifiers/inject_clams.json` to `forge:loot_table_id` only when the effective resource matches the audited SHA-256 and no higher-priority custom pack or legacy Tweaks owner takes precedence.
- **Boundary guards**:
  - `GoetyRefreshOverlayPackMixin` (client): Fixes `com.chronaljade.client.OverlayPackFinder` overlay resource root for audited Goety Refresh `m1.14-hotfix-2`.
  - `RoacwEmptyTagMixin` (common): Ignores only the exact zero-byte `data/minecraft/tags/blocks/needs_iron_tool.json` contribution from ROACW `1.2.4` inside `TagLoader`, leaving non-empty user/mod contributions and vanilla error handling intact.
  - `FeaturifyTFCommandsMixin` (client): Registers native Twilight Forest `4.3.2508` commands inside Featurify `2.0.17`'s temporary `ServerFunctionLibrary` preload dispatcher only on the audited preload call stack.
  - `BalmWorldGenNullServerGuardMixin` (client): Skips only `ForgeBalmWorldGen`'s failing temporary biome feature lookup when `server == null` on Featurify `2.0.17`'s preload stack with Balm `7.3.44`.
- **Additional client & compatibility components retained from 2.6.x**: `FastJeiTypedItemStackCanceller` (MixinSquared `MixinCanceller`), `JeiRuntimeLeakCleanupMixin`, `ArcaneAnvilJeiRecipeMixin`, `ApotheosisAugmentingScreenMixin`, `JadeModernUIFontMixin`, `JadeTooltipHorizontalClampMixin`, `FontSplitterAccessor`, `TESModernUITextMixin`, `EsoteraScreenScaleMixin`, `CovenantEventRestore`, `CovenantClientSetupRestore`, and `KeyBindBundlesDefaultGuard`.

### Changed

- Keep mod ID `hollowrealm_performance_compat` and update `displayName` / `Implementation-Title` to `HollowRealm Core` (`2.7.0`), packaging `LICENSE` (MIT) and `MIGRATED-COMPAT-NOTICE.md`.
- Extend per-version exact SHA-256 gates in `HRFixesMixinPlugin`:
  - `FontSplitterAccessor`, `JadeModernUIFontMixin`, `JadeTooltipHorizontalClampMixin`: cover both Jade `11.13.3+forge` and `11.13.4+forge` (`JadeFont.class` and `TooltipRenderer.class` are byte-identical across both builds).
  - `JeiRuntimeLeakCleanupMixin`: cover both JEI `15.56.0.205` and `15.75.0.244` with per-version `JeiStarter.class` SHA-256 verification while keeping `FastJeiTypedItemStackCanceller` strictly gated to FastJEI `2.4`/`2.5` × JEI `15.75.0.244` (`KEEP` on `15.56.0.205`).
  - `ArcaneAnvilJeiRecipeMixin` & `ArcaneAnvilJeiCompat`: cover both Iron's Spellbooks `1.20.1-3.16.4` and `1.20.1-3.16.5` (including `ArcaneAnvilImbueHandler.class` SHA-256 verification and preserving focused single-scroll `imbueScrolls` queries in `3.16.5`) across audited JEI `15.56`/`15.57`/`15.75`.

*Verification scope: Offline reproducible Java 17 build (`build.py`) against Forge `47.4.29` passes 50 / 50 JUnit 5 tests and structural self-checks (0 failures, 0 errors). Isolated client and dedicated-server runtime verification for the newly added v3 version targets is tracked separately by QA.*

## [2.4.0] - 2026-11-28

Configurable Windows input-method handling, an in-game composition and candidate display for fullscreen play, and compatibility with Collections of Optimizations 6.0.8.

### Added

- Add the persisted IME settings file (`ImeConfig`, `config/hollowrealm-ime.json`), written with defaults on first launch and reloaded on start: `basicSettings` (`enabled`, `screenWhitelist`, `screenBlacklist`, `enableScreenRecovering`, `recoveredScreens`, `englishStateImpl` as `CONVERSION_STATUS` / `DISABLE_IM` / `RIME`, `primaryEnglishState` as `CJK` / `ENG`), `advanceSettings` (`commandPrefixRegex` default `^/`, `enableUnlockKey`) and `windowsCompatibilitySettings` (`enableConversionStatusApi`, `enableCursorPositionTracking`, `enableCompositionFontTweaks`, `enableIngameIME`).
- Add the temporary unlock key (`ImeClientTracker.UNLOCK_IME_KEY`, `key.hrfixes.unlock_ime` in `key.categories.hrfixes`, bound to `GLFW_KEY_RIGHT_SHIFT`), which forces IME attachment while a screen is open regardless of whitelist or blacklist and clears when the screen closes or the config reloads.
- Add the in-game composition overlay (`ImeOverlayRenderer`), which draws the pending preedit string and a numbered candidate list beside the caret when `enableIngameIME` is on, so Chinese input stays usable in exclusive fullscreen where the system candidate window cannot be displayed.
- Show a `中` / `EN` badge for 1400 ms after each state change when `enableIngameIME` is off.
- Add the Cloth Config screen (`ImeClothConfigScreen`), registered only when `cloth_config` is loaded, with `en_us` / `zh_cn` strings under `text.autoconfig.hrfixes_ime.*`.
- Add the `ChatScreen` prefix hook (`ImeChatScreenMixin`), which re-evaluates IME state after `ChatScreen.m_7933_` (key) and `m_6375_` (mouse), so the keystroke that completes a `^/` prefix already switches to English.
- Add Collections of Optimizations `6.0.8` to the audited CoO versions of the CoO × Structurify structure-overlap gate (`HRFixesMixinPlugin.shouldDisableStructurifyOverlap`).

### Changed

- Expand `WindowsImm32Bridge` from attach/detach into the full IMBlocker-compatible set: `ImmGet/SetConversionStatus`, `ImmSetCompositionWindow` and `ImmSetCandidateWindow` at the caret, `ImmGet/SetCompositionFontW`, and a `SetWindowLongPtrW` / `CallWindowProcW` window-procedure hook for `WM_IME_SETCONTEXT`, `WM_IME_START/COMPOSITION/ENDCOMPOSITION` and `WM_IME_NOTIFY` (reads the candidate list through `ImmGetCandidateListW` and strips `ISC_SHOWUICANDIDATEWINDOW`).
- Re-apply the conversion mode 60 ms after the IME opens on the `HRFixes-IME-Conversion` worker, and disable the guard with one warning instead of retrying after a native error.
- Decide IME state in `ImeFocusController` from config: whitelist/blacklist, fullscreen text screens (`ChatScreen`, `AbstractSignEditScreen`, `BookEditScreen`, `AbstractCommandBlockEditScreen`), focused vanilla text fields and FTB Library widgets, with English mode on a command prefix or `primaryEnglishState = ENG`, and push native state only when the desired state changes or on `forceSync`.
- Track text widgets in JEI, SophisticatedCore, Ars Nouveau and FancyMenu screens in addition to vanilla `EditBox` / `MultiLineEditBox` and FTB Library `ScreenWrapper` / `TextBox` / `MultilineTextBox`.
- Stand all four IME Mixins down with a log line when an external `imblocker` mod is installed, so the two cannot hook the same methods.

### Fixed

- Detach the IME for English when `englishStateImpl = DISABLE_IM` or `enableConversionStatusApi` is off, instead of leaving it in Chinese mode.
- Log a warning and fall back to `^/` when `commandPrefixRegex` is invalid, instead of failing to load the config.
- Size composition text to the GUI line height instead of the OS default font size (`lfHeight` = `-clamp(lineHeightPx, 12, 48)`), so it follows GUI scale instead of staying at the system size.
- Record every screen the guard sees into `recoveredScreens` and persist it when `enableScreenRecovering` is on, so a screen that misbehaves with the IME can be identified without a debug build.

*Verification: 16 / 16 JUnit 5 tests pass via `python -X utf8 build.py`, including `supportsWhitelistBlacklistPrimaryEnglishDisableImAndUnlockHotkey` and `togglesImeOnlyOnStateTransitionsAndDisablesInWorld`. Mixin gating is asserted against the real installed mod bytecode in two places: the twelve hot-path guards in `enablesAllElevenLiveMixinsAgainstRealInstalledModBytes` (test name kept from 2.1.0), and the Illage guard plus the four IME Mixins in `synchronizesLodestoneLambdaAndTransformsFancyMenuPoseStackIdempotently`, together with the CoO 6.0.8 × Structurify 2.0.43 overlap gate. Benchmarks unchanged: Goety focus cooldown 5.03×, socketing cache 40.43×. `HollowRealm-Fixes-2.4.0.jar` is 90,851 B with SHA-256 `51c1fba96e0aa4fb523fc6f8f984b30698a1f95a5bf03b6782541d20d42086ce` and 17 live Mixins, deployed to the HollowRealm instance on 2026-11-28. Pending in game: real Chinese IME typing and candidate following, the Right Shift unlock, the `enableIngameIME` overlay in exclusive fullscreen, and the Cloth Config screen.*

## [2.3.0] - 2026-11-28

Internal build deployed to the HollowRealm instance; not published to CurseForge. First version to ship the Windows input-method guard.

### Added

- Attach the Windows IME to the game window only while a text field has focus and detach it otherwise (`ImmNotifyIME(CPS_CANCEL)` + `ImmSetOpenStatus(false)` + `ImmAssociateContextEx(..., 0)`), driven by `Minecraft.m_91152_` / `m_7440_` / `m_91398_`, `EditBox.m_93692_` / `m_94194_` / `m_94186_` and `AbstractWidget.m_93692_`; behaviour was hardcoded, with no config file, overlay or unlock key.
- Cancel `DefaultAttributes.m_22299_` at `@At("HEAD")` for `illageandspillage:bone` and `illageandspillage:axe` (`IllageAndSpillageAttributesGuardMixin`), which are thrown as non-living projectiles and otherwise logged an attribute validation warning on every spawn (768 warning lines per session in the instance log, 0 after the guard).
- Make the FancyMenu PoseStack guard stand down when Collections of Optimizations ships its own `MixinGuiGraphicsPoseStack` (`isCoOFancyMenuPoseStackActive()`), so the same `PoseStack` is not patched twice, and add CoO `6.0.6` to the audited list.

### Changed

- Refresh the `mods.toml` description for Goety `2.5.60.5` / `2.5.60.6`, Apotheosis `15.56.0.205` / `15.57.0.207`, FancyMenu, Celestweaks and the IME guard.
- Ship `HollowRealm-Fixes-2.3.0.jar` at 58,625 B with SHA-256 `de5eae80943a71197e71c917137f4ac195b8756014e33063f9e780aa0a65998d`, 16 live Mixins and 15 / 15 JUnit 5 tests passing.

## [2.2.1] - 2026-11-26

### Fixed

- Correct the target `LootParams.getOptionalParameter` SRG name in `HRFixesMixinPlugin` from `m_287159_` to `m_287267_`, which had caused `NoSuchMethodError` on Lootr chest open and loot fill, and add a fail-closed bytecode gate that verifies `LootParams.m_287267_` against runtime/SRG class bytes.

## [2.2.0] - 2026-11-26

### Added

- Rewrite `LootParams.getParameter(THIS_ENTITY)` (`m_287156_`) to `LootParams.getOptionalParameter(THIS_ENTITY)` (`m_287267_`) inside `celestweaks$afterFill` on `LootTable` (`CelestweaksLootTableGuardMixin`, priority `2000`, SHA-256 audited against `celestweaks-beta-0.9.9a.jar`), preventing `NoSuchElementException: minecraft:this_entity` server crashes when dispensers or other non-player contexts unpack loot tables.

### Changed

- Extend the `FancyMenuGameRendererMixin` and `FancyMenuPoseStackMixin` audited version gates to FancyMenu `3.11.0`, whose `MixinPoseStack.class` SHA-256 is unchanged from `3.9.14`, restoring the 3D world-rendering `PoseStack` allocation guard.

## [2.1.0] - 2026-11-21

### Added

- Short-circuit `FocusCooldown.getSpecificCooldownPercent(ItemStack)`, `FocusCooldown.isOnSpecificCooldown(ItemStack)` and `FocusCooldown.removeSpecificCooldown(Player, Level, ItemStack)` at `@At("HEAD")` when `cooldownsSpecific.isEmpty()` (or `stack == null || stack.isEmpty()`), avoiding per-frame `FocusCooldown.keyOf(stack)` `CompoundTag` string serialization across hotbar and GUI slots (~51 MB/s GC allocation and 3.6% Render Thread CPU savings).
- Short-circuit `FocusCooldown.getCooldownPercent(Item)` and `FocusCooldown.isOnCooldown(Item)` when `cooldowns.isEmpty()` or `item == null`.
- Replace eager `.getCapability(CAP).orElse(new SEImp())` / `.orElse(new LichImp())` allocations in `SEHelper.getCapability(Player)`, `MiscCapHelper.getCapability(LivingEntity)` and `LichdomHelper.getCapability(Player)` with lazy `.orElseGet(...)` fallback, and collapse duplicate `getFocusCoolDown(player)` lookups in `SEHelper.isOnCooldown(Player, ItemStack)` and `SEHelper.getCooldownPercent(Player, ItemStack)`.
- Track `GameRenderer.renderLevel` (`m_109089_`) entry/exit depth and `GameRenderer.render` (`m_109093_`) frame boundaries on the client render thread, and patch `MixinPoseStack.isRenderSystemModelViewStack_FancyMenu()` through `HRFixesMixinPlugin.postApply` (`priority = 1500`), so FancyMenu's UI matrix stack tracking (`TranslationState`, `RotationState`, boxed `Float` and 3 `ThreadLocal` lookups) is skipped during 3D world rendering while working normally during all 2D Screen/GUI/HUD rendering (~20 MB/s allocation and 3.0% Render Thread CPU savings).
- Add `GoetyFocusCooldownPatchTest` and `FancyMenuPoseStackGuardTest`, expand `HRFixesMixinPluginTest` to verify all 11 live Mixins against real installed mod bytecode, and add Gradle (`./gradlew test build`) wrapper integration alongside `build.py`.

## [2.0.1] - 2026-11-19

### Added

- Reconstruct full, cleanly compilable Java 17 source (`src/main/java`), the JUnit 5 test suite (`src/test/java`) and the reproducible build/verification script (`build.py`) targeting Forge `47.4.29` / Java 17 bytecode.
- Guard `Apotheosis.enableAdventure` in `ApotheosisJeiMixin` so the JEI socketing extension skips cleanly when Apotheosis's adventure module is disabled.
- Add the `ChatLineHeightGuard` helper and `HRFixesMixinPluginTest` / `SocketingJeiCacheBenchmarkTest` / `ChatLineHeightGuardTest` coverage against real installed mod bytecode.

### Changed

- Skip `ClientLevel == null` before copying registries or creating `ItemStack`s in `SocketingJeiExtension`, replace 5 unsynchronized mutable fields with an immutable `volatile SnapshotCache` that pre-splits `bases`, `gems` and `outputs`, and verify registry snapshots without per-call `List.copyOf` or stream copying (measured 20.64x faster cache-hit slot pass in the final-build JUnit micro-benchmark: `106.208 ms` → `5.146 ms` over 20,000 iterations / 240 entries).
- Remove dead 1.x constants, switch cases and unused helper methods for `goetyawaken`, `goetyominous`, `eternal_starlight` and `quest_enhance`, and de-duplicate `APPLY` / `SKIP` decision logging with lock-free `putIfAbsent`.
- Correct the gate descriptions for `l2_kubejs_listener_cache` (now `L2HOSTILITY + L2DAMAGETRACKER + SHA-256 + shape`) and `socketing_jei_layout` (now `APOTHEOSIS + JEI + signature + locals`) in `hr-fixes-manifest.json`, `mods.toml` and `PerformanceCompat`, set the manifest `source` to Java 17 source compilation, and unify the README / CurseForge docs.

### Fixed

- Close `ChatLineHeightGuardMixin` divide-by-zero edge cases for line spacings in `(-1.0, -8/9)` (e.g. `-0.95`, where `(int)(9 * (spacing + 1)) == 0`), `Double.NaN` and `±Infinity` by validating `(int)(9.0 * (spacing + 1.0)) < 1` and `!Double.isFinite(spacing)`.

[CurseForge file `9703293`](https://www.curseforge.com/minecraft/mc-mods/hollowrealm-fixes/files/9703293) · [GitHub tag `v2.0.1`](https://github.com/WinKing114/HollowRealm-Fixes/releases/tag/v2.0.1)

## [2.0.0] - 2026-11-15

### Changed

- Rename the display name from **HR Fixes** to **HollowRealm Fixes** while retaining internal mod ID `hollowrealm_performance_compat` and logger prefix `HR Fixes`.
- Add the machine-readable `hr-fixes-manifest.json` ledger and packaging consistency checks, with no Java bytecode changes relative to the pre-rename 2.0.0 build.
- Update the GitHub and CurseForge project descriptions and backfill historical file changelogs.
- Retain the 5 live Mixins (`KubeJsAttackCacheMixin`, `ApotheosisJeiMixin`, `SocketingJeiLayoutMixin`, `LodestoneTooltipMixin`, `ChatLineHeightGuardMixin`), the per-patch compatibility gates and the CoO × Structurify coremod gate.

### Removed

- Remove 4 inactive or unaudited Mixins (`SorcererWorldgenRandomMixin`, `ZealotWorldgenRandomMixin`, `AttachmentClientMixin`, `QuestPanelLifecycleMixin`) and the orphaned `WorldgenRandom` helper class.

[CurseForge file `9629391`](https://www.curseforge.com/minecraft/mc-mods/hollowrealm-fixes/files/9629391) · [GitHub tag `v2.0.0`](https://github.com/WinKing114/HollowRealm-Fixes/releases/tag/v2.0.0)

## [1.2.0] - 2026-11-03

### Added

- Add `KubeJsAttackCacheMixin` and `L2RegistrationLock` to synchronize L2 Hostility's `LHKJSPlugin.clearCaches()` under `AttackEventHandler`'s registration lock.
- Add `ChatLineHeightGuardMixin` to guard vanilla `ChatComponent` line-height divide-by-zero crashes for `spacing <= -1.0`.
- Extend `HRFixesMixinPlugin` version, SHA-256 fingerprint and ASM bytecode-shape gates for the new targets while retaining all earlier patches.

[CurseForge file `9423453`](https://www.curseforge.com/minecraft/mc-mods/hollowrealm-fixes/files/9423453)

## [1.1.4] - 2026-10-31

### Changed

- Refine `HRFixesMixinPlugin` with structured `Gate` / `Decision` records and diagnostic `APPLY` / `SKIP` logging.
- Update `LodestoneTooltipMixin` synchronization handling (`postApply`) and `SocketingJeiExtension` example caching.
- Retain all 7 registered Mixins and the CoO / Structurify overlap workaround.

[CurseForge file `9387542`](https://www.curseforge.com/minecraft/mc-mods/hollowrealm-fixes/files/9387542)

## [1.1.3-rc.1] - 2026-10-24

### Added

- Add `LodestoneTooltipMixin` to synchronize the audited Lodestone / AttributesLib `AttributesLibClient.lambda$applyTextFor$6` base-modifier callback while preserving tooltip behavior.
- Retain the 6 earlier Mixins and the CoO / Structurify workaround.

*Historical note: full tooltip/FastJEI interaction testing and a separate Goety Ominous dedicated-server issue remained outside the validated scope of this build.*

[CurseForge file `9307690`](https://www.curseforge.com/minecraft/mc-mods/hollowrealm-fixes/files/9307690)

## [1.1.2-rc.1] - 2026-10-18

### Changed

- Update `HRFixesMixinPlugin` compatibility-gate verification logic (`codex/hr-fixes-1.1.2-001` review candidate), with no new patch Mixin relative to `1.1.1-rc.1`.
- Retain the 6 Mixins for Eternal Starlight, Goety Awaken / Goety Ominous, FTB Quests / Quest Enhance, and Apotheosis / JEI socketing.

[CurseForge file `9237950`](https://www.curseforge.com/minecraft/mc-mods/hollowrealm-fixes/files/9237950)

## [1.1.1-rc.1] - 2026-10-13

### Added

- Introduce the `HRFixesMixinPlugin` compatibility-gate plugin for optional, version-specific targets without hard mod-loading locks.

### Changed

- Update Eternal Starlight attachment handling (`AttachmentClientMixin`) and guard the CoO / Structurify coremod (`structurify_overlap_gate.js`).
- Widen the Forge dependency range in `mods.toml` from exact `47.4.16` to `[47.4.16,48)`.
- Retain the 6 registered Mixins. (Known limitation at release: CoO 4.8 × Structurify 2.0.43 not addressed.)

[CurseForge file `9159195`](https://www.curseforge.com/minecraft/mc-mods/hollowrealm-fixes/files/9159195)

## [1.1.0] - 2026-10-12

### Added

- Add `QuestPanelLifecycleMixin` for FTB Quests / Quest Enhance empty-panel lifecycle handling.
- Add `ApotheosisJeiMixin`, `SocketingJeiLayoutMixin` and `SocketingJeiExtension` for Apotheosis socketing recipes and linked example slots in JEI.

### Changed

- Retain Eternal Starlight attachment handling and Goety worldgen random-source patches, and extend the CoO / Structurify overlap workaround to audited CoO `4.6` / `6.5` builds.

[CurseForge file `9148335`](https://www.curseforge.com/minecraft/mc-mods/hollowrealm-fixes/files/9148335)

## [1.0.0-rc.1] - 2026-10-11

### Added

- Ship the initial published candidate with Eternal Starlight attachment handling (`AttachmentClientMixin`), Goety Awaken / Goety Ominous worldgen random-source patches (`SorcererWorldgenRandomMixin`, `ZealotWorldgenRandomMixin`, `WorldgenRandom`) and the CoO / Structurify overlap workaround (`structurify_overlap_gate.js`).

*Historical artifact note: the uploaded filename is `hr-fixes-1.0.0-rc.1.jar`, while its embedded `META-INF/mods.toml` version string reports `1.1.0-rc.1`. The original binary is preserved unmodified.*

[CurseForge file `9127662`](https://www.curseforge.com/minecraft/mc-mods/hollowrealm-fixes/files/9127662)

## Installation & Verification Scope

Minecraft `1.20.1` · Forge `[47.4.16, 48)` · Java `17`. Keep only one JAR with mod ID `hollowrealm_performance_compat`. Loading or unit verification of a given release does not retroactively certify historical builds or untested dedicated-server and full-pack client GUI runs; historical per-release runtime verification records and artifact hashes are archived separately from this source snapshot.
