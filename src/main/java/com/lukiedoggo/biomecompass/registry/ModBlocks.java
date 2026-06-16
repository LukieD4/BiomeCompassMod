package com.lukiedoggo.biomecompass.registry;

import com.lukiedoggo.biomecompass.BiomeCompassMod;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.EnumMap;
import java.util.Map;

public class ModBlocks {
    public static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(ForgeRegistries.BLOCKS, BiomeCompassMod.MODID);

    public static final Map<DyeColor, RegistryObject<Block>> ELEVATORS = new EnumMap<>(DyeColor.class);

    static {
        for (DyeColor color : DyeColor.values()) {
            String name = "elevator_" + color.getName();

            RegistryObject<Block> block = BLOCKS.register(name,
                    () -> new Block(BlockBehaviour.Properties.copy(Blocks.IRON_BLOCK).strength(3.0f)));

            ELEVATORS.put(color, block);
        }
    }

    public static boolean isAnyElevator(BlockState state) {
        return ELEVATORS.values().stream().anyMatch(block -> state.is(block.get()));
    }
}