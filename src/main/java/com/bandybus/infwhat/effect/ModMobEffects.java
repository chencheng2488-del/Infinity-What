package com.bandybus.infwhat.effect;

import com.bandybus.infwhat.InfinityWhat;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Effects used by the immortal totem. */
public final class ModMobEffects {
    public static final DeferredRegister<MobEffect> MOB_EFFECTS =
            DeferredRegister.create(Registries.MOB_EFFECT, InfinityWhat.MOD_ID);

    public static final DeferredHolder<MobEffect, MobEffect> FLIGHT = MOB_EFFECTS.register(
            "flight", FlightEffect::new);

    public static final DeferredHolder<MobEffect, MobEffect> IMMORTALITY = MOB_EFFECTS.register(
            "immortality", ImmortalityEffect::new);

    private ModMobEffects() {
    }

    public static void register(IEventBus eventBus) {
        MOB_EFFECTS.register(eventBus);
    }

    private static final class FlightEffect extends MobEffect {
        private FlightEffect() {
            super(MobEffectCategory.BENEFICIAL, 0x55D6FF);
            // NeoForge's source-aware flight attribute. Removing this effect removes only
            // this modifier; creative mode and other flight sources are unaffected.
            addAttributeModifier(
                    NeoForgeMod.CREATIVE_FLIGHT,
                    ResourceLocation.fromNamespaceAndPath(InfinityWhat.MOD_ID, "totem_flight"),
                    1.0D,
                    AttributeModifier.Operation.ADD_VALUE);
        }
    }

    private static final class ImmortalityEffect extends MobEffect {
        private ImmortalityEffect() {
            super(MobEffectCategory.BENEFICIAL, 0xFFD45A);
        }
    }
}
