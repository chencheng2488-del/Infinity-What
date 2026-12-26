package com.bandybus.infwhat.block.entity;

import com.bandybus.infwhat.InfinityWhat;
import com.bandybus.infwhat.block.ModBlocks;
import com.bandybus.infwhat.transport.TransportNodeBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, InfinityWhat.MOD_ID);

    public static final RegistryObject<BlockEntityType<InfFluidGeneratorBlockEntity>> INF_FLUID_GENERATOR =
            BLOCK_ENTITIES.register("inf_fluid_generator", () ->
                    BlockEntityType.Builder.of(
                            InfFluidGeneratorBlockEntity::new,
                            ModBlocks.INF_FLUID_GENERATOR.get()
                    ).build(null));

    public static final RegistryObject<BlockEntityType<InfItemGeneratorBlockEntity>> INF_ITEM_GENERATOR =
            BLOCK_ENTITIES.register("inf_item_generator", () ->
                    BlockEntityType.Builder.of(
                            InfItemGeneratorBlockEntity::new,
                            ModBlocks.INF_ITEM_GENERATOR.get()
                    ).build(null));

    public static final RegistryObject<BlockEntityType<InfEnergyGeneratorBlockEntity>> INF_ENERGY_GENERATOR =
            BLOCK_ENTITIES.register("inf_energy_generator", () ->
                    BlockEntityType.Builder.of(
                            InfEnergyGeneratorBlockEntity::new,
                            ModBlocks.INF_ENERGY_GENERATOR.get()
                    ).build(null));

    public static final RegistryObject<BlockEntityType<InfFastFurnaceBlockEntity>> INF_FAST_FURNACE =
            BLOCK_ENTITIES.register("inf_fast_furnace", () ->
                    BlockEntityType.Builder.of(
                            InfFastFurnaceBlockEntity::new,
                            ModBlocks.INF_FAST_FURNACE.get()
                    ).build(null));

    public static final RegistryObject<BlockEntityType<InfSuperBrewingStandBlockEntity>> INF_SUPER_BREWING_STAND =
            BLOCK_ENTITIES.register("inf_super_brewing_stand", () ->
                    BlockEntityType.Builder.of(
                            InfSuperBrewingStandBlockEntity::new,
                            ModBlocks.INF_SUPER_BREWING_STAND.get(),
                            ModBlocks.INF_SUPER_BREWING_STAND_II.get(),
                            ModBlocks.INF_SUPER_BREWING_STAND_III.get()
                    ).build(null));

    public static final RegistryObject<BlockEntityType<InfBotanyChamberBlockEntity>> INF_BOTANY_CHAMBER =
            BLOCK_ENTITIES.register("inf_botany_chamber", () ->
                    BlockEntityType.Builder.of(
                            InfBotanyChamberBlockEntity::new,
                            ModBlocks.INF_BOTANY_CHAMBER.get()
                    ).build(null));

    public static final RegistryObject<BlockEntityType<TransportNodeBlockEntity>> TRANSPORT_NODE =
            BLOCK_ENTITIES.register("transport_node", () ->
                    BlockEntityType.Builder.of(
                            TransportNodeBlockEntity::new,
                            ModBlocks.TRANSPORT_NODE.get()
                    ).build(null));

    public static final RegistryObject<BlockEntityType<StorageControllerBlockEntity>> STORAGE_CONTROLLER =
            BLOCK_ENTITIES.register("storage_controller", () ->
                    BlockEntityType.Builder.of(
                            StorageControllerBlockEntity::new,
                            ModBlocks.STORAGE_CONTROLLER.get()
                    ).build(null));

    public static void register(IEventBus eventBus) {
        BLOCK_ENTITIES.register(eventBus);
    }
}
