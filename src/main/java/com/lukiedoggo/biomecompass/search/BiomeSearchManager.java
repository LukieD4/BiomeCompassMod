package com.lukiedoggo.biomecompass.search;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Central manager for all Biome Compass searches.
 *
 * Each player has one {@link BiomeSearchState} that is advanced by at most
 * {@link BiomeSearchState#CHECKS_PER_TICK} biome lookups per game tick.
 *
 * Call {@link #tick} once per server tick for every player holding a compass.
 * Call {@link #invalidate} whenever the biome selection or range changes.
 * Call {@link #remove} when a player disconnects.
 *
 * All methods run on the server main thread — no concurrency needed.
 */
public final class BiomeSearchManager {

    private BiomeSearchManager() {}

    private static final Map<UUID, BiomeSearchState> STATES = new HashMap<>();

    /**
     * Drive the search for one player for this tick.
     *
     * - Cache still valid → {@code onResult} is NOT called; the item's NBT
     *   already holds the correct target.
     * - Search just finished → {@code onResult} fires with the result.
     * - Search in progress → work is advanced silently; nothing is called yet.
     *
     * @param onResult called on the server thread when a search completes
     */
    public static void tick(ServerLevel level, ServerPlayer player,
                            ResourceLocation biomeId, int minRange, int maxRange,
                            Consumer<Optional<BlockPos>> onResult) {

        UUID id    = player.getUUID();
        var  state = STATES.computeIfAbsent(id, k -> new BiomeSearchState());

        BlockPos pos = player.blockPosition();
        int y = Mth.clamp(pos.getY(), level.getMinBuildHeight(), level.getMaxBuildHeight() - 1);

        if (state.shouldStart(pos, biomeId, minRange, maxRange, level.getGameTime())) {
            state.startSearch(pos, biomeId, minRange, maxRange, y);
        }

        if (!state.isSearching()) return; // cache valid, nothing to do

        @Nullable Optional<BlockPos> result = state.advanceTick(level);
        if (result != null) onResult.accept(result);
    }

    /**
     * Discard the cached result and force a fresh search next tick.
     * Call whenever the biome selection or scan range changes.
     */
    public static void invalidate(UUID playerId) {
        var state = STATES.get(playerId);
        if (state != null) state.forceRefresh();
    }

    /** Clean up when a player disconnects. */
    public static void remove(UUID playerId) {
        STATES.remove(playerId);
    }
}