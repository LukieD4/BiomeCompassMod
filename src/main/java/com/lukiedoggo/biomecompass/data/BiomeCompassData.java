// src/main/java/com/lukiedoggo/biomecompass/data/BiomeCompassData.java
package com.lukiedoggo.biomecompass.data;

import com.lukiedoggo.biomecompass.item.BiomeCompassItem;
import com.lukiedoggo.biomecompass.network.TargetUpdatePacket;
import com.lukiedoggo.biomecompass.search.BiomeSearchUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.Optional;

public final class BiomeCompassData {
    private BiomeCompassData() {}

    public static final String TAG_SELECTED_BIOME = "SelectedBiome";
    public static final String TAG_SCAN_MIN = "ScanMin";
    public static final String TAG_SCAN_MAX = "ScanMax";

    public static final String TAG_TARGET_POS = "LodestonePos";
    public static final String TAG_TARGET_DIMENSION = "LodestoneDimension";
    public static final String TAG_TARGET_TRACKED = "LodestoneTracked";
    public static final String TAG_LOCKED = "Locked";

    public static boolean isLocked(ItemStack stack) {
        return stack.getOrCreateTag().getBoolean(TAG_LOCKED);
    }

    public static void setLocked(ItemStack stack, boolean locked) {
        stack.getOrCreateTag().putBoolean(TAG_LOCKED, locked);
    }

    public static final int DEFAULT_MIN = 100;
    public static final int DEFAULT_MAX = 300;
    public static final int STEP = 200;
    public static final int MIN_ALLOWED = 100;
    public static final int MAX_ALLOWED = 10000;

    public static void ensureDefaults(ItemStack stack) {
        CompoundTag tag = stack.getOrCreateTag();
        if (!tag.contains(TAG_SCAN_MIN, Tag.TAG_INT)) {
            tag.putInt(TAG_SCAN_MIN, DEFAULT_MIN);
        }
        if (!tag.contains(TAG_SCAN_MAX, Tag.TAG_INT)) {
            tag.putInt(TAG_SCAN_MAX, DEFAULT_MAX);
        }
    }

    public static int getMinRange(ItemStack stack) {
        CompoundTag tag = stack.getOrCreateTag();
        return tag.contains(TAG_SCAN_MIN, Tag.TAG_INT) ? tag.getInt(TAG_SCAN_MIN) : DEFAULT_MIN;
    }

    public static int getMaxRange(ItemStack stack) {
        CompoundTag tag = stack.getOrCreateTag();
        return tag.contains(TAG_SCAN_MAX, Tag.TAG_INT) ? tag.getInt(TAG_SCAN_MAX) : DEFAULT_MAX;
    }

    public static void setRange(ItemStack stack, int min, int max) {
        CompoundTag tag = stack.getOrCreateTag();
        tag.putInt(TAG_SCAN_MIN, min);
        tag.putInt(TAG_SCAN_MAX, max);
    }

    public static void adjustRange(ItemStack stack, int delta) {
        ensureDefaults(stack);

        int min = getMinRange(stack) + delta;
        int max = getMaxRange(stack) + delta;

        min = Math.max(MIN_ALLOWED, Math.min(min, MAX_ALLOWED - STEP));
        max = Math.max(min + STEP, Math.min(max, MAX_ALLOWED));

        setRange(stack, min, max);
    }

    public static TargetUpdatePacket buildSyncPacket(ItemStack stack) {
        Optional<BlockPos> pos = getTargetPos(stack);
        int min = getMinRange(stack);
        int max = getMaxRange(stack);
        boolean locked = isLocked(stack);
        String biome = getSelectedBiomeRaw(stack);   // NEW

        if (pos.isPresent()) {
            CompoundTag tag = stack.getOrCreateTag();
            String dim = tag.getString(TAG_TARGET_DIMENSION);
            return new TargetUpdatePacket(true, pos.get(), dim, min, max, locked, biome);
        } else {
            return new TargetUpdatePacket(false, null, "", min, max, locked, biome);
        }
    }

    public static String getSelectedBiomeRaw(ItemStack stack) {
        CompoundTag tag = stack.getOrCreateTag();
        return tag.contains(TAG_SELECTED_BIOME, Tag.TAG_STRING)
                ? tag.getString(TAG_SELECTED_BIOME)
                : "";
    }

    public static Optional<ResourceLocation> getSelectedBiome(ItemStack stack) {
        CompoundTag tag = stack.getOrCreateTag();
        if (!tag.contains(TAG_SELECTED_BIOME, Tag.TAG_STRING)) {
            return Optional.empty();
        }

        return Optional.ofNullable(ResourceLocation.tryParse(tag.getString(TAG_SELECTED_BIOME)));
    }

    public static void setSelectedBiomeRaw(ItemStack stack, String raw) {
        if (raw == null || raw.isEmpty()) {
            stack.getOrCreateTag().remove(TAG_SELECTED_BIOME);
        } else {
            stack.getOrCreateTag().putString(TAG_SELECTED_BIOME, raw);
        }
    }

    public static void setSelectedBiome(ItemStack stack, ResourceLocation biomeId) {
        stack.getOrCreateTag().putString(TAG_SELECTED_BIOME, biomeId.toString());
    }

    public static Optional<BlockPos> getTargetPos(ItemStack stack) {
        CompoundTag tag = stack.getOrCreateTag();
        if (!tag.contains(TAG_TARGET_POS, Tag.TAG_COMPOUND)) {
            return Optional.empty();
        }

        return Optional.of(NbtUtils.readBlockPos(tag.getCompound(TAG_TARGET_POS)));
    }

    public static void setTargetPos(ItemStack stack, BlockPos pos, ServerLevel level) {
        CompoundTag tag = stack.getOrCreateTag();
        tag.put(TAG_TARGET_POS, NbtUtils.writeBlockPos(pos));
        tag.putString(TAG_TARGET_DIMENSION, level.dimension().location().toString());
        tag.putBoolean(TAG_TARGET_TRACKED, false);
    }

    public static void clearTarget(ItemStack stack) {
        CompoundTag tag = stack.getOrCreateTag();
        tag.remove(TAG_TARGET_POS);
        tag.remove(TAG_TARGET_DIMENSION);
        tag.remove(TAG_TARGET_TRACKED);
    }

    public static void refreshTarget(ServerLevel level, Player player, ItemStack stack) {
        // Don't update the target while locked
        if (isLocked(stack)) return;

        Optional<ResourceLocation> selectedBiome = getSelectedBiome(stack);
        if (selectedBiome.isEmpty()) {
            clearTarget(stack);
            return;
        }

        Optional<BlockPos> found = BiomeSearchUtil.findNearestBiome(
                level,
                player.blockPosition(),
                selectedBiome.get(),
                getMinRange(stack),
                getMaxRange(stack)
        );

        if (found.isPresent()) {
            setTargetPos(stack, found.get(), level);
        } else {
            clearTarget(stack);
        }
    }

    public static ItemStack findHeldCompass(Player player) {
        if (player.getMainHandItem().getItem() instanceof BiomeCompassItem) {
            return player.getMainHandItem();
        }
        if (player.getOffhandItem().getItem() instanceof BiomeCompassItem) {
            return player.getOffhandItem();
        }
        return ItemStack.EMPTY;
    }
}