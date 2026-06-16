// src/main/java/com/lukiedoggo/biomecompass/search/BiomeSearchUtil.java
package com.lukiedoggo.biomecompass.search;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;

import java.util.Comparator;
import java.util.Optional;

public final class BiomeSearchUtil {
    private BiomeSearchUtil() {}

    public static Optional<BlockPos> findNearestBiome(ServerLevel level, BlockPos origin, ResourceLocation biomeId, int minRange, int maxRange) {
        int step = 8;
        int y = Math.max(level.getMinBuildHeight(), Math.min(origin.getY(), level.getMaxBuildHeight() - 1));

        BlockPos bestPos = null;
        double bestDistance = Double.MAX_VALUE;

        for (int radius = Math.max(0, minRange); radius <= maxRange; radius += step) {
            for (int dx = -radius; dx <= radius; dx += step) {
                for (int dz = -radius; dz <= radius; dz += step) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != radius) {
                        continue;
                    }

                    BlockPos sample = new BlockPos(origin.getX() + dx, y, origin.getZ() + dz);
                    if (isBiome(level, sample, biomeId)) {
                        double dist = sample.distSqr(origin);
                        if (dist < bestDistance) {
                            bestDistance = dist;
                            bestPos = sample.immutable();
                        }
                    }
                }
            }

            if (bestPos != null) {
                return Optional.of(bestPos);
            }
        }

        return Optional.empty();
    }

    private static boolean isBiome(ServerLevel level, BlockPos pos, ResourceLocation biomeId) {
        return level.getBiome(pos)
                .unwrapKey()
                .map(key -> key.location().equals(biomeId))
                .orElse(false);
    }
}