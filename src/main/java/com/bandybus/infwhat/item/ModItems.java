package com.bandybus.infwhat.item;

import com.bandybus.infwhat.InfinityWhat;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraftforge.registries.RegistryObject;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.List;
import java.util.stream.IntStream;

public class ModItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, InfinityWhat.MOD_ID);

    public static final RegistryObject<Item> INFINITE_SOURCE_CONFIG_REPLICATOR = ITEMS.register(
            "infinite_source_config_replicator",
            () -> new InfiniteSourceConfigureReplicatorItem(new Item.Properties().stacksTo(1)));

    public static final RegistryObject<Item> LOOT_STUDIO = ITEMS.register(
            "mob_loot_editor",
            () -> new LootStudioItem(new Item.Properties().stacksTo(1)));

    public static final RegistryObject<Item> NODE_CONNECTOR = ITEMS.register(
            "node_connector",
            () -> new NodeConnectorItem(new Item.Properties().stacksTo(1)));

    public static final RegistryObject<Item> IMMORTAL_TOTEM = ITEMS.register(
            "immortal_totem",
            () -> new ImmortalTotemItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));

    public static final RegistryObject<Item> FORM_ESSENCE = ITEMS.register(
            "form_essence", () -> new Item(new Item.Properties()));

    public static final RegistryObject<Item> BOTANY_SPEED_UPGRADE = ITEMS.register(
            "botany_speed_upgrade", () -> new Item(new Item.Properties()));

    public static final List<RegistryObject<Item>> RELIC_UPGRADE_TOTEMS =
            IntStream.rangeClosed(1, 6).mapToObj(tier -> ITEMS.register(
                    "relic_upgrade_totem_" + tier,
                    () -> (Item) new RelicUpgradeTotemItem(
                            new Item.Properties().stacksTo(1).rarity(Rarity.EPIC), tier))).toList();

    public static void register(IEventBus eventBus) {
        ITEMS.register(eventBus);
    }
}
