# HollowRealm Core

<img src="https://raw.githubusercontent.com/intergrav/devins-badges/0a3449fd26bf1375d2c5c26f096c8f30aa358766/assets/cozy/supported/forge_64h.png" alt="Forge" height="44"> <a href="https://www.curseforge.com/minecraft/mc-mods/hollowrealm-fixes/files"><img src="https://raw.githubusercontent.com/intergrav/devins-badges/0a3449fd26bf1375d2c5c26f096c8f30aa358766/assets/cozy/available/curseforge_64h.png" alt="Files on CurseForge" height="44"></a>

HollowRealm Core, formerly HollowRealm Fixes, fixes Forge mod interactions without changing pack progression. It handles cases such as dispenser loot without a player and Enigmatic brewing recipes loading out of order.

## Selected fixes

- Brew with Enigmatic Legacy and Enigmatic Addons without mistaking one tagged potion for another.
- Restore the original Critters and Companions clam roll in shipwreck chests.
- Look up an Apotheosis gem in JEI to see the base item and the result of socketing it.
- Open an Esotera screen in a small window. Its GUI scale adjusts to fit and resets when you close it.
- Reload KubeJS scripts while L2 Hostility is installed. The fix prevents a crash when combat and the reload access attack listeners at the same time.

## Installation

Use Minecraft 1.20.1, Forge 47.4.16 to 47.x and Java 17. Replace the old HollowRealm Fixes JAR and remove `hr-brew-compat-1.0.0.jar`; existing config filenames stay the same. Install on the client for interface fixes and on the server for loot and brewing fixes. The target mods are optional.

When replacing old HollowRealm Fixes, keep only one JAR (the mod ID is unchanged). Core supplies the clam fix for fingerprinted, effective Critters data; existing higher-priority custom packs and legacy Tweaks owners are left alone. Remove the standalone old brewing patch when migrating; while it is installed Core lets it own both brewing fixes. The historical regression baseline is the original pack's embedded patch, not a separately distributed add-on.

For an isolated build use Java 17 and set `HR_COMPILE_MODS`, `HR_MC_LIBRARIES`, and `GRADLE_USER_HOME` to local dependency directories, then run `python -B build.py`. Set `HR_REAL_CRITTERS` to the audited Critters JAR for exact-byte tests; no upstream resource fixtures are bundled.

<a href="https://github.com/WinKing114/HollowRealm-Fixes">Source</a> · <a href="https://github.com/WinKing114/HollowRealm-Fixes/issues">Report an issue</a> · [Changelog](CHANGELOG.md) · [Technical changelog](docs/CHANGELOG-TECHNICAL.md)

<a href="https://www.paypal.com/donate/?business=dubole114%40gmail.com"><img src="https://raw.githubusercontent.com/intergrav/devins-badges/0a3449fd26bf1375d2c5c26f096c8f30aa358766/assets/cozy/donate/paypal-singular_64h.png" alt="Support the project on PayPal" height="44"></a>

MIT License.
