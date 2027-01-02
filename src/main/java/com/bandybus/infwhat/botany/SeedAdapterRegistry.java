package com.bandybus.infwhat.botany;

import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Explicit adapter registry; unknown items are never guessed from tags. */
public final class SeedAdapterRegistry {
    private static final List<SeedAdapter> ADAPTERS = new ArrayList<>();

    static {
        register(new VanillaSeedAdapter());
        register(new ModCropSeedAdapter());
        register(new IndustrialForegoingProcessorAdapter());
    }

    private SeedAdapterRegistry() {
    }

    public static void register(SeedAdapter adapter) {
        if (adapter != null && !ADAPTERS.contains(adapter)) {
            ADAPTERS.add(adapter);
        }
    }

    public static Optional<SeedAdapter> find(ItemStack seed) {
        if (seed.isEmpty()) {
            return Optional.empty();
        }
        for (SeedAdapter adapter : ADAPTERS) {
            if (adapter.supports(seed)) {
                return Optional.of(adapter);
            }
        }
        return Optional.empty();
    }

    public static List<SeedAdapter> all() {
        return List.copyOf(ADAPTERS);
    }
}
