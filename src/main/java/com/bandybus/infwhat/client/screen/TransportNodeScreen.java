package com.bandybus.infwhat.client.screen;

import com.bandybus.infwhat.menu.TransportNodeMenu;
import com.bandybus.infwhat.network.ModNetworking;
import com.bandybus.infwhat.network.TransportNodeActionPacket;
import com.bandybus.infwhat.network.TransportNodeSnapshotPacket;
import com.bandybus.infwhat.transport.NodeState;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;

import java.util.List;

/**
 * Multi-page Transport Node GUI: main status, range, connected blocks.
 *
 * <p>All actions are sent to the server; the screen only renders the last snapshot.</p>
 */
public class TransportNodeScreen extends Screen implements MenuAccess<TransportNodeMenu> {

    private enum Page {
        MAIN, RANGE, BLOCKS, FILTER, CHANNELS
    }

    private static final int ROW_HEIGHT = 14;
    private static final int VISIBLE_ROWS = 5;

    private final TransportNodeMenu menu;
    private TransportNodeSnapshotPacket snapshot;
    private Page page = Page.MAIN;
    private int scroll;
    private boolean snapshotRequested;
    private EditBox filterInput;

    public TransportNodeScreen(TransportNodeMenu menu, Inventory inventory, Component title) {
        super(title);
        this.menu = menu;
    }

    @Override
    protected void init() {
        if (!snapshotRequested) {
            snapshotRequested = true;
            ModNetworking.requestTransportSnapshot(menu.nodePos());
        }
        rebuild();
    }

    public void acceptSnapshot(TransportNodeSnapshotPacket packet) {
        if (!packet.nodePos().equals(menu.nodePos())) {
            return;
        }
        this.snapshot = packet;
        this.rebuildWidgets();
    }

