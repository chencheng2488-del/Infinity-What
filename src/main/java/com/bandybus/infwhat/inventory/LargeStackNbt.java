package com.bandybus.infwhat.inventory;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;

/** NBT bridge for dynamic inventories whose stack counts may exceed vanilla's byte Count range. */
public final class LargeStackNbt {
    public static final String COUNT_KEY = "InfWhatCount";

    private LargeStackNbt() {
    }

    public static CompoundTag save(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return new CompoundTag();
        }
        CompoundTag tag = stack.copyWithCount(1).save(new CompoundTag());
        tag.putInt(COUNT_KEY, stack.getCount());
        return tag;
    }

    public static ItemStack load(CompoundTag tag) {
        if (tag == null || tag.isEmpty()) {
            return ItemStack.EMPTY;
        }
        CompoundTag itemTag = tag.copy();
        itemTag.remove(COUNT_KEY);
        ItemStack parsed = ItemStack.of(itemTag);
        if (parsed.isEmpty()) {
            return ItemStack.EMPTY;
        }
        int count = tag.contains(COUNT_KEY) ? tag.getInt(COUNT_KEY) : parsed.getCount();
        if (count <= 0) {
            return ItemStack.EMPTY;
        }
        parsed.setCount(count);
        return parsed;
    }
}
