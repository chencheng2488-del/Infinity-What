package com.bandybus.infwhat.transport;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.text.Style;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.WorldServer;

import java.util.UUID;

/** Owner-facing red action-bar warnings for a blocked Transport Node pair. */
public final class TransportNodeWarnings {

    private TransportNodeWarnings() {
    }

    public static void afterMutation(EntityPlayerMP actor, TransportNodeTileEntity node) {
        if (actor == null || !(actor.getEntityWorld() instanceof WorldServer) || !node.isLinked()) {
            return;
        }
        WorldServer level = (WorldServer) actor.getEntityWorld();
        UUID owner = node.owner();
        if (owner == null) {
            return;
        }
        TileEntity targetEntity = level.getTileEntity(node.linkPos());
        if (!(targetEntity instanceof TransportNodeTileEntity)) {
            return;
        }
        TransportNodeTileEntity target = (TransportNodeTileEntity) targetEntity;
        boolean valid = (node.canSend() && target.canReceive())
                || (target.canSend() && node.canReceive());
        if (valid) {
            return;
        }

        MinecraftServer server = level.getMinecraftServer();
        EntityPlayerMP ownerPlayer = server.getPlayerList().getPlayerByUUID(owner);
        if (ownerPlayer == null) {
            return;
        }

        if (owner.equals(actor.getUniqueID())) {
            ownerPlayer.addChatMessage(new TextComponentTranslation(
                    "message.infwhat.transport.warning_self")
                    .setStyle(new Style().setColor(TextFormatting.RED)));
        } else {
            ownerPlayer.addChatMessage(new TextComponentTranslation(
                    "message.infwhat.transport.warning_other", actor.getGameProfile().getName())
                    .setStyle(new Style().setColor(TextFormatting.RED)));
        }
    }
}
