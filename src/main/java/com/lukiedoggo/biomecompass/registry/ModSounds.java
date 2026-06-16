package com.lukiedoggo.biomecompass.registry;

import com.lukiedoggo.biomecompass.BiomeCompassMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import static com.lukiedoggo.biomecompass.BiomeCompassMod.MODID;

public class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS =
            DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, MODID);

    // Existing
    public static final RegistryObject<SoundEvent> TELEPORT = SOUNDS.register("teleport",
            () -> SoundEvent.createVariableRangeEvent(
                    ResourceLocation.fromNamespaceAndPath(MODID, "teleport")));

    // Range increase (LMB wind-up)
    public static final RegistryObject<SoundEvent> RANGE_UP = SOUNDS.register("range_up",
            () -> SoundEvent.createVariableRangeEvent(
                    ResourceLocation.fromNamespaceAndPath(MODID, "range_up")));

    // Range decrease (RMB wind-down)
    public static final RegistryObject<SoundEvent> RANGE_DOWN = SOUNDS.register("range_down",
            () -> SoundEvent.createVariableRangeEvent(
                    ResourceLocation.fromNamespaceAndPath(MODID, "range_down")));

    // Target lost — compass starts searching
    public static final RegistryObject<SoundEvent> TRACKING_LOST = SOUNDS.register("tracking_lost",
            () -> SoundEvent.createVariableRangeEvent(
                    ResourceLocation.fromNamespaceAndPath(MODID, "tracking_lost")));

    // Target found — compass locks onto a biome
    public static final RegistryObject<SoundEvent> TRACKING_FOUND = SOUNDS.register("tracking_found",
            () -> SoundEvent.createVariableRangeEvent(
                    ResourceLocation.fromNamespaceAndPath(MODID, "tracking_found")));

    public static final RegistryObject<SoundEvent> LOCK_UNLOCK = SOUNDS.register("lock_and_unlock",
            () -> SoundEvent.createVariableRangeEvent(
                    ResourceLocation.fromNamespaceAndPath(MODID, "lock_and_unlock")));
}