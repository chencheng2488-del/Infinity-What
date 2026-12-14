package com.bandybus.infwhat.block;

import com.bandybus.infwhat.InfinityWhat;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

public class ModBlocks {

    public static InfFluidGeneratorBlock INF_FLUID_GENERATOR;
    public static InfItemGeneratorBlock INF_ITEM_GENERATOR;
    public static TransportNodeBlock TRANSPORT_NODE;
    public static StorageControllerBlock STORAGE_CONTROLLER;

    public static void register() {
        INF_FLUID_GENERATOR = registerBlock("inf_fluid_generator",
                new InfFluidGeneratorBlock(properties("inf_fluid_generator")
                        .strength(3.5F, 10.0F)));

        INF_ITEM_GENERATOR = registerBlock("inf_item_generator",
                new InfItemGeneratorBlock(properties("inf_item_generator")
                        .strength(3.5F, 10.0F)
                        // Prevent a redstone line touching the machine from powering dust on its
                        // far side through the generator's otherwise solid block shape.
                        .isRedstoneConductor((state, level, pos) -> false)));

        TRANSPORT_NODE = registerBlock("transport_node",
                new TransportNodeBlock(properties("transport_node")
                        .strength(3.0F, 6.0F)
                        .noOcclusion()));

        STORAGE_CONTROLLER = registerBlock("storage_controller",
                new StorageControllerBlock(properties("storage_controller")
                        .strength(3.0F, 6.0F)));
    }

    private static BlockBehaviour.Properties properties(String name) {
        // 1.21.2+ requires every block to declare its own registry id, otherwise registration
        // fails at runtime. Block items are registered separately in ModItems with the same id.
        return BlockBehaviour.Properties.of()
                .mapColor(MapColor.METAL)
                .sound(SoundType.METAL)
                .requiresCorrectToolForDrops()
                .setId(ResourceKey.create(Registries.BLOCK,
                        ResourceLocation.fromNamespaceAndPath(InfinityWhat.MOD_ID, name)));
    }

    private static <T extends Block> T registerBlock(String name, T block) {
        return Registry.register(BuiltInRegistries.BLOCK,
                ResourceLocation.fromNamespaceAndPath(InfinityWhat.MOD_ID, name), block);
    }

    private ModBlocks() {
    }
}
