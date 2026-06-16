// src/main/java/com/lukiedoggo/biomecompass/item/BiomeCompassItem.java
package com.lukiedoggo.biomecompass.item;

import com.lukiedoggo.biomecompass.BiomeCompassMod;
import com.lukiedoggo.biomecompass.data.BiomeCompassData;
import com.lukiedoggo.biomecompass.menu.BiomeCompassMenu;
import com.lukiedoggo.biomecompass.network.LeftClickPacket;
import com.lukiedoggo.biomecompass.network.ModNetworking;
import com.lukiedoggo.biomecompass.registry.ModSounds;
import com.lukiedoggo.biomecompass.search.BiomeSearchManager;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.ChatFormatting;
import net.minecraft.world.item.TooltipFlag;
import java.util.List;
import java.util.Random;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.NetworkHooks;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import org.jetbrains.annotations.NotNull;

public class BiomeCompassItem extends Item {
    public BiomeCompassItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        BiomeCompassData.ensureDefaults(stack);

        if (player.isShiftKeyDown()) {
            if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) {
                NetworkHooks.openScreen(
                        serverPlayer,
                        new SimpleMenuProvider(
                                (containerId, inv, p) -> new BiomeCompassMenu(containerId, inv),
                                Component.translatable("screen.biomecompassmod.biome_compass")
                        ),
                        buf -> buf.writeEnum(hand)
                );
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }

        // RMB — decrease range; play wind-down sound on client immediately
        if (level.isClientSide) {
            level.playLocalSound(
                    player.getX(), player.getY(), player.getZ(),
                    ModSounds.RANGE_DOWN.get(),
                    SoundSource.PLAYERS,
                    0.5F, 0.85F, false   // slightly lower pitch = winding down
            );
        }

        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) {
            BiomeCompassData.adjustRange(stack, -BiomeCompassData.STEP);
            BiomeSearchManager.invalidate(serverPlayer.getUUID());
            ModNetworking.sendToClient(serverPlayer, BiomeCompassData.buildSyncPacket(stack));
        }

        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    // The Lock states
    @Override
    public boolean isFoil(ItemStack stack) {
        return BiomeCompassData.isLocked(stack);
    }

    // Replace the entire inventoryTick method:
    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slotId, boolean isSelected) {
        super.inventoryTick(stack, level, entity, slotId, isSelected);

        if (level.isClientSide
                || !(level instanceof ServerLevel serverLevel)
                || !(entity instanceof ServerPlayer serverPlayer)) return;

        BiomeCompassData.ensureDefaults(stack);

        if (BiomeCompassData.isLocked(stack)) return;

        var biomeOpt = BiomeCompassData.getSelectedBiome(stack);
        if (biomeOpt.isEmpty()) return;

        // Advance the incremental search (at most CHECKS_PER_TICK lookups this tick).
        // The manager handles caching, throttling, and de-duplication internally.
        BiomeSearchManager.tick(
                serverLevel,
                serverPlayer,
                biomeOpt.get(),
                BiomeCompassData.getMinRange(stack),
                BiomeCompassData.getMaxRange(stack),
                result -> {
                    // Runs on the server thread when the search finishes
                    if (result.isPresent()) {
                        BiomeCompassData.setTargetPos(stack, result.get(), serverLevel);
                    } else {
                        BiomeCompassData.clearTarget(stack);
                    }
                    ModNetworking.sendToClient(serverPlayer, BiomeCompassData.buildSyncPacket(stack));
                }
        );
    }

    public static float angleProperty(ItemStack stack, ClientLevel level, LivingEntity entity, int seed) {
        if (entity == null) return 0.0F;

        // If a biome is selected but no target found yet, spin randomly
        // like the compass does in the Nether/End
        var target = BiomeCompassData.getTargetPos(stack);
        if (target.isEmpty()) {
            var biome = BiomeCompassData.getSelectedBiome(stack);
            if (biome.isPresent()) {
                // Use a combination of game time and a per-stack seed so
                // multiple compasses don't spin in sync
                long time = level != null ? level.getGameTime() : 0L;
                Random random = new Random(seed);
                return Mth.positiveModulo(
                        (float)(time * 0.017D + random.nextDouble()),
                        1.0F
                );
            }
            return 0.0F;
        }

        double dx = target.get().getX() + 0.5D - entity.getX();
        double dz = target.get().getZ() + 0.5D - entity.getZ();
        double angleToTarget = Math.atan2(dz, dx) / (Math.PI * 2.0D);
        double playerYaw = entity.getYRot() / 360.0D;

        return Mth.positiveModulo((float)(angleToTarget - playerYaw) + 0.25F, 1.0F);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        BiomeCompassData.ensureDefaults(stack);

        var biome = BiomeCompassData.getSelectedBiome(stack);
        int min = BiomeCompassData.getMinRange(stack);
        int max = BiomeCompassData.getMaxRange(stack);

        if (biome.isPresent()) {
            tooltip.add(Component.literal("Biome: ")
                    .append(Component.translatable("biome." + biome.get().getNamespace() + "." + biome.get().getPath()))
                    .withStyle(ChatFormatting.GREEN));
        } else {
            tooltip.add(Component.literal("Biome: None").withStyle(ChatFormatting.RED));
        }

        tooltip.add(Component.literal("Range: " + min + " - " + max)
                .withStyle(ChatFormatting.YELLOW));
        tooltip.add(Component.literal("LMB: +" + BiomeCompassData.STEP + " range")
                .withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.literal("RMB: -" + BiomeCompassData.STEP + " range")
                .withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.literal("Shift+LMB: Toggle lock")
                .withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.literal("Shift+RMB: Open biome selector")
                .withStyle(ChatFormatting.GRAY));

        if (BiomeCompassData.isLocked(stack)) {
            tooltip.add(Component.literal("LOCKED").withStyle(ChatFormatting.AQUA));
        }
    }

    @Mod.EventBusSubscriber(modid = BiomeCompassMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
    public static class ForgeEvents {

        @SubscribeEvent
        public static void onLeftClickEmpty(PlayerInteractEvent.LeftClickEmpty event) {
            handleLeftClick(event.getEntity());
        }

        @SubscribeEvent
        public static void onLeftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
            handleLeftClick(event.getEntity());
        }

        @SubscribeEvent
        public static void onPlayerLoggedOut(net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent event) {
            BiomeSearchManager.remove(event.getEntity().getUUID());
        }

        private static void handleLeftClick(Player player) {
            if (!player.level().isClientSide) return;

            ItemStack stack = player.getMainHandItem();
            if (!(stack.getItem() instanceof BiomeCompassItem)) return;

            if (player.isShiftKeyDown()) {
                // Shift+LMB — lock/unlock sound plays immediately on client
                player.level().playLocalSound(
                        player.getX(), player.getY(), player.getZ(),
                        ModSounds.LOCK_UNLOCK.get(),
                        SoundSource.PLAYERS,
                        0.5F, 1.0F, false
                );
            } else {
                // LMB — wind-up sound
                player.level().playLocalSound(
                        player.getX(), player.getY(), player.getZ(),
                        ModSounds.RANGE_UP.get(),
                        SoundSource.PLAYERS,
                        0.5F, 1.15F, false
                );
            }

            ModNetworking.sendToServer(new LeftClickPacket(player.isShiftKeyDown()));
        }
    }
}