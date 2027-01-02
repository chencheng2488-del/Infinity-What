package com.bandybus.infwhat.inventory;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Unbounded item-type list for B2/B3 dynamic inventories. Each entry has the
 * full item/components as its key and an int count capped at Integer.MAX_VALUE.
 */
public final class DynamicItemList {
    private final List<ItemStack> stacks = new ArrayList<>();

    public int size() {
        return stacks.size();
    }

    public boolean isEmpty() {
        return stacks.isEmpty();
    }

    public ItemStack getStack(int index) {
        return index >= 0 && index < stacks.size() ? stacks.get(index) : ItemStack.EMPTY;
    }

    public List<ItemStack> snapshot() {
        List<ItemStack> copy = new ArrayList<>(stacks.size());
        for (ItemStack stack : stacks) {
            copy.add(stack.copy());
        }
        return copy;
    }

    public void clear() {
        stacks.clear();
    }

    public ItemStack insert(ItemStack source, boolean simulate) {
        if (source == null || source.isEmpty()) {
            return ItemStack.EMPTY;
        }
        int remaining = source.getCount();
        boolean matched = false;
        for (ItemStack existing : stacks) {
            if (!sameItem(existing, source)) {
                continue;
            }
            matched = true;
            int room = Integer.MAX_VALUE - existing.getCount();
            if (room > 0) {
                int moved = Math.min(room, remaining);
                if (!simulate) {
                    existing.grow(moved);
                }
                remaining -= moved;
            }
            if (remaining <= 0) {
                return ItemStack.EMPTY;
            }
        }
        if (remaining > 0 && !matched) {
            if (!simulate) {
                stacks.add(source.copyWithCount(remaining));
            }
            return ItemStack.EMPTY;
        }
        return remaining > 0 ? source.copyWithCount(remaining) : ItemStack.EMPTY;
    }

    public ItemStack extract(int index, int amount, boolean simulate) {
        if (amount <= 0 || index < 0 || index >= stacks.size()) {
            return ItemStack.EMPTY;
        }
        ItemStack existing = stacks.get(index);
        if (existing.isEmpty()) {
            return ItemStack.EMPTY;
        }
        int toExtract = Math.min(amount, existing.getCount());
        if (toExtract >= existing.getCount()) {
            if (!simulate) {
                stacks.remove(index);
            }
            return existing.copy();
        }
        if (!simulate) {
            existing.shrink(toExtract);
        }
        return existing.copyWithCount(toExtract);
    }

    public boolean replaceAll(List<ItemStack> replacement) {
        stacks.clear();
        for (ItemStack stack : replacement) {
            insert(stack, false);
        }
        return true;
    }

    /** Read-only capacity probe matching repeated insert semantics without copying the whole list. */
    public boolean canAcceptAll(List<ItemStack> incoming) {
        List<ItemStack> pending = new ArrayList<>();
        for (ItemStack source : incoming) {
            if (source == null || source.isEmpty()) {
                continue;
            }
            long remaining = source.getCount();
            boolean matched = false;
            for (ItemStack existing : stacks) {
                if (!sameItem(existing, source)) {
                    continue;
                }
                matched = true;
                remaining -= Math.min(remaining, (long) Integer.MAX_VALUE - existing.getCount());
                if (remaining <= 0L) {
                    break;
                }
            }
            if (remaining > 0L) {
                for (ItemStack added : pending) {
                    if (!sameItem(added, source)) {
                        continue;
                    }
                    matched = true;
                    long room = (long) Integer.MAX_VALUE - added.getCount();
                    long moved = Math.min(remaining, room);
                    added.grow((int) moved);
                    remaining -= moved;
                    if (remaining <= 0L) {
                        break;
                    }
                }
            }
            if (remaining > 0L) {
                if (matched) {
                    return false;
                }
                pending.add(source.copyWithCount((int) remaining));
            }
        }
        return true;
    }

    /** Replaces one visible entry while keeping the one-entry-per-key invariant. */
    public boolean replaceSlot(int index, ItemStack replacement) {
        if (index < 0 || index > stacks.size()) {
            return false;
        }
        boolean empty = replacement == null || replacement.isEmpty();
        if (index == stacks.size()) {
            if (!empty) {
                insert(replacement, false);
            }
            return true;
        }
        if (empty) {
            stacks.remove(index);
            return true;
        }
        if (sameItem(stacks.get(index), replacement)) {
            stacks.set(index, replacement.copy());
            return true;
        }
        for (int i = 0; i < stacks.size(); i++) {
            if (i != index && sameItem(stacks.get(i), replacement)) {
                stacks.remove(index);
                insert(replacement, false);
                return true;
            }
        }
        stacks.set(index, replacement.copy());
        return true;
    }

    public CompoundTag save(HolderLookup.Provider registries) {
        CompoundTag root = new CompoundTag();
        ListTag list = new ListTag();
        for (ItemStack stack : stacks) {
            if (!stack.isEmpty()) {
                list.add(LargeStackNbt.save(stack, registries));
            }
        }
        root.put("Items", list);
        return root;
    }

    public void load(HolderLookup.Provider registries, CompoundTag root) {
        stacks.clear();
        ListTag list = root.getList("Items", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            ItemStack parsed = LargeStackNbt.load(registries, list.getCompound(i));
            if (!parsed.isEmpty()) {
                insert(parsed, false);
            }
        }
    }

    private static boolean sameItem(ItemStack first, ItemStack second) {
        return ItemStack.isSameItemSameComponents(first, second);
    }
}
