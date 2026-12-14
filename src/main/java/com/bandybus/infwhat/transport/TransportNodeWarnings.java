package com.bandybus.infwhat.transport;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.ChatStyle;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.world.WorldServer;

import java.util.UUID;

/** Owner-facing red action-bar warnings for a blocked Transport Node pair. */
public final class TransportNodeWarnings {

    private TransportNodeWarnings() {
    }

    public static void afterMutation(EntityPlayerMP actor, TransportNodeTileEntity node) {
        if (actor == null || !(actor.worldObj instanceof WorldServer) || !node.isLinked()) {
            return;
        }
        WorldServer level = (WorldServer) actor.worldObj;
        UUID owner = node.owner();
        if (owner == null) {
            return;
        }
        TileEntity targetEntity = level.getTileEntity(node.linkPos().getX(), node.linkPos().getY(), node.linkPos().getZ());
        if (!(targetEntity instanceof TransportNodeTileEntity)) {
            return;
        }
        TransportNodeTileEntity target = (TransportNodeTileEntity) targetEntity;
        boolean valid = (node.canSend() && target.canReceive())
                || (target.canSend() && node.canReceive());
        if (valid) {
            return;
        }

        MinecraftServer server = MinecraftServer.getServer();
        if (server == null) {
            return;
        }
        EntityPlayerMP ownerPlayer = null;
        for (Object entry : server.getConfigurationManager().playerEntityList) {
            if (entry instanceof EntityPlayerMP
                    && owner.equals(((EntityPlayerMP) entry).getUniqueID())) {
                ownerPlayer = (EntityPlayerMP) entry;
                break;
            }
        }
        if (ownerPlayer == null) {
            return;
        }

        if (owner.equals(actor.getUniqueID())) {
            ownerPlayer.addChatMessage(new ChatComponentTranslation(
                    "message.infwhat.transport.warning_self")
                    .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.RED)));
        } else {
            ownerPlayer.addChatMessage(new ChatComponentTranslation(
                    "message.infwhat.transport.warning_other", actor.getGameProfile().getName())
                    .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.RED)));
        }
    }
}
