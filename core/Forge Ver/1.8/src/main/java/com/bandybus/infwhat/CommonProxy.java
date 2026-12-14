package com.bandybus.infwhat;

import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;

/** Server-side proxy: the old Forge release has no server-specific setup. */
public class CommonProxy {

    public void preInit(FMLPreInitializationEvent event) {
        new com.bandybus.infwhat.transport.LegacyTileTicker();
    }

    public void init(FMLInitializationEvent event) {
    }

    /** Client-only Loot Studio screen hook; the server proxy intentionally does nothing. */
    public void openLootStudio() {
    }
}
