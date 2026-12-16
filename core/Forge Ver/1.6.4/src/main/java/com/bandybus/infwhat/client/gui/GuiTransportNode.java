package com.bandybus.infwhat.client.gui;

import com.bandybus.infwhat.network.ModNetworking;
import com.bandybus.infwhat.network.TransportNodeActionMessage;
import com.bandybus.infwhat.network.TransportNodeSnapshotMessage;
import com.bandybus.infwhat.transport.NodeState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.util.StatCollector;
import com.bandybus.infwhat.transport.BlockPosLite;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Transport Node control panel (1.12.2 port).
 *
 * <p>The screen is a dark instrument panel with a left tab rail. It only renders the last
 * server snapshot; every action goes through a packet. This is a plain GuiScreen because the
 * 1.12.2 node menu is slotless and all data arrives through the snapshot packet.</p>
 */
@SideOnly(Side.CLIENT)
public class GuiTransportNode extends GuiScreen {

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

    private final BlockPosLite nodePos;
    private TransportNodeSnapshotMessage snapshot;
    private Page page = Page.OVERVIEW;
    private int scroll;
    private boolean snapshotRequested;
    private int refreshTicks;
    private GuiTextField filterInput;
    private GuiTextField itemRateInput;
    private GuiTextField fluidRateInput;
    private GuiTextField energyRateInput;

    public GuiTransportNode(BlockPosLite nodePos) {
        this.nodePos = nodePos;
    }

    private static String tr(String key, Object... args) {
        return StatCollector.translateToLocalFormatted("gui.infwhat.transport." + key, args);
    }

    @Override
    public void initGui() {
        super.initGui();
        if (!snapshotRequested) {
            snapshotRequested = true;
            ModNetworking.requestTransportSnapshot(nodePos);
        }
        rebuild();
    }

    public void acceptSnapshot(TransportNodeSnapshotMessage packet) {
        if (packet.nodePos() == null || !packet.nodePos().equals(nodePos)) {
            return;
        }
        if (snapshot != null && sameContent(snapshot, packet)) {
            this.snapshot = packet;
            return;
        }
        this.snapshot = packet;
        rebuild();
    }

