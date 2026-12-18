package com.tinyfishing.fishing;

import com.tinyfishing.component.FishingPlayerDataComponent;
import com.tinyfishing.config.TinyFishingConfig;
import com.tinyfishing.item.CodexEntryDefinition;
import com.tinyfishing.item.FishDefinition;
import com.tinyfishing.item.FishingRegionDefinition;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class CodexService {
    private final Map<String, Entry> byFishId = new HashMap<>();
    private final List<Entry> entries;

    public CodexService(TinyFishingConfig config) {
        Map<String, FishDefinition> fishBySlot = new HashMap<>();
        for (var fish : config.fishDefinitions()) {
            if (fishBySlot.put(fish.codexEntryId(), fish) != null) {
                throw new IllegalStateException("Duplicate codex slot for " + fish.id());
            }
        }

        // Slot numbers follow codex.json, so changing a loot table never moves an old catch.
        entries = config.codexEntries().stream().map(slot -> {
            FishDefinition fish = fishBySlot.get(slot.id());
            if (fish == null) {
                throw new IllegalStateException("Missing fish for codex slot " + slot.id());
            }
            List<FishingRegionDefinition> habitats = config.fishingRegions().stream()
                .filter(region -> region.fishEntries().stream().anyMatch(e -> fish.id().equals(e.targetId())))
                .toList();
            if (habitats.isEmpty()) {
                throw new IllegalStateException("No fishing region for " + fish.id());
            }
            Entry entry = new Entry(slot, fish.rarity(), habitats);
            byFishId.put(fish.id(), entry);
            return entry;
        }).toList();
    }

    public List<Entry> entries() {
        return entries;
    }

    public Entry forFish(String fishId) {
        return byFishId.get(fishId);
    }

    public int getDiscoveredCount(FishingPlayerDataComponent data) {
        return (int) entries.stream().filter(entry -> data.hasDiscovered(entry.slot().id())).count();
    }

    public record Entry(CodexEntryDefinition slot, String rarity, List<FishingRegionDefinition> habitats) {
    }
}
