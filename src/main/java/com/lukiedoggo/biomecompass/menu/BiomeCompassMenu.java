// src/main/java/com/lukiedoggo/biomecompass/menu/BiomeCompassMenu.java
package com.lukiedoggo.biomecompass.menu;

import com.lukiedoggo.biomecompass.registry.ModMenus;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;

public class BiomeCompassMenu extends AbstractContainerMenu {
    private final InteractionHand hand;

    public BiomeCompassMenu(int containerId, Inventory inventory) {
        super(ModMenus.BIOME_COMPASS_MENU.get(), containerId);
        this.hand = InteractionHand.MAIN_HAND; // fallback
    }

    public BiomeCompassMenu(int containerId, Inventory inventory, InteractionHand hand) {
        super(ModMenus.BIOME_COMPASS_MENU.get(), containerId);
        this.hand = hand;
    }

    public BiomeCompassMenu(int containerId, Inventory inventory, FriendlyByteBuf buf) {
        super(ModMenus.BIOME_COMPASS_MENU.get(), containerId);
        this.hand = buf.readEnum(InteractionHand.class);
    }

    public InteractionHand getHand() {
        return hand;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return true;
    }
}