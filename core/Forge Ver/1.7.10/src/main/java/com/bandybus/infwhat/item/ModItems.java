package com.bandybus.infwhat.item;

import com.bandybus.infwhat.integration.thaumcraft4.ThaumcraftIntegration;
import cpw.mods.fml.common.registry.GameRegistry;

/** Standalone item registration for the 1.7.10 Forge release. */
public final class ModItems {

    /** Configuration replicator item instance. */
    public static final InfiniteSourceConfigureReplicatorItem INFINITE_SOURCE_CONFIG_REPLICATOR =
            new InfiniteSourceConfigureReplicatorItem();

    /** Node Connector (2.3.5). */
    public static final NodeConnectorItem NODE_CONNECTOR = new NodeConnectorItem();

    /** Mob Loot Editor (Loot Studio). */
    public static final LootStudioItem MOB_LOOT_EDITOR = new LootStudioItem();

    /** Arcane machine configuration shard instance. */
    public static final ArcaneOrdRecordShardItem ARCANE_ORD_RECORD_SHARD =
            new ArcaneOrdRecordShardItem();

    private ModItems() {
    }

    /** Registers the item; the game registry prefixes the mod id. */
    public static void register() {
        GameRegistry.registerItem(INFINITE_SOURCE_CONFIG_REPLICATOR,
                "infinite_source_config_replicator");
        GameRegistry.registerItem(NODE_CONNECTOR, "node_connector");
        GameRegistry.registerItem(MOB_LOOT_EDITOR, "mob_loot_editor");
        if (ThaumcraftIntegration.isActive()) {
            GameRegistry.registerItem(ARCANE_ORD_RECORD_SHARD, "arcane_ord_record_shard");
        }
    }
}
