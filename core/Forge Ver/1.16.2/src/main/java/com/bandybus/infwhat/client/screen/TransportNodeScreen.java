package com.bandybus.infwhat.client.screen;

import com.bandybus.infwhat.menu.TransportNodeMenu;
import com.bandybus.infwhat.network.ModNetworking;
import com.bandybus.infwhat.network.TransportNodeActionPacket;
import com.bandybus.infwhat.network.TransportNodeSnapshotPacket;
import com.bandybus.infwhat.transport.NodeState;
import com.mojang.blaze3d.matrix.MatrixStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.AbstractGui;
import net.minecraft.client.gui.IHasContainer;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.gui.widget.button.Button;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.util.text.TranslationTextComponent;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Transport Node control panel.
 *
 * <p>The screen is a dark instrument panel with a left tab rail. It only renders the last
 * server snapshot; every action goes through a packet.</p>
 */
public class TransportNodeScreen extends Screen implements IHasContainer<TransportNodeMenu> {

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
    private TextFieldWidget filterInput;
    private TextFieldWidget itemRateInput;
    private TextFieldWidget fluidRateInput;
    private TextFieldWidget energyRateInput;

    public TransportNodeScreen(TransportNodeMenu menu, PlayerInventory inventory, ITextComponent title) {
        super(title);
        this.menu = menu;
    }

