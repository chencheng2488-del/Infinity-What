package com.bandybus.infwhat.menu;

import com.bandybus.infwhat.InfinityWhat;
import net.fabricmc.fabric.api.screenhandler.v1.ScreenHandlerRegistry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.MenuType;

public class ModMenuTypes {

    public static MenuType<InfFluidGeneratorMenu> INF_FLUID_GENERATOR;
    public static MenuType<InfItemGeneratorMenu> INF_ITEM_GENERATOR;
    public static MenuType<TransportNodeMenu> TRANSPORT_NODE;
    public static MenuType<StorageControllerMenu> STORAGE_CONTROLLER;

    public static void register() {
        // Old Fabric API 0.46.x has no public ExtendedScreenHandlerType; the extended factory
        // registration API is the 1.17/1.18 way to carry the block position to the client.
        INF_FLUID_GENERATOR = ScreenHandlerRegistry.registerExtended(
                new ResourceLocation(InfinityWhat.MOD_ID, "inf_fluid_generator"),
                (containerId, inventory, data) -> new InfFluidGeneratorMenu(containerId, inventory, data));

        INF_ITEM_GENERATOR = ScreenHandlerRegistry.registerExtended(
                new ResourceLocation(InfinityWhat.MOD_ID, "inf_item_generator"),
                (containerId, inventory, data) -> new InfItemGeneratorMenu(containerId, inventory, data));

        TRANSPORT_NODE = ScreenHandlerRegistry.registerExtended(
                new ResourceLocation(InfinityWhat.MOD_ID, "transport_node"),
                (containerId, inventory, data) -> new TransportNodeMenu(containerId, inventory, data));

        STORAGE_CONTROLLER = ScreenHandlerRegistry.registerExtended(
                new ResourceLocation(InfinityWhat.MOD_ID, "storage_controller"),
                (containerId, inventory, data) -> new StorageControllerMenu(containerId, inventory, data));
    }

    private ModMenuTypes() {
    }
}
