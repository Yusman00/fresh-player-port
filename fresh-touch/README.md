# Fresh Touch 1.0.5-fpp.3

Fresh Touch adds hand contact with blocks, foot placement and body lean to Fresh Player Port on **Minecraft Java 1.21.1**. It runs on the client with NeoForge 21.1.150 or later in the 21.1 series and Java 21.

## Install

1. Download [Player Extension v1.1 by FreshLX](https://modrinth.com/resourcepack/fa-player-extension/version/Wj7NeGjP). Save the original file as `resourcepacks/FA+Player-v1.1.zip`. Leave it zipped and disabled in the Resource Packs menu.
2. Extract the three JARs from the [Fresh Touch installation ZIP](https://github.com/Yusman00/fresh-player-port/releases/download/fresh-touch-1.0.5-fpp.3/Fresh-Touch-NeoForge-1.21.1.zip) into `mods/`.
   - `fresh-player-port-neoforge-1.21.1-0.1.1.jar`
   - `player-animation-lib-forge-2.0.4+1.21.1.jar` ([NeoForge build](https://modrinth.com/mod/playeranimator/version/HJZB6bmA))
   - `fresh-touch-neoforge-1.21.1-1.0.5-fpp.3.jar`
3. Remove duplicate versions and the original Touch’n Motion. Both add-ons use the `touch_n_motion` mod ID. Restart Minecraft.

If you already have the port and Player Animator, install just the [add-on JAR](https://github.com/Yusman00/fresh-player-port/releases/download/fresh-touch-1.0.5-fpp.3/fresh-touch-neoforge-1.21.1-1.0.5-fpp.3.jar). Fresh Touch includes the core code it uses. A separate EMF Compat Core or EMF installation is unnecessary. Adjust interactions in `config/fresh-touch.json` and the base animations in `config/freshplayerport-client.toml`.

## Changes in fpp.3

The hand follows the moving grip of a Create hand crank while the feet use the height of the fixed axle. This keeps the player’s stance stable when holding Shift to turn the crank in reverse. The grip, free arm and torso adjustments from `fpp.2` are included.

## Build

Run these commands from the repository root with JDK 21. On Windows use `./gradlew.bat`.

```sh
./gradlew -p tools setupTouch
./gradlew -p fresh-player-port-neoforge-1.21.1 build packagePort
./gradlew -p fresh-touch packageAddon
```

The setup task fetches and verifies the original NeoForge builds of Touch’n Motion 1.0.5 and EMF Compat Core 2.4.0. `fresh-touch/build.gradle` adapts the classes and registers the mixins. The Java bridges in `fresh-touch/src/main/java` apply contact poses after Player Animator. The finished JAR and installation ZIP appear in `fresh-touch/dist/`.

## Test Create interactions

Place [Create 6.0.10](https://modrinth.com/mod/create/version/UjX6dr61) and the Fresh Touch JAR in `fresh-player-port-neoforge-1.21.1/run-smoke/mods/`. Put the original Player Extension ZIP in the adjacent `run-smoke/resourcepacks/` directory. Run the following in PowerShell from the repository root.

```powershell
$env:FRESH_CRANK_TEST = 'crouch'
./gradlew.bat -p fresh-player-port-neoforge-1.21.1 runSmoke
Remove-Item Env:FRESH_CRANK_TEST
```

Use `crouch` for reverse rotation with Shift held or `1` for the full hand crank and lever scenario. Check `LEG_RESULT` for the peak movement of each foot in model coordinates and `CREATE_CRANK_PROBE_FINISHED` for completion. Features tied to EMF-specific models and variables may behave differently.

## Credits and copyright

**STRadaT** owns the original [Touch’n Motion and EMF Compat Core](https://github.com/victorkozhokin/emf-compat/tree/v2.4.0). Fresh Touch is an unofficial modification distributed under GPL v3. See [NOTICE.txt](NOTICE.txt), the included `GPL-3.0.txt` and the [source downloads](https://github.com/Yusman00/fresh-player-port/releases/tag/fresh-touch-1.0.5-fpp.3).

All rights to the original Fresh Animations content belong to **FreshLX**. Player Animator by **KosmX** is included in the installation ZIP under the MIT license. This project claims no ownership of the original works.