    private static ITextComponent tr(String key, Object... args) {
        return new TranslationTextComponent("gui.infwhat.transport." + key, args);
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
        this.buttons.clear();
        this.children.clear();
        int left = left();
        int top = top();

        Page[] pages = Page.values();
        String[] labels = {"overview", "range", "blocks", "filter", "channels", "rates"};
        for (int i = 0; i < pages.length; i++) {
            Page target = pages[i];
            int y = top + 44 + i * 22;
            this.addButton(new NodeButton(left + 8, y, TAB_W, 19, tr("tab." + labels[i]), () -> {
                page = target;
                rebuild();
            }, page == target));
        }
        this.addButton(new NodeButton(left + PANEL_W - 24, top + 8, 16, 16,
                new StringTextComponent("×"), this::onClose, false));

        int cx = left + CONTENT_X;
        int cy = top + 46;

        switch (page) {
            case RANGE:
                this.addButton(button("-", cx, cy + 58, 28, 20, () -> changeRadius(-1)));
                this.addButton(button("+", cx + 34, cy + 58, 28, 20, () -> changeRadius(1)));
                this.addButton(button(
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
                    final String tooltip = tr("tooltip.pos", entry.pos().getX(),
                            entry.pos().getY(), entry.pos().getZ()).getString();
                    int y = cy + 12 + i * ROW_H;
                    NodeButton stateButton = new NodeButton(cx + 8, y, CONTENT_W - 48, 18,
                            new StringTextComponent(entry.name() + "  " + state), () ->
                            ModNetworking.sendTransportAction(menu.nodePos(),
                                    TransportNodeActionPacket.CYCLE_STATE, entry.pos(), 0), false,
                            (button, matrixStack, mouseX, mouseY) ->
                                    renderTooltip(matrixStack, new StringTextComponent(tooltip),
                                            mouseX, mouseY));
                    this.addButton(stateButton);
                    this.addButton(button(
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
                filterInput = new TextFieldWidget(this.font, cx + 8, cy + 12, CONTENT_W - 62, 20,
                        new StringTextComponent("minecraft:diamond"));
                filterInput.setMaxLength(128);
                filterInput.setBordered(false);
                filterInput.setTextColor(TEXT);
                filterInput.setValue(previous);
                this.addWidget(filterInput);
        this.buttons.add(filterInput);
                this.addButton(button(tr("filter.add"),
                        cx + CONTENT_W - 50, cy + 12, 50, 20, this::addFilter));

                List<String> filters = snapshot == null
                        ? java.util.Collections.<String>emptyList() : snapshot.filter();
                for (int i = 0; i < filters.size() && i < 5; i++) {
                    final String id = filters.get(i);
                    this.addButton(button(new StringTextComponent("× " + id),
                            cx + 8, cy + 40 + i * 18, CONTENT_W - 16, 16, () -> {
                                List<String> next = new ArrayList<>(snapshot.filter());
                                next.remove(id);
                                ModNetworking.sendTransportFilter(menu.nodePos(), next);
                            }));
                }
                break;
            }
            case CHANNELS: {
                boolean fluid = snapshot != null && snapshot.fluidEnabled();
                boolean energy = snapshot != null && snapshot.energyEnabled();
                this.addButton(button(tr("channels.fluid", onOff(fluid)),
                        cx + 8, cy + 34, CONTENT_W - 16, 22, () ->
                                ModNetworking.sendTransportAction(menu.nodePos(),
                                        TransportNodeActionPacket.TOGGLE_FLUID, menu.nodePos(), 0)));
                this.addButton(button(tr("channels.energy", onOff(energy)),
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
                this.addWidget(itemRateInput);
                this.addWidget(fluidRateInput);
                this.addWidget(energyRateInput);
                this.addButton(button(tr("rates.set"), cx + 154, cy + 14, 46, 20, () ->
                        applyRate(TransportNodeActionPacket.SET_ITEM_RATE, itemRateInput)));
                this.addButton(button(tr("rates.set"), cx + 154, cy + 54, 46, 20, () ->
                        applyRate(TransportNodeActionPacket.SET_FLUID_RATE, fluidRateInput)));
                this.addButton(button(tr("rates.set"), cx + 154, cy + 94, 46, 20, () ->
                        applyRate(TransportNodeActionPacket.SET_ENERGY_RATE, energyRateInput)));
                break;
            }
            case OVERVIEW:
            default:
                break;
        }
    }

    private static String onOff(boolean value) {
        return tr(value ? "on" : "off").getString();
    }

    private void addFilter() {
        if (snapshot == null || !snapshot.editable() || filterInput == null) {
            return;
        }
        String value = filterInput.getValue().trim();
        if (value.isEmpty() || snapshot.filter().size() >= 9 || snapshot.filter().contains(value)) {
            return;
        }
        List<String> next = new ArrayList<>(snapshot.filter());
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

    private TextFieldWidget rateInput(int x, int y, int value) {
        TextFieldWidget input = new TextFieldWidget(this.font, x, y, 100, 20,
                tr("rates.input"));
        input.setMaxLength(10);
        input.setBordered(false);
        input.setTextColor(0x00FFFFFF);
        input.setValue(String.valueOf(value));
        return input;
    }

    private void applyRate(int action, TextFieldWidget input) {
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
    public void render(MatrixStack matrixStack, int mouseX, int mouseY, float partialTicks) {
        this.renderBackground(matrixStack);
        int left = left();
        int top = top();
        int cx = left + CONTENT_X;
        int cy = top + 46;

        AbstractGui.fill(matrixStack, left, top, left + PANEL_W, top + PANEL_H, BG);
        AbstractGui.fill(matrixStack, left + 1, top + 1, left + PANEL_W - 1, top + PANEL_H - 1, PANEL);
        AbstractGui.fill(matrixStack, left, top, left + PANEL_W, top + 1, BORDER);
        AbstractGui.fill(matrixStack, left, top + PANEL_H - 1, left + PANEL_W, top + PANEL_H, BORDER);
        AbstractGui.fill(matrixStack, left, top, left + 1, top + PANEL_H, BORDER);
        AbstractGui.fill(matrixStack, left + PANEL_W - 1, top, left + PANEL_W, top + PANEL_H, BORDER);

        this.fillGradient(matrixStack, left + 1, top + 1, left + PANEL_W - 1, top + 34,
                HEADER, 0xFF07111B);
        AbstractGui.fill(matrixStack, left + 8, top + 34, left + PANEL_W - 8, top + 35, ACCENT_SOFT);
        AbstractGui.fill(matrixStack, left + 8, top + 10, left + 12, top + 26, ACCENT);
        AbstractGui.drawString(matrixStack, this.font, tr("title"), left + 18, top + 9, TEXT);
        AbstractGui.drawString(matrixStack, this.font, tr("subtitle"), left + 18, top + 21, MUTED);
        boolean linked = snapshot != null && snapshot.linked();
        AbstractGui.drawString(matrixStack, this.font, tr(linked ? "linked" : "standby"),
                left + PANEL_W - 82, top + 15, linked ? GREEN : MUTED);

        AbstractGui.fill(matrixStack, left + 79, top + 38, left + 80, top + PANEL_H - 1, BORDER);
        renderTabs(matrixStack, left, top);

        if (snapshot == null) {
            AbstractGui.drawString(matrixStack, this.font, tr("syncing"), cx + 8, cy + 8, MUTED);
        } else {
            switch (page) {
                case OVERVIEW:
                    renderOverview(matrixStack, cx, cy);
                    break;
                case RANGE:
                    renderRange(matrixStack, cx, cy);
                    break;
                case BLOCKS:
                    renderBlocks(matrixStack, cx, cy);
                    break;
                case FILTER:
                    renderFilter(matrixStack, cx, cy);
                    break;
                case CHANNELS:
                    renderChannels(matrixStack, cx, cy);
                    break;
                case RATES:
                    renderRates(matrixStack, cx, cy);
                    break;
                default:
                    break;
            }
        }

        AbstractGui.fill(matrixStack, left + 8, top + PANEL_H - 18, left + PANEL_W - 8,
                top + PANEL_H - 17, BORDER);
        AbstractGui.drawString(matrixStack, this.font, tr("footer"),
                left + CONTENT_X + 8, top + PANEL_H - 13, MUTED);
        drawFrame(matrixStack, left, top);
        super.render(matrixStack, mouseX, mouseY, partialTicks);
        if (page == Page.RATES) {
            renderRateValues(matrixStack);
        }
    }

    private void drawFrame(MatrixStack matrixStack, int left, int top) {
        int right = left + PANEL_W;
        int bottom = top + PANEL_H;
        AbstractGui.fill(matrixStack, left, top, right, top + 2, BORDER);
        AbstractGui.fill(matrixStack, left, bottom - 2, right, bottom, BORDER);
        AbstractGui.fill(matrixStack, left, top, left + 2, bottom, BORDER);
        AbstractGui.fill(matrixStack, right - 2, top, right, bottom, BORDER);
        AbstractGui.fill(matrixStack, left, top, left + 2, top + 14, ACCENT);
        AbstractGui.fill(matrixStack, left, top, left + 14, top + 2, ACCENT);
        AbstractGui.fill(matrixStack, right - 2, bottom - 14, right, bottom, PURPLE);
        AbstractGui.fill(matrixStack, right - 14, bottom - 2, right, bottom, PURPLE);
    }

    private void renderTabs(MatrixStack matrixStack, int left, int top) {
        int y = top + 44;
        int index = page.ordinal();
        AbstractGui.fill(matrixStack, left + 6, y + index * 22 - 2, left + 6 + TAB_W + 4,
                y + index * 22 + 19, ACCENT_SOFT);
        AbstractGui.fill(matrixStack, left + 6, y + index * 22 - 2, left + 8, y + index * 22 + 19, ACCENT);
    }

    private void renderOverview(MatrixStack matrixStack, int cx, int cy) {
        boolean linked = snapshot.linked();
        AbstractGui.fill(matrixStack, cx + 8, cy + 8, cx + CONTENT_W - 8, cy + 28, 0x30000000);
        AbstractGui.fill(matrixStack, cx + 12, cy + 15, cx + 18, cy + 21, linked ? GREEN : MUTED);
        AbstractGui.drawString(matrixStack, this.font, tr(linked ? "overview.linked" : "overview.unlinked"),
                cx + 24, cy + 14, linked ? GREEN : MUTED);
        AbstractGui.drawString(matrixStack, this.font,
                tr(linked ? "overview.linked_hint" : "overview.unlinked_hint"),
                cx + 24, cy + 25, MUTED);

        int cardY = cy + 44;
        int cardW = (CONTENT_W - 24) / 3;
        card(matrixStack, cx + 8, cardY, cardW, 42, tr("card.range"),
                String.valueOf(snapshot.radius()), ACCENT);
        card(matrixStack, cx + 8 + cardW + 4, cardY, cardW, 42, tr("card.blocks"),
                String.valueOf(snapshot.entries().size()), PURPLE);
        int channels = 1 + (snapshot.fluidEnabled() ? 1 : 0) + (snapshot.energyEnabled() ? 1 : 0);
        card(matrixStack, cx + 8 + (cardW + 4) * 2, cardY, cardW, 42, tr("card.channels"),
                String.valueOf(channels), AMBER);

        AbstractGui.drawString(matrixStack, this.font, tr("item_always_on"), cx + 8, cy + 96, MUTED);
        AbstractGui.drawString(matrixStack, this.font,
                tr("overview.channels", onOff(snapshot.fluidEnabled()), onOff(snapshot.energyEnabled())),
                cx + 8, cy + 110, TEXT);
    }

    private void card(MatrixStack matrixStack, int x, int y, int w, int h,
                      ITextComponent label, String value, int color) {
        AbstractGui.fill(matrixStack, x, y, x + w, y + h, 0x40101C2A);
        AbstractGui.fill(matrixStack, x, y, x + 2, y + h, color);
        AbstractGui.drawString(matrixStack, this.font, label, x + 7, y + 7, MUTED);
        AbstractGui.drawString(matrixStack, this.font, value, x + 7, y + 22, color);
    }

    private void renderRange(MatrixStack matrixStack, int cx, int cy) {
        AbstractGui.drawString(matrixStack, this.font, tr("range.title"), cx + 8, cy + 8, MUTED);
        AbstractGui.drawString(matrixStack, this.font, String.valueOf(snapshot.radius()),
                cx + 8, cy + 22, ACCENT);
        AbstractGui.drawString(matrixStack, this.font, tr("range.hint1"), cx + 8, cy + 40, MUTED);
        AbstractGui.drawString(matrixStack, this.font, tr("range.hint2"), cx + 8, cy + 92, MUTED);
        AbstractGui.drawString(matrixStack, this.font,
                tr("range.connected", snapshot.entries().size()), cx + 8, cy + 106, TEXT);
    }

    private void renderBlocks(MatrixStack matrixStack, int cx, int cy) {
        List<TransportNodeSnapshotPacket.Entry> entries = snapshot.entries();
        AbstractGui.drawString(matrixStack, this.font, tr("blocks.title"), cx + 8, cy - 2, MUTED);
        if (entries.isEmpty()) {
            AbstractGui.drawString(matrixStack, this.font, tr("blocks.empty"), cx + 8, cy + 16, MUTED);
        }
        if (entries.size() > 64) {
            AbstractGui.drawString(matrixStack, this.font, tr("blocks.too_many"),
                    cx + 8, cy + 102, AMBER);
        }
        for (int i = 0; i < Math.min(VISIBLE_ROWS, entries.size() - scroll); i++) {
            TransportNodeSnapshotPacket.Entry entry = entries.get(scroll + i);
            int y = cy + 12 + i * ROW_H;
            AbstractGui.fill(matrixStack, cx + 6, y, cx + 9, y + 18, stateColor(stateOf(entry.state())));
        }
        AbstractGui.drawString(matrixStack, this.font, tr("blocks.hint"), cx + 8, cy + 118, MUTED);
    }

    private void renderFilter(MatrixStack matrixStack, int cx, int cy) {
        AbstractGui.drawString(matrixStack, this.font, tr("filter.title"), cx + 8, cy - 2, MUTED);
        AbstractGui.fill(matrixStack, cx + 8, cy + 12, cx + CONTENT_W - 54, cy + 32, 0xFF0B1722);
        AbstractGui.fill(matrixStack, cx + 8, cy + 32, cx + CONTENT_W - 54, cy + 33, BORDER);
        AbstractGui.drawString(matrixStack, this.font, tr("filter.hint"), cx + 8, cy + 74, MUTED);
    }

    private void renderChannels(MatrixStack matrixStack, int cx, int cy) {
        AbstractGui.drawString(matrixStack, this.font, tr("channels.title"), cx + 8, cy - 2, MUTED);
        AbstractGui.drawString(matrixStack, this.font,
                tr("channels.fluid_count", snapshot.fluidCount()),
                cx + 8, cy + 16, 0xFF55AAFF);
        AbstractGui.drawString(matrixStack, this.font,
                tr("channels.energy_count", snapshot.energyCount()),
                cx + 8, cy + 26, 0xFFFFAA55);
        AbstractGui.drawString(matrixStack, this.font, tr("channels.hint1"),
                cx + 8, cy + 92, MUTED);
        AbstractGui.drawString(matrixStack, this.font, tr("channels.hint2"),
                cx + 8, cy + 106, MUTED);
    }

    private void renderRates(MatrixStack matrixStack, int cx, int cy) {
        AbstractGui.drawString(matrixStack, this.font, tr("rates.title"), cx + 8, cy - 2, MUTED);
        AbstractGui.drawString(matrixStack, this.font, tr("rates.item"), cx + 8, cy + 20, 0xFF55AAFF);
        AbstractGui.drawString(matrixStack, this.font, tr("rates.fluid"), cx + 8, cy + 60, 0xFF55AAFF);
        AbstractGui.drawString(matrixStack, this.font, tr("rates.energy"), cx + 8, cy + 100, 0xFFFFAA55);
        for (int y : new int[]{cy + 14, cy + 54, cy + 94}) {
            AbstractGui.fill(matrixStack, cx + 50, y, cx + 150, y + 20, 0xFF0B1722);
            AbstractGui.fill(matrixStack, cx + 50, y + 20, cx + 150, y + 21, BORDER);
        }
        AbstractGui.drawString(matrixStack, this.font, tr("rates.hint"), cx + 8, cy + 122, MUTED);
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
        return new NodeButton(x, y, w, h, new StringTextComponent(text), action, false);
    }

    private NodeButton button(ITextComponent text, int x, int y, int w, int h, Runnable action) {
        return new NodeButton(x, y, w, h, text, action, false);
    }

    private static final class NodeButton extends Button {

        private final boolean highlighted;

        private NodeButton(int x, int y, int w, int h, ITextComponent text, Runnable action,
                           boolean highlighted) {
            super(x, y, w, h, text, button -> action.run());
            this.highlighted = highlighted;
        }

        private NodeButton(int x, int y, int w, int h, ITextComponent text, Runnable action,
                           boolean highlighted, ITooltip tooltip) {
            super(x, y, w, h, text, button -> action.run(), tooltip);
            this.highlighted = highlighted;
        }

        @Override
        public void renderButton(MatrixStack matrixStack, int mouseX, int mouseY, float partialTicks) {
            int x = this.x;
            int y = this.y;
            int w = this.width;
            int h = this.height;
            boolean hover = this.isHovered();
            int fill = highlighted ? 0xFF17354B : hover ? 0xFF1C3042 : 0xFF122534;
            AbstractGui.fill(matrixStack, x, y, x + w, y + h, fill);
            AbstractGui.fill(matrixStack, x, y, x + w, y + 1, highlighted || hover ? ACCENT : BORDER);
            AbstractGui.fill(matrixStack, x, y + h - 1, x + w, y + h, BORDER);
            AbstractGui.fill(matrixStack, x, y, x + 1, y + h, highlighted ? ACCENT : BORDER);
            AbstractGui.fill(matrixStack, x + w - 1, y, x + w, y + h, BORDER);
            if (highlighted) {
                AbstractGui.fill(matrixStack, x, y, x + 3, y + h, ACCENT);
            }
            int color = this.active ? (highlighted || hover ? TEXT : 0xFFB8C9D9) : 0xFF607585;
            AbstractGui.drawCenteredString(matrixStack, Minecraft.getInstance().font, this.getMessage(),
                    x + w / 2, y + (h - 8) / 2, color);
        }
    }

    private void renderRateValues(MatrixStack matrixStack) {
        int left = left();
        int top = top();
        int cx = left + CONTENT_X;
        int cy = top + 46;
        if (itemRateInput != null) {
            AbstractGui.drawString(matrixStack, this.font, itemRateInput.getValue(), cx + 54, cy + 19, TEXT);
        }
        if (fluidRateInput != null) {
            AbstractGui.drawString(matrixStack, this.font, fluidRateInput.getValue(), cx + 54, cy + 59, TEXT);
        }
        if (energyRateInput != null) {
            AbstractGui.drawString(matrixStack, this.font, energyRateInput.getValue(), cx + 54, cy + 99, TEXT);
        }
    }
}
