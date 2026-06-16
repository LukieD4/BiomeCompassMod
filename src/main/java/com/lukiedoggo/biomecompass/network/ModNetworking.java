// src/main/java/com/lukiedoggo/biomecompass/network/ModNetworking.java
package com.lukiedoggo.biomecompass.network;

import com.lukiedoggo.biomecompass.BiomeCompassMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

import static com.lukiedoggo.biomecompass.BiomeCompassMod.MODID;

public final class ModNetworking {
    private ModNetworking() {}

    private static final String PROTOCOL = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            ResourceLocation.fromNamespaceAndPath(MODID, "main"),
            () -> PROTOCOL,
            PROTOCOL::equals,
            PROTOCOL::equals
    );

    public static void register() {
        int id = 0;

        CHANNEL.messageBuilder(SelectBiomePacket.class, id++)
                .encoder(SelectBiomePacket::encode)
                .decoder(SelectBiomePacket::decode)
                .consumerMainThread(SelectBiomePacket::handle)
                .add();

        CHANNEL.messageBuilder(AdjustRangePacket.class, id++)
                .encoder(AdjustRangePacket::encode)
                .decoder(AdjustRangePacket::decode)
                .consumerMainThread(AdjustRangePacket::handle)
                .add();

        CHANNEL.messageBuilder(TargetUpdatePacket.class, id++)
                .encoder(TargetUpdatePacket::encode)
                .decoder(TargetUpdatePacket::decode)
                .consumerMainThread(TargetUpdatePacket::handle)
                .add();

        CHANNEL.messageBuilder(LeftClickPacket.class, id++)
                .encoder(LeftClickPacket::encode)
                .decoder(LeftClickPacket::decode)
                .consumerMainThread(LeftClickPacket::handle)
                .add();
    }

    public static void sendToServer(LeftClickPacket packet) {
        CHANNEL.sendToServer(packet);
    }

    // add this helper
    public static void sendToClient(ServerPlayer player, Object packet) {
        CHANNEL.send(net.minecraftforge.network.PacketDistributor.PLAYER.with(() -> player), packet);
    }

    public static <T> void sendToServer(T packet) {
        CHANNEL.sendToServer(packet);
    }
}