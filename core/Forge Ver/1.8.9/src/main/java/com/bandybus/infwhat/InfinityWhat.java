package com.bandybus.infwhat;

import com.bandybus.infwhat.block.ModBlocks;
import com.bandybus.infwhat.block.entity.ModTileEntities;
import com.bandybus.infwhat.command.InfWhatCommand;
import com.bandybus.infwhat.config.InfinityWhatConfig;
import com.bandybus.infwhat.container.ModGuiHandler;
import com.bandybus.infwhat.governance.RecipeGovernance;
import com.bandybus.infwhat.item.ModItems;
import com.bandybus.infwhat.loot.LootStudioDropEngine;
import com.bandybus.infwhat.network.ModNetworking;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.SidedProxy;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.event.FMLServerStartedEvent;
import net.minecraftforge.fml.common.event.FMLServerStartingEvent;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Infinity What - adds infinite fluid and item generators plus a configuration replicator.
 *
 * <p>The 1.9 release registers blocks and items through {@code GameRegistry}; the fluid generator
 * implements the legacy {@code IFluidHandler} interface and the item generator exposes the Forge
 * item handler capability.
 */
@Mod(modid = InfinityWhat.MODID, name = InfinityWhat.NAME, version = InfinityWhat.VERSION,
        acceptedMinecraftVersions = "[1.8.9]")
public class InfinityWhat {

    public static final String MODID = "infwhat";
    public static final String NAME = "Infinity What";
    public static final String VERSION = "2.3.5";

    public static final Logger LOGGER = LogManager.getLogger(MODID);

    @Mod.Instance(MODID)
    public static InfinityWhat instance;

    @SidedProxy(clientSide = "com.bandybus.infwhat.client.ClientProxy",
            serverSide = "com.bandybus.infwhat.CommonProxy")
    public static CommonProxy proxy;

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        InfinityWhatConfig.load(event.getSuggestedConfigurationFile());
        ModBlocks.register();
        ModItems.register();
        ModTileEntities.register();
        ModNetworking.register();
        // 1.8 has no LootTableManager; the Loot Studio overrides are applied on LivingDropsEvent.
        MinecraftForge.EVENT_BUS.register(new LootStudioDropEngine());
        proxy.preInit(event);
        LOGGER.info("Infinity What {} initialised for Minecraft 1.8.9", VERSION);
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        ModRecipes.register();
        NetworkRegistry.INSTANCE.registerGuiHandler(this, new ModGuiHandler());
        proxy.init(event);
    }

    @Mod.EventHandler
    public void serverStarting(FMLServerStartingEvent event) {
        event.registerServerCommand(new InfWhatCommand());
    }

    @Mod.EventHandler
    public void serverStarted(FMLServerStartedEvent event) {
        // Old Forge passes no server reference here; the recipe list is a static singleton.
        RecipeGovernance.apply(null);
    }
}
