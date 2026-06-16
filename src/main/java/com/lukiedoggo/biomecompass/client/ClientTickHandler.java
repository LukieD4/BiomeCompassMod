package com.lukiedoggo.biomecompass.client;

import com.lukiedoggo.biomecompass.BiomeCompassMod;
import com.lukiedoggo.biomecompass.data.BiomeCompassData;
import com.lukiedoggo.biomecompass.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = BiomeCompassMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public class ClientTickHandler {

    private static int tickCounter = 0;

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;

        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.isPaused()) return;

        // Only update every 10 ticks (twice per second) — enough for smooth feel
        if (tickCounter++ % 10 != 0) return;

        // Check main hand then offhand
        ItemStack stack = mc.player.getMainHandItem();
        if (!stack.is(ModItems.BIOME_COMPASS.get())) {
            stack = mc.player.getOffhandItem();
        }
        if (!stack.is(ModItems.BIOME_COMPASS.get())) return;

        var targetOpt = BiomeCompassData.getTargetPos(stack);
        var biomeOpt  = BiomeCompassData.getSelectedBiome(stack);

        if (biomeOpt.isEmpty()) {
            mc.player.displayClientMessage(
                    Component.literal("Biome Compass: ")
                            .withStyle(ChatFormatting.GOLD)
                            .append(Component.literal("No biome selected")
                                    .withStyle(ChatFormatting.RED)),
                    true
            );
            return;
        }

        // Translate the biome name the same way the screen does
        String biomeKey = "biome." + biomeOpt.get().getNamespace() + "." + biomeOpt.get().getPath();
        Component biomeName = Component.translatable(biomeKey);

        if (targetOpt.isEmpty()) {
            mc.player.displayClientMessage(
                    Component.literal("Searching for ")
                            .withStyle(ChatFormatting.GOLD)
                            .append(biomeName.copy().withStyle(ChatFormatting.GREEN))
                            .append(Component.literal("...").withStyle(ChatFormatting.GRAY))
                            .append(Component.literal(" | ").withStyle(ChatFormatting.DARK_GRAY))
                            .append(Component.literal(
                                            BiomeCompassData.getMinRange(stack) + "-"
                                                    + BiomeCompassData.getMaxRange(stack) + "m")
                                    .withStyle(ChatFormatting.YELLOW)),
                    true
            );
            return;
        }

        BlockPos target = targetOpt.get();
        BlockPos player = mc.player.blockPosition();

        // Horizontal distance only — Y distance isn't useful for navigation
        int dx = target.getX() - player.getX();
        int dz = target.getZ() - player.getZ();
        int dist = (int) Math.sqrt(dx * dx + dz * dz);

        // Cardinal hint so the player knows which way to go
        String cardinal = getCardinal(dx, dz);

        boolean locked = BiomeCompassData.isLocked(stack);

        mc.player.displayClientMessage(
                Component.literal("Biome: ")
                        .withStyle(ChatFormatting.GOLD)
                        .append(biomeName.copy().withStyle(ChatFormatting.GREEN))
                        .append(Component.literal(" | ").withStyle(ChatFormatting.DARK_GRAY))
                        .append(Component.literal(dist + "m " + cardinal)
                                .withStyle(dist < 100 ? ChatFormatting.GREEN
                                        : dist < 500 ? ChatFormatting.YELLOW
                                          : ChatFormatting.RED))
                        .append(Component.literal(" | ").withStyle(ChatFormatting.DARK_GRAY))
                        .append(locked
                                ? Component.literal("LOCKED").withStyle(ChatFormatting.AQUA)
                                : Component.literal("TRACKING").withStyle(ChatFormatting.GRAY))
                        .append(Component.literal(" | ").withStyle(ChatFormatting.DARK_GRAY))
                        .append(Component.literal(
                                        BiomeCompassData.getMinRange(stack) + "-"
                                                + BiomeCompassData.getMaxRange(stack) + "m")
                                .withStyle(ChatFormatting.YELLOW)),
                true
        );
    }

    private static String getCardinal(int dx, int dz) {
        double angle = Math.toDegrees(Math.atan2(dz, dx));
        // atan2 gives East=0, so we normalise to North=0 compass bearing
        double bearing = (angle + 90 + 360) % 360;

        if (bearing < 22.5)  return "N";
        if (bearing < 67.5)  return "NE";
        if (bearing < 112.5) return "E";
        if (bearing < 157.5) return "SE";
        if (bearing < 202.5) return "S";
        if (bearing < 247.5) return "SW";
        if (bearing < 292.5) return "W";
        if (bearing < 337.5) return "NW";
        return "N";
    }
}