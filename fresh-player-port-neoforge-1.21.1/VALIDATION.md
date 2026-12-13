# NeoForge 1.21.1 validation

The development client uses NeoForge 21.1.268, JDK 21 and Player Animator 2.0.4+1.21.1. Better Combat 2.4.0 and Cloth Config 15.0.140 are development dependencies.

Put the original `FA+Player-v1.1.zip` in `fresh-player-port-neoforge-1.21.1/run-smoke/resourcepacks/`. Run the following commands from the repository root. On Windows use `./gradlew.bat`.

```sh
./gradlew -p tools setupNeoForge
./gradlew -p fresh-player-port-neoforge-1.21.1 test packagePort
./gradlew -p fresh-player-port-neoforge-1.21.1 runSmoke
```

The shared tests cover expression precedence and short-circuiting, layer priority and missing or incomplete packs. With Player Extension present they also evaluate all 558 assignments over 6,000 simulated frames and check player state isolation and repeated render passes. Results appear in `build/reports/tests/test/index.html`. Packaging checks the JAR for test classes, embedded animation data and the Forge-only leg scale mixin.

The test client creates a flat world in `run-smoke/`. Its 630-tick scenario exercises movement, jumping, crouching, armor, Better Combat, item poses, first person, elytra, a simulated remote player, and standard and slim models. The client writes `FRESH_SMOKE_PASSED` to `run-smoke/logs/latest.log`, records frame times and exits. Screenshots are in `run-smoke/screenshots/`.

See the [Fresh Touch test guide](https://github.com/Yusman00/fresh-player-port/tree/main/fresh-touch#test-create-interactions) for the optional Create hand crank and lever scenarios. Use two connected clients for multiplayer checks. Visual matching against EMF and compatibility with replacement player renderers require separate checks.
