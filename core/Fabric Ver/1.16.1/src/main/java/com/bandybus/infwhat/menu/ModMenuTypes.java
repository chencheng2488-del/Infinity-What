package com.bandybus.infwhat.menu;

import com.bandybus.infwhat.InfinityWhat;
import net.fabricmc.fabric.api.screenhandler.v1.ScreenHandlerRegistry;
import net.minecraft.class_2960;
import net.minecraft.class_3917;

public class ModMenuTypes {

    public static class_3917<InfFluidGeneratorMenu> INF_FLUID_GENERATOR;
    public static class_3917<InfItemGeneratorMenu> INF_ITEM_GENERATOR;
    public static class_3917<TransportNodeMenu> TRANSPORT_NODE;
    public static class_3917<StorageControllerMenu> STORAGE_CONTROLLER;

    public static void register() {
        // 1.18 / 1.18.1 的 Fabric API 0.46.6 还没有公开的 ExtendedScreenHandlerType。
        INF_FLUID_GENERATOR = ScreenHandlerRegistry.registerExtended(
                new class_2960(InfinityWhat.MOD_ID, "inf_fluid_generator"),
                (containerId, inventory, data) -> new InfFluidGeneratorMenu(containerId, inventory, data));

        INF_ITEM_GENERATOR = ScreenHandlerRegistry.registerExtended(
                new class_2960(InfinityWhat.MOD_ID, "inf_item_generator"),
                (containerId, inventory, data) -> new InfItemGeneratorMenu(containerId, inventory, data));

        TRANSPORT_NODE = ScreenHandlerRegistry.registerExtended(
                new class_2960(InfinityWhat.MOD_ID, "transport_node"),
                (containerId, inventory, data) -> new TransportNodeMenu(containerId, inventory, data));

        STORAGE_CONTROLLER = ScreenHandlerRegistry.registerExtended(
                new class_2960(InfinityWhat.MOD_ID, "storage_controller"),
                (containerId, inventory, data) -> new StorageControllerMenu(containerId, inventory, data));
    }

    private ModMenuTypes() {
    }
}
