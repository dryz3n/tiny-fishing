package com.tinyfishing.world;

import com.tinyfishing.fishing.FishingCastContext;
import com.tinyfishing.item.FishingRegionDefinition;
import com.tinyfishing.item.RodDefinition;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.math.util.ChunkUtil;
import com.hypixel.hytale.server.core.asset.type.environment.config.Environment;
import com.hypixel.hytale.server.core.asset.type.fluid.Fluid;
import com.hypixel.hytale.server.core.inventory.InventoryComponent;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.universe.world.chunk.section.EnvironmentSection;
import com.hypixel.hytale.server.core.universe.world.chunk.section.FluidSection;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.joml.Vector3d;
import org.joml.Vector3i;

public final class FishingContextResolver {
    private static final String WATER_FLUID_ID = "Water";

    private final Map<String, RodDefinition> rodsByItemId;
    private final Map<String, FishingRegionDefinition> regionsByEnvironmentId;
    private final List<FishingRegionDefinition> fishingRegions;

    public FishingContextResolver(List<RodDefinition> rods, List<FishingRegionDefinition> fishingRegions) {
        Map<String, RodDefinition> rodsByItemId = new java.util.HashMap<>();
        for (RodDefinition rod : rods) {
            rodsByItemId.put(rod.itemId(), rod);
        }

        Map<String, FishingRegionDefinition> regionsByEnvironmentId = new java.util.HashMap<>();
        for (FishingRegionDefinition region : fishingRegions) {
            for (String environmentId : region.environmentIds()) {
                regionsByEnvironmentId.put(environmentId.toLowerCase(Locale.ROOT), region);
            }
        }

        this.rodsByItemId = Map.copyOf(rodsByItemId);
        this.regionsByEnvironmentId = Map.copyOf(regionsByEnvironmentId);
        this.fishingRegions = List.copyOf(fishingRegions);
    }

    public double castRange(String itemId) {
        RodDefinition rod = itemId == null ? null : rodsByItemId.get(itemId);
        return rod == null ? 0 : rod.castRange();
    }

    public Optional<FishingCastContext> resolveContext(Ref<EntityStore> playerEntityRef, String heldItemId, Vector3i targetBlock) {
        return resolveContext(playerEntityRef, heldItemId, targetBlock, null);
    }

    public Optional<FishingCastContext> resolveContext(
        Ref<EntityStore> playerEntityRef,
        String heldItemId,
        Vector3i targetBlock,
        Vector3d preciseTargetPosition
    ) {
        Store<EntityStore> store = playerEntityRef.getStore();
        var heldItem = InventoryComponent.getItemInHand(store, playerEntityRef);
        if (heldItem == null || heldItem.isEmpty() || !heldItem.getItemId().equals(heldItemId)) {
            return Optional.empty();
        }

        RodDefinition rod = rodsByItemId.get(heldItemId);
        TransformComponent transform = store.getComponent(playerEntityRef, TransformComponent.getComponentType());
        if (rod == null || transform == null || targetBlock == null) {
            return Optional.empty();
        }

        Vector3d targetPosition = buildTargetPosition(targetBlock, preciseTargetPosition);
        if (transform.getPosition().distance(targetPosition) > rod.castRange()) {
            return Optional.empty();
        }

        var chunks = store.getExternalData().getWorld().getChunkStore();
        var section = chunks.getChunkSectionReferenceAtBlock(targetBlock.x, targetBlock.y, targetBlock.z);
        if (section == null || !section.isValid()) {
            return Optional.empty();
        }

        var fluids = chunks.getStore().getComponent(section, FluidSection.getComponentType());
        var environments = chunks.getStore().getComponent(section, EnvironmentSection.getComponentType());
        int x = ChunkUtil.localCoordinate(targetBlock.x);
        int y = ChunkUtil.localCoordinate(targetBlock.y);
        int z = ChunkUtil.localCoordinate(targetBlock.z);
        if (fluids == null || environments == null || !isWater(fluids.getFluidId(x, y, z))) {
            return Optional.empty();
        }

        int environmentIndex = environments.get(x, y, z);
        Environment environment = Environment.getAssetMap().getAsset(environmentIndex);
        String environmentId = environment == null ? null : environment.getId();
        FishingRegionDefinition region = resolveRegion(environmentId);
        if (region == null) {
            return Optional.empty();
        }

        return Optional.of(new FishingCastContext(rod, region, targetBlock, targetPosition, environmentId));
    }

