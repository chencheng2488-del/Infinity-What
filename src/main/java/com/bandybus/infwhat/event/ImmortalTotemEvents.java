package com.bandybus.infwhat.event;

import com.bandybus.infwhat.compat.CuriosCompat;
import com.bandybus.infwhat.compat.relics.RelicRequestTracker;
import com.bandybus.infwhat.effect.ModMobEffects;
import com.bandybus.infwhat.item.ModItems;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Flight and death interception for the immortal totem. */
public final class ImmortalTotemEvents {
    private static final int FLIGHT_GRACE_TICKS = 20 * 60;
    private static final int IMMORTAL_TICKS = 20 * 5;
    private static final Map<UUID, PlayerState> STATES = new HashMap<>();

    private ImmortalTotemEvents() {
    }

    public static void onPlayerTick(PlayerTickEvent.Pre event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.level().isClientSide) {
            return;
        }

        boolean hasTotem = hasTotem(player);
        PlayerState state = STATES.computeIfAbsent(player.getUUID(), ignored -> new PlayerState());
        if (hasTotem) {
            if (!state.hadTotem) {
                state.hadTotem = true;
                player.removeEffect(ModMobEffects.IMMORTALITY);
            }
            ensureInfiniteFlight(player);
        } else if (state.hadTotem) {
            state.hadTotem = false;
            replaceFlight(player, FLIGHT_GRACE_TICKS);
            player.addEffect(new MobEffectInstance(
                    ModMobEffects.IMMORTALITY, IMMORTAL_TICKS, 0, false, false, true));
        } else {
            MobEffectInstance flight = player.getEffect(ModMobEffects.FLIGHT);
            // Guards a logout or a saved player that no longer owns the totem.
            if (flight != null && flight.getDuration() == Integer.MAX_VALUE) {
                replaceFlight(player, FLIGHT_GRACE_TICKS);
            }
        }

        // Direct setHealth(0) bypasses damage and LivingDeathEvent. Catch it before
        // the player's next death tick removes the player or opens the death screen.
        if (!player.isRemoved() && player.getHealth() <= 0.0F) {
            protect(player);
        }
    }

    public static void onLivingDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.level().isClientSide) {
            return;
        }
        if (protect(player)) {
            event.setCanceled(true);
        }
    }

    public static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        STATES.remove(event.getEntity().getUUID());
        RelicRequestTracker.clear(event.getEntity().getUUID());
    }

    private static boolean protect(ServerPlayer player) {
        boolean held = hasTotem(player);
        boolean buffed = player.hasEffect(ModMobEffects.IMMORTALITY);
        if (!held && !buffed) {
            return false;
        }

        player.setHealth(6.0F);
        PlayerState state = STATES.computeIfAbsent(player.getUUID(), ignored -> new PlayerState());
        long now = player.level().getGameTime();
        if (state.lastSaveTick >= 0 && now - state.lastSaveTick <= IMMORTAL_TICKS) {
            state.saveCount++;
        } else {
            state.saveCount = 1;
        }
        state.lastSaveTick = now;

        if (held) {
            if (state.saveCount == 1) {
                player.sendSystemMessage(Component.translatable(
                        "message.infwhat.immortal_totem.saved", player.getScoreboardName()));
            } else {
                player.sendSystemMessage(Component.translatable(
                        "message.infwhat.immortal_totem.saved_repeat",
                        player.getScoreboardName(), state.saveCount));
            }
        }
        return true;
    }

    private static boolean hasTotem(ServerPlayer player) {
        for (ItemStack stack : player.getInventory().items) {
            if (isTotem(stack)) {
                return true;
            }
        }
        for (ItemStack stack : player.getInventory().armor) {
            if (isTotem(stack)) {
                return true;
            }
        }
        for (ItemStack stack : player.getInventory().offhand) {
            if (isTotem(stack)) {
                return true;
            }
        }
        Item totem = ModItems.IMMORTAL_TOTEM.get();
        return CuriosCompat.isEquipped(player, totem);
    }

    private static boolean isTotem(ItemStack stack) {
        return !stack.isEmpty() && stack.is(ModItems.IMMORTAL_TOTEM.get());
    }

    private static void ensureInfiniteFlight(ServerPlayer player) {
        MobEffectInstance current = player.getEffect(ModMobEffects.FLIGHT);
        if (current == null || current.getDuration() != Integer.MAX_VALUE) {
            replaceFlight(player, Integer.MAX_VALUE);
        }
    }

    private static void replaceFlight(ServerPlayer player, int duration) {
        player.removeEffect(ModMobEffects.FLIGHT);
        player.addEffect(new MobEffectInstance(
                ModMobEffects.FLIGHT, duration, 0, false, false, true));
    }

    private static final class PlayerState {
        private boolean hadTotem;
        private int saveCount;
        private long lastSaveTick = -1;
    }
}
