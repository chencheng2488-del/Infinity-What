package com.bandybus.infwhat.transport;

import com.bandybus.infwhat.block.entity.StorageControllerTileEntity;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * Ticks the Storage Controller and Transport Node tile entities on Forge 1.8.
 *
 * <p>Minecraft 1.8.0 has no {@code ITickable} hook, so the two tile entities are driven from the
 * server world tick by iterating the loaded tile entities. A snapshot avoids concurrent
 * modification while their own ticks may load chunks.</p>
 */
public final class LegacyTileTicker {

    public LegacyTileTicker() {
        MinecraftForge.EVENT_BUS.register(this);
    }

    @SubscribeEvent
    public void onWorldTick(TickEvent.WorldTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.world == null || event.world.isRemote) {
            return;
        }
        if (!(event.world instanceof WorldServer)) {
            return;
        }
        WorldServer level = (WorldServer) event.world;
        List<?> snapshot = new ArrayList<Object>(level.loadedTileEntityList);
        for (Object entry : snapshot) {
            if (entry instanceof TransportNodeTileEntity) {
                ((TransportNodeTileEntity) entry).update();
            } else if (entry instanceof StorageControllerTileEntity) {
                ((StorageControllerTileEntity) entry).update();
            }
        }
    }
}
