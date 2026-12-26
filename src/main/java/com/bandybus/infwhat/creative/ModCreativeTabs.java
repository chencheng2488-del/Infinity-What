package com.bandybus.infwhat.creative;

import com.bandybus.infwhat.InfinityWhat;
import com.bandybus.infwhat.block.ModBlocks;
import com.bandybus.infwhat.item.ModItems;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredHolder;

/** Dedicated creative tab for all Infinity What items. */
public final class ModCreativeTabs {
    private static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, InfinityWhat.MOD_ID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> INFINITY_WHAT = TABS.register(
            "infinity_what", () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.infwhat.infinity_what"))
                    .icon(() -> new ItemStack(ModBlocks.INF_ITEM_GENERATOR.get()))
                    .displayItems((parameters, output) -> {
                        output.accept(ModBlocks.INF_FLUID_GENERATOR.get());
                        output.accept(ModBlocks.INF_ITEM_GENERATOR.get());
                        output.accept(ModBlocks.INF_ENERGY_GENERATOR.get());
                        output.accept(ModBlocks.INF_FAST_FURNACE.get());
                        output.accept(ModBlocks.INF_SUPER_BREWING_STAND.get());
                        output.accept(ModBlocks.INF_BOTANY_CHAMBER.get());
                        output.accept(ModBlocks.INF_SUPER_BREWING_STAND_II.get());
                        output.accept(ModBlocks.INF_SUPER_BREWING_STAND_III.get());
                        output.accept(ModItems.INFINITE_SOURCE_CONFIG_REPLICATOR.get());
                        output.accept(ModItems.LOOT_STUDIO.get());
                        output.accept(ModBlocks.TRANSPORT_NODE.get());
                        output.accept(ModItems.NODE_CONNECTOR.get());
                        output.accept(ModBlocks.STORAGE_CONTROLLER.get());
                        output.accept(ModItems.IMMORTAL_TOTEM.get());
                        output.accept(ModItems.FORM_ESSENCE.get());
                        output.accept(ModItems.BOTANY_SPEED_UPGRADE.get());
                        ModItems.RELIC_UPGRADE_TOTEMS.forEach(item -> output.accept(item.get()));
                    })
                    .build());

    private ModCreativeTabs() {}

    public static void register(IEventBus eventBus) {
        TABS.register(eventBus);
    }
}
