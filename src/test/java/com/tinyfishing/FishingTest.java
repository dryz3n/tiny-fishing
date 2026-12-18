package com.tinyfishing;

import com.hypixel.hytale.codec.ExtraInfo;
import com.hypixel.hytale.common.plugin.PluginManifest;
import com.hypixel.hytale.common.semver.Semver;
import com.hypixel.hytale.logger.HytaleLogger;
import com.tinyfishing.component.FishingPlayerDataComponent;
import com.tinyfishing.config.TinyFishingConfig;
import com.tinyfishing.config.TinyFishingConfigLoader;
import com.tinyfishing.data.ResourceTextLoader;
import com.tinyfishing.fishing.CodexService;
import com.tinyfishing.fishing.FishingSession;
import com.tinyfishing.fishing.FishingSessionState;
import com.tinyfishing.fishing.LootTableService;
import com.tinyfishing.loot.CatchType;
import java.time.Instant;
import java.util.HashMap;
import java.util.Random;
import java.util.UUID;
import org.bson.BsonDocument;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class FishingTest {
    private final TinyFishingConfig config = new TinyFishingConfigLoader(HytaleLogger.getLogger()).loadBundled();

    @Test
    void serverCanDecodeGeneratedManifest() {
        var manifest = PluginManifest.CODEC.decode(
            BsonDocument.parse(new ResourceTextLoader().loadRequired("manifest.json")), new ExtraInfo());
        assertTrue(manifest.getServerVersion().satisfies(Semver.fromString(System.getProperty("hytale.server.version"))));
    }

    @Test
    void savedDiscoveriesSurviveUpgradeAndOnlyImprove() {
        var codec = FishingPlayerDataComponent.CODEC;
        var data = codec.decode(BsonDocument.parse("""
            {"DiscoveredFishIds": ["minnow", "salmon", "minnow", "retired"],
             "BestCatchQualities": ["minnow=rare", "salmon=epic"]}
            """), new ExtraInfo());
        var codex = new CodexService(config);
        assertEquals(2, codex.getDiscoveredCount(data));
        assertFalse(data.discover("salmon"));
        assertFalse(data.recordBestCatchQuality("minnow", "uncommon"));
        assertTrue(data.recordBestCatchQuality("minnow", "legendary"));
        assertTrue(data.discover("crab"));
        var saved = codec.decode(codec.encode(data, new ExtraInfo()), new ExtraInfo());
        assertEquals(3, codex.getDiscoveredCount(saved));
        assertTrue(saved.hasDiscovered("retired"));
        assertEquals("epic", saved.getBestCatchQuality("salmon"));
        assertEquals("legendary", saved.getBestCatchQuality("minnow"));
    }

    @Test
    void biteHasASingleTimedWindow() {
        Instant bite = Instant.EPOCH.plusSeconds(5);
        var session = new FishingSession(UUID.randomUUID(), null, null, bite, bite.plusSeconds(4));
        assertFalse(session.shouldTriggerBite(bite.minusMillis(1)));
        assertFalse(session.isInTensionWindow(bite));
        assertTrue(session.shouldTriggerBite(bite));
        session.markBiteTriggered();
        assertFalse(session.shouldTriggerBite(bite));
        assertTrue(session.isInTensionWindow(bite));
        assertTrue(session.isInTensionWindow(bite.plusMillis(3999)));
        assertFalse(session.isInTensionWindow(bite.plusMillis(4001)));
        session.setState(FishingSessionState.EXPIRED);
        assertFalse(session.isInTensionWindow(bite));
    }

    @Test
    void allWeightedFishAreReachableInTheirConfiguredRegions() {
        var loot = new LootTableService(config.fishDefinitions(), config.fishingRegions(), config.prizeItems());
        var codex = new CodexService(config);
        var caught = new FishingPlayerDataComponent();
        for (var region : config.fishingRegions()) {
            var counts = new HashMap<String, Integer>();
            for (int ticket = 0; ticket < 100; ticket++) {
                int roll = ticket;
                var reward = loot.rollReward(region.regionId(), CatchType.FISH, new Random() {
                    @Override public int nextInt(int bound) {
                        assertEquals(100, bound, region.regionId());
                        return roll;
                    }
                });
                counts.merge(reward.fishId(), 1, Integer::sum);
                var fish = codex.forFish(reward.fishId());
                assertTrue(fish.habitats().contains(region), reward.fishId());
                assertNotNull(reward.rewardItemId());
                caught.discover(fish.slot().id());
            }
            for (var entry : region.fishEntries()) {
                assertEquals(entry.weight(), counts.get(entry.targetId()), region.regionId() + " / " + entry.targetId());
            }
        }
        assertEquals(30, codex.getDiscoveredCount(caught));
    }
}
