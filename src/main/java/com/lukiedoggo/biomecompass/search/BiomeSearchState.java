package com.lukiedoggo.biomecompass.search;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

/**
 * Tracks the incremental biome search state for one player.
 *
 * The search sweeps outward in concentric Chebyshev-distance rings.
 * Each call to {@link #advanceTick} does at most {@link #CHECKS_PER_TICK}
 * biome lookups, so no single tick is ever blocked for long.
 *
 * Results are cached: if the player hasn't moved and the biome/range hasn't
 * changed, the previous result is reused until {@link #REFRESH_TICKS} elapse.
 */
public class BiomeSearchState {

    // ── Tuning ────────────────────────────────────────────────────────────────

    /** Block granularity. 32 = one chunk width; accurate for all vanilla biomes. */
    public static final int STEP = 32;

    /** Max biome lookups per tick — keeps per-tick cost under ~0.1 ms. */
    public static final int CHECKS_PER_TICK = 600;

    /** Squared distance the player must travel before a new search is needed. */
    public static final long MOVE_THRESHOLD_SQ = 50L * 50;

    /** Ticks between automatic re-searches while stationary (~4 s). */
    public static final long REFRESH_TICKS = 80L;

    // ── Search context ────────────────────────────────────────────────────────

    private BlockPos         origin;
    private ResourceLocation biomeId;
    private int              snappedMin;  // minRange rounded up to nearest STEP
    private int              snappedMax;  // maxRange rounded down to nearest STEP
    private int              levelY;

    // ── Iterator state ────────────────────────────────────────────────────────

    /** Current ring radius (always a multiple of STEP). */
    private int radius;

    /**
     * Which edge of the current ring:
     * 0 = top    (dz = -r, dx left→right)
     * 1 = right  (dx = +r, dz skipping corners)
     * 2 = bottom (dz = +r, dx right→left)
     * 3 = left   (dx = -r, dz skipping corners)
     */
    private int edge;

    /** Offset in blocks along the current edge (0, STEP, 2·STEP, …). */
    private int edgePos;

    // ── Lifecycle ─────────────────────────────────────────────────────────────

    private boolean searching    = false;
    private boolean forceRefresh = false;

    // ── Cache ─────────────────────────────────────────────────────────────────

    private Optional<BlockPos> lastResult       = Optional.empty();
    private BlockPos           lastSearchOrigin;
    private long               lastFinishTime   = Long.MIN_VALUE;
    private int                lastMin, lastMax;

    // ─────────────────────────────────────────────────────────────────────────

    public boolean isSearching() { return searching; }

    /** Returns the most recently completed search result. */
    public Optional<BlockPos> getLastResult() { return lastResult; }

    /**
     * Force the next {@link #shouldStart} call to return {@code true},
     * discarding the cache and aborting any in-progress search.
     */
    public void forceRefresh() {
        forceRefresh = true;
        searching    = false;
    }

    /** Returns {@code true} if a new search should begin. */
    public boolean shouldStart(BlockPos playerPos, ResourceLocation biome,
                               int min, int max, long gameTime) {
        if (searching)  return false;
        if (biome == null) return false;
        if (forceRefresh) return true;
        if (biomeId == null || !biome.equals(biomeId)) return true;
        if (min != lastMin || max != lastMax)          return true;
        if (lastSearchOrigin == null)                  return true;

        long elapsed = gameTime - lastFinishTime;
        if (elapsed < REFRESH_TICKS)
            return playerPos.distSqr(lastSearchOrigin) > MOVE_THRESHOLD_SQ;

        return true;
    }

    /**
     * Resets the iterator and starts a new search.
     * Safe to call while a previous search is still running.
     */
    public void startSearch(BlockPos origin, ResourceLocation biomeId,
                            int minRange, int maxRange, int y) {
        this.origin     = origin;
        this.biomeId    = biomeId;
        this.snappedMin = ((minRange + STEP - 1) / STEP) * STEP; // ceil
        this.snappedMax =  (maxRange / STEP) * STEP;             // floor
        this.levelY     = y;
        this.lastMin    = minRange;
        this.lastMax    = maxRange;
        this.lastSearchOrigin = origin;

        this.radius  = Math.max(0, snappedMin);
        this.edge    = 0;
        this.edgePos = 0;

        this.searching    = true;
        this.forceRefresh = false;
    }

    /**
     * Advance the search by up to {@link #CHECKS_PER_TICK} biome lookups.
     *
     * @return the completed result when done this tick
     *         ({@code Optional.empty()} = not found, {@code Optional.of(pos)} = found),
     *         or {@code null} if the search is still in progress.
     */
    @Nullable
    public Optional<BlockPos> advanceTick(ServerLevel level) {
        if (!searching) return null;

        int checks = 0;

        while (checks < CHECKS_PER_TICK) {

            if (radius > snappedMax) {
                return finish(Optional.empty(), level.getGameTime());
            }

            // Special case: the origin point (radius == 0)
            if (radius == 0) {
                BlockPos p = new BlockPos(origin.getX(), levelY, origin.getZ());
                if (isBiome(level, p)) return finish(Optional.of(p.immutable()), level.getGameTime());
                checks++;
                radius  = STEP;
                edge    = 0;
                edgePos = 0;
                continue;
            }

            // Check the current perimeter point
            BlockPos p = new BlockPos(
                    origin.getX() + currentDx(),
                    levelY,
                    origin.getZ() + currentDz());

            if (isBiome(level, p)) return finish(Optional.of(p.immutable()), level.getGameTime());
            checks++;
            advanceIterator();
        }

        return null; // still running
    }

    // ── Iterator helpers ──────────────────────────────────────────────────────

    private int currentDx() {
        return switch (edge) {
            case 0  -> -radius + edgePos;  // top:    left → right
            case 1  ->  radius;            // right:  fixed
            case 2  ->  radius - edgePos;  // bottom: right → left
            default -> -radius;            // left:   fixed
        };
    }

    private int currentDz() {
        return switch (edge) {
            case 0  -> -radius;                   // top:    fixed
            case 1  -> -radius + STEP + edgePos;  // right:  skips corners
            case 2  ->  radius;                   // bottom: fixed
            default ->  radius - STEP - edgePos;  // left:   skips corners
        };
    }

    private void advanceIterator() {
        edgePos += STEP;
        // top/bottom span the full width; left/right exclude corners
        boolean exhausted = (edge == 0 || edge == 2)
                ? edgePos > 2 * radius
                : edgePos > 2 * radius - 2 * STEP;
        if (exhausted) {
            edgePos = 0;
            if (++edge > 3) {
                edge = 0;
                radius += STEP;
            }
        }
    }

    private Optional<BlockPos> finish(Optional<BlockPos> result, long gameTime) {
        lastResult     = result;
        lastFinishTime = gameTime;
        searching      = false;
        return result;
    }

    private boolean isBiome(ServerLevel level, BlockPos pos) {
        return level.getBiome(pos)
                .unwrapKey()
                .map(k -> k.location().equals(biomeId))
                .orElse(false);
    }
}