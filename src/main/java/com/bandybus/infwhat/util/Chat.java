package com.bandybus.infwhat.util;

import net.minecraft.command.ICommandSender;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.text.TextComponentString;

/** Chat output for old Forge command senders and players. */
public final class Chat {

    private Chat() {
    }

    public static void send(ICommandSender target, String text) {
        if (target != null) {
            target.sendMessage(new TextComponentString(text == null ? "" : text));
        }
    }

    public static void send(EntityPlayerMP player, String text) {
        if (player != null) {
            player.sendMessage(new TextComponentString(text == null ? "" : text));
        }
    }
}
