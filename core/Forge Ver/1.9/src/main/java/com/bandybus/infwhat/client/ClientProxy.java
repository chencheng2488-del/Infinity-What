package com.bandybus.infwhat.client;

import com.bandybus.infwhat.CommonProxy;
import com.bandybus.infwhat.loot.LootStudioService;
import com.bandybus.infwhat.block.ModBlocks;
import com.bandybus.infwhat.item.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.item.Item;
import net.minecraft.world.World;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** Client-only proxy: registers the 1.9 item models. */
@SideOnly(Side.CLIENT)
public class ClientProxy extends CommonProxy {

    @Override
    public void preInit(FMLPreInitializationEvent event) {
        super.preInit(event);
        // Loot Studio entity previews need the client world, not the integrated server's.
        LootStudioService.setClientWorldSource(new LootStudioService.WorldSource() {
            @Override
            public World get() {
                return Minecraft.getMinecraft().theWorld;
            }
        });
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(new TransportNodeRenderer());
        register(Item.getItemFromBlock(ModBlocks.INF_FLUID_GENERATOR), "inf_fluid_generator");
        register(Item.getItemFromBlock(ModBlocks.INF_ITEM_GENERATOR), "inf_item_generator");
        register(Item.getItemFromBlock(ModBlocks.STORAGE_CONTROLLER), "storage_controller");
        register(Item.getItemFromBlock(ModBlocks.TRANSPORT_NODE), "transport_node");
        register(ModItems.INFINITE_SOURCE_CONFIG_REPLICATOR, "infinite_source_config_replicator");
        register(ModItems.LOOT_STUDIO, "mob_loot_editor");
        register(ModItems.NODE_CONNECTOR, "node_connector");
    }

    @Override
    public void openLootStudio() {
        LootStudioClient.open();
    }

    private static void register(Item item, String name) {
        ModelLoader.setCustomModelResourceLocation(item, 0,
                new ModelResourceLocation("infwhat:" + name, "inventory"));
    }
}
