// src/main/java/com/lukiedoggo/biomecompass/registry/ModItems.java
package com.lukiedoggo.biomecompass.registry;

import com.lukiedoggo.biomecompass.BiomeCompassMod;
import com.lukiedoggo.biomecompass.item.BiomeCompassItem;
import net.minecraft.world.item.Item;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, BiomeCompassMod.MODID);

    public static final RegistryObject<Item> BIOME_COMPASS = ITEMS.register("biome_compass",
            () -> new BiomeCompassItem(new Item.Properties().stacksTo(1)));
}