package com.bandybus.infwhat.item;

import com.bandybus.infwhat.InfinityWhat;
import net.minecraftforge.fml.common.registry.GameRegistry;

/** Standalone item registration for the 1.8.9 Forge release. */
public final class ModItems {

    public static final InfiniteSourceConfigureReplicatorItem INFINITE_SOURCE_CONFIG_REPLICATOR =
            new InfiniteSourceConfigureReplicatorItem();

    public static final LootStudioItem LOOT_STUDIO = new LootStudioItem();

    public static final NodeConnectorItem NODE_CONNECTOR = new NodeConnectorItem();

    private ModItems() {
    }

    public static void register() {
        GameRegistry.registerItem(INFINITE_SOURCE_CONFIG_REPLICATOR,
                "infwhat:infinite_source_config_replicator");
        GameRegistry.registerItem(LOOT_STUDIO, "infwhat:mob_loot_editor");
        GameRegistry.registerItem(NODE_CONNECTOR, "infwhat:node_connector");
    }
}
