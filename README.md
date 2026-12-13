# Fresh Player Port + Fresh Touch

**Fresh Player Port** brings [FreshLX’s Player Extension](https://modrinth.com/resourcepack/fa-player-extension) to Minecraft Java Edition through Player Animator. It animates movement, first-person hands, capes and elytra on the standard player model. **Fresh Touch** adds hand contact with blocks, foot placement and body lean on NeoForge.

Both mods run on the client. Servers need no changes.

## Installation

### 1. Get the animations

Download [Fresh Animations: Player Extension v1.1 by FreshLX](https://modrinth.com/resourcepack/fa-player-extension/version/Wj7NeGjP). Save the original file as **`resourcepacks/FA+Player-v1.1.zip`** in your game instance. Keep it zipped and leave it disabled in the Resource Packs menu. Fresh Player Port reads it directly at startup.

### 2. Choose one download

| Minecraft Java | Mod loader | Download | Files to copy into `mods/` |
| --- | --- | --- | --- |
| 1.21.1 | NeoForge 21.1.150+ | [Port + Fresh Touch](https://github.com/Yusman00/fresh-player-port/releases/download/fresh-touch-1.0.5-fpp.3/Fresh-Touch-NeoForge-1.21.1.zip) | Port, Player Animator, Fresh Touch |
| 1.21.1 | NeoForge 21.1.150+ | [Port only](https://github.com/Yusman00/fresh-player-port/releases/download/neoforge-1.21.1-0.1.1/Fresh-Player-Port-NeoForge-1.21.1.zip) | Port, Player Animator |
| 1.20.1 | Forge 47.4.x | [Port only](https://github.com/Yusman00/fresh-player-port/releases/download/forge-1.20.1-0.1.1/Fresh-Player-Port-Forge-1.20.1.zip) | Port, Player Animator |

Extract the **JAR files** from your chosen download into `mods/`. Replace older versions and keep one copy of each mod. Restart Minecraft. A successful startup writes `Fresh Player Port: 558 assignments` to `logs/latest.log`.

### Already have Player Animator?

Download just the [Forge port](https://github.com/Yusman00/fresh-player-port/releases/download/forge-1.20.1-0.1.1/fresh-player-port-forge-1.20.1-0.1.1.jar) or [NeoForge port](https://github.com/Yusman00/fresh-player-port/releases/download/neoforge-1.21.1-0.1.1/fresh-player-port-neoforge-1.21.1-0.1.1.jar). On NeoForge you can also add [Fresh Touch 1.0.5-fpp.3](https://github.com/Yusman00/fresh-player-port/releases/download/fresh-touch-1.0.5-fpp.3/fresh-touch-neoforge-1.21.1-1.0.5-fpp.3.jar). Remove the original Touch’n Motion first because both use `touch_n_motion`.

## Settings and compatibility

- `config/freshplayerport-client.toml` controls animation strength, other players, item poses, first-person hands, capes, elytra and leg stretch.
- `config/fresh-touch.json` controls the optional add-on. In `fpp.3` the player’s feet stay planted when turning a Create hand crank while crouching.
- EMF and ETF are optional. Keep Player Extension disabled in EMF to avoid animating the same model twice.

## Project guide

- [Forge 1.20.1](fresh-player-port/) and [NeoForge 1.21.1](fresh-player-port-neoforge-1.21.1/) contain the loader integrations and in-game tests. Both use the [shared pack reader and expression evaluator](common/src/main/java/local/freshplayer/).
- [Fresh Touch](fresh-touch/) adapts the contact and movement code to Player Animator. Its [build script](fresh-touch/build.gradle) documents each change to the upstream classes.
- [Dependency setup](tools/build.gradle) downloads pinned builds from Modrinth and the upstream GitHub release and verifies their SHA-256 hashes.

<details>
<summary><strong>Build and test from source</strong></summary>

Run the Gradle wrapper from the repository root. Use `./gradlew.bat` on Windows and `./gradlew` on Linux or macOS. Set `JAVA_HOME` to the matching JDK. The first build needs an internet connection.

**Forge 1.20.1 · JDK 17**

```sh
./gradlew -p tools setupForge
./gradlew -p fresh-player-port build packagePort
```

**NeoForge 1.21.1 and Fresh Touch · JDK 21**

```sh
./gradlew -p tools setupTouch
./gradlew -p fresh-player-port-neoforge-1.21.1 build packagePort
./gradlew -p fresh-touch packageAddon
```

For the NeoForge port alone, use `setupNeoForge` and run the port build. Each module writes its JAR to `build/libs/` and its installation ZIP to `dist/`.

Set `FRESH_PLAYER_PACK` to the full path of your original ZIP to run the two pack-dependent tests per loader. They also look in the module’s `run-smoke/resourcepacks/` by default. The other tests run without the pack. See the [Forge](fresh-player-port/VALIDATION.md) and [NeoForge](fresh-player-port-neoforge-1.21.1/VALIDATION.md) test guides for in-game checks.

</details>

## Credits and copyright

All rights to the original **Fresh Animations: Player Extension** animations, models and artwork belong to **[FreshLX](https://modrinth.com/resourcepack/fa-player-extension)**. The author’s [terms of use](fresh-player-port/src/main/resources/FRESH-LICENSE.txt) apply. The pack and its animation data are available separately from the author.

**[STRadaT](https://github.com/victorkozhokin/emf-compat/tree/v2.4.0)** owns the original **Touch’n Motion** and **EMF Compat Core**. Fresh Touch is a modified version distributed under [GPL v3](licenses/GPL-3.0.txt). See the [modification notice](fresh-touch/NOTICE.txt) and [corresponding source](https://github.com/Yusman00/fresh-player-port/releases/tag/fresh-touch-1.0.5-fpp.3).

**[KosmX](https://github.com/KosmX/minecraftPlayerAnimator)** created Player Animator, included in the installation ZIPs under the [MIT license](licenses/Player-Animator-MIT.txt).

This is an unofficial integration maintained by [Yusman00](https://github.com/Yusman00). The project claims no ownership of the original works. All original licenses and terms of use apply.