    private void rebuild() {
        this.clearWidgets();
        int left = this.width / 2 - 90;
        int top = this.height / 2 - 80;

        if (page == Page.MAIN) {
            this.addRenderableWidget(Button.builder(Component.literal("范围"), b -> {
                page = Page.RANGE;
                rebuild();
            }).bounds(left, top + 70, 85, 20).build());
            this.addRenderableWidget(Button.builder(Component.literal("已连接方块"), b -> {
                page = Page.BLOCKS;
                rebuild();
            }).bounds(left + 91, top + 70, 89, 20).build());
            this.addRenderableWidget(Button.builder(Component.literal("过滤"), b -> {
                page = Page.FILTER;
                rebuild();
            }).bounds(left, top + 94, 85, 20).build());
            this.addRenderableWidget(Button.builder(Component.literal("通道"), b -> {
                page = Page.CHANNELS;
                rebuild();
            }).bounds(left + 91, top + 94, 89, 20).build());
            this.addRenderableWidget(Button.builder(Component.literal("关闭"), b -> onClose())
                    .bounds(left, top + 118, 180, 20).build());
        } else if (page == Page.RANGE) {
            this.addRenderableWidget(Button.builder(Component.literal("-"), b -> changeRadius(-1))
                    .bounds(left, top + 70, 28, 20).build());
            this.addRenderableWidget(Button.builder(Component.literal("+"), b -> changeRadius(1))
                    .bounds(left + 34, top + 70, 28, 20).build());
            this.addRenderableWidget(Button.builder(Component.literal(
                            "显示: " + (snapshot.visualEnabled() ? "ON" : "OFF")), b ->
                    ModNetworking.sendTransportAction(menu.nodePos(),
                            TransportNodeActionPacket.TOGGLE_VISUAL, menu.nodePos(), 0))
                    .bounds(left, top + 94, 85, 20).build());
            this.addRenderableWidget(Button.builder(Component.literal("返回"), b -> {
                page = Page.MAIN;
                rebuild();
            }).bounds(left + 91, top + 94, 89, 20).build());
        } else if (page == Page.BLOCKS) {
            List<TransportNodeSnapshotPacket.Entry> entries = snapshot == null
                    ? List.of() : snapshot.entries();
            int listTop = top + 22;
            int maxScroll = Math.max(0, entries.size() - VISIBLE_ROWS);
            scroll = Math.max(0, Math.min(scroll, maxScroll));
            for (int i = 0; i < VISIBLE_ROWS; i++) {
                int index = scroll + i;
                if (index >= entries.size()) {
                    break;
                }
                TransportNodeSnapshotPacket.Entry entry = entries.get(index);
                NodeState state = stateOf(entry.state());
                String label = entry.pos().getX() + "," + entry.pos().getY() + ","
                        + entry.pos().getZ() + "  " + state.name();
                int y = listTop + i * ROW_HEIGHT;
                this.addRenderableWidget(Button.builder(Component.literal(label), b -> {
                    ModNetworking.sendTransportAction(menu.nodePos(),
                            TransportNodeActionPacket.CYCLE_STATE, entry.pos(), 0);
                }).bounds(left, y, 145, 12).build());
                this.addRenderableWidget(Button.builder(Component.literal(entry.visible() ? "显" : "隐"), b -> {
                    ModNetworking.sendTransportAction(menu.nodePos(),
                            TransportNodeActionPacket.TOGGLE_BLOCK_VISUAL, entry.pos(), 0);
                }).bounds(left + 147, y, 33, 12).build());
            }
            this.addRenderableWidget(Button.builder(Component.literal("返回"), b -> {
                page = Page.MAIN;
                rebuild();
            }).bounds(left, top + 100, 180, 20).build());
        } else if (page == Page.CHANNELS) {
            boolean fluid = snapshot != null && snapshot.fluidEnabled();
            boolean energy = snapshot != null && snapshot.energyEnabled();
            this.addRenderableWidget(Button.builder(Component.literal(
                            "FLUID " + (fluid ? "ON" : "OFF")), b -> {
                ModNetworking.sendTransportAction(menu.nodePos(),
                        TransportNodeActionPacket.TOGGLE_FLUID, menu.nodePos(), 0);
            }).bounds(left, top + 46, 180, 20).build());
            this.addRenderableWidget(Button.builder(Component.literal(
                            "ENERGY " + (energy ? "ON" : "OFF")), b -> {
                ModNetworking.sendTransportAction(menu.nodePos(),
                        TransportNodeActionPacket.TOGGLE_ENERGY, menu.nodePos(), 0);
            }).bounds(left, top + 70, 180, 20).build());
            this.addRenderableWidget(Button.builder(Component.literal("返回"), b -> {
                page = Page.MAIN;
                rebuild();
            }).bounds(left, top + 100, 180, 20).build());
        } else {
            filterInput = new EditBox(this.font, left, top + 22, 140, 20,
                    Component.literal("minecraft:diamond"));
            filterInput.setMaxLength(128);
            this.addRenderableWidget(filterInput);
            this.addRenderableWidget(Button.builder(Component.literal("添加"), b -> addFilter())
                    .bounds(left + 145, top + 22, 35, 20).build());

            List<String> filters = snapshot == null ? List.of() : snapshot.filter();
            for (int i = 0; i < filters.size() && i < 5; i++) {
                String id = filters.get(i);
                this.addRenderableWidget(Button.builder(Component.literal("移除 " + id), b -> {
                    List<String> next = new java.util.ArrayList<>(snapshot.filter());
                    next.remove(id);
                    ModNetworking.sendTransportFilter(menu.nodePos(), next);
                }).bounds(left, top + 48 + i * 12, 180, 11).build());
            }
            this.addRenderableWidget(Button.builder(Component.literal("返回"), b -> {
                page = Page.MAIN;
                rebuild();
            }).bounds(left, top + 100, 180, 20).build());
        }
    }

