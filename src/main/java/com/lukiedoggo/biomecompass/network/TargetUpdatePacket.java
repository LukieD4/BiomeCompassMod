package com.lukiedoggo.biomecompass.network;

import com.lukiedoggo.biomecompass.data.BiomeCompassData;
import com.lukiedoggo.biomecompass.registry.ModSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record TargetUpdatePacket(
        boolean hasTarget,
        BlockPos pos,
        String dimension,
        int minRange,
        int maxRange,
        boolean locked,
        String selectedBiome   // NEW — empty string means none
) {

    public static void encode(TargetUpdatePacket pkt, FriendlyByteBuf buf) {
        buf.writeBoolean(pkt.hasTarget);
        if (pkt.hasTarget) {
            buf.writeBlockPos(pkt.pos);
            buf.writeUtf(pkt.dimension);
        }
        buf.writeVarInt(pkt.minRange);
        buf.writeVarInt(pkt.maxRange);
        buf.writeBoolean(pkt.locked);
        buf.writeUtf(pkt.selectedBiome);   // NEW
    }

    public static TargetUpdatePacket decode(FriendlyByteBuf buf) {
        boolean has = buf.readBoolean();
        BlockPos pos = null;
        String dim = "";
        if (has) {
            pos = buf.readBlockPos();
            dim = buf.readUtf();
        }
        int min = buf.readVarInt();
        int max = buf.readVarInt();
        boolean locked = buf.readBoolean();
        String biome = buf.readUtf();      // NEW
        return new TargetUpdatePacket(has, pos, dim, min, max, locked, biome);
    }

    public static void handle(TargetUpdatePacket pkt, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null) return;

            ItemStack stack = BiomeCompassData.findHeldCompass(mc.player);
            if (stack.isEmpty()) return;

            var tag = stack.getOrCreateTag();

            // Determine previous state to detect transitions for sounds
            boolean hadTarget = tag.contains("LodestonePos");

            if (pkt.hasTarget) {
                tag.put("LodestonePos", NbtUtils.writeBlockPos(pkt.pos));
                tag.putString("LodestoneDimension", pkt.dimension);
                tag.putBoolean("LodestoneTracked", false);
            } else {
                tag.remove("LodestonePos");
                tag.remove("LodestoneDimension");
                tag.remove("LodestoneTracked");
            }

            tag.putInt(BiomeCompassData.TAG_SCAN_MIN, pkt.minRange);
            tag.putInt(BiomeCompassData.TAG_SCAN_MAX, pkt.maxRange);
            tag.putBoolean(BiomeCompassData.TAG_LOCKED, pkt.locked);

            // Sync selected biome so ClientTickHandler reads the right name immediately
            BiomeCompassData.setSelectedBiomeRaw(stack, pkt.selectedBiome);

            // Play tracking transition sounds
            if (mc.level != null) {
                var playerPos = mc.player.position();

                if (!hadTarget && pkt.hasTarget) {
                    // Was searching, now found — play found sound
                    mc.level.playLocalSound(
                            playerPos.x, playerPos.y, playerPos.z,
                            ModSounds.TRACKING_FOUND.get(),
                            SoundSource.PLAYERS,
                            0.6F, 1.0F, false
                    );
                } else if (hadTarget && !pkt.hasTarget) {
                    // Had a lock, now lost — play lost sound
                    mc.level.playLocalSound(
                            playerPos.x, playerPos.y, playerPos.z,
                            ModSounds.TRACKING_LOST.get(),
                            SoundSource.PLAYERS,
                            0.6F, 1.0F, false
                    );
                }
            }
        });
        ctx.get().setPacketHandled(true);
    }
}