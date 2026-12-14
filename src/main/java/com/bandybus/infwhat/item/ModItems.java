package com.bandybus.infwhat.item;

import com.bandybus.infwhat.InfinityWhat;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;

public class ModItems {

    public static Item INFINITE_SOURCE_CONFIG_REPLICATOR;
    public static Item LOOT_STUDIO;
    public static Item NODE_CONNECTOR;

    public static void register() {
        INFINITE_SOURCE_CONFIG_REPLICATOR = Registry.register(BuiltInRegistries.ITEM,
                ResourceLocation.fromNamespaceAndPath(InfinityWhat.MOD_ID, "infinite_source_config_replicator"),
                new InfiniteSourceConfigureReplicatorItem(new Item.Properties().stacksTo(1)));

        LOOT_STUDIO = Registry.register(BuiltInRegistries.ITEM,
                ResourceLocation.fromNamespaceAndPath(InfinityWhat.MOD_ID, "mob_loot_editor"),
                new LootStudioItem(new Item.Properties().stacksTo(1)));

        NODE_CONNECTOR = Registry.register(BuiltInRegistries.ITEM,
                ResourceLocation.fromNamespaceAndPath(InfinityWhat.MOD_ID, "node_connector"),
                new NodeConnectorItem(new Item.Properties().stacksTo(1)));
    }

    private ModItems() {
    }
}
