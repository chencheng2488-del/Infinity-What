package com.bandybus.infwhat.brewing;

import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Pure B4 effect-union rules. Potion/item integration is not implemented yet. */
public final class PotionEffectMerger {
    private PotionEffectMerger() {
    }

    public static List<MobEffectInstance> merge(List<MobEffectInstance> first, List<MobEffectInstance> second) {
        Map<Holder<MobEffect>, MobEffectInstance> merged = new LinkedHashMap<>();
        for (MobEffectInstance effect : first) {
            add(merged, effect);
        }
        for (MobEffectInstance effect : second) {
            add(merged, effect);
        }
        return new ArrayList<>(merged.values());
    }

    private static void add(Map<Holder<MobEffect>, MobEffectInstance> merged, MobEffectInstance incoming) {
        MobEffectInstance existing = merged.get(incoming.getEffect());
        if (existing == null) {
            merged.put(incoming.getEffect(), new MobEffectInstance(incoming));
            return;
        }
        int amplifier = increment(existing.getAmplifier(), incoming.getAmplifier());
        boolean instant = incoming.getEffect().value().isInstantenous();
        int duration = instant ? 1 : (int) Math.min(Integer.MAX_VALUE,
                (long) existing.getDuration() + incoming.getDuration());
        merged.put(incoming.getEffect(), new MobEffectInstance(incoming.getEffect(), duration, amplifier,
                incoming.isAmbient(), incoming.isVisible(), incoming.showIcon()));
    }

    private static int increment(int first, int second) {
        int higher = Math.max(first, second);
        return higher == Integer.MAX_VALUE ? Integer.MAX_VALUE : higher + 1;
    }
}
