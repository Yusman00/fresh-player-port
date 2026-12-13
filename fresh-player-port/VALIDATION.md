# Forge 1.20.1 validation

The development client uses Forge 47.4.28, JDK 17 and Player Animator 1.0.2-rc1+1.20. Better Combat 1.9.0, Cloth Config 11.1.136 and Embeddium 0.3.31 are included in the development run.

Place the original `FA+Player-v1.1.zip` in `fresh-player-port/run-smoke/resourcepacks/`. From the repository root run the following commands with `./gradlew.bat` on Windows or `./gradlew` on Linux and macOS.

```sh
./gradlew -p tools setupForge
./gradlew -p fresh-player-port test packagePort
./gradlew -p fresh-player-port runSmoke
```

The shared tests cover expression precedence and short-circuiting, layer priority and missing or incomplete packs. With Player Extension present they also evaluate 558 assignments over 6,000 simulated frames and check that player states remain independent and repeated render passes leave timers unchanged. The HTML report is in `build/reports/tests/test/index.html`. Packaging verifies the production mixin mappings and checks that test classes and animation data are absent from the JAR.

`runSmoke` launches a separate client, creates a flat world and runs a 630-tick scenario. It covers movement, jumping, crouching, armor, Better Combat, item poses, first person, elytra, standard and slim models, and a simulated remote player. The client writes `FRESH_SMOKE_PASSED` to `run-smoke/logs/latest.log`, records frame times and exits. Screenshots are in `run-smoke/screenshots/`.

Use two connected clients to check real multiplayer behavior. Visual matching against EMF and compatibility with replacement player renderers require separate checks.
