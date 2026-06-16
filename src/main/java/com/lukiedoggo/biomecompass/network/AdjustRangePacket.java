// src/main/java/com/lukiedoggo/biomecompass/network/AdjustRangePacket.java
package com.lukiedoggo.biomecompass.network;

import com.lukiedoggo.biomecompass.data.BiomeCompassData;
import com.lukiedoggo.biomecompass.search.BiomeSearchManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record AdjustRangePacket(int delta) {
    public static void encode(AdjustRangePacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.delta);
    }

    public static AdjustRangePacket decode(FriendlyByteBuf buf) {
        return new AdjustRangePacket(buf.readVarInt());
    }

    public static void handle(AdjustRangePacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null) return;

            ItemStack stack = BiomeCompassData.findHeldCompass(player);
            if (stack.isEmpty()) return;

            BiomeCompassData.adjustRange(stack, msg.delta());
            BiomeSearchManager.invalidate(player.getUUID());
            ModNetworking.sendToClient(player, BiomeCompassData.buildSyncPacket(stack));
        });
        ctx.get().setPacketHandled(true);
    }
}