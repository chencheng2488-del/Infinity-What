package com.bandybus.infwhat.block.entity;

import com.bandybus.infwhat.InfinityWhat;
import com.bandybus.infwhat.block.ModBlocks;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredHolder;

public class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, InfinityWhat.MOD_ID);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<InfFluidGeneratorBlockEntity>> INF_FLUID_GENERATOR =
            BLOCK_ENTITIES.register("inf_fluid_generator", () ->
                    new BlockEntityType<>(InfFluidGeneratorBlockEntity::new,
                            ModBlocks.INF_FLUID_GENERATOR.get()));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<InfItemGeneratorBlockEntity>> INF_ITEM_GENERATOR =
            BLOCK_ENTITIES.register("inf_item_generator", () ->
                    new BlockEntityType<>(InfItemGeneratorBlockEntity::new,
                            ModBlocks.INF_ITEM_GENERATOR.get()));


    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.bandybus.infwhat.transport.TransportNodeBlockEntity>> TRANSPORT_NODE =
            BLOCK_ENTITIES.register("transport_node", () ->
                    new BlockEntityType<>(
                            com.bandybus.infwhat.transport.TransportNodeBlockEntity::new,
                            com.bandybus.infwhat.block.ModBlocks.TRANSPORT_NODE.get()
                    ));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<StorageControllerBlockEntity>> STORAGE_CONTROLLER =
            BLOCK_ENTITIES.register("storage_controller", () ->
                    new BlockEntityType<>(
                            StorageControllerBlockEntity::new,
                            com.bandybus.infwhat.block.ModBlocks.STORAGE_CONTROLLER.get()
                    ));

    public static void register(IEventBus eventBus) {
        BLOCK_ENTITIES.register(eventBus);
    }

    public static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.Fluid.BLOCK, INF_FLUID_GENERATOR.get(),
                (blockEntity, side) -> blockEntity.getResourceHandler());
        event.registerBlockEntity(Capabilities.Item.BLOCK, INF_ITEM_GENERATOR.get(),
                (blockEntity, side) -> blockEntity.getResourceHandler());
        event.registerBlockEntity(Capabilities.Item.BLOCK, STORAGE_CONTROLLER.get(),
                (blockEntity, side) -> blockEntity.getItemHandler());
        event.registerBlockEntity(Capabilities.Fluid.BLOCK, STORAGE_CONTROLLER.get(),
                (blockEntity, side) -> blockEntity.getFluidHandler());
    }
}
