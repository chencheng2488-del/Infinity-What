package com.bandybus.infwhat.inventory;

import net.minecraft.world.SimpleContainer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.Objects;
import java.util.function.IntSupplier;
import java.util.function.Predicate;

/** Maps one visible menu slot to a page of a dynamic server-side item list. */
public final class DynamicListSlot extends Slot {
    private static final int DEFAULT_PAGE_SIZE = 9;
    private final DynamicItemList list;
    private final IntSupplier page;
    private final int visibleSlot;
    private final int pageSize;
    private final boolean inputSlot;
    private final Predicate<ItemStack> insertRule;
    private final Runnable changed;
    private final boolean clientSide;
    private ItemStack clientStack = ItemStack.EMPTY;

    public DynamicListSlot(DynamicItemList list, IntSupplier page, int visibleSlot,
                           int x, int y, boolean inputSlot,
                           Predicate<ItemStack> insertRule, Runnable changed,
                           boolean clientSide) {
        this(list, page, visibleSlot, x, y, inputSlot, insertRule, changed, clientSide,
                DEFAULT_PAGE_SIZE);
    }

    public DynamicListSlot(DynamicItemList list, IntSupplier page, int visibleSlot,
                           int x, int y, boolean inputSlot,
                           Predicate<ItemStack> insertRule, Runnable changed,
                           boolean clientSide, int pageSize) {
        super(new SimpleContainer(0), visibleSlot, x, y);
        this.list = Objects.requireNonNull(list);
        this.page = Objects.requireNonNull(page);
        this.visibleSlot = visibleSlot;
        if (pageSize <= 0) {
            throw new IllegalArgumentException("pageSize must be positive");
        }
        this.pageSize = pageSize;
        this.inputSlot = inputSlot;
        this.insertRule = Objects.requireNonNull(insertRule);
        this.changed = changed == null ? () -> { } : changed;
        this.clientSide = clientSide;
    }

    private int listIndex() {
        return Math.max(0, page.getAsInt()) * pageSize + visibleSlot;
    }

    @Override
    public ItemStack getItem() {
        if (clientSide) {
            return clientStack.copy();
        }
        return list.getStack(listIndex()).copy();
    }

    @Override
    public boolean hasItem() {
        if (clientSide) {
            return !clientStack.isEmpty();
        }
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
        if (clientSide) {
            clientStack = stack == null ? ItemStack.EMPTY : stack.copy();
            return;
        }
        int index = listIndex();
        if (index <= list.size() && list.replaceSlot(index, stack)) {
            changed.run();
        }
    }

    @Override
    public void setChanged() {
        if (!clientSide) {
            changed.run();
        }
    }

    @Override
    public ItemStack remove(int amount) {
        if (clientSide) {
            if (clientStack.isEmpty() || amount <= 0) {
                return ItemStack.EMPTY;
            }
            int taken = Math.min(amount, clientStack.getCount());
            ItemStack removed = clientStack.split(taken);
            if (clientStack.isEmpty()) {
                clientStack = ItemStack.EMPTY;
            }
            return removed;
        }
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
