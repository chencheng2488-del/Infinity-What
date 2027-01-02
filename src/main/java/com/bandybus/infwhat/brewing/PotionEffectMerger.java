package com.bandybus.infwhat.brewing;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Pure B4 effect-union rules used by PotionMixer, including hidden-effect chains. */
public final class PotionEffectMerger {
    private static final Field HIDDEN_EFFECT = findHiddenEffect();

    private PotionEffectMerger() {
    }

    private static Field findHiddenEffect() {
        for (Field field : MobEffectInstance.class.getDeclaredFields()) {
            if (field.getType() == MobEffectInstance.class) {
                field.setAccessible(true);
                return field;
            }
        }
        return null;
    }

    private static MobEffectInstance hiddenEffect(MobEffectInstance instance) {
        if (HIDDEN_EFFECT == null) {
            return null;
        }
        try {
            return (MobEffectInstance) HIDDEN_EFFECT.get(instance);
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            return null;
        }
    }

    public static List<MobEffectInstance> merge(List<MobEffectInstance> first, List<MobEffectInstance> second) {
        Map<MobEffect, MobEffectInstance> merged = new LinkedHashMap<>();
        for (MobEffectInstance effect : first) {
            add(merged, effect);
        }
        for (MobEffectInstance effect : second) {
            add(merged, effect);
        }
        return new ArrayList<>(merged.values());
    }

    private static void add(Map<MobEffect, MobEffectInstance> merged, MobEffectInstance incoming) {
        MobEffectInstance existing = merged.get(incoming.getEffect());
        if (existing == null) {
            // MobEffectInstance's copy constructor drops hiddenEffect; clone the whole chain.
            merged.put(incoming.getEffect(), copyPreservingHidden(incoming));
            return;
        }
        int amplifier = increment(existing.getAmplifier(), incoming.getAmplifier());
        boolean instant = incoming.getEffect().isInstantenous();
        int duration = instant ? 1 : (int) Math.min(Integer.MAX_VALUE,
                (long) existing.getDuration() + incoming.getDuration());
        MobEffectInstance hiddenIncoming = hiddenEffect(incoming);
        MobEffectInstance hiddenExisting = hiddenEffect(existing);
        MobEffectInstance hidden = hiddenIncoming != null ? hiddenIncoming : hiddenExisting;
        if (hiddenIncoming != null && hiddenExisting != null
                && hiddenIncoming.getEffect().equals(hiddenExisting.getEffect())) {
            List<MobEffectInstance> hiddenMerged = merge(List.of(hiddenExisting), List.of(hiddenIncoming));
            if (!hiddenMerged.isEmpty()) {
                hidden = hiddenMerged.get(0);
            }
        }
        merged.put(incoming.getEffect(), new MobEffectInstance(incoming.getEffect(), duration, amplifier,
                incoming.isAmbient(), incoming.isVisible(), incoming.showIcon(), hidden,
                incoming.getFactorData()));
    }

    private static int increment(int first, int second) {
        int higher = Math.max(first, second);
        return higher == Integer.MAX_VALUE ? Integer.MAX_VALUE : higher + 1;
    }

    private static MobEffectInstance copyPreservingHidden(MobEffectInstance source) {
        MobEffectInstance hidden = hiddenEffect(source);
        return new MobEffectInstance(source.getEffect(), source.getDuration(), source.getAmplifier(),
                source.isAmbient(), source.isVisible(), source.showIcon(),
                hidden == null ? null : copyPreservingHidden(hidden), source.getFactorData());
    }
}
