package com.bandybus.infwhat.client.screen;

import com.bandybus.infwhat.client.network.ClientRateRequestSender;

import com.bandybus.infwhat.menu.TransportNodeMenu;
import com.bandybus.infwhat.network.ModNetworking;
import com.bandybus.infwhat.network.TransportNodeActionPacket;
import com.bandybus.infwhat.network.TransportNodeSnapshotPacket;
import com.bandybus.infwhat.transport.NodeState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

import java.util.List;

/**
 * Transport Node control panel.
 *
 * <p>The screen is a dark instrument panel with a left tab rail. It only renders the last
 * server snapshot; every action goes through a packet.</p>
 */
public class TransportNodeScreen extends Screen implements MenuAccess<TransportNodeMenu> {

    private enum Page {
        OVERVIEW, RANGE, BLOCKS, FILTER, CHANNELS, RATES
    }

    private static final int PANEL_W = 300;
    private static final int PANEL_H = 198;
    private static final int TAB_W = 68;
    private static final int CONTENT_X = 82;
    private static final int CONTENT_W = 208;
    private static final int ROW_H = 22;
    private static final int VISIBLE_ROWS = 4;

    private static final int BG = 0xF00D1520;
    private static final int PANEL = 0xF0162230;
    private static final int HEADER = 0xFF0B1A2A;
    private static final int BORDER = 0xFF2A4A66;
    private static final int ACCENT = 0xFF39D5FF;
    private static final int ACCENT_SOFT = 0x4039D5FF;
    private static final int PURPLE = 0xFF9C7CFF;
    private static final int TEXT = 0xFFE6F1FF;
    private static final int MUTED = 0xFF8EA4B8;
    private static final int GREEN = 0xFF55E08A;
    private static final int AMBER = 0xFFFFC66D;

    private final TransportNodeMenu menu;
    private TransportNodeSnapshotPacket snapshot;
    private Page page = Page.OVERVIEW;
    private int scroll;
    private boolean snapshotRequested;
    private int refreshTicks;
    private EditBox filterInput;
    private EditBox itemRateInput;
    private EditBox fluidRateInput;
    private EditBox energyRateInput;

    public TransportNodeScreen(TransportNodeMenu menu, Inventory inventory, Component title) {
        super(title);
        this.menu = menu;
    }

    @Override
    protected void init() {
        if (!snapshotRequested) {
            snapshotRequested = true;
            ClientRateRequestSender.requestTransportSnapshot(menu.nodePos());
        }
        rebuild();
    }

    public void acceptSnapshot(TransportNodeSnapshotPacket packet) {
        if (!packet.nodePos().equals(menu.nodePos())) {
            return;
        }
        if (snapshot != null && sameContent(snapshot, packet)) {
            this.snapshot = packet;
            return;
        }
        this.snapshot = packet;
        this.rebuildWidgets();
    }

    private static boolean sameContent(TransportNodeSnapshotPacket a, TransportNodeSnapshotPacket b) {
        return a.linked() == b.linked()
                && a.editable() == b.editable()
                && a.radius() == b.radius()
                && a.fluidEnabled() == b.fluidEnabled()
                && a.energyEnabled() == b.energyEnabled()
                && a.itemRate() == b.itemRate()
                && a.fluidRate() == b.fluidRate()
                && a.energyRate() == b.energyRate()
                && a.visualEnabled() == b.visualEnabled()
                && a.visualAllowed() == b.visualAllowed()
                && java.util.Objects.equals(a.linkPos(), b.linkPos())
                && a.entries().equals(b.entries())
                && a.filter().equals(b.filter());
    }

    @Override
    public void tick() {
        super.tick();
        if (++refreshTicks >= 20) {
            refreshTicks = 0;
            ClientRateRequestSender.requestTransportSnapshot(menu.nodePos());
        }
    }

    private int left() {
        return (this.width - PANEL_W) / 2;
    }

    private int top() {
        return (this.height - PANEL_H) / 2;
    }

