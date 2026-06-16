// src/main/java/com/lukiedoggo/biomecompass/registry/ModMenus.java
package com.lukiedoggo.biomecompass.registry;

import com.lukiedoggo.biomecompass.BiomeCompassMod;
import com.lukiedoggo.biomecompass.menu.BiomeCompassMenu;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public class ModMenus {
    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(Registries.MENU, BiomeCompassMod.MODID);

    public static final RegistryObject<MenuType<BiomeCompassMenu>> BIOME_COMPASS_MENU =
            MENUS.register("biome_compass_menu", () -> IForgeMenuType.create(BiomeCompassMenu::new));
}