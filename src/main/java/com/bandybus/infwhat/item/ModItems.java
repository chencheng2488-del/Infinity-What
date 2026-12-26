package com.bandybus.infwhat.item;

import com.bandybus.infwhat.InfinityWhat;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.core.registries.Registries;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.List;
import java.util.stream.IntStream;

public class ModItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(Registries.ITEM, InfinityWhat.MOD_ID);

    public static final DeferredHolder<Item, Item> INFINITE_SOURCE_CONFIG_REPLICATOR = ITEMS.register(
            "infinite_source_config_replicator",
            () -> new InfiniteSourceConfigureReplicatorItem(new Item.Properties().stacksTo(1)));

    public static final DeferredHolder<Item, Item> NODE_CONNECTOR = ITEMS.register(
            "node_connector",
            () -> new NodeConnectorItem(new Item.Properties().stacksTo(1)));

    public static final DeferredHolder<Item, Item> LOOT_STUDIO = ITEMS.register(
            "mob_loot_editor",
            () -> new LootStudioItem(new Item.Properties().stacksTo(1)));

    public static final DeferredHolder<Item, Item> IMMORTAL_TOTEM = ITEMS.register(
            "immortal_totem",
            () -> new ImmortalTotemItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));

    public static final DeferredHolder<Item, Item> FORM_ESSENCE = ITEMS.register(
            "form_essence", () -> new Item(new Item.Properties()));

    public static final DeferredHolder<Item, Item> BOTANY_SPEED_UPGRADE = ITEMS.register(
            "botany_speed_upgrade", () -> new Item(new Item.Properties()));

    public static final List<DeferredHolder<Item, Item>> RELIC_UPGRADE_TOTEMS =
            IntStream.rangeClosed(1, 8).mapToObj(tier -> ITEMS.register(
                    "relic_upgrade_totem_" + tier,
                    () -> (Item) new RelicUpgradeTotemItem(
                            new Item.Properties().stacksTo(1).rarity(Rarity.EPIC), tier))).toList();

    public static void register(IEventBus eventBus) {
        ITEMS.register(eventBus);
    }
}