    private void rebuild() {
        this.clearWidgets();
        int left = left();
        int top = top();

        Page[] pages = Page.values();
        String[] labels = {"概览", "范围", "方块", "过滤", "通道", "速率"};
        for (int i = 0; i < pages.length; i++) {
            Page target = pages[i];
            int y = top + 44 + i * 22;
            this.addRenderableWidget(new NodeButton(left + 8, y, TAB_W, 19, labels[i], () -> {
                page = target;
                rebuild();
            }, page == target));
        }
        this.addRenderableWidget(new NodeButton(left + PANEL_W - 24, top + 8, 16, 16, "×",
                this::onClose, false));

        int cx = left + CONTENT_X;
        int cy = top + 46;

        switch (page) {
            case RANGE -> {
                this.addRenderableWidget(button("-", cx, cy + 58, 28, 20, () -> changeRadius(-1)));
                this.addRenderableWidget(button("+", cx + 34, cy + 58, 28, 20, () -> changeRadius(1)));
                this.addRenderableWidget(button(
                        "显示 " + (snapshot != null && snapshot.visualEnabled() ? "ON" : "OFF"),
                        cx + 72, cy + 58, CONTENT_W - 72, 20, () ->
                                ClientRateRequestSender.sendTransportAction(menu.nodePos(),
                                        TransportNodeActionPacket.TOGGLE_VISUAL, menu.nodePos(), 0)));
            }
            case BLOCKS -> {
                List<TransportNodeSnapshotPacket.Entry> entries = snapshot == null
                        ? List.of() : snapshot.entries();
                int maxScroll = Math.max(0, entries.size() - VISIBLE_ROWS);
                scroll = Math.max(0, Math.min(scroll, maxScroll));
                for (int i = 0; i < VISIBLE_ROWS; i++) {
                    int index = scroll + i;
                    if (index >= entries.size()) {
                        break;
                    }
                    TransportNodeSnapshotPacket.Entry entry = entries.get(index);
                    String state = stateOf(entry.state()).name();
                    String label = entry.name() + "  " + state;
                    int y = cy + 12 + i * ROW_H;
                    NodeButton stateButton = button(label, cx + 8, y, CONTENT_W - 48, 18, () ->
                            ClientRateRequestSender.sendTransportAction(menu.nodePos(),
                                    TransportNodeActionPacket.CYCLE_STATE, entry.pos(), 0));
                    stateButton.setTooltip(Tooltip.create(Component.literal(
                            entry.pos().getX() + ", " + entry.pos().getY() + ", " + entry.pos().getZ())));
                    this.addRenderableWidget(stateButton);
                    this.addRenderableWidget(button(entry.visible() ? "显" : "隐",
                            cx + CONTENT_W - 36, y, 36, 18, () ->
                                    ClientRateRequestSender.sendTransportAction(menu.nodePos(),
                                            TransportNodeActionPacket.TOGGLE_BLOCK_VISUAL, entry.pos(), 0)));
                }
            }
            case FILTER -> {
                String previous = filterInput == null ? "" : filterInput.getValue();
                filterInput = new EditBox(this.font, cx + 8, cy + 12, CONTENT_W - 62, 20,
                        Component.literal("minecraft:diamond"));
                filterInput.setMaxLength(128);
                filterInput.setBordered(false);
                filterInput.setValue(previous);
                this.addRenderableWidget(filterInput);
                this.addRenderableWidget(button("添加",
                        cx + CONTENT_W - 50, cy + 12, 50, 20, this::addFilter));

                List<String> filters = snapshot == null ? List.of() : snapshot.filter();
                for (int i = 0; i < filters.size() && i < 5; i++) {
                    String id = filters.get(i);
                    this.addRenderableWidget(button("× " + id,
                            cx + 8, cy + 40 + i * 18, CONTENT_W - 16, 16, () -> {
                                List<String> next = new java.util.ArrayList<>(snapshot.filter());
                                next.remove(id);
                                ClientRateRequestSender.sendTransportFilter(menu.nodePos(), next);
                            }));
                }
            }
            case CHANNELS -> {
                boolean fluid = snapshot != null && snapshot.fluidEnabled();
                boolean energy = snapshot != null && snapshot.energyEnabled();
                this.addRenderableWidget(button(
                        "FLUID  " + (fluid ? "ON" : "OFF"),
                        cx + 8, cy + 34, CONTENT_W - 16, 22, () ->
                                ClientRateRequestSender.sendTransportAction(menu.nodePos(),
                                        TransportNodeActionPacket.TOGGLE_FLUID, menu.nodePos(), 0)));
                this.addRenderableWidget(button(
                        "ENERGY " + (energy ? "ON" : "OFF"),
                        cx + 8, cy + 64, CONTENT_W - 16, 22, () ->
                                ClientRateRequestSender.sendTransportAction(menu.nodePos(),
                                        TransportNodeActionPacket.TOGGLE_ENERGY, menu.nodePos(), 0)));
            }
            case RATES -> {
                int item = snapshot == null ? 8 : snapshot.itemRate();
                int fluid = snapshot == null ? 1000 : snapshot.fluidRate();
                int energy = snapshot == null ? 1000 : snapshot.energyRate();
                itemRateInput = rateInput(cx + 50, cy + 14, item);
                fluidRateInput = rateInput(cx + 50, cy + 54, fluid);
                energyRateInput = rateInput(cx + 50, cy + 94, energy);
                this.addRenderableWidget(itemRateInput);
                this.addRenderableWidget(fluidRateInput);
                this.addRenderableWidget(energyRateInput);
                this.addRenderableWidget(button("设置", cx + 154, cy + 14, 46, 20, () ->
                        applyRate(TransportNodeActionPacket.SET_ITEM_RATE, itemRateInput)));
                this.addRenderableWidget(button("设置", cx + 154, cy + 54, 46, 20, () ->
                        applyRate(TransportNodeActionPacket.SET_FLUID_RATE, fluidRateInput)));
                this.addRenderableWidget(button("设置", cx + 154, cy + 94, 46, 20, () ->
                        applyRate(TransportNodeActionPacket.SET_ENERGY_RATE, energyRateInput)));
            }
            default -> {
            }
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
        List<String> next = new java.util.ArrayList<>(snapshot.filter());
        next.add(value);
        ClientRateRequestSender.sendTransportFilter(menu.nodePos(), next);
        filterInput.setValue("");
    }

    private void changeRadius(int delta) {
        if (snapshot == null || !snapshot.editable()) {
            return;
        }
        int value = Math.max(1, Math.min(16, snapshot.radius() + delta));
        ClientRateRequestSender.sendTransportAction(menu.nodePos(), TransportNodeActionPacket.SET_RADIUS,
                menu.nodePos(), value);
    }

    private EditBox rateInput(int x, int y, int value) {
        EditBox input = new EditBox(this.font, x, y, 100, 20, Component.literal("1"));
        input.setMaxLength(10);
        input.setBordered(false);
        input.setValue(String.valueOf(value));
        return input;
    }

    private void applyRate(int action, EditBox input) {
        if (snapshot == null || !snapshot.editable() || input == null) {
            return;
        }
        try {
            int value = Integer.parseInt(input.getValue().trim());
            ClientRateRequestSender.sendTransportAction(menu.nodePos(), action, menu.nodePos(), value);
        } catch (NumberFormatException ignored) {
            // Leave the previous value on the server.
        }
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);
        int left = left();
        int top = top();
        int cx = left + CONTENT_X;
        int cy = top + 46;

        graphics.fill(left, top, left + PANEL_W, top + PANEL_H, BG);
        graphics.fill(left + 1, top + 1, left + PANEL_W - 1, top + PANEL_H - 1, PANEL);
        graphics.fill(left, top, left + PANEL_W, top + 1, BORDER);
        graphics.fill(left, top + PANEL_H - 1, left + PANEL_W, top + PANEL_H, BORDER);
        graphics.fill(left, top, left + 1, top + PANEL_H, BORDER);
        graphics.fill(left + PANEL_W - 1, top, left + PANEL_W, top + PANEL_H, BORDER);

        graphics.fillGradient(left + 1, top + 1, left + PANEL_W - 1, top + 34,
                HEADER, 0xFF07111B);
        graphics.fill(left + 8, top + 34, left + PANEL_W - 8, top + 35, ACCENT_SOFT);
        graphics.fill(left + 8, top + 10, left + 12, top + 26, ACCENT);
        graphics.drawString(this.font, "运输节点", left + 18, top + 9, TEXT, false);
        graphics.drawString(this.font, "TRANSPORT NODE", left + 18, top + 21, MUTED, false);
        graphics.drawString(this.font, snapshot != null && snapshot.linked() ? "LINKED" : "STANDBY",
                left + PANEL_W - 82, top + 15, snapshot != null && snapshot.linked() ? GREEN : MUTED, false);

        graphics.fill(left + 79, top + 38, left + 80, top + PANEL_H - 1, BORDER);
        renderTabs(graphics, left, top);

        if (snapshot == null) {
            graphics.drawString(this.font, "正在同步节点数据…", cx + 8, cy + 8, MUTED, false);
        } else {
            switch (page) {
                case OVERVIEW -> renderOverview(graphics, cx, cy);
                case RANGE -> renderRange(graphics, cx, cy);
                case BLOCKS -> renderBlocks(graphics, cx, cy);
                case FILTER -> renderFilter(graphics, cx, cy);
                case CHANNELS -> renderChannels(graphics, cx, cy);
                case RATES -> renderRates(graphics, cx, cy);
            }
        }

        graphics.fill(left + 8, top + PANEL_H - 18, left + PANEL_W - 8, top + PANEL_H - 17, BORDER);
        graphics.drawString(this.font, "手持连接器可见配对光束",
                left + CONTENT_X + 8, top + PANEL_H - 13, MUTED, false);
        drawFrame(graphics, left, top);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    private void drawFrame(GuiGraphics graphics, int left, int top) {
        int right = left + PANEL_W;
        int bottom = top + PANEL_H;
        graphics.fill(left, top, right, top + 2, BORDER);
        graphics.fill(left, bottom - 2, right, bottom, BORDER);
        graphics.fill(left, top, left + 2, bottom, BORDER);
        graphics.fill(right - 2, top, right, bottom, BORDER);
        graphics.fill(left, top, left + 2, top + 14, ACCENT);
        graphics.fill(left, top, left + 14, top + 2, ACCENT);
        graphics.fill(right - 2, bottom - 14, right, bottom, PURPLE);
        graphics.fill(right - 14, bottom - 2, right, bottom, PURPLE);
    }

    private void renderTabs(GuiGraphics graphics, int left, int top) {
        int y = top + 44;
        int index = page.ordinal();
        graphics.fill(left + 6, y + index * 22 - 2, left + 6 + TAB_W + 4,
                y + index * 22 + 19, ACCENT_SOFT);
        graphics.fill(left + 6, y + index * 22 - 2, left + 8, y + index * 22 + 19, ACCENT);
    }

    private void renderOverview(GuiGraphics graphics, int cx, int cy) {
        boolean linked = snapshot.linked();
        graphics.fill(cx + 8, cy + 8, cx + CONTENT_W - 8, cy + 28, 0x30000000);
        graphics.fill(cx + 12, cy + 15, cx + 18, cy + 21, linked ? GREEN : MUTED);
        graphics.drawString(this.font, linked ? "已连接" : "未连接", cx + 24, cy + 14,
                linked ? GREEN : MUTED, false);
        graphics.drawString(this.font, linked ? "配对节点已建立" : "使用连接器配对节点",
                cx + 24, cy + 25, MUTED, false);

        int cardY = cy + 44;
        int cardW = (CONTENT_W - 24) / 3;
        card(graphics, cx + 8, cardY, cardW, 42, "范围", String.valueOf(snapshot.radius()), ACCENT);
        card(graphics, cx + 8 + cardW + 4, cardY, cardW, 42, "方块", String.valueOf(snapshot.entries().size()), PURPLE);
        int channels = 1 + (snapshot.fluidEnabled() ? 1 : 0) + (snapshot.energyEnabled() ? 1 : 0);
        card(graphics, cx + 8 + (cardW + 4) * 2, cardY, cardW, 42, "通道", String.valueOf(channels), AMBER);

        graphics.drawString(this.font, "ITEM 始终开启", cx + 8, cy + 96, MUTED, false);
        graphics.drawString(this.font, "FLUID " + (snapshot.fluidEnabled() ? "ON" : "OFF")
                + "   ENERGY " + (snapshot.energyEnabled() ? "ON" : "OFF"), cx + 8, cy + 110, TEXT, false);
    }

    private void card(GuiGraphics graphics, int x, int y, int w, int h,
                       String label, String value, int color) {
        graphics.fill(x, y, x + w, y + h, 0x40101C2A);
        graphics.fill(x, y, x + 2, y + h, color);
        graphics.drawString(this.font, label, x + 7, y + 7, MUTED, false);
        graphics.drawString(this.font, value, x + 7, y + 22, color, false);
    }

    private void renderRange(GuiGraphics graphics, int cx, int cy) {
        graphics.drawString(this.font, "扫描半径", cx + 8, cy + 8, MUTED, false);
        graphics.drawString(this.font, String.valueOf(snapshot.radius()), cx + 8, cy + 22, ACCENT, false);
        graphics.drawString(this.font, "立方体 · 仅已加载区块", cx + 8, cy + 40, MUTED, false);
        graphics.drawString(this.font, "显示开关同时控制范围框与方块框",
                cx + 8, cy + 92, MUTED, false);
        int max = snapshot.entries().size();
        graphics.drawString(this.font, "已连接 " + max + " 个方块", cx + 8, cy + 106, TEXT, false);
    }

    private void renderBlocks(GuiGraphics graphics, int cx, int cy) {
        List<TransportNodeSnapshotPacket.Entry> entries = snapshot.entries();
        graphics.drawString(this.font, "已连接方块", cx + 8, cy - 2, MUTED, false);
        if (entries.isEmpty()) {
            graphics.drawString(this.font, "没有已连接方块", cx + 8, cy + 16, MUTED, false);
        }
        if (entries.size() > 64) {
            graphics.drawString(this.font, "方块过多，仅显示部分", cx + 8, cy + 102, AMBER, false);
        }
        for (int i = 0; i < Math.min(VISIBLE_ROWS, entries.size() - scroll); i++) {
            TransportNodeSnapshotPacket.Entry entry = entries.get(scroll + i);
            int y = cy + 12 + i * ROW_H;
            graphics.fill(cx + 6, y, cx + 9, y + 18, stateColor(stateOf(entry.state())));
        }
        graphics.drawString(this.font, "左键状态 · 眼按钮显隐 · 滚轮翻页",
                cx + 8, cy + 118, MUTED, false);
    }

    private void renderFilter(GuiGraphics graphics, int cx, int cy) {
        graphics.drawString(this.font, "物品白名单", cx + 8, cy - 2, MUTED, false);
        graphics.fill(cx + 8, cy + 12, cx + CONTENT_W - 54, cy + 32, 0xFF0B1722);
        graphics.fill(cx + 8, cy + 32, cx + CONTENT_W - 54, cy + 33, BORDER);
        graphics.drawString(this.font, "空列表 = 全部允许 · 最多 9 个", cx + 8, cy + 74, MUTED, false);
    }

    private void renderChannels(GuiGraphics graphics, int cx, int cy) {
        graphics.drawString(this.font, "独立通道", cx + 8, cy - 2, MUTED, false);
        graphics.drawString(this.font, "FLUID 方块 " + snapshot.fluidCount(),
                cx + 8, cy + 16, 0xFF55AAFF, false);
        graphics.drawString(this.font, "ENERGY 方块 " + snapshot.energyCount(),
                cx + 8, cy + 26, 0xFFFFAA55, false);
        graphics.drawString(this.font, "ITEM 始终开启 · FLUID/ENERGY 需两端开启",
                cx + 8, cy + 92, MUTED, false);
        graphics.drawString(this.font, "首次启用会沿用当前方块输入/输出方向",
                cx + 8, cy + 106, MUTED, false);
    }

    private void renderRates(GuiGraphics graphics, int cx, int cy) {
        graphics.drawString(this.font, "每次搬运速率", cx + 8, cy - 2, MUTED, false);
        graphics.drawString(this.font, "ITEM", cx + 8, cy + 20, 0xFF55AAFF, false);
        graphics.drawString(this.font, "FLUID", cx + 8, cy + 60, 0xFF55AAFF, false);
        graphics.drawString(this.font, "ENERGY", cx + 8, cy + 100, 0xFFFFAA55, false);
        for (int y : new int[]{cy + 14, cy + 54, cy + 94}) {
            graphics.fill(cx + 50, y, cx + 150, y + 20, 0xFF0B1722);
            graphics.fill(cx + 50, y + 20, cx + 150, y + 21, BORDER);
        }
        graphics.drawString(this.font, "最高由配置决定（int 上限）", cx + 8, cy + 122, MUTED, false);
    }

    private static int stateColor(NodeState state) {
        return switch (state) {
            case INPUT -> 0xFF55AAFF;
            case OUTPUT -> 0xFFFFAA55;
            case MIXED -> 0xFFAA55FF;
            case NEUTRAL -> 0xFF8EA4B8;
        };
    }

    private static NodeState stateOf(byte value) {
        NodeState[] values = NodeState.values();
        return values[Math.max(0, Math.min(value, values.length - 1))];
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (page == Page.BLOCKS && snapshot != null) {
            scroll = Math.max(0, scroll - (int) Math.signum(scrollY));
            rebuild();
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public TransportNodeMenu getMenu() {
        return menu;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private NodeButton button(String text, int x, int y, int w, int h, Runnable action) {
        return new NodeButton(x, y, w, h, text, action, false);
    }

    private static final class NodeButton extends Button {

        private final boolean highlighted;

        private NodeButton(int x, int y, int w, int h, String text, Runnable action,
                           boolean highlighted) {
            super(x, y, w, h, Component.literal(text), b -> action.run(), DEFAULT_NARRATION);
            this.highlighted = highlighted;
        }

        @Override
        protected void renderContents(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            int x = getX();
            int y = getY();
            int w = getWidth();
            int h = getHeight();
            boolean hover = isHovered || isFocused();
            int fill = highlighted ? 0xFF17354B : hover ? 0xFF1C3042 : 0xFF122534;
            graphics.fill(x, y, x + w, y + h, fill);
            graphics.fill(x, y, x + w, y + 1, highlighted || hover ? ACCENT : BORDER);
            graphics.fill(x, y + h - 1, x + w, y + h, BORDER);
            graphics.fill(x, y, x + 1, y + h, highlighted ? ACCENT : BORDER);
            graphics.fill(x + w - 1, y, x + w, y + h, BORDER);
            if (highlighted) {
                graphics.fill(x, y, x + 3, y + h, ACCENT);
            }
            int color = active ? (highlighted || hover ? TEXT : 0xFFB8C9D9) : 0xFF607585;
            graphics.drawCenteredString(Minecraft.getInstance().font, getMessage(),
                    x + w / 2, y + (h - 8) / 2, color);
        }
    }
}
