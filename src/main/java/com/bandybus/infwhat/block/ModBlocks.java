package com.bandybus.infwhat.block;

import com.bandybus.infwhat.InfinityWhat;
import com.bandybus.infwhat.item.ModItems;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.core.registries.Registries;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredHolder;

import java.util.function.Supplier;

public class ModBlocks {
    public static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(Registries.BLOCK, InfinityWhat.MOD_ID);

    public static final DeferredHolder<Block, Block> INF_FLUID_GENERATOR = registerBlock("inf_fluid_generator",
            () -> new InfFluidGeneratorBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(3.5F, 10.0F)
                    .sound(SoundType.METAL)
                    .requiresCorrectToolForDrops()));

    public static final DeferredHolder<Block, Block> INF_ITEM_GENERATOR = registerBlock("inf_item_generator",
            () -> new InfItemGeneratorBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(3.5F, 10.0F)
                    .sound(SoundType.METAL)
                    // Prevent a redstone line touching the machine from powering dust on its
                    // far side through the generator's otherwise solid block shape.
                    .isRedstoneConductor((state, level, pos) -> false)
                    .requiresCorrectToolForDrops()));

    public static final DeferredHolder<Block, Block> INF_ENERGY_GENERATOR = registerBlock("inf_energy_generator",
            () -> new InfEnergyGeneratorBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(3.5F, 10.0F)
                    .sound(SoundType.METAL)
                    .isRedstoneConductor((state, level, pos) -> false)
                    .requiresCorrectToolForDrops()));

    public static final DeferredHolder<Block, Block> INF_FAST_FURNACE = registerBlock("inf_fast_furnace",
            () -> new InfFastFurnaceBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(3.5F, 10.0F)
                    .sound(SoundType.METAL)
                    .requiresCorrectToolForDrops()));

    public static final DeferredHolder<Block, Block> INF_SUPER_BREWING_STAND = registerBlock("inf_super_brewing_stand",
            () -> new InfSuperBrewingStandBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(3.5F, 10.0F)
                    .sound(SoundType.METAL)
                    .requiresCorrectToolForDrops()));

    public static final DeferredHolder<Block, Block> INF_BOTANY_CHAMBER = registerBlock("inf_botany_chamber",
            () -> new InfBotanyChamberBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.PLANT)
                    .strength(3.0F, 8.0F)
                    .sound(SoundType.STONE)));

    public static final DeferredHolder<Block, Block> INF_SUPER_BREWING_STAND_II = registerBlock("inf_super_brewing_stand_ii",
            () -> new InfSuperBrewingStandBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(4.0F, 12.0F)
                    .sound(SoundType.METAL)
                    .requiresCorrectToolForDrops(), 2));

    public static final DeferredHolder<Block, Block> INF_SUPER_BREWING_STAND_III = registerBlock("inf_super_brewing_stand_iii",
            () -> new InfSuperBrewingStandBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(4.5F, 14.0F)
                    .sound(SoundType.METAL)
                    .requiresCorrectToolForDrops(), 3));

    public static final DeferredHolder<Block, Block> TRANSPORT_NODE = registerBlock("transport_node",
            () -> new TransportNodeBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(3.0F, 6.0F)
                    .sound(SoundType.METAL)
                    .noOcclusion()
                    .requiresCorrectToolForDrops()));

    public static final DeferredHolder<Block, Block> STORAGE_CONTROLLER = registerBlock("storage_controller",
            () -> new StorageControllerBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(3.0F, 6.0F)
                    .sound(SoundType.METAL)
                    .requiresCorrectToolForDrops()));

    private static <T extends Block> DeferredHolder<Block, T> registerBlock(String name, Supplier<T> block) {
        DeferredHolder<Block, T> toReturn = BLOCKS.register(name, block);
        registerBlockItem(name, toReturn);
        return toReturn;
    }

    private static <T extends Block> void registerBlockItem(String name, DeferredHolder<Block, T> block) {
        // Spec: stack_size = 1
        ModItems.ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties().stacksTo(1)));
    }

    public static void register(IEventBus eventBus) {
        BLOCKS.register(eventBus);
    }
}
