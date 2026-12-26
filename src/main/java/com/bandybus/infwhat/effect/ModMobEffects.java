package com.bandybus.infwhat.effect;

import com.bandybus.infwhat.InfinityWhat;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Effects used by the immortal totem. */
public final class ModMobEffects {
    public static final DeferredRegister<MobEffect> MOB_EFFECTS =
            DeferredRegister.create(ForgeRegistries.MOB_EFFECTS, InfinityWhat.MOD_ID);

    public static final RegistryObject<MobEffect> FLIGHT = MOB_EFFECTS.register(
            "flight", FlightEffect::new);

    public static final RegistryObject<MobEffect> IMMORTALITY = MOB_EFFECTS.register(
            "immortality", ImmortalityEffect::new);

    private ModMobEffects() {
    }

    public static void register(IEventBus eventBus) {
        MOB_EFFECTS.register(eventBus);
    }

    private static final class FlightEffect extends MobEffect {
        private FlightEffect() {
            super(MobEffectCategory.BENEFICIAL, 0x55D6FF);
        }
    }

    private static final class ImmortalityEffect extends MobEffect {
        private ImmortalityEffect() {
            super(MobEffectCategory.BENEFICIAL, 0xFFD45A);
        }
    }
}