    private void addFilter() {
        if (snapshot == null || !snapshot.editable() || filterInput == null) {
            return;
        }
        String value = filterInput.getValue().trim();
        if (value.isEmpty() || snapshot.filter().size() >= 9 || snapshot.filter().contains(value)) {
            return;
        }
        java.util.List<String> next = new java.util.ArrayList<>(snapshot.filter());
        next.add(value);
        ModNetworking.sendTransportFilter(menu.nodePos(), next);
        filterInput.setValue("");
    }

    private void changeRadius(int delta) {
        if (snapshot == null || !snapshot.editable()) {
            return;
        }
        int value = Math.max(1, Math.min(16, snapshot.radius() + delta));
        ModNetworking.sendTransportAction(menu.nodePos(), TransportNodeActionPacket.SET_RADIUS,
                menu.nodePos(), value);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        int left = this.width / 2 - 90;
        int top = this.height / 2 - 80;
        graphics.fill(left - 6, top - 6, left + 186, top + 140, 0xD0202020);
        graphics.drawString(this.font, this.title, left, top, 0xFFFFFF, false);

        if (snapshot == null) {
            graphics.drawString(this.font, "等待同步...", left, top + 24, 0xA0A0A0, false);
        } else if (page == Page.MAIN) {
            graphics.drawString(this.font, "配对: " + (snapshot.linked() ? "已连接" : "未连接"),
                    left, top + 22, snapshot.linked() ? 0x55FF55 : 0xAAAAAA, false);
            graphics.drawString(this.font, "范围: " + snapshot.radius(), left, top + 38, 0xFFFFFF, false);
            graphics.drawString(this.font, "已连接方块: " + snapshot.entries().size(),
                    left, top + 54, 0xFFFFFF, false);
            graphics.drawString(this.font, "状态点击左键循环", left, top + 70, 0x888888, false);
        } else if (page == Page.RANGE) {
            graphics.drawString(this.font, "半径: " + snapshot.radius(), left, top + 24, 0xFFFFFF, false);
            graphics.drawString(this.font, "范围: 立方体，仅加载区块", left, top + 40, 0xAAAAAA, false);
        } else if (page == Page.CHANNELS) {
            graphics.drawString(this.font, "ITEM 始终开启", left, top + 24, 0xAAAAAA, false);
            graphics.drawString(this.font, "FLUID 方块: " + snapshot.fluidCount(),
                    left, top + 38, 0x55AAFF, false);
            graphics.drawString(this.font, "ENERGY 方块: " + snapshot.energyCount(),
                    left, top + 52, 0xFFAA55, false);
        } else if (page == Page.BLOCKS) {
            renderBlocks(graphics, left, top, mouseX, mouseY);
        } else {
            graphics.drawString(this.font, "物品白名单，最多 9 个", left, top + 6, 0xFFFFFF, false);
            graphics.drawString(this.font, "空列表 = 全部允许", left, top + 124, 0x888888, false);
        }

        super.render(graphics, mouseX, mouseY, partialTick);
    }

    private void renderBlocks(GuiGraphics graphics, int left, int top, int mouseX, int mouseY) {
        List<TransportNodeSnapshotPacket.Entry> entries = snapshot.entries();
        if (entries.isEmpty()) {
            graphics.drawString(this.font, "没有已连接方块", left, top + 24, 0xAAAAAA, false);
        }
        if (entries.size() > 64) {
            graphics.drawString(this.font, "方块过多，仅显示部分", left, top + 112, 0xFFAA55, false);
        }
        graphics.drawString(this.font, "滚轮滚动，点击方块行切换状态", left, top + 124, 0x888888, false);
    }

    private static NodeState stateOf(byte value) {
        NodeState[] values = NodeState.values();
        return values[Math.max(0, Math.min(value, values.length - 1))];
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (page == Page.BLOCKS && snapshot != null) {
            scroll = Math.max(0, scroll - (int) Math.signum(delta));
            rebuild();
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    @Override
    public TransportNodeMenu getMenu() {
        return menu;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
