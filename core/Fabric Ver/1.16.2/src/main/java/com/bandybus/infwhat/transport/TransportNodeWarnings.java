package com.bandybus.infwhat.transport;

import net.minecraft.class_124;
import net.minecraft.class_2586;
import net.minecraft.class_2588;
import net.minecraft.class_3218;
import net.minecraft.class_3222;
import net.minecraft.server.MinecraftServer;
import java.util.UUID;

/** Owner-facing red action-bar warnings for a blocked Transport Node pair. */
public final class TransportNodeWarnings {

    private TransportNodeWarnings() {
    }

    public static void afterMutation(class_3222 actor, TransportNodeBlockEntity node) {
        if (actor == null || !(actor.field_6002 instanceof class_3218) || !node.isLinked()) {
            return;
        }
        class_3218 level = (class_3218) actor.field_6002;
        UUID owner = node.owner();
        if (owner == null) {
            return;
        }
        class_2586 targetEntity = level.method_8321(node.linkPos());
        if (!(targetEntity instanceof TransportNodeBlockEntity)) {
            return;
        }
        TransportNodeBlockEntity target = (TransportNodeBlockEntity) targetEntity;
        boolean valid = (node.canSend() && target.canReceive())
                || (target.canSend() && node.canReceive());
        if (valid) {
            return;
        }

        MinecraftServer server = level.method_8503();
        class_3222 ownerPlayer = server.method_3760().method_14602(owner);
        if (ownerPlayer == null) {
            return;
        }

        if (owner.equals(actor.method_5667())) {
            ownerPlayer.method_7353(new class_2588(
                    "message.infwhat.transport.warning_self").method_27692(class_124.field_1061), true);
        } else {
            ownerPlayer.method_7353(new class_2588(
                    "message.infwhat.transport.warning_other", actor.method_7334().getName())
                    .method_27692(class_124.field_1061), true);
        }
    }
}
