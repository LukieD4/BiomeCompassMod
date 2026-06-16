package com.lukiedoggo.biomecompass.client;

import com.lukiedoggo.biomecompass.BiomeCompassMod;
import com.lukiedoggo.biomecompass.item.BiomeCompassItem;
import com.lukiedoggo.biomecompass.menu.BiomeCompassMenu;
import com.lukiedoggo.biomecompass.registry.ModItems;
import com.lukiedoggo.biomecompass.registry.ModMenus;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid = BiomeCompassMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ClientSetup {

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        System.out.println("[BiomeCompass] ClientSetup firing...");
        event.enqueueWork(() -> {
            System.out.println("[BiomeCompass] enqueueWork running...");

            MenuScreens.register(ModMenus.BIOME_COMPASS_MENU.get(), BiomeCompassScreen::new);
            System.out.println("[BiomeCompass] MenuScreens registered");

            ItemProperties.register(
                    ModItems.BIOME_COMPASS.get(),
                    new ResourceLocation(BiomeCompassMod.MODID, "angle"),
                    BiomeCompassItem::angleProperty
            );
            System.out.println("[BiomeCompass] ItemProperties registered");
        });
    }
}