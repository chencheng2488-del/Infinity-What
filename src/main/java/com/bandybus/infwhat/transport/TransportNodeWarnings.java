package com.bandybus.infwhat.transport;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.UUID;

/** Owner-facing red action-bar warnings for a blocked Transport Node pair. */
public final class TransportNodeWarnings {

    private TransportNodeWarnings() {
    }

    public static void afterMutation(ServerPlayer actor, TransportNodeBlockEntity node) {
        if (actor == null || !(actor.level instanceof ServerLevel) || !node.isLinked()) {
            return;
        }
        ServerLevel level = (ServerLevel) actor.level;
        UUID owner = node.owner();
        if (owner == null) {
            return;
        }
        BlockEntity targetEntity = level.getBlockEntity(node.linkPos());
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
        ServerPlayer ownerPlayer = server.getPlayerList().getPlayer(owner);
        if (ownerPlayer == null) {
            return;
        }

        if (owner.equals(actor.getUUID())) {
            ownerPlayer.displayClientMessage(new TranslatableComponent(
                    "message.infwhat.transport.warning_self").withStyle(ChatFormatting.RED), true);
        } else {
            ownerPlayer.displayClientMessage(new TranslatableComponent(
                    "message.infwhat.transport.warning_other", actor.getGameProfile().getName())
                    .withStyle(ChatFormatting.RED), true);
        }
    }
}
