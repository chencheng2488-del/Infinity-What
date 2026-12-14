package com.bandybus.infwhat.client.screen;

import com.bandybus.infwhat.menu.TransportNodeMenu;
import com.bandybus.infwhat.network.ModNetworking;
import com.bandybus.infwhat.network.TransportNodeActionPacket;
import com.bandybus.infwhat.network.TransportNodeSnapshotPacket;
import com.bandybus.infwhat.transport.NodeState;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiComponent;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.world.entity.player.Inventory;

import java.util.List;
import java.util.Objects;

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

    private static Component tr(String key, Object... args) {
        return new TranslatableComponent("gui.infwhat.transport." + key, args);
    }

    private static String onOff(boolean value) {
        return tr(value ? "on" : "off").getString();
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
        if (snapshot != null && sameContent(snapshot, packet)) {
            this.snapshot = packet;
            return;
        }
        this.snapshot = packet;
        rebuild();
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
                && Objects.equals(a.linkPos(), b.linkPos())
                && a.entries().equals(b.entries())
                && a.filter().equals(b.filter());
    }

    @Override
    public void tick() {
        super.tick();
        if (++refreshTicks >= 20) {
            refreshTicks = 0;
            ModNetworking.requestTransportSnapshot(menu.nodePos());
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
        String[] labels = {"overview", "range", "blocks", "filter", "channels", "rates"};
        for (int i = 0; i < pages.length; i++) {
            Page target = pages[i];
            int y = top + 44 + i * 22;
            this.addRenderableWidget(new NodeButton(left + 8, y, TAB_W, 19,
                    tr("tab." + labels[i]), () -> {
                page = target;
                rebuild();
            }, page == target));
        }
        this.addRenderableWidget(new NodeButton(left + PANEL_W - 24, top + 8, 16, 16,
                new TextComponent("×"), this::onClose, false));

        int cx = left + CONTENT_X;
        int cy = top + 46;

        switch (page) {
            case RANGE:
                this.addRenderableWidget(button("-", cx, cy + 58, 28, 20, () -> changeRadius(-1)));
                this.addRenderableWidget(button("+", cx + 34, cy + 58, 28, 20, () -> changeRadius(1)));
                this.addRenderableWidget(button(
                        tr("range.visual", onOff(snapshot != null && snapshot.visualEnabled())),
                        cx + 72, cy + 58, CONTENT_W - 72, 20, () ->
                                ModNetworking.sendTransportAction(menu.nodePos(),
                                        TransportNodeActionPacket.TOGGLE_VISUAL, menu.nodePos(), 0)));
                break;
            case BLOCKS: {
                List<TransportNodeSnapshotPacket.Entry> entries = snapshot == null
                        ? java.util.Collections.<TransportNodeSnapshotPacket.Entry>emptyList()
                        : snapshot.entries();
                int maxScroll = Math.max(0, entries.size() - VISIBLE_ROWS);
                scroll = Math.max(0, Math.min(scroll, maxScroll));
                for (int i = 0; i < VISIBLE_ROWS; i++) {
                    int index = scroll + i;
                    if (index >= entries.size()) {
                        break;
                    }
                    final TransportNodeSnapshotPacket.Entry entry = entries.get(index);
                    String state = stateOf(entry.state()).name();
                    int y = cy + 12 + i * ROW_H;
                    this.addRenderableWidget(new NodeButton(cx + 8, y, CONTENT_W - 48, 18,
                            new TextComponent(entry.name() + "  " + state), () ->
                            ModNetworking.sendTransportAction(menu.nodePos(),
                                    TransportNodeActionPacket.CYCLE_STATE, entry.pos(), 0), false));
                    this.addRenderableWidget(button(
                            tr(entry.visible() ? "blocks.shown" : "blocks.hidden"),
                            cx + CONTENT_W - 36, y, 36, 18, () ->
                                    ModNetworking.sendTransportAction(menu.nodePos(),
                                            TransportNodeActionPacket.TOGGLE_BLOCK_VISUAL,
                                            entry.pos(), 0)));
                }
                break;
            }
            case FILTER: {
                String previous = filterInput == null ? "" : filterInput.getValue();
                filterInput = new EditBox(this.font, cx + 8, cy + 12, CONTENT_W - 62, 20,
                        new TextComponent("minecraft:diamond"));
                filterInput.setMaxLength(128);
                filterInput.setBordered(false);
                filterInput.setTextColor(TEXT);
                filterInput.setValue(previous);
                this.addRenderableWidget(filterInput);
                this.addRenderableWidget(button(tr("filter.add"),
                        cx + CONTENT_W - 50, cy + 12, 50, 20, this::addFilter));

                List<String> filters = snapshot == null
                        ? java.util.Collections.<String>emptyList() : snapshot.filter();
                for (int i = 0; i < filters.size() && i < 5; i++) {
                    final String id = filters.get(i);
                    this.addRenderableWidget(button(new TextComponent("× " + id),
                            cx + 8, cy + 40 + i * 18, CONTENT_W - 16, 16, () -> {
                                List<String> next = new java.util.ArrayList<>(snapshot.filter());
                                next.remove(id);
                                ModNetworking.sendTransportFilter(menu.nodePos(), next);
                            }));
                }
                break;
            }
            case CHANNELS: {
                boolean fluid = snapshot != null && snapshot.fluidEnabled();
                boolean energy = snapshot != null && snapshot.energyEnabled();
                this.addRenderableWidget(button(tr("channels.fluid", onOff(fluid)),
                        cx + 8, cy + 34, CONTENT_W - 16, 22, () ->
                                ModNetworking.sendTransportAction(menu.nodePos(),
                                        TransportNodeActionPacket.TOGGLE_FLUID, menu.nodePos(), 0)));
                this.addRenderableWidget(button(tr("channels.energy", onOff(energy)),
                        cx + 8, cy + 64, CONTENT_W - 16, 22, () ->
                                ModNetworking.sendTransportAction(menu.nodePos(),
                                        TransportNodeActionPacket.TOGGLE_ENERGY, menu.nodePos(), 0)));
                break;
            }
            case RATES: {
                int item = snapshot == null ? 8 : snapshot.itemRate();
                int fluid = snapshot == null ? 1000 : snapshot.fluidRate();
                int energy = snapshot == null ? 1000 : snapshot.energyRate();
                itemRateInput = rateInput(cx + 50, cy + 14, item);
                fluidRateInput = rateInput(cx + 50, cy + 54, fluid);
                energyRateInput = rateInput(cx + 50, cy + 94, energy);
                this.addRenderableWidget(itemRateInput);
                this.addRenderableWidget(fluidRateInput);
                this.addRenderableWidget(energyRateInput);
                this.addRenderableWidget(button(tr("rates.set"), cx + 154, cy + 14, 46, 20, () ->
                        applyRate(TransportNodeActionPacket.SET_ITEM_RATE, itemRateInput)));
                this.addRenderableWidget(button(tr("rates.set"), cx + 154, cy + 54, 46, 20, () ->
                        applyRate(TransportNodeActionPacket.SET_FLUID_RATE, fluidRateInput)));
                this.addRenderableWidget(button(tr("rates.set"), cx + 154, cy + 94, 46, 20, () ->
                        applyRate(TransportNodeActionPacket.SET_ENERGY_RATE, energyRateInput)));
                break;
            }
            case OVERVIEW:
            default:
                break;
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

    private EditBox rateInput(int x, int y, int value) {
        EditBox input = new EditBox(this.font, x, y, 100, 20, tr("rates.input"));
        input.setMaxLength(10);
        input.setBordered(false);
        input.setTextColor(TEXT);
        input.setValue(String.valueOf(value));
        return input;
    }

    private void applyRate(int action, EditBox input) {
        if (snapshot == null || !snapshot.editable() || input == null) {
            return;
        }
        try {
            int value = Integer.parseInt(input.getValue().trim());
            ModNetworking.sendTransportAction(menu.nodePos(), action, menu.nodePos(), value);
        } catch (NumberFormatException ignored) {
            // Leave the previous value on the server.
        }
    }

    @Override
    public void render(PoseStack poseStack, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(poseStack);
        int left = left();
        int top = top();
        int cx = left + CONTENT_X;
        int cy = top + 46;

        GuiComponent.fill(poseStack, left, top, left + PANEL_W, top + PANEL_H, BG);
        GuiComponent.fill(poseStack, left + 1, top + 1, left + PANEL_W - 1, top + PANEL_H - 1, PANEL);
        GuiComponent.fill(poseStack, left, top, left + PANEL_W, top + 1, BORDER);
        GuiComponent.fill(poseStack, left, top + PANEL_H - 1, left + PANEL_W, top + PANEL_H, BORDER);
        GuiComponent.fill(poseStack, left, top, left + 1, top + PANEL_H, BORDER);
        GuiComponent.fill(poseStack, left + PANEL_W - 1, top, left + PANEL_W, top + PANEL_H, BORDER);

        drawHeaderGradient(poseStack, left + 1, top + 1, left + PANEL_W - 1, top + 34,
                HEADER, 0xFF07111B);
        GuiComponent.fill(poseStack, left + 8, top + 34, left + PANEL_W - 8, top + 35, ACCENT_SOFT);
        GuiComponent.fill(poseStack, left + 8, top + 10, left + 12, top + 26, ACCENT);
        GuiComponent.drawString(poseStack, this.font, tr("title"), left + 18, top + 9, TEXT);
        GuiComponent.drawString(poseStack, this.font, tr("subtitle"), left + 18, top + 21, MUTED);
        boolean linked = snapshot != null && snapshot.linked();
        GuiComponent.drawString(poseStack, this.font, tr(linked ? "linked" : "standby"),
                left + PANEL_W - 82, top + 15, linked ? GREEN : MUTED);

        GuiComponent.fill(poseStack, left + 79, top + 38, left + 80, top + PANEL_H - 1, BORDER);
        renderTabs(poseStack, left, top);

        if (snapshot == null) {
            GuiComponent.drawString(poseStack, this.font, tr("syncing"), cx + 8, cy + 8, MUTED);
        } else {
            switch (page) {
                case OVERVIEW:
                    renderOverview(poseStack, cx, cy);
                    break;
                case RANGE:
                    renderRange(poseStack, cx, cy);
                    break;
                case BLOCKS:
                    renderBlocks(poseStack, cx, cy);
                    break;
                case FILTER:
                    renderFilter(poseStack, cx, cy);
                    break;
                case CHANNELS:
                    renderChannels(poseStack, cx, cy);
                    break;
                case RATES:
                    renderRates(poseStack, cx, cy);
                    break;
                default:
                    break;
            }
        }

        GuiComponent.fill(poseStack, left + 8, top + PANEL_H - 18, left + PANEL_W - 8,
                top + PANEL_H - 17, BORDER);
        GuiComponent.drawString(poseStack, this.font, tr("footer"),
                left + CONTENT_X + 8, top + PANEL_H - 13, MUTED);
        drawFrame(poseStack, left, top);
        super.render(poseStack, mouseX, mouseY, partialTick);

        // Hovered block coordinate tooltip (1.18.2 has no Tooltip widget helper).
        if (page == Page.BLOCKS && snapshot != null) {
            List<TransportNodeSnapshotPacket.Entry> entries = snapshot.entries();
            int row = (mouseY - (cy + 12)) / ROW_H;
            if (mouseY >= cy + 12 && row >= 0 && row < VISIBLE_ROWS) {
                int index = scroll + row;
                if (index < entries.size() && mouseX >= cx + 8 && mouseX <= cx + CONTENT_W - 40) {
                    TransportNodeSnapshotPacket.Entry entry = entries.get(index);
                    this.renderTooltip(poseStack, tr("tooltip.pos", entry.pos().getX(),
                            entry.pos().getY(), entry.pos().getZ()), mouseX, mouseY);
                }
            }
        }
    }

    /** Header gradient without the protected GuiComponent#fillGradient helper. */
    private static void drawHeaderGradient(PoseStack poseStack, int x1, int y1, int x2, int y2,
                                     int colorTop, int colorBottom) {
        int height = Math.max(1, y2 - y1);
        for (int i = 0; i < height; i++) {
            float t = i / (float) Math.max(1, height - 1);
            int a = (int) (((colorTop >>> 24) & 0xFF) + (((colorBottom >>> 24) & 0xFF)
                    - ((colorTop >>> 24) & 0xFF)) * t);
            int r = (int) (((colorTop >>> 16) & 0xFF) + (((colorBottom >>> 16) & 0xFF)
                    - ((colorTop >>> 16) & 0xFF)) * t);
            int g = (int) (((colorTop >>> 8) & 0xFF) + (((colorBottom >>> 8) & 0xFF)
                    - ((colorTop >>> 8) & 0xFF)) * t);
            int b = (int) ((colorTop & 0xFF) + ((colorBottom & 0xFF) - (colorTop & 0xFF)) * t);
            GuiComponent.fill(poseStack, x1, y1 + i, x2, y1 + i + 1,
                    (a << 24) | (r << 16) | (g << 8) | b);
        }
    }

    private void drawFrame(PoseStack poseStack, int left, int top) {
        int right = left + PANEL_W;
        int bottom = top + PANEL_H;
        GuiComponent.fill(poseStack, left, top, right, top + 2, BORDER);
        GuiComponent.fill(poseStack, left, bottom - 2, right, bottom, BORDER);
        GuiComponent.fill(poseStack, left, top, left + 2, bottom, BORDER);
        GuiComponent.fill(poseStack, right - 2, top, right, bottom, BORDER);
        GuiComponent.fill(poseStack, left, top, left + 2, top + 14, ACCENT);
        GuiComponent.fill(poseStack, left, top, left + 14, top + 2, ACCENT);
        GuiComponent.fill(poseStack, right - 2, bottom - 14, right, bottom, PURPLE);
        GuiComponent.fill(poseStack, right - 14, bottom - 2, right, bottom, PURPLE);
    }

    private void renderTabs(PoseStack poseStack, int left, int top) {
        int y = top + 44;
        int index = page.ordinal();
        GuiComponent.fill(poseStack, left + 6, y + index * 22 - 2, left + 6 + TAB_W + 4,
                y + index * 22 + 19, ACCENT_SOFT);
        GuiComponent.fill(poseStack, left + 6, y + index * 22 - 2, left + 8,
                y + index * 22 + 19, ACCENT);
    }

    private void renderOverview(PoseStack poseStack, int cx, int cy) {
        boolean linked = snapshot.linked();
        GuiComponent.fill(poseStack, cx + 8, cy + 8, cx + CONTENT_W - 8, cy + 28, 0x30000000);
        GuiComponent.fill(poseStack, cx + 12, cy + 15, cx + 18, cy + 21, linked ? GREEN : MUTED);
        GuiComponent.drawString(poseStack, this.font,
                tr(linked ? "overview.linked" : "overview.unlinked"),
                cx + 24, cy + 14, linked ? GREEN : MUTED);
        GuiComponent.drawString(poseStack, this.font,
                tr(linked ? "overview.linked_hint" : "overview.unlinked_hint"),
                cx + 24, cy + 25, MUTED);

        int cardY = cy + 44;
        int cardW = (CONTENT_W - 24) / 3;
        card(poseStack, cx + 8, cardY, cardW, 42, tr("card.range"),
                String.valueOf(snapshot.radius()), ACCENT);
        card(poseStack, cx + 8 + cardW + 4, cardY, cardW, 42, tr("card.blocks"),
                String.valueOf(snapshot.entries().size()), PURPLE);
        int channels = 1 + (snapshot.fluidEnabled() ? 1 : 0) + (snapshot.energyEnabled() ? 1 : 0);
        card(poseStack, cx + 8 + (cardW + 4) * 2, cardY, cardW, 42, tr("card.channels"),
                String.valueOf(channels), AMBER);

        GuiComponent.drawString(poseStack, this.font, tr("item_always_on"), cx + 8, cy + 96, MUTED);
        GuiComponent.drawString(poseStack, this.font,
                tr("overview.channels", onOff(snapshot.fluidEnabled()), onOff(snapshot.energyEnabled())),
                cx + 8, cy + 110, TEXT);
    }

    private void card(PoseStack poseStack, int x, int y, int w, int h,
                      Component label, String value, int color) {
        GuiComponent.fill(poseStack, x, y, x + w, y + h, 0x40101C2A);
        GuiComponent.fill(poseStack, x, y, x + 2, y + h, color);
        GuiComponent.drawString(poseStack, this.font, label, x + 7, y + 7, MUTED);
        GuiComponent.drawString(poseStack, this.font, value, x + 7, y + 22, color);
    }

    private void renderRange(PoseStack poseStack, int cx, int cy) {
        GuiComponent.drawString(poseStack, this.font, tr("range.title"), cx + 8, cy + 8, MUTED);
        GuiComponent.drawString(poseStack, this.font, String.valueOf(snapshot.radius()),
                cx + 8, cy + 22, ACCENT);
        GuiComponent.drawString(poseStack, this.font, tr("range.hint1"), cx + 8, cy + 40, MUTED);
        GuiComponent.drawString(poseStack, this.font, tr("range.hint2"), cx + 8, cy + 92, MUTED);
        GuiComponent.drawString(poseStack, this.font,
                tr("range.connected", snapshot.entries().size()), cx + 8, cy + 106, TEXT);
    }

    private void renderBlocks(PoseStack poseStack, int cx, int cy) {
        List<TransportNodeSnapshotPacket.Entry> entries = snapshot.entries();
        GuiComponent.drawString(poseStack, this.font, tr("blocks.title"), cx + 8, cy - 2, MUTED);
        if (entries.isEmpty()) {
            GuiComponent.drawString(poseStack, this.font, tr("blocks.empty"), cx + 8, cy + 16, MUTED);
        }
        if (entries.size() > 64) {
            GuiComponent.drawString(poseStack, this.font, tr("blocks.too_many"),
                    cx + 8, cy + 102, AMBER);
        }
        for (int i = 0; i < Math.min(VISIBLE_ROWS, entries.size() - scroll); i++) {
            TransportNodeSnapshotPacket.Entry entry = entries.get(scroll + i);
            int y = cy + 12 + i * ROW_H;
            GuiComponent.fill(poseStack, cx + 6, y, cx + 9, y + 18,
                    stateColor(stateOf(entry.state())));
        }
        GuiComponent.drawString(poseStack, this.font, tr("blocks.hint"), cx + 8, cy + 118, MUTED);
    }

    private void renderFilter(PoseStack poseStack, int cx, int cy) {
        GuiComponent.drawString(poseStack, this.font, tr("filter.title"), cx + 8, cy - 2, MUTED);
        GuiComponent.fill(poseStack, cx + 8, cy + 12, cx + CONTENT_W - 54, cy + 32, 0xFF0B1722);
        GuiComponent.fill(poseStack, cx + 8, cy + 32, cx + CONTENT_W - 54, cy + 33, BORDER);
        GuiComponent.drawString(poseStack, this.font, tr("filter.hint"), cx + 8, cy + 74, MUTED);
    }

    private void renderChannels(PoseStack poseStack, int cx, int cy) {
        GuiComponent.drawString(poseStack, this.font, tr("channels.title"), cx + 8, cy - 2, MUTED);
        GuiComponent.drawString(poseStack, this.font,
                tr("channels.fluid_count", snapshot.fluidCount()),
                cx + 8, cy + 16, 0xFF55AAFF);
        GuiComponent.drawString(poseStack, this.font,
                tr("channels.energy_count", snapshot.energyCount()),
                cx + 8, cy + 26, 0xFFFFAA55);
        GuiComponent.drawString(poseStack, this.font, tr("channels.hint1"),
                cx + 8, cy + 92, MUTED);
        GuiComponent.drawString(poseStack, this.font, tr("channels.hint2"),
                cx + 8, cy + 106, MUTED);
    }

    private void renderRates(PoseStack poseStack, int cx, int cy) {
        GuiComponent.drawString(poseStack, this.font, tr("rates.title"), cx + 8, cy - 2, MUTED);
        GuiComponent.drawString(poseStack, this.font, tr("rates.item"), cx + 8, cy + 20, 0xFF55AAFF);
        GuiComponent.drawString(poseStack, this.font, tr("rates.fluid"), cx + 8, cy + 60, 0xFF55AAFF);
        GuiComponent.drawString(poseStack, this.font, tr("rates.energy"), cx + 8, cy + 100, 0xFFFFAA55);
        for (int y : new int[]{cy + 14, cy + 54, cy + 94}) {
            GuiComponent.fill(poseStack, cx + 50, y, cx + 150, y + 20, 0xFF0B1722);
            GuiComponent.fill(poseStack, cx + 50, y + 20, cx + 150, y + 21, BORDER);
        }
        GuiComponent.drawString(poseStack, this.font, tr("rates.hint"), cx + 8, cy + 122, MUTED);
    }

    private static int stateColor(NodeState state) {
        switch (state) {
            case INPUT:
                return 0xFF55AAFF;
            case OUTPUT:
                return 0xFFFFAA55;
            case MIXED:
                return 0xFFAA55FF;
            case NEUTRAL:
            default:
                return 0xFF8EA4B8;
        }
    }

    private static NodeState stateOf(byte value) {
        NodeState[] values = NodeState.values();
        return values[Math.max(0, Math.min(value, values.length - 1))];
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
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public TransportNodeMenu getMenu() {
        return menu;
    }

    private NodeButton button(String text, int x, int y, int w, int h, Runnable action) {
        return new NodeButton(x, y, w, h, new TextComponent(text), action, false);
    }

    private NodeButton button(Component text, int x, int y, int w, int h, Runnable action) {
        return new NodeButton(x, y, w, h, text, action, false);
    }

    private static final class NodeButton extends Button {

        private final boolean highlighted;

        private NodeButton(int x, int y, int w, int h, Component text, Runnable action,
                           boolean highlighted) {
            super(x, y, w, h, text, button -> action.run());
            this.highlighted = highlighted;
        }

        @Override
        public void renderButton(PoseStack poseStack, int mouseX, int mouseY, float partialTick) {
            int x = this.x;
            int y = this.y;
            int w = this.width;
            int h = this.height;
            boolean hover = this.isHovered || this.isFocused();
            int fill = highlighted ? 0xFF17354B : hover ? 0xFF1C3042 : 0xFF122534;
            GuiComponent.fill(poseStack, x, y, x + w, y + h, fill);
            GuiComponent.fill(poseStack, x, y, x + w, y + 1, highlighted || hover ? ACCENT : BORDER);
            GuiComponent.fill(poseStack, x, y + h - 1, x + w, y + h, BORDER);
            GuiComponent.fill(poseStack, x, y, x + 1, y + h, highlighted ? ACCENT : BORDER);
            GuiComponent.fill(poseStack, x + w - 1, y, x + w, y + h, BORDER);
            if (highlighted) {
                GuiComponent.fill(poseStack, x, y, x + 3, y + h, ACCENT);
            }
            int color = active ? (highlighted || hover ? TEXT : 0xFFB8C9D9) : 0xFF607585;
            GuiComponent.drawCenteredString(poseStack, Minecraft.getInstance().font, getMessage(),
                    x + w / 2, y + (h - 8) / 2, color);
        }
    }
}
