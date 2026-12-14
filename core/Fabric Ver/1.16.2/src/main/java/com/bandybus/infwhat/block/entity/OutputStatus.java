package com.bandybus.infwhat.block.entity;

import java.util.function.Predicate;
import net.minecraft.class_124;
import net.minecraft.class_1703;
import net.minecraft.class_2561;
import net.minecraft.class_2586;
import net.minecraft.class_2588;
import net.minecraft.class_3218;
import net.minecraft.class_3222;

/**
 * Shared output pacing and status feedback for both generator block entities.
 * Retry backoff keeps full/rejecting targets from being queried every tick, and
 * action-bar messages are throttled to avoid spamming the player viewing the GUI.
 */
public final class OutputStatus {
    public static final int NONE = 0;
    public static final int OK = 1;
    public static final int FULL = 2;
    public static final int REJECTED = 3;
    public static final int NO_SIDES = 4;

    private static final int RETRY_INTERVAL = 20;
    private static final int MESSAGE_INTERVAL = 100;

    private int retryCooldown;
    private int messageCooldown;

    /** Advances both cooldowns; call once per server tick. */
    public void tick() {
        if (this.retryCooldown > 0) {
            this.retryCooldown--;
        }
        if (this.messageCooldown > 0) {
            this.messageCooldown--;
        }
    }

    public boolean canAttempt() {
        return this.retryCooldown <= 0;
    }

    /** Successful output resumes the normal every-tick/batch cadence; anything else backs off. */
    public void record(int outcome) {
        this.retryCooldown = outcome == OK ? 0 : RETRY_INTERVAL;
    }

    /** Clears the retry backoff so the next tick attempts output again. */
    public void wake() {
        this.retryCooldown = 0;
    }

    public static int merge(int current, int next) {
        if (current == OK || next == OK) {
            return OK;
        }
        if (current == FULL || next == FULL) {
            return FULL;
        }
        if (current == REJECTED || next == REJECTED) {
            return REJECTED;
        }
        return NONE;
    }

    /**
     * Sends one throttled action-bar message to every player currently viewing this block's GUI.
     * The caller supplies the menu check because item and fluid menus are different types.
     */
    public void notifyViewers(class_2586 blockEntity,
                              Predicate<class_1703> viewerMenu,
                              int outcome) {
        if (outcome == OK || outcome == NONE || this.messageCooldown > 0) {
            return;
        }
        String key = null;
        if (outcome == FULL) {
            key = "message.infwhat.status.target_full";
        } else if (outcome == REJECTED) {
            key = "message.infwhat.status.target_rejected";
        } else if (outcome == NO_SIDES) {
            key = "message.infwhat.status.no_sides";
        }
        if (key == null || !(blockEntity.method_10997() instanceof class_3218)) {
            return;
        }
        class_3218 level = (class_3218) blockEntity.method_10997();
        class_2561 message = new class_2588(key).method_27692(class_124.field_1061);
        boolean sent = false;
        for (class_3222 player : level.method_18456()) {
            if (viewerMenu.test(player.field_7512)) {
                player.method_7353(message, true);
                sent = true;
            }
        }
        if (sent) {
            this.messageCooldown = MESSAGE_INTERVAL;
        }
    }
}
