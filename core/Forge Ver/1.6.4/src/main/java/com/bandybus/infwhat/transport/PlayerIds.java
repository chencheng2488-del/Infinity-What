package com.bandybus.infwhat.transport;

import net.minecraft.entity.player.EntityPlayer;

import java.nio.charset.Charset;
import java.util.UUID;

/**
 * Stable per-player id for Minecraft 1.6.4, which predates player UUIDs.
 * The offline-style UUID derived from the username is stable across sessions and is used for the
 * node owner and the connector selection map.
 */
public final class PlayerIds {

    private static final Charset UTF8 = Charset.forName("UTF-8");

    private PlayerIds() {
    }

    public static UUID of(EntityPlayer player) {
        if (player == null) {
            return null;
        }
        String name = player.getCommandSenderName();
        if (name == null) {
            name = "";
        }
        return UUID.nameUUIDFromBytes(("OfflinePlayer:" + name).getBytes(UTF8));
    }

    public static String name(EntityPlayer player) {
        return player == null ? "" : player.getCommandSenderName();
    }
}
