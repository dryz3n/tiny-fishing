package com.tinyfishing.world;

import com.hypixel.hytale.logger.HytaleLogger;
import com.tinyfishing.config.TinyFishingConfigLoader;
import org.joml.Vector3d;
import org.joml.Vector3i;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class FishingContextResolverTest {
    @Test
    void resolvesOceansAndNewSubregionsWithoutMixingZones() {
        var config = new TinyFishingConfigLoader(HytaleLogger.getLogger()).loadBundled();
        var resolver = new FishingContextResolver(config.rods(), config.fishingRegions());
        assertEquals("zone0_warm", resolver.resolveRegion("Env_Zone0_Warm").regionId());
        assertEquals("zone0_cold", resolver.resolveRegion("Env_Zone0_Cold").regionId());
        assertEquals("zone4_volcanic", resolver.resolveRegion("Env_Zone4_Shores").regionId());
        assertEquals("zone1_highlands", resolver.resolveRegion("Env_Zone1_Forests_Deeproot").regionId());
        assertEquals("zone3_glacial", resolver.resolveRegion("Env_Zone3_Glacial_Henges").regionId());
        assertNull(resolver.resolveRegion(null));
        assertNull(resolver.resolveRegion("Env_Zone9_Shores"));
    }

    @Test
    void keepsClientHitInsideTheServerTargetEvenAtNegativeCoordinates() {
        var block = new Vector3i(-33, 64, 10);
        var hit = new Vector3d(-99, 29, 98);
        assertEquals(new Vector3d(-32.85, 64.78, 10.85), FishingContextResolver.buildTargetPosition(block, hit));
        assertEquals(-99.0, hit.x);
        assertEquals(new Vector3d(-32.5, 64.78, 10.5),
            FishingContextResolver.buildTargetPosition(block, new Vector3d(Double.NaN, 0, 0)));
    }
}
