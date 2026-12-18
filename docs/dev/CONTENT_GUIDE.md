# Content guide

Fishing data lives in `src/main/resources/tinyfishing/fishing/`.

1. Add the fish and its vanilla item ID to `fish.json`. Match its base quality to the game item.
2. Append a slot to `codex.json` using the fish's `codexEntryId`, vanilla translation key and portrait under `Icons/ModelsGenerated/`. Keep the old IDs and order so existing collections stay intact.
3. Add a positive weight to one or more regions in `fishing-regions.json`. Keep each regional fish pool at 100. The first matching region supplies the visible hint and the tooltip lists every match.
4. For a new region, add the exact environment IDs and a `tinyFishing.region.<regionId>` label in both server language files.
5. Update the collection-size checks and run the build with the matching game assets. The asset test flags missing items, icons, names, environments and newly available vanilla fish.

`rods.json` sets the range and bite timing. `prize-items.json` supplies the shared prize pool.
