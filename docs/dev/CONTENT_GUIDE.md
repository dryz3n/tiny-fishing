# Content guide

Fishing data lives in `src/main/resources/tinyfishing/fishing/`.

1. Add the fish and its vanilla item ID to `fish.json`. Match its base quality to the game item.
2. Append a slot to `codex.json` using the fish's `codexEntryId`, vanilla translation key and portrait under `Icons/ModelsGenerated/`. Keep the old IDs and order so existing collections stay intact.
3. Draw a 42 × 28 pixel sprite using `tang_blue.png` as the palette and scale reference. Include the question mark and bubbles, leave a transparent margin and double the size with nearest-neighbor scaling. Save the 84 × 56 PNG in `src/main/resources/Common/UI/Custom/TinyFishing/Silhouettes/<codexEntryId>.png`.
4. Add a positive weight to one or more regions in `fishing-regions.json`. Keep each regional fish pool at 100. The tooltip lists every match after discovery.
5. For a new region, add the exact environment IDs and a `tinyFishing.region.<regionId>` label in both server language files.
6. Update the [fishing guide](../FISHING_GUIDE.md) and collection-size checks. Run the build with the matching game assets. The tests compare the codex with fish items and aquatic NPC roles, check every world and beacon habitat, and verify both language files.

`rods.json` sets the range and bite timing. `prize-items.json` supplies the shared prize pool.
