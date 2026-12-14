package com.bandybus.infwhat.item;

import com.bandybus.infwhat.InfinityWhat;
import net.minecraft.class_1792;
import net.minecraft.class_2378;
import net.minecraft.class_2960;

public class ModItems {

    public static class_1792 INFINITE_SOURCE_CONFIG_REPLICATOR;
    public static class_1792 LOOT_STUDIO;
    public static class_1792 NODE_CONNECTOR;

    public static void register() {
        INFINITE_SOURCE_CONFIG_REPLICATOR = class_2378.method_10230(class_2378.field_11142,
                new class_2960(InfinityWhat.MOD_ID, "infinite_source_config_replicator"),
                new InfiniteSourceConfigureReplicatorItem(new class_1792.class_1793().method_7889(1)));

        LOOT_STUDIO = class_2378.method_10230(class_2378.field_11142,
                new class_2960(InfinityWhat.MOD_ID, "mob_loot_editor"),
                new LootStudioItem(new class_1792.class_1793().method_7889(1)));

        NODE_CONNECTOR = class_2378.method_10230(class_2378.field_11142,
                new class_2960(InfinityWhat.MOD_ID, "node_connector"),
                new NodeConnectorItem(new class_1792.class_1793().method_7889(1)));
    }

    private ModItems() {
    }
}
