# Tiny Fishing

![Sunset over the fishing spot](src/main/resources/Common/UI/Custom/TinyFishing/Dusk.png)

One rod, a little splash and a collection of 30 catches. Tiny Fishing 1.1.0 is a Hytale mod built and tested against **0.8.3**.

## How to fish

1. Open pocket crafting with `Tab` and make a Fishing Rod with two sticks, two fibre and one wild berry.
2. Equip it and right-click water within 12 blocks.
3. Watch the float. After 2–5 seconds it dips and splashes. Right-click again within four seconds to reel in.
4. Aim away from water and right-click the rod to open your Fishing Codex. Press `Esc` to close it.

![Casting and reeling](docs/media/hero-loop.gif)

Each successful reel gives you a fish (70%), a piece of debris (20%) or a prize (10%). Prizes include gems, ores and eternal crop seeds. There are no levels or extra minigames.

## Fishing Codex

The 26 original slots keep their numbers. Four more catches round out the collection. Look for a crab on the shore or take a trip out to sea. Even the volcanic coast has something to catch in the **water**.

- Each undiscovered catch shows only its silhouette and a question mark.
- Your first catch reveals the portrait, name and slot number. Hover over it to see its fishing spots. The label and border record your best quality.
- The bar tracks discoveries across 18 fishing regions. The same JAR includes English and Spanish. The mod follows each player's game language and uses English as its fallback.
- `/tf codex` opens the collection. **`/tf reset` clears your discoveries and best qualities.**

The [fishing guide](docs/FISHING_GUIDE.md) lists all 30 catches by region, including their odds. It contains spoilers.

## Installation

Stop the world or server and back up your save. Replace the old Tiny Fishing JAR with `tiny-fishing-1.1.0.jar` in the world's `mods` folder, then restart. Keep just one copy. Version 1.1.0 reads the existing 1.0 collection.

| Platform | World mods folder |
| --- | --- |
| Windows | `%AppData%\Hytale\UserData\Saves\<World>\mods` |
| macOS | `~/Library/Application Support/Hytale/UserData/Saves/<World>/mods` |
| Linux | `~/.local/share/Hytale/UserData/Saves/<World>/mods` |

For a dedicated server, use the `mods` directory in the server's working directory. Check the [releases](https://github.com/dryz3n/tiny-fishing/releases) for a build matching your server, or build from source.

## Build and test

Install JDK 25 and Hytale's release channel. The wrapper locates the local server and game assets automatically.

```powershell
.\gradlew.bat clean build
```

On macOS or Linux run `./gradlew clean build`. The output is `build/libs/tiny-fishing-1.1.0.jar`. See [technical notes](docs/dev/TECHNICAL.md) for custom paths and testing.

[What's new](docs/release/RELEASE_NOTES_1.1.0.md) · [Changelog](CHANGELOG.md) · [Content guide](docs/dev/CONTENT_GUIDE.md) · [License](LICENSE) · [Notice](NOTICE)
