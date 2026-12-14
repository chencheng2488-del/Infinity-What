package com.bandybus.infwhat.transport;

import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.util.text.TranslationTextComponent;
import net.minecraft.world.server.ServerWorld;

import java.util.UUID;

/** Owner-facing red action-bar warnings for a blocked Transport Node pair. */
public final class TransportNodeWarnings {

    private TransportNodeWarnings() {
    }

    public static void afterMutation(ServerPlayerEntity actor, TransportNodeBlockEntity node) {
        if (actor == null || !(actor.level instanceof ServerWorld) || !node.isLinked()) {
            return;
        }
        ServerWorld level = (ServerWorld) actor.level;
        UUID owner = node.owner();
        if (owner == null) {
            return;
        }
        TileEntity targetEntity = level.getBlockEntity(node.linkPos());
        if (!(targetEntity instanceof TransportNodeBlockEntity)) {
            return;
        }
        TransportNodeBlockEntity target = (TransportNodeBlockEntity) targetEntity;
        boolean valid = (node.canSend() && target.canReceive())
                || (target.canSend() && node.canReceive());
        if (valid) {
            return;
        }

        MinecraftServer server = level.getServer();
        ServerPlayerEntity ownerPlayer = server.getPlayerList().getPlayer(owner);
        if (ownerPlayer == null) {
            return;
        }

        if (owner.equals(actor.getUUID())) {
            ownerPlayer.displayClientMessage(new TranslationTextComponent(
                    "message.infwhat.transport.warning_self").withStyle(TextFormatting.RED), true);
        } else {
            ownerPlayer.displayClientMessage(new TranslationTextComponent(
                    "message.infwhat.transport.warning_other", actor.getGameProfile().getName())
                    .withStyle(TextFormatting.RED), true);
        }
    }
}
