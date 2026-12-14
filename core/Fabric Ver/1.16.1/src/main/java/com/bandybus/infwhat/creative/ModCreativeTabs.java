package com.bandybus.infwhat.creative;

import com.bandybus.infwhat.InfinityWhat;
import com.bandybus.infwhat.block.ModBlocks;
import com.bandybus.infwhat.item.ModItems;
import net.fabricmc.fabric.api.client.itemgroup.FabricItemGroupBuilder;
import net.minecraft.class_1761;
import net.minecraft.class_1799;
import net.minecraft.class_2960;

/** Dedicated creative tab for all Infinity What items. */
public final class ModCreativeTabs {

    public static class_1761 INFINITY_WHAT;

    public static void register() {
        // 1.19.2 has no per-tab registry: Fabric's item-group builder appends the tab to
        // CreativeModeTab.TABS (expanding the array when needed) when build() is called, and the
        // display name resolves to "itemGroup.infwhat.infinity_what".
        INFINITY_WHAT = FabricItemGroupBuilder.create(
                        new class_2960(InfinityWhat.MOD_ID, "infinity_what"))
                .icon(() -> new class_1799(ModBlocks.INF_ITEM_GENERATOR))
                .appendItems(stacks -> {
                    stacks.add(new class_1799(ModBlocks.INF_FLUID_GENERATOR));
                    stacks.add(new class_1799(ModBlocks.INF_ITEM_GENERATOR));
                    stacks.add(new class_1799(ModBlocks.TRANSPORT_NODE));
                    stacks.add(new class_1799(ModBlocks.STORAGE_CONTROLLER));
                    stacks.add(new class_1799(ModItems.INFINITE_SOURCE_CONFIG_REPLICATOR));
                    stacks.add(new class_1799(ModItems.LOOT_STUDIO));
                    stacks.add(new class_1799(ModItems.NODE_CONNECTOR));
                })
                .build();
    }

    private ModCreativeTabs() {
    }
}
