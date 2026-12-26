package com.bandybus.infwhat.inventory;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;

import java.util.Objects;
import java.util.function.Predicate;

/** Automation-facing dynamic view; one side is either insert-capable or extract-only. */
public final class DynamicItemHandlerView implements IItemHandler {
    private final DynamicItemList list;
    private final boolean extractOnly;
    private final Predicate<ItemStack> insertRule;
    private final Runnable changed;

    public DynamicItemHandlerView(DynamicItemList list, boolean extractOnly,
                                  Predicate<ItemStack> insertRule, Runnable changed) {
        this.list = Objects.requireNonNull(list);
        this.extractOnly = extractOnly;
        this.insertRule = Objects.requireNonNull(insertRule);
        this.changed = changed == null ? () -> { } : changed;
    }

    @Override
    public int getSlots() {
        return extractOnly ? list.size() : list.size() + 1;
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        return list.getStack(slot).copy();
    }

    @Override
    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        if (extractOnly || stack.isEmpty() || !insertRule.test(stack)
                || slot < 0 || slot > list.size()) {
            return stack;
        }
        ItemStack remainder = list.insert(stack, simulate);
        if (!simulate && remainder.getCount() != stack.getCount()) {
            changed.run();
        }
        return remainder;
    }

    @Override
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        if (!extractOnly) {
            return ItemStack.EMPTY;
        }
        ItemStack extracted = list.extract(slot, amount, simulate);
        if (!simulate && !extracted.isEmpty()) {
            changed.run();
        }
        return extracted;
    }

    @Override
    public int getSlotLimit(int slot) {
        return Integer.MAX_VALUE;
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        return !extractOnly && slot >= 0 && slot < getSlots() && insertRule.test(stack);
    }
}
