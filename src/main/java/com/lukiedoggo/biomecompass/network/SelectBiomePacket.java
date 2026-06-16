// src/main/java/com/lukiedoggo/biomecompass/network/SelectBiomePacket.java
package com.lukiedoggo.biomecompass.network;

import com.lukiedoggo.biomecompass.data.BiomeCompassData;
import com.lukiedoggo.biomecompass.search.BiomeSearchManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record SelectBiomePacket(ResourceLocation biomeId) {
    public static void encode(SelectBiomePacket msg, FriendlyByteBuf buf) {
        buf.writeResourceLocation(msg.biomeId);
    }

    public static SelectBiomePacket decode(FriendlyByteBuf buf) {
        return new SelectBiomePacket(buf.readResourceLocation());
    }

    public static void handle(SelectBiomePacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null) return;

            ItemStack stack = BiomeCompassData.findHeldCompass(player);
            if (stack.isEmpty()) return;

            BiomeCompassData.setSelectedBiome(stack, msg.biomeId());
            BiomeCompassData.clearTarget(stack);

            // Always unlock — user is actively choosing a new biome,
            // so locking the old target makes no sense
            BiomeCompassData.setLocked(stack, false);

            BiomeSearchManager.invalidate(player.getUUID());

            ModNetworking.sendToClient(player, BiomeCompassData.buildSyncPacket(stack));
        });
        ctx.get().setPacketHandled(true);
    }
}