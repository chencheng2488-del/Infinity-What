package com.bandybus.infwhat.inventory;

import net.minecraft.world.SimpleContainer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.Objects;
import java.util.function.IntSupplier;
import java.util.function.Predicate;

/** Maps one visible menu slot to a page of a dynamic server-side item list. */
public final class DynamicListSlot extends Slot {
    private static final int PAGE_SIZE = 9;
    private final DynamicItemList list;
    private final IntSupplier page;
    private final int visibleSlot;
    private final boolean inputSlot;
    private final Predicate<ItemStack> insertRule;
    private final Runnable changed;

    public DynamicListSlot(DynamicItemList list, IntSupplier page, int visibleSlot,
                           int x, int y, boolean inputSlot,
                           Predicate<ItemStack> insertRule, Runnable changed) {
        super(new SimpleContainer(0), visibleSlot, x, y);
        this.list = Objects.requireNonNull(list);
        this.page = Objects.requireNonNull(page);
        this.visibleSlot = visibleSlot;
        this.inputSlot = inputSlot;
        this.insertRule = Objects.requireNonNull(insertRule);
        this.changed = changed == null ? () -> { } : changed;
    }

    private int listIndex() {
        return Math.max(0, page.getAsInt()) * PAGE_SIZE + visibleSlot;
    }

    @Override
    public ItemStack getItem() {
        return list.getStack(listIndex()).copy();
    }

    @Override
    public boolean hasItem() {
        return !list.getStack(listIndex()).isEmpty();
    }

    @Override
    public boolean mayPlace(ItemStack stack) {
        return inputSlot && insertRule.test(stack);
    }

    @Override
    public int getMaxStackSize() {
        return Integer.MAX_VALUE;
    }

    @Override
    public int getMaxStackSize(ItemStack stack) {
        return Integer.MAX_VALUE;
    }

    @Override
    public void set(ItemStack stack) {
        int index = listIndex();
        if (index <= list.size() && list.replaceSlot(index, stack)) {
            changed.run();
        }
    }

    @Override
    public void setChanged() {
        changed.run();
    }

    @Override
    public ItemStack remove(int amount) {
        int index = listIndex();
        if (index >= list.size()) {
            return ItemStack.EMPTY;
        }
        ItemStack removed = list.extract(index, amount, false);
        if (!removed.isEmpty()) {
            changed.run();
        }
        return removed;
    }
}
