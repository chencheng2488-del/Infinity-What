package com.bandybus.infwhat.menu;

import com.bandybus.infwhat.InfinityWhat;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.MenuType;

public class ModMenuTypes {

    // 1.20.5 的 ExtendedScreenHandlerType 只接受 RegistryFriendlyByteBuf 编码器，
    // 而 BlockPos.STREAM_CODEC 的泛型上界是 ByteBuf，需要在此显式收窄。
    private static final StreamCodec<RegistryFriendlyByteBuf, BlockPos> BLOCK_POS_CODEC =
            StreamCodec.of((buf, pos) -> buf.writeBlockPos(pos), buf -> buf.readBlockPos());

    public static MenuType<InfFluidGeneratorMenu> INF_FLUID_GENERATOR;
    public static MenuType<InfItemGeneratorMenu> INF_ITEM_GENERATOR;
    public static MenuType<TransportNodeMenu> TRANSPORT_NODE;
    public static MenuType<StorageControllerMenu> STORAGE_CONTROLLER;

    public static void register() {
        INF_FLUID_GENERATOR = Registry.register(BuiltInRegistries.MENU,
                new ResourceLocation(InfinityWhat.MOD_ID, "inf_fluid_generator"),
                new ExtendedScreenHandlerType<>(
                        (containerId, inventory, pos) -> new InfFluidGeneratorMenu(containerId, inventory, pos),
                        BLOCK_POS_CODEC));

        INF_ITEM_GENERATOR = Registry.register(BuiltInRegistries.MENU,
                new ResourceLocation(InfinityWhat.MOD_ID, "inf_item_generator"),
                new ExtendedScreenHandlerType<>(
                        (containerId, inventory, pos) -> new InfItemGeneratorMenu(containerId, inventory, pos),
                        BLOCK_POS_CODEC));

        TRANSPORT_NODE = Registry.register(BuiltInRegistries.MENU,
                new ResourceLocation(InfinityWhat.MOD_ID, "transport_node"),
                new ExtendedScreenHandlerType<>(
                        (containerId, inventory, pos) -> new TransportNodeMenu(containerId, inventory, pos),
                        BLOCK_POS_CODEC));

        STORAGE_CONTROLLER = Registry.register(BuiltInRegistries.MENU,
                new ResourceLocation(InfinityWhat.MOD_ID, "storage_controller"),
                new ExtendedScreenHandlerType<>(
                        (containerId, inventory, pos) -> new StorageControllerMenu(containerId, inventory, pos),
                        BLOCK_POS_CODEC));
    }

    private ModMenuTypes() {
    }
}
