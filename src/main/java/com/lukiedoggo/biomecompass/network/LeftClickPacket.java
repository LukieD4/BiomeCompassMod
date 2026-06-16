package com.lukiedoggo.biomecompass.network;

import com.lukiedoggo.biomecompass.data.BiomeCompassData;
import com.lukiedoggo.biomecompass.item.BiomeCompassItem;
import com.lukiedoggo.biomecompass.search.BiomeSearchManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record LeftClickPacket(boolean isShiftHeld) {

    public static void encode(LeftClickPacket msg, FriendlyByteBuf buf) {
        buf.writeBoolean(msg.isShiftHeld);
    }

    public static LeftClickPacket decode(FriendlyByteBuf buf) {
        return new LeftClickPacket(buf.readBoolean());
    }

    public static void handle(LeftClickPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null) return;

            ItemStack stack = BiomeCompassData.findHeldCompass(player);
            if (stack.isEmpty()) return;

            if (msg.isShiftHeld()) {
                boolean nowLocked = !BiomeCompassData.isLocked(stack);
                BiomeCompassData.setLocked(stack, nowLocked);
                if (!nowLocked) {
                    BiomeSearchManager.invalidate(player.getUUID()); // re-search on unlock
                }
            } else {
                // LMB — increase range
                BiomeCompassData.adjustRange(stack, BiomeCompassData.STEP);
                BiomeSearchManager.invalidate(player.getUUID());
            }

            ModNetworking.sendToClient(player, BiomeCompassData.buildSyncPacket(stack));
        });
        ctx.get().setPacketHandled(true);
    }
}