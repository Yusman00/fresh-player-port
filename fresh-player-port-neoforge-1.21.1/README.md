# Fresh Player Port 0.1.1 for NeoForge 1.21.1

Client-side integration for Minecraft Java 1.21.1, NeoForge 21.1.150 or later in the 21.1 series, and Java 21.

## Install

1. Download [Player Extension v1.1 from FreshLX](https://modrinth.com/resourcepack/fa-player-extension/version/Wj7NeGjP). Place `FA+Player-v1.1.zip` in `resourcepacks/`. Keep the ZIP intact and leave it disabled in the Resource Packs menu.
2. Extract the two JARs from the [NeoForge download](https://github.com/Yusman00/fresh-player-port/releases/tag/neoforge-1.21.1-0.1.1) into `mods/`. The files are `fresh-player-port-neoforge-1.21.1-0.1.1.jar` and `player-animation-lib-forge-2.0.4+1.21.1.jar`. The latter is [the NeoForge build of Player Animator](https://modrinth.com/mod/playeranimator/version/HJZB6bmA) despite the `forge` in its filename.
3. Remove older copies of those mods. Restart Minecraft and check `logs/latest.log` for `Fresh Player Port: 558 assignments`. If loading fails, check the ZIP name, version and instance folder.

For block interactions, install the [Fresh Touch add-on](https://github.com/Yusman00/fresh-player-port/releases/tag/fresh-touch-1.0.5-fpp.3). Its installation ZIP includes both JARs above.

## Settings and compatibility

`config/freshplayerport-client.toml` controls `enabled`, `strength`, `animateOtherPlayers`, `preserveItemPoses`, `firstPersonHands`, `animateCape`, `animateElytra` and `jumpLegStretch`. Disable individual features if another mod also animates those parts.

- The port reads the original ZIP once at startup. EMF and ETF are optional. Leave Player Extension disabled in EMF to prevent overlapping animation layers.
- Player Animator applies the base pose at priority `-10000`. Higher layers such as Better Combat can take control of selected channels. The port preserves vanilla item poses by default and uses Player Animator 2’s `SCALE` channel for leg stretch.
- Standard and slim models keep vanilla geometry, skin layers and armor textures. Remote movement is inferred from client-visible data. Capes, wings, modded items and remote poses can differ from EMF.

## Build

From the repository root with JDK 21, run `./gradlew -p tools setupNeoForge` followed by `./gradlew -p fresh-player-port-neoforge-1.21.1 build packagePort`. On Windows use `./gradlew.bat`. See [VALIDATION.md](VALIDATION.md) for in-game tests.

## Credits and copyright

All rights to the original [Fresh Animations: Player Extension](https://modrinth.com/resourcepack/fa-player-extension) belong to **FreshLX**. This unofficial integration claims no ownership of the original work. The author’s terms are included in `FRESH-LICENSE.txt` inside the JAR. Player Animator by **KosmX** is bundled under the MIT license.
