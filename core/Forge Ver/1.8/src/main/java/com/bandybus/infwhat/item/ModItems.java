package com.bandybus.infwhat.item;

import net.minecraftforge.fml.common.registry.GameRegistry;

/** Standalone item registration for the 1.8 Forge release. */
public final class ModItems {

    public static final InfiniteSourceConfigureReplicatorItem INFINITE_SOURCE_CONFIG_REPLICATOR =
            new InfiniteSourceConfigureReplicatorItem();

    public static final LootStudioItem LOOT_STUDIO = new LootStudioItem();

    public static final NodeConnectorItem NODE_CONNECTOR = new NodeConnectorItem();

    private ModItems() {
    }

    public static void register() {
        // 1.8 的 GameRegistry 会自动加 modid 前缀，不能重复传 "infwhat:"。
        GameRegistry.registerItem(INFINITE_SOURCE_CONFIG_REPLICATOR,
                "infinite_source_config_replicator");
        GameRegistry.registerItem(LOOT_STUDIO, "mob_loot_editor");
        GameRegistry.registerItem(NODE_CONNECTOR, "node_connector");
    }
}
