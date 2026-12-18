package com.tinyfishing.ui;

import com.tinyfishing.component.FishingPlayerDataComponent;
import com.tinyfishing.fishing.CodexService;
import com.tinyfishing.item.FishingRegionDefinition;
import com.hypixel.hytale.component.ComponentType;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.protocol.packets.interface_.CustomPageLifetime;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.entity.entities.player.pages.BasicCustomUIPage;
import com.hypixel.hytale.server.core.modules.i18n.I18nModule;
import com.hypixel.hytale.server.core.ui.builder.UICommandBuilder;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import java.util.Locale;
import java.util.function.Function;

public final class FishingCodexPage extends BasicCustomUIPage {
    private static final String PAGE_PATH = "TinyFishing/FishingCodexPage.ui";
    private static final String CARD_PATH = "TinyFishing/FishingCodexFishCard.ui";

    private final Ref<EntityStore> playerEntityRef;
    private final Store<EntityStore> store;
    private final ComponentType<EntityStore, FishingPlayerDataComponent> dataType;
    private final CodexService codex;
    private final String language;

    public FishingCodexPage(
        PlayerRef playerRef,
        Ref<EntityStore> playerEntityRef,
        Store<EntityStore> store,
        ComponentType<EntityStore, FishingPlayerDataComponent> dataType,
        CodexService codex
    ) {
        super(playerRef, CustomPageLifetime.CanDismiss);
        this.playerEntityRef = playerEntityRef;
        this.store = store;
        this.dataType = dataType;
        this.codex = codex;
        this.language = playerRef.getLanguage();
    }

    @Override
    public void build(UICommandBuilder ui) {
        render(ui, codex, store.ensureAndGetComponent(playerEntityRef, dataType), this::regionName);
    }

    private String regionName(FishingRegionDefinition region) {
        String name = I18nModule.get().getMessage(language, "server.tinyFishing.region." + region.regionId());
        return name == null || name.isBlank() ? region.displayName() : name;
    }

    static void render(UICommandBuilder ui, CodexService codex, FishingPlayerDataComponent data,
                       Function<FishingRegionDefinition, String> regionName) {
        int found = codex.getDiscoveredCount(data);
        int total = codex.entries().size();
        ui.append(PAGE_PATH);
        ui.set("#Summary.Text", found + " / " + total);
        ui.set("#Progress.Value", (float) found / total);

        for (int index = 0; index < total; index++) {
            var entry = codex.entries().get(index);
            var slot = entry.slot();
            String card = "#FishList[" + index + "] #";
            var habitats = entry.habitats().stream().map(regionName).toList();
            ui.append("#FishList", CARD_PATH);
            ui.set(card + "Number.Text", String.format(Locale.ROOT, "%02d", index + 1));
            ui.set(card + "Location.TooltipText", String.join("\n", habitats));

            if (!data.hasDiscovered(slot.id())) {
                ui.set(card + "Silhouette.AssetPath", FishSilhouette.path(slot));
                ui.set(card + "Habitat.Text", habitats.getFirst());
                continue;
            }

            String best = data.getBestCatchQuality(slot.id());
            ui.set(card + "Hidden.Visible", false);
            ui.set(card + "Catch.Visible", true);
            ui.set(card + "Name.Text", Message.translation(slot.nameKey()));
            ui.set(card + "Icon.AssetPath", slot.iconPath());
            ui.set(card + qualitySelector(best == null ? entry.rarity() : best) + ".Visible", true);
        }
    }

    private static String qualitySelector(String quality) {
        return switch (quality.toLowerCase(Locale.ROOT)) {
            case "uncommon" -> "Uncommon";
            case "rare" -> "Rare";
            case "epic" -> "Epic";
            case "legendary" -> "Legendary";
            default -> "Common";
        };
    }
}
