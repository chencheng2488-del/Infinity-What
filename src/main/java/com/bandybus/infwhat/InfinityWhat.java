package com.bandybus.infwhat;

import com.bandybus.infwhat.block.ModBlocks;
import com.bandybus.infwhat.block.entity.ModBlockEntities;
import com.bandybus.infwhat.command.InfWhatCommand;
import com.bandybus.infwhat.compat.CuriosCompat;
import com.bandybus.infwhat.brewing.ModPotionStackSizes;
import com.bandybus.infwhat.effect.ModMobEffects;
import com.bandybus.infwhat.event.ImmortalTotemEvents;
import com.bandybus.infwhat.cooking.CookingRecipeResolver;
import com.bandybus.infwhat.event.B4RitualEvents;
import com.bandybus.infwhat.governance.RecipeGovernance;
import com.bandybus.infwhat.config.InfinityWhatConfig;
import com.bandybus.infwhat.creative.ModCreativeTabs;
import com.bandybus.infwhat.item.ModItems;
import com.bandybus.infwhat.menu.ModMenuTypes;
import com.bandybus.infwhat.network.ModNetworking;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.OnDatapackSyncEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Infinity What - adds an Infinity Fluid Generator block that stores an arbitrary
 * fluid and turns it into an unlimited source, exposing a Forge {@code IFluidHandler}
 * capability so any pipe/cable mod (AE2, GregTech Modern, Pipez, Mekanism, Create, ...)
 * can import/export fluids.
 *
 * NOTE ON NAMES: the requested registry id is {@code Infwhat}. Minecraft resource locations
 * and mod ids must be lowercase English, so it is normalized to {@code infwhat}; the block is
 * registered as {@code infwhat:inf_fluid_generator}. (The Java package stays
 * {@code com.bandybus.infwhat} per the project constraint and is unrelated
 * to the registry namespace.)
 *
 * NOTE ON OPTIONAL DEPS: no hard dependency is declared against AE2/Mekanism/etc. All
 * interop goes through the generic Forge fluid capability, so those mods are detected at
 * runtime and the generator degrades gracefully (works with plain capability pipes) when
 * they are absent.
 */
@Mod(InfinityWhat.MOD_ID)
public class InfinityWhat {
    public static final String MOD_ID = "infwhat";
    public static final Logger LOGGER = LoggerFactory.getLogger("InfinityWhat");

    /** Optional library/pipe mods we are known to be compatible with. */
    private static final String[] OPTIONAL_FLUID_MODS = {
            "ae2", "mekanism", "pipez", "gtm", "gregtech", "create"
    };

    public InfinityWhat(FMLJavaModLoadingContext context) {
        IEventBus modEventBus = context.getModEventBus();

        ModBlocks.register(modEventBus);
        ModItems.register(modEventBus);
        ModMobEffects.register(modEventBus);
        ModCreativeTabs.register(modEventBus);
        ModBlockEntities.register(modEventBus);
        ModMenuTypes.register(modEventBus);
        ModNetworking.register();

        InfinityWhatConfig.register(context);

        MinecraftForge.EVENT_BUS.addListener(InfWhatCommand::register);
        MinecraftForge.EVENT_BUS.addListener(RecipeGovernance::onServerStarted);
        MinecraftForge.EVENT_BUS.addListener(ImmortalTotemEvents::onPlayerTick);
        MinecraftForge.EVENT_BUS.addListener(ImmortalTotemEvents::onLivingDeath);
        MinecraftForge.EVENT_BUS.addListener(ImmortalTotemEvents::onPlayerLoggedOut);
        MinecraftForge.EVENT_BUS.addListener((OnDatapackSyncEvent event) -> CookingRecipeResolver.clearCache());
        MinecraftForge.EVENT_BUS.addListener(B4RitualEvents::onEntityLeave);
        MinecraftForge.EVENT_BUS.addListener(B4RitualEvents::onEntityJoin);
        MinecraftForge.EVENT_BUS.addListener(B4RitualEvents::onExplosionDetonate);
        MinecraftForge.EVENT_BUS.addListener(B4RitualEvents::onServerStopping);
        modEventBus.addListener(this::commonSetup);
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            CuriosCompat.register(ModItems.IMMORTAL_TOTEM.get());
            ModPotionStackSizes.apply();
            StringBuilder detected = new StringBuilder();
            for (String id : OPTIONAL_FLUID_MODS) {
                if (ModList.get().isLoaded(id)) {
                    if (detected.length() > 0) {
                        detected.append(", ");
                    }
                    detected.append(id);
                }
            }
            if (detected.length() == 0) {
                LOGGER.info("Infinity What: no optional fluid/pipe mods detected. "
                        + "The Infinity Fluid Generator still works through the generic Forge fluid capability.");
            } else {
                LOGGER.info("Infinity What: detected optional fluid/pipe mods [{}]. "
                        + "Capability-based fluid interop enabled.", detected);
            }
        });
    }
}
