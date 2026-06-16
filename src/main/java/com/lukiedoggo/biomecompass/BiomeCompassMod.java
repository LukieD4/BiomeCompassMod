// src/main/java/com/lukiedoggo/biomecompass/BiomeCompassMod.java
package com.lukiedoggo.biomecompass;

import com.lukiedoggo.biomecompass.client.BiomeCompassScreen;
import com.lukiedoggo.biomecompass.item.BiomeCompassItem;
import com.lukiedoggo.biomecompass.network.ModNetworking;
import com.lukiedoggo.biomecompass.registry.ModItems;
import com.lukiedoggo.biomecompass.registry.ModMenus;
import com.lukiedoggo.biomecompass.registry.ModSounds;
import com.mojang.logging.LogUtils;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;
import org.slf4j.Logger;

@SuppressWarnings("removal")
@Mod(BiomeCompassMod.MODID)
public class BiomeCompassMod {
    public static final String MODID = "biomecompassmod";
    private static final Logger LOGGER = LogUtils.getLogger();

    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);

    public static final RegistryObject<CreativeModeTab> BIOMECOMPASS_TAB =
            CREATIVE_MODE_TABS.register("biomecompass_tab", () -> CreativeModeTab.builder()
                    .title(net.minecraft.network.chat.Component.literal("Biome Compass"))
                    .icon(() -> ModItems.BIOME_COMPASS.get().getDefaultInstance())
                    .displayItems((params, output) -> output.accept(ModItems.BIOME_COMPASS.get()))
                    .build());

    public BiomeCompassMod() {
        IEventBus modEventBus = net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext.get().getModEventBus();

        ModItems.ITEMS.register(modEventBus);
        ModMenus.MENUS.register(modEventBus);
        ModSounds.SOUNDS.register(modEventBus);
        CREATIVE_MODE_TABS.register(modEventBus);

        ModNetworking.register();

        MinecraftForge.EVENT_BUS.register(this);
    }
}