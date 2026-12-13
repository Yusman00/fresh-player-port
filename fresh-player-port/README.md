# Fresh Player Port 0.1.1 for Forge 1.20.1

Client-side integration for Minecraft Java 1.20.1, Forge 47.4.x and Java 17.

## Install

1. Get [Player Extension v1.1 from FreshLX](https://modrinth.com/resourcepack/fa-player-extension/version/Wj7NeGjP). Keep `FA+Player-v1.1.zip` intact in `resourcepacks/` and leave it disabled in the Resource Packs menu.
2. Copy `fresh-player-port-forge-1.20.1-0.1.1.jar` and [Player Animator 1.0.2-rc1+1.20](https://modrinth.com/mod/playeranimator/version/xe2EVE6q) into `mods/`. The [installation ZIP](https://github.com/Yusman00/fresh-player-port/releases/tag/forge-1.20.1-0.1.1) includes both JARs. Remove duplicate or older versions.
3. Restart Minecraft. Check `logs/latest.log` for `Fresh Player Port: 558 assignments`. If the mod reports a missing or invalid pack, check the ZIP name, version and instance folder.

The port reads the local pack once during startup. EMF and ETF are optional. Running the pack through EMF at the same time can cause conflicting poses. Fresh Touch runs on NeoForge 1.21.1 only.

## Settings and compatibility

Edit `config/freshplayerport-client.toml` to adjust `strength` from `0` to `1` or toggle `enabled`, `animateOtherPlayers`, `preserveItemPoses`, `firstPersonHands`, `animateCape`, `animateElytra` and `jumpLegStretch`.

- The animation layer has priority `-10000`. Higher layers such as Better Combat can override selected body parts. Item use and charged crossbows keep vanilla arm poses by default.
- Cape, elytra and leg stretch adjustments yield to a higher layer controlling the torso. Turn off the matching setting if another mod replaces the renderer or animates those parts.
- Standard and slim models retain vanilla geometry, skin layers and armor textures. The client infers some remote player states from movement. Differences from EMF can be visible on remote players, capes, wings and modded items.

## Build

From the repository root with JDK 17, run `./gradlew -p tools setupForge` followed by `./gradlew -p fresh-player-port build packagePort`. Windows users can substitute `./gradlew.bat`. The optional `tools/Install.ps1 -Instance <instance-directory>` helper copies the built port into a Prism instance with the pack and Player Animator already installed. See [VALIDATION.md](VALIDATION.md) for test instructions.

## Credits and copyright

All rights to the original [Fresh Animations: Player Extension](https://modrinth.com/resourcepack/fa-player-extension) belong to **FreshLX**. This unofficial integration claims no ownership of the original work. The author’s terms are included in `FRESH-LICENSE.txt` inside the JAR. Player Animator by **KosmX** is bundled under the MIT license.
