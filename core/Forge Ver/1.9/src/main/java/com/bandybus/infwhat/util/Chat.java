package com.bandybus.infwhat.util;

import net.minecraft.command.ICommandSender;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.text.TextComponentString;

/** Chat output for 1.9.x command senders and players ({@code addChatMessage}). */
public final class Chat {

    private Chat() {
    }

    public static void send(ICommandSender target, String text) {
        if (target != null) {
            target.addChatMessage(new TextComponentString(text == null ? "" : text));
        }
    }

    public static void send(EntityPlayerMP player, String text) {
        if (player != null) {
            player.addChatMessage(new TextComponentString(text == null ? "" : text));
        }
    }
}
