package com.bandybus.infwhat.client;

import com.bandybus.infwhat.client.gui.GuiLootStudio;
import com.bandybus.infwhat.client.gui.GuiLootStudioDetail;
import com.bandybus.infwhat.loot.LootStudioService;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** Client-only bridge for the Loot Studio screens. */
@SideOnly(Side.CLIENT)
public final class LootStudioClient {

    private LootStudioClient() {
    }

    public static void open() {
        Minecraft.getMinecraft().displayGuiScreen(new GuiLootStudio());
    }

    /** Called reflectively from the data message handler on the client network thread. */
    public static void scheduleHandleData(final String table, final String json) {
        Minecraft.getMinecraft().addScheduledTask(new Runnable() {
            @Override
            public void run() {
                handleData(table, json);
            }
        });
    }

    private static void handleData(String table, String json) {
        if (Minecraft.getMinecraft().currentScreen instanceof GuiLootStudioDetail) {
            ((GuiLootStudioDetail) Minecraft.getMinecraft().currentScreen).acceptData(table, json);
        }
    }

    /** Creates a living entity for the list/detail preview, or null if it cannot be spawned. */
    public static EntityLivingBase createPreview(String entityName) {
        Entity entity = LootStudioService.createEntity(entityName, LootStudioService.currentWorld());
        return entity instanceof EntityLivingBase ? (EntityLivingBase) entity : null;
    }
}