    private static boolean sameContent(TransportNodeSnapshotMessage a,
                                       TransportNodeSnapshotMessage b) {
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
    public void updateScreen() {
        super.updateScreen();
        if (++refreshTicks >= 20) {
            refreshTicks = 0;
            ModNetworking.requestTransportSnapshot(nodePos);
        }
        if (filterInput != null) {
            filterInput.updateCursorCounter();
        }
        if (itemRateInput != null) {
            itemRateInput.updateCursorCounter();
        }
        if (fluidRateInput != null) {
            fluidRateInput.updateCursorCounter();
        }
        if (energyRateInput != null) {
            energyRateInput.updateCursorCounter();
        }
    }

    private int left() {
        return (this.width - PANEL_W) / 2;
    }

    private int top() {
        return (this.height - PANEL_H) / 2;
    }

    private void rebuild() {
        String previousFilter = filterInput == null ? "" : filterInput.getText();
        this.filterInput = null;
        this.itemRateInput = null;
        this.fluidRateInput = null;
        this.energyRateInput = null;
        this.buttonList.clear();
        int left = left();
        int top = top();

        Page[] pages = Page.values();
        String[] labels = {"overview", "range", "blocks", "filter", "channels", "rates"};
        for (int i = 0; i < pages.length; i++) {
            final Page target = pages[i];
            int y = top + 44 + i * 22;
            this.buttonList.add(new NodeButton(left + 8, y, TAB_W, 19, tr("tab." + labels[i]),
                    new Runnable() {
                        @Override
                        public void run() {
                            page = target;
                            rebuild();
                        }
                    }, page == target, null));
        }
        this.buttonList.add(new NodeButton(left + PANEL_W - 24, top + 8, 16, 16, "x",
                new Runnable() {
                    @Override
                    public void run() {
                        mc.displayGuiScreen(null);
                    }
                }, false, null));

        int cx = left + CONTENT_X;
        int cy = top + 46;

        switch (page) {
            case RANGE:
                this.buttonList.add(button("-", cx, cy + 58, 28, 20, new Runnable() {
                    @Override
                    public void run() {
                        changeRadius(-1);
                    }
                }));
                this.buttonList.add(button("+", cx + 34, cy + 58, 28, 20, new Runnable() {
                    @Override
                    public void run() {
                        changeRadius(1);
                    }
                }));
                this.buttonList.add(button(
                        tr("range.visual", onOff(snapshot != null && snapshot.visualEnabled())),
                        cx + 72, cy + 58, CONTENT_W - 72, 20, new Runnable() {
                            @Override
                            public void run() {
                                ModNetworking.sendTransportAction(nodePos,
                                        TransportNodeActionMessage.TOGGLE_VISUAL, nodePos, 0);
                            }
                        }));
                break;
            case BLOCKS: {
                final List<TransportNodeSnapshotMessage.Entry> entries = snapshot == null
                        ? Collections.<TransportNodeSnapshotMessage.Entry>emptyList()
                        : snapshot.entries();
                int maxScroll = Math.max(0, entries.size() - VISIBLE_ROWS);
                scroll = Math.max(0, Math.min(scroll, maxScroll));
                for (int i = 0; i < VISIBLE_ROWS; i++) {
                    int index = scroll + i;
                    if (index >= entries.size()) {
                        break;
                    }
                    final TransportNodeSnapshotMessage.Entry entry = entries.get(index);
                    String state = stateOf(entry.state()).name();
                    final String tooltip = tr("tooltip.pos", entry.pos().getX(),
                            entry.pos().getY(), entry.pos().getZ());
                    int y = cy + 12 + i * ROW_H;
                    this.buttonList.add(new NodeButton(cx + 8, y, CONTENT_W - 48, 18,
                            entry.name() + "  " + state, new Runnable() {
                                @Override
                                public void run() {
                                    ModNetworking.sendTransportAction(nodePos,
                                            TransportNodeActionMessage.CYCLE_STATE, entry.pos(), 0);
                                }
                            }, false, tooltip));
                    this.buttonList.add(button(tr(entry.visible() ? "blocks.shown" : "blocks.hidden"),
                            cx + CONTENT_W - 36, y, 36, 18, new Runnable() {
                                @Override
                                public void run() {
                                    ModNetworking.sendTransportAction(nodePos,
                                            TransportNodeActionMessage.TOGGLE_BLOCK_VISUAL,
                                            entry.pos(), 0);
                                }
                            }));
                }
                break;
            }
            case FILTER: {
                filterInput = new GuiTextField(this.fontRenderer, cx + 8, cy + 12,
                        CONTENT_W - 62, 20);
                filterInput.setMaxStringLength(128);
                filterInput.setEnableBackgroundDrawing(false);
                filterInput.setTextColor(TEXT);
                filterInput.setText(previousFilter);
                this.buttonList.add(button(tr("filter.add"), cx + CONTENT_W - 50, cy + 12, 50, 20,
                        new Runnable() {
                            @Override
                            public void run() {
                                addFilter();
                            }
                        }));

                final List<String> filters = snapshot == null
                        ? Collections.<String>emptyList() : snapshot.filter();
                for (int i = 0; i < filters.size() && i < 5; i++) {
                    final String id = filters.get(i);
                    this.buttonList.add(button("x " + id, cx + 8, cy + 40 + i * 18,
                            CONTENT_W - 16, 16, new Runnable() {
                                @Override
                                public void run() {
                                    if (snapshot == null) {
                                        return;
                                    }
                                    List<String> next = new ArrayList<String>(snapshot.filter());
                                    next.remove(id);
                                    ModNetworking.sendTransportFilter(nodePos, next);
                                }
                            }));
                }
                break;
            }
            case CHANNELS: {
                boolean fluid = snapshot != null && snapshot.fluidEnabled();
                boolean energy = snapshot != null && snapshot.energyEnabled();
                this.buttonList.add(button(tr("channels.fluid", onOff(fluid)),
                        cx + 8, cy + 34, CONTENT_W - 16, 22, new Runnable() {
                            @Override
                            public void run() {
                                ModNetworking.sendTransportAction(nodePos,
                                        TransportNodeActionMessage.TOGGLE_FLUID, nodePos, 0);
                            }
                        }));
                this.buttonList.add(button(tr("channels.energy", onOff(energy)),
                        cx + 8, cy + 64, CONTENT_W - 16, 22, new Runnable() {
                            @Override
                            public void run() {
                                ModNetworking.sendTransportAction(nodePos,
                                        TransportNodeActionMessage.TOGGLE_ENERGY, nodePos, 0);
                            }
                        }));
                break;
            }
            case RATES: {
                int item = snapshot == null ? 8 : snapshot.itemRate();
                int fluid = snapshot == null ? 1000 : snapshot.fluidRate();
                int energy = snapshot == null ? 1000 : snapshot.energyRate();
                itemRateInput = rateInput(cx + 50, cy + 14, item);
                fluidRateInput = rateInput(cx + 50, cy + 54, fluid);
                energyRateInput = rateInput(cx + 50, cy + 94, energy);
                this.buttonList.add(button(tr("rates.set"), cx + 154, cy + 14, 46, 20, new Runnable() {
                    @Override
                    public void run() {
                        applyRate(TransportNodeActionMessage.SET_ITEM_RATE, itemRateInput);
                    }
                }));
                this.buttonList.add(button(tr("rates.set"), cx + 154, cy + 54, 46, 20, new Runnable() {
                    @Override
                    public void run() {
                        applyRate(TransportNodeActionMessage.SET_FLUID_RATE, fluidRateInput);
                    }
                }));
                this.buttonList.add(button(tr("rates.set"), cx + 154, cy + 94, 46, 20, new Runnable() {
                    @Override
                    public void run() {
                        applyRate(TransportNodeActionMessage.SET_ENERGY_RATE, energyRateInput);
                    }
                }));
                break;
            }
            case OVERVIEW:
            default:
                break;
        }
    }

    private static String onOff(boolean value) {
        return tr(value ? "on" : "off");
    }

    private void addFilter() {
        if (snapshot == null || !snapshot.editable() || filterInput == null) {
            return;
        }
        String value = filterInput.getText().trim();
        if (value.isEmpty() || snapshot.filter().size() >= 9
                || snapshot.filter().contains(value)) {
            return;
        }
        List<String> next = new ArrayList<String>(snapshot.filter());
        next.add(value);
        ModNetworking.sendTransportFilter(nodePos, next);
        filterInput.setText("");
    }

    private void changeRadius(int delta) {
        if (snapshot == null || !snapshot.editable()) {
            return;
        }
        int value = Math.max(1, Math.min(16, snapshot.radius() + delta));
        ModNetworking.sendTransportAction(nodePos, TransportNodeActionMessage.SET_RADIUS,
                nodePos, value);
    }

    private GuiTextField rateInput(int x, int y, int value) {
        GuiTextField input = new GuiTextField(this.fontRenderer, x, y, 100, 20);
        input.setMaxStringLength(10);
        input.setEnableBackgroundDrawing(false);
        input.setTextColor(TEXT);
        input.setText(String.valueOf(value));
        return input;
    }

    private void applyRate(int action, GuiTextField input) {
        if (snapshot == null || !snapshot.editable() || input == null) {
            return;
        }
        try {
            int value = Integer.parseInt(input.getText().trim());
            ModNetworking.sendTransportAction(nodePos, action, nodePos, value);
        } catch (NumberFormatException ignored) {
            // Leave the previous value on the server.
        }
    }

    private void drawTextField(GuiTextField field) {
        if (field != null) {
            field.drawTextBox();
        }
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        this.drawDefaultBackground();
        int left = left();
        int top = top();
        int cx = left + CONTENT_X;
        int cy = top + 46;

        Gui.drawRect(left, top, left + PANEL_W, top + PANEL_H, BG);
        Gui.drawRect(left + 1, top + 1, left + PANEL_W - 1, top + PANEL_H - 1, PANEL);
        Gui.drawRect(left, top, left + PANEL_W, top + 1, BORDER);
        Gui.drawRect(left, top + PANEL_H - 1, left + PANEL_W, top + PANEL_H, BORDER);
        Gui.drawRect(left, top, left + 1, top + PANEL_H, BORDER);
        Gui.drawRect(left + PANEL_W - 1, top, left + PANEL_W, top + PANEL_H, BORDER);

        drawRect(left + 1, top + 1, left + PANEL_W - 1, top + 34, HEADER);
        Gui.drawRect(left + 8, top + 34, left + PANEL_W - 8, top + 35, ACCENT_SOFT);
        Gui.drawRect(left + 8, top + 10, left + 12, top + 26, ACCENT);
        fontRenderer.drawString(tr("title"), left + 18, top + 9, TEXT);
        fontRenderer.drawString(tr("subtitle"), left + 18, top + 21, MUTED);
        boolean linked = snapshot != null && snapshot.linked();
        fontRenderer.drawString(tr(linked ? "linked" : "standby"), left + PANEL_W - 82,
                top + 15, linked ? GREEN : MUTED);
        Gui.drawRect(left + 79, top + 38, left + 80, top + PANEL_H - 1, BORDER);
        renderTabs(left, top);

        if (snapshot == null) {
            fontRenderer.drawString(tr("syncing"), cx + 8, cy + 8, MUTED);
        } else {
            switch (page) {
                case OVERVIEW:
                    renderOverview(cx, cy);
                    break;
                case RANGE:
                    renderRange(cx, cy);
                    break;
                case BLOCKS:
                    renderBlocks(cx, cy);
                    break;
                case FILTER:
                    renderFilter(cx, cy);
                    break;
                case CHANNELS:
                    renderChannels(cx, cy);
                    break;
                case RATES:
                    renderRates(cx, cy);
                    break;
                default:
                    break;
            }
        }

        Gui.drawRect(left + 8, top + PANEL_H - 18, left + PANEL_W - 8,
                top + PANEL_H - 17, BORDER);
        fontRenderer.drawString(tr("footer"), left + CONTENT_X + 8, top + PANEL_H - 13, MUTED);
        drawFrame(left, top);
        drawTextField(filterInput);
        drawTextField(itemRateInput);
        drawTextField(fluidRateInput);
        drawTextField(energyRateInput);
        super.drawScreen(mouseX, mouseY, partialTicks);

    }

    private void drawFrame(int left, int top) {
        int right = left + PANEL_W;
        int bottom = top + PANEL_H;
        Gui.drawRect(left, top, right, top + 2, BORDER);
        Gui.drawRect(left, bottom - 2, right, bottom, BORDER);
        Gui.drawRect(left, top, left + 2, bottom, BORDER);
        Gui.drawRect(right - 2, top, right, bottom, BORDER);
        Gui.drawRect(left, top, left + 2, top + 14, ACCENT);
        Gui.drawRect(left, top, left + 14, top + 2, ACCENT);
        Gui.drawRect(right - 2, bottom - 14, right, bottom, PURPLE);
        Gui.drawRect(right - 14, bottom - 2, right, bottom, PURPLE);
    }

    private void renderTabs(int left, int top) {
        int y = top + 44;
        int index = page.ordinal();
        Gui.drawRect(left + 6, y + index * 22 - 2, left + 6 + TAB_W + 4,
                y + index * 22 + 19, ACCENT_SOFT);
        Gui.drawRect(left + 6, y + index * 22 - 2, left + 8, y + index * 22 + 19, ACCENT);
    }

    private void renderOverview(int cx, int cy) {
        boolean linked = snapshot.linked();
        Gui.drawRect(cx + 8, cy + 8, cx + CONTENT_W - 8, cy + 28, 0x30000000);
        Gui.drawRect(cx + 12, cy + 15, cx + 18, cy + 21, linked ? GREEN : MUTED);
        fontRenderer.drawString(tr(linked ? "overview.linked" : "overview.unlinked"),
                cx + 24, cy + 14, linked ? GREEN : MUTED);
        fontRenderer.drawString(tr(linked ? "overview.linked_hint" : "overview.unlinked_hint"),
                cx + 24, cy + 25, MUTED);

        int cardY = cy + 44;
        int cardW = (CONTENT_W - 24) / 3;
        card(cx + 8, cardY, cardW, 42, tr("card.range"),
                String.valueOf(snapshot.radius()), ACCENT);
        card(cx + 8 + cardW + 4, cardY, cardW, 42, tr("card.blocks"),
                String.valueOf(snapshot.entries().size()), PURPLE);
        int channels = 1 + (snapshot.fluidEnabled() ? 1 : 0)
                + (snapshot.energyEnabled() ? 1 : 0);
        card(cx + 8 + (cardW + 4) * 2, cardY, cardW, 42, tr("card.channels"),
                String.valueOf(channels), AMBER);

        fontRenderer.drawString(tr("item_always_on"), cx + 8, cy + 96, MUTED);
        fontRenderer.drawString(
                tr("overview.channels", onOff(snapshot.fluidEnabled()),
                        onOff(snapshot.energyEnabled())),
                cx + 8, cy + 110, TEXT);
    }

    private void card(int x, int y, int w, int h, String label, String value, int color) {
        Gui.drawRect(x, y, x + w, y + h, 0x40101C2A);
        Gui.drawRect(x, y, x + 2, y + h, color);
        fontRenderer.drawString(label, x + 7, y + 7, MUTED);
        fontRenderer.drawString(value, x + 7, y + 22, color);
    }

    private void renderRange(int cx, int cy) {
        fontRenderer.drawString(tr("range.title"), cx + 8, cy + 8, MUTED);
        fontRenderer.drawString(String.valueOf(snapshot.radius()), cx + 8, cy + 22, ACCENT);
        fontRenderer.drawString(tr("range.hint1"), cx + 8, cy + 40, MUTED);
        fontRenderer.drawString(tr("range.hint2"), cx + 8, cy + 92, MUTED);
        fontRenderer.drawString(tr("range.connected", snapshot.entries().size()),
                cx + 8, cy + 106, TEXT);
    }

    private void renderBlocks(int cx, int cy) {
        List<TransportNodeSnapshotMessage.Entry> entries = snapshot.entries();
        fontRenderer.drawString(tr("blocks.title"), cx + 8, cy - 2, MUTED);
        if (entries.isEmpty()) {
            fontRenderer.drawString(tr("blocks.empty"), cx + 8, cy + 16, MUTED);
        }
        if (entries.size() > 64) {
            fontRenderer.drawString(tr("blocks.too_many"), cx + 8, cy + 102, AMBER);
        }
        int count = Math.min(VISIBLE_ROWS, Math.max(0, entries.size() - scroll));
        for (int i = 0; i < count; i++) {
            TransportNodeSnapshotMessage.Entry entry = entries.get(scroll + i);
            int y = cy + 12 + i * ROW_H;
            Gui.drawRect(cx + 6, y, cx + 9, y + 18, stateColor(stateOf(entry.state())));
        }
        fontRenderer.drawString(tr("blocks.hint"), cx + 8, cy + 118, MUTED);
    }

    private void renderFilter(int cx, int cy) {
        fontRenderer.drawString(tr("filter.title"), cx + 8, cy - 2, MUTED);
        Gui.drawRect(cx + 8, cy + 12, cx + CONTENT_W - 54, cy + 32, 0xFF0B1722);
        Gui.drawRect(cx + 8, cy + 32, cx + CONTENT_W - 54, cy + 33, BORDER);
        fontRenderer.drawString(tr("filter.hint"), cx + 8, cy + 74, MUTED);
    }

    private void renderChannels(int cx, int cy) {
        fontRenderer.drawString(tr("channels.title"), cx + 8, cy - 2, MUTED);
        fontRenderer.drawString(tr("channels.fluid_count", snapshot.fluidCount()),
                cx + 8, cy + 16, 0xFF55AAFF);
        fontRenderer.drawString(tr("channels.energy_count", snapshot.energyCount()),
                cx + 8, cy + 26, 0xFFFFAA55);
        fontRenderer.drawString(tr("channels.hint1"), cx + 8, cy + 92, MUTED);
        fontRenderer.drawString(tr("channels.hint2"), cx + 8, cy + 106, MUTED);
    }

    private void renderRates(int cx, int cy) {
        fontRenderer.drawString(tr("rates.title"), cx + 8, cy - 2, MUTED);
        fontRenderer.drawString(tr("rates.item"), cx + 8, cy + 20, 0xFF55AAFF);
        fontRenderer.drawString(tr("rates.fluid"), cx + 8, cy + 60, 0xFF55AAFF);
        fontRenderer.drawString(tr("rates.energy"), cx + 8, cy + 100, 0xFFFFAA55);
        int[] ys = {cy + 14, cy + 54, cy + 94};
        for (int y : ys) {
            Gui.drawRect(cx + 50, y, cx + 150, y + 20, 0xFF0B1722);
            Gui.drawRect(cx + 50, y + 20, cx + 150, y + 21, BORDER);
        }
        fontRenderer.drawString(tr("rates.hint"), cx + 8, cy + 122, MUTED);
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
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) {
        boolean handled = false;
        if (page == Page.FILTER && filterInput != null) {
            filterInput.mouseClicked(mouseX, mouseY, mouseButton);
            handled = true;
        }
        if (!handled && page == Page.RATES) {
            if (itemRateInput != null) {
                itemRateInput.mouseClicked(mouseX, mouseY, mouseButton);
                handled = true;
            } else if (fluidRateInput != null) {
                fluidRateInput.mouseClicked(mouseX, mouseY, mouseButton);
                handled = true;
            } else if (energyRateInput != null) {
                energyRateInput.mouseClicked(mouseX, mouseY, mouseButton);
                handled = true;
            }
        }
        super.mouseClicked(mouseX, mouseY, mouseButton);
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) {
        if (keyCode == Keyboard.KEY_ESCAPE) {
            super.keyTyped(typedChar, keyCode);
            return;
        }
        boolean enter = keyCode == Keyboard.KEY_RETURN || keyCode == Keyboard.KEY_NUMPADENTER;
        if (page == Page.FILTER && filterInput != null && filterInput.isFocused()) {
            if (enter) {
                addFilter();
            } else {
                filterInput.textboxKeyTyped(typedChar, keyCode);
            }
            return;
        }
        if (page == Page.RATES) {
            if (itemRateInput != null && itemRateInput.isFocused()) {
                if (enter) {
                    applyRate(TransportNodeActionMessage.SET_ITEM_RATE, itemRateInput);
                } else {
                    itemRateInput.textboxKeyTyped(typedChar, keyCode);
                }
                return;
            }
            if (fluidRateInput != null && fluidRateInput.isFocused()) {
                if (enter) {
                    applyRate(TransportNodeActionMessage.SET_FLUID_RATE, fluidRateInput);
                } else {
                    fluidRateInput.textboxKeyTyped(typedChar, keyCode);
                }
                return;
            }
            if (energyRateInput != null && energyRateInput.isFocused()) {
                if (enter) {
                    applyRate(TransportNodeActionMessage.SET_ENERGY_RATE, energyRateInput);
                } else {
                    energyRateInput.textboxKeyTyped(typedChar, keyCode);
                }
                return;
            }
        }
        super.keyTyped(typedChar, keyCode);
    }

    @Override
    public void handleMouseInput() {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel != 0 && page == Page.BLOCKS && snapshot != null) {
            scroll = Math.max(0, scroll - (int) Math.signum(wheel));
            rebuild();
        }
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        if (button instanceof NodeButton) {
            ((NodeButton) button).action.run();
        } else {
            super.actionPerformed(button);
        }
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    private NodeButton button(String text, int x, int y, int w, int h, Runnable action) {
        return new NodeButton(x, y, w, h, text, action, false, null);
    }

    private static final class NodeButton extends GuiButton {
        private final Runnable action;
        private final boolean highlighted;
        private final String tooltip;

        private NodeButton(int x, int y, int w, int h, String text, Runnable action,
                           boolean highlighted, String tooltip) {
            super(0, x, y, w, h, text);
            this.action = action;
            this.highlighted = highlighted;
            this.tooltip = tooltip;
        }

        @Override
        public void drawButton(Minecraft mc, int mouseX, int mouseY) {
            if (!this.drawButton) {
                return;
            }
            int x = this.xPosition;
            int y = this.yPosition;
            int w = this.width;
            int h = this.height;
            boolean hover = mouseX >= x && mouseY >= y && mouseX < x + w && mouseY < y + h;
            int fill = highlighted ? 0xFF17354B : hover ? 0xFF1C3042 : 0xFF122534;
            Gui.drawRect(x, y, x + w, y + h, fill);
            Gui.drawRect(x, y, x + w, y + 1, highlighted || hover ? ACCENT : BORDER);
            Gui.drawRect(x, y + h - 1, x + w, y + h, BORDER);
            Gui.drawRect(x, y, x + 1, y + h, highlighted ? ACCENT : BORDER);
            Gui.drawRect(x + w - 1, y, x + w, y + h, BORDER);
            if (highlighted) {
                Gui.drawRect(x, y, x + 3, y + h, ACCENT);
            }
            int color = this.enabled ? (highlighted || hover ? TEXT : 0xFFB8C9D9) : 0xFF607585;
            mc.fontRenderer.drawString(this.displayString,
                    x + (w - mc.fontRenderer.getStringWidth(this.displayString)) / 2,
                    y + (h - 8) / 2, color);
        }
    }
}