    public static boolean isWater(int fluidId) {
        Fluid fluid = Fluid.getAssetMap().getAsset(fluidId);
        return fluid != null && fluid.getId() != null && fluid.getId().startsWith(WATER_FLUID_ID);
    }

    static Vector3d buildTargetPosition(Vector3i block, Vector3d hit) {
        if (hit == null || !hit.isFinite()) {
            return new Vector3d(block).add(0.5, 0.78, 0.5);
        }
        return new Vector3d(
            Math.clamp(hit.x, block.x + 0.15, block.x + 0.85),
            block.y + 0.78,
            Math.clamp(hit.z, block.z + 0.15, block.z + 0.85)
        );
    }

    FishingRegionDefinition resolveRegion(String environmentId) {
        if (environmentId == null || environmentId.isBlank()) {
            return null;
        }
        String normalizedEnvironmentId = environmentId.toLowerCase(Locale.ROOT);
        FishingRegionDefinition exactRegion = regionsByEnvironmentId.get(normalizedEnvironmentId);
        if (exactRegion != null) {
            return exactRegion;
        }

        String zonePrefix = extractZonePrefix(normalizedEnvironmentId);
        if (zonePrefix == null) {
            return null;
        }
        // A zone name alone should use its default pool, regardless of table order.
        FishingRegionDefinition bestFallback = regionsByEnvironmentId.get("env_" + zonePrefix);
        int bestScore = 1;
        Set<String> environmentTokens = tokenizeEnvironmentId(normalizedEnvironmentId);
        for (FishingRegionDefinition region : fishingRegions) {
            int score = scoreFallbackRegion(region, environmentTokens, zonePrefix);
            if (score > bestScore) {
                bestScore = score;
                bestFallback = region;
            }
        }

        return bestFallback;
    }

    private int scoreFallbackRegion(FishingRegionDefinition region, Set<String> environmentTokens, String zonePrefix) {
        String regionZonePrefix = extractZonePrefix(region.regionId().toLowerCase(Locale.ROOT));
        if (!zonePrefix.equals(regionZonePrefix)) {
            return 0;
        }

        int bestScore = 0;
        for (String configuredEnvironmentId : region.environmentIds()) {
            int score = countSharedTokens(environmentTokens, tokenizeEnvironmentId(configuredEnvironmentId.toLowerCase(Locale.ROOT)));
            if (score > bestScore) {
                bestScore = score;
            }
        }
        return bestScore;
    }

    private String extractZonePrefix(String value) {
        int zoneIndex = value.indexOf("zone");
        if (zoneIndex < 0) {
            return null;
        }

        int endIndex = zoneIndex + 4;
        while (endIndex < value.length() && Character.isDigit(value.charAt(endIndex))) {
            endIndex++;
        }
        if (endIndex == zoneIndex + 4) {
            return null;
        }
        return value.substring(zoneIndex, endIndex);
    }

    private Set<String> tokenizeEnvironmentId(String value) {
        Set<String> tokens = new HashSet<>();
        for (String token : value.replace("env_", "").split("[^a-z0-9]+")) {
            if (!token.isBlank()) {
                tokens.add(token);
            }
        }
        return tokens;
    }

    private int countSharedTokens(Set<String> left, Set<String> right) {
        int shared = 0;
        for (String token : left) {
            if (right.contains(token)) {
                shared++;
            }
        }
        return shared;
    }
}
