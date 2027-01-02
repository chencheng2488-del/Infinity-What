package com.bandybus.infwhat.botany;

import com.bandybus.infwhat.config.InfinityWhatConfig;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

/** B3 adapter for Industrial Foregoing's recorded Hydroponic Simulation Processor. */
public final class IndustrialForegoingProcessorAdapter implements SeedAdapter {
    private static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath("infwhat", "industrial_foregoing_processor");
    private static final ResourceLocation PROCESSOR = ResourceLocation.fromNamespaceAndPath(
            "industrialforegoing", "hydroponic_simulation_processor");

    @Override
    public ResourceLocation id() {
        return ID;
    }

    @Override
    public boolean supports(ItemStack seed) {
        return !seed.isEmpty()
                && BuiltInRegistries.ITEM.getKey(seed.getItem()).equals(PROCESSOR)
                && valid(readSimulation(seed));
    }

    @Override
    public int baseGrowthTicks(ItemStack seed) {
        return InfinityWhatConfig.botanyBaseGrowthTicks();
    }

    @Override
    public List<ItemStack> rollOutputs(ServerLevel level, ItemStack seed) {
        CompoundTag simulation = readSimulation(seed);
        if (!valid(simulation)) {
            return List.of();
        }
        long executions = simulation.getLong("Executions");
        double efficiency = Math.floor(Math.log((double) executions) / Math.log(200.0D) * 100.0D) / 100.0D;
        if (!(efficiency > 0.0D) || !Double.isFinite(efficiency)) {
            return List.of();
        }
        CompoundTag stats = simulation.getCompound("Stats");
        List<ItemStack> drops = new ArrayList<>();
        for (String key : stats.getAllKeys()) {
            CompoundTag stat = stats.getCompound(key);
            ItemStack recorded = ItemStack.parse(level.registryAccess(), stat.getCompound("Stack"))
                    .orElse(ItemStack.EMPTY);
            long count = stat.getLong("Count");
            if (recorded.isEmpty() || recorded.is(Items.AIR) || count <= 0) {
                continue;
            }
            double amount = ((double) count / (double) executions) * efficiency;
            if (!(amount > 0.0D) || !Double.isFinite(amount)) {
                continue;
            }
            int full = amount >= 1.0D ? (int) Math.min(Integer.MAX_VALUE, Math.floor(amount)) : 0;
            if (full > 0) {
                drops.add(recorded.copyWithCount(full));
            }
            double fraction = amount - Math.floor(amount);
            if (fraction > 0.0D && level.getRandom().nextDouble() < fraction) {
                drops.add(recorded.copyWithCount(1));
            }
        }
        return drops;
    }

    private static boolean valid(CompoundTag simulation) {
        return simulation != null
                && simulation.getLong("Executions") > 0
                && simulation.contains("Crop")
                && !simulation.getCompound("Crop").isEmpty()
                && simulation.contains("Stats")
                && !simulation.getCompound("Stats").isEmpty();
    }

    private static CompoundTag readSimulation(ItemStack stack) {
        try {
            Class<?> attachments = Class.forName("com.buuz135.industrial.utils.IFAttachments");
            Field field = attachments.getField("HYDROPONIC_SIMULATION_PROCESSOR");
            Object type = field.get(null);
            for (Method method : ItemStack.class.getMethods()) {
                if (method.getName().equals("get") && method.getParameterCount() == 1
                        && method.getParameterTypes()[0].isInstance(type)) {
                    Object value = method.invoke(stack, type);
                    return value instanceof CompoundTag tag ? tag : null;
                }
            }
        } catch (ReflectiveOperationException | RuntimeException ignored) {
        }
        return null;
    }
}
