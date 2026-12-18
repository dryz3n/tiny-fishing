# Technical notes

Use a JDK 25 installation to run the Gradle wrapper. The default paths follow the launcher's release channel. For a separate server installation, point Gradle at the matching server and asset archive.

```sh
./gradlew -Dhytale.server.jar=/path/to/Server/HytaleServer.jar -Dhytale.assets=/path/to/Assets.zip clean build
```

The server supplies the plugin API, JOML and BSON. Gradle reads the server JAR's `Implementation-Version` and generates a patch-compatible manifest range, such as `~0.8.3`. Only mod code and resources go into the output JAR.

## Runtime

- The rod's secondary interaction calls `FishingRodInteraction`. A server raycast locates water. The resolver checks the active item, range, fluid and environment in the loaded chunk section.
- The world thread owns catch rewards and entity changes. One scheduled bite and expiry belong to each active cast. The bobber system handles movement and splashes.
- The player component keeps the existing `tiny_fishing_player_data` key, `DiscoveredFishIds` and `BestCatchQualities`. The codex derives habitat lists from the regional loot tables.
- Undiscovered slots use pixel art keyed by entry ID. Each 84 × 56 icon includes the question mark and bubbles. Only discovered slots receive a number, portrait, name, quality and location tooltip.
- Region matching first checks the water block's environment ID. For an unlisted subregion the resolver looks for a habitat in the same zone with additional matching terms. If only the zone matches, its base environment supplies the pool. The defaults are temperate ocean, plains, savanna, tundra and volcanic waters for zones 0 through 4.

## Verification

Run `./gradlew test`. The asset checks use `Assets.zip` beside the Server folder or the explicit path above. They skip if the archive is unavailable. The UI tests exercise Hytale's command builder. Client rendering needs a separate in-game check.

For a server smoke test, put the JAR in the `mods` folder of an empty test directory. From that directory run the following command using the matching game files.

```sh
java -jar /path/to/Server/HytaleServer.jar --assets /path/to/Assets.zip --auth-mode offline --bind 127.0.0.1:15532 --disable-sentry --boot-command "help tf" --boot-command stop
```

Check for the enabled plugin, 30 fish, 18 regions and both subcommands in the log. In a disposable world, test casting and reeling, missing a bite, opening a partial codex, hovering over a slot, switching language and rejoining with an existing catch.
