package com.tinyfishing.ui;

import com.hypixel.hytale.logger.HytaleLogger;
import com.hypixel.hytale.protocol.packets.interface_.CustomUICommand;
import com.hypixel.hytale.protocol.packets.interface_.CustomUICommandType;
import com.hypixel.hytale.server.core.ui.builder.UICommandBuilder;
import com.tinyfishing.component.FishingPlayerDataComponent;
import com.tinyfishing.config.TinyFishingConfigLoader;
import com.tinyfishing.data.ResourceTextLoader;
import com.tinyfishing.fishing.CodexService;
import com.tinyfishing.item.FishingRegionDefinition;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class FishingCodexPageTest {
    private final CodexService codex = new CodexService(
        new TinyFishingConfigLoader(HytaleLogger.getLogger()).loadBundled());

    private List<CustomUICommand> render(FishingPlayerDataComponent data) {
        var builder = new UICommandBuilder();
        FishingCodexPage.render(builder, codex, data, FishingRegionDefinition::displayName);
        return Arrays.asList(builder.getCommands());
    }

    @Test
    void emptyCodexShowsOnlyTheMatchingSilhouettes() {
        var commands = render(new FishingPlayerDataComponent());
        assertEquals(30, commands.stream().filter(c -> c.type == CustomUICommandType.Append && "#FishList".equals(c.selector)).count());
        assertEquals(30, commands.stream().filter(c -> c.selector != null && c.selector.startsWith("#FishList[")).count());
        for (int i = 0; i < codex.entries().size(); i++) {
            String selector = "#FishList[" + i + "] #Silhouette.AssetPath";
            String path = codex.entries().get(i).slot().silhouettePath();
            assertTrue(commands.stream().anyMatch(c -> selector.equals(c.selector) && c.data.contains(path)), path);
        }
        assertTrue(commands.stream().anyMatch(c -> "#Summary.Text".equals(c.selector) && c.data.contains("0 / 30")));
    }

    @Test
    void oldSlotNumbersAreStableAndTheHighestQualityIsShown() {
        var data = new FishingPlayerDataComponent();
        data.discover("minnow");
        data.discover("salmon");
        data.recordBestCatchQuality("minnow", "epic");
        data.recordBestCatchQuality("minnow", "rare");
        var commands = render(data);
        assertEquals(List.of("#FishList[0] #Location.TooltipText", "#FishList[25] #Location.TooltipText"),
            commands.stream().map(c -> c.selector).filter(s -> s != null && s.endsWith("Location.TooltipText")).toList());
        assertTrue(commands.stream().anyMatch(c -> "#FishList[25] #Number.Text".equals(c.selector) && c.data.contains("26")));
        assertTrue(commands.stream().anyMatch(c -> "#FishList[0] #Epic.Visible".equals(c.selector)));
        assertTrue(commands.stream().anyMatch(c -> "#FishList[25] #Icon.AssetPath".equals(c.selector) && c.data.contains("Salmon.png")));
        assertFalse(commands.stream().anyMatch(c -> "#FishList[25] #Silhouette.AssetPath".equals(c.selector)));
        assertTrue(commands.stream().anyMatch(c -> "#FishList[26] #Silhouette.AssetPath".equals(c.selector) && c.data.contains("crab.png")));
        assertTrue(commands.stream().anyMatch(c -> "#Summary.Text".equals(c.selector) && c.data.contains("2 / 30")));
    }

    @Test
    void completeCodexUsesOnePortraitPerSlot() {
        var data = new FishingPlayerDataComponent();
        codex.entries().forEach(e -> data.discover(e.slot().id()));
        var commands = render(data);
        assertEquals(30, commands.stream().filter(c -> c.selector != null && c.selector.endsWith("Icon.AssetPath")).count());
        assertFalse(commands.stream().anyMatch(c -> c.selector != null && c.selector.endsWith("Silhouette.AssetPath")));
        assertTrue(commands.stream().anyMatch(c -> "#Summary.Text".equals(c.selector) && c.data.contains("30 / 30")));
    }

    @Test
    void commandTargetsExistInTheBundledUi() {
        var resources = new ResourceTextLoader();
        String path = "Common/UI/Custom/TinyFishing/";
        String page = resources.loadRequired(path + "FishingCodexPage.ui");
        String card = resources.loadRequired(path + "FishingCodexFishCard.ui");
        assertFalse(page.contains("tinyFishing.help"));
        assertFalse(card.contains("Unknown.png"));
        assertFalse(card.contains("#Habitat"));
        assertTrue(card.contains("Width: 84, Height: 56"));
        assertFalse(card.contains("Text: \"?\";"), "The pixel question mark is already part of each icon");
        var data = new FishingPlayerDataComponent();
        var commands = new java.util.ArrayList<>(render(data));
        codex.entries().forEach(e -> data.discover(e.slot().id()));
        commands.addAll(render(data));
        for (var command : commands) {
            if (command.selector == null) {
                continue;
            }
            String selector = command.selector;
            String target = selector.substring(selector.lastIndexOf('#')).split("[.]")[0];
            String document = selector.startsWith("#FishList[") ? card : page;
            assertTrue(document.contains(target + " {"), selector);
        }
    }
}
