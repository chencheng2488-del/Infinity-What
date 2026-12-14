package com.bandybus.infwhat.util;

import net.minecraft.command.ICommandSender;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.ChatComponentText;

/** Chat output for 1.8.x command senders and players (old chat component API). */
public final class Chat {

    private Chat() {
    }

    public static void send(ICommandSender target, String text) {
        if (target != null) {
            target.addChatMessage(new ChatComponentText(text == null ? "" : text));
        }
    }

    public static void send(EntityPlayerMP player, String text) {
        if (player != null) {
            player.addChatMessage(new ChatComponentText(text == null ? "" : text));
        }
    }
}
