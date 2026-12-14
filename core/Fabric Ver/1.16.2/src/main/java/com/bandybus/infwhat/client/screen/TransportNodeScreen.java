package com.bandybus.infwhat.client.screen;

import com.bandybus.infwhat.menu.TransportNodeMenu;
import com.bandybus.infwhat.network.ModNetworking;
import com.bandybus.infwhat.network.TransportNodeActionPacket;
import com.bandybus.infwhat.network.TransportNodeSnapshotPacket;
import com.bandybus.infwhat.transport.NodeState;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.class_1661;
import net.minecraft.class_2561;
import net.minecraft.class_2585;
import net.minecraft.class_310;
import net.minecraft.class_332;
import net.minecraft.class_339;
import net.minecraft.class_342;
import net.minecraft.class_3936;
import net.minecraft.class_4185;
import net.minecraft.class_437;
import net.minecraft.class_4587;

/**
 * Transport Node control panel.
 *
 * <p>The screen is a dark instrument panel with a left tab rail. It only renders the last
 * server snapshot; every action goes through a packet.</p>
 */
public class TransportNodeScreen extends class_437 implements class_3936<TransportNodeMenu> {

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
    private class_342 filterInput;
    private class_342 itemRateInput;
    private class_342 fluidRateInput;
    private class_342 energyRateInput;
    private final List<class_339> managed = new ArrayList<>();

    public TransportNodeScreen(TransportNodeMenu menu, class_1661 inventory, class_2561 title) {
        super(title);
        this.menu = menu;
    }

    private <T extends class_339> T addManaged(T widget) {
        managed.add(widget);
        return this.method_25411(widget);
    }

    private void clearManaged() {
        for (class_339 widget : managed) {
            this.field_22791.remove(widget);
            this.field_22786.remove(widget);
        }
        managed.clear();
    }

    @Override
    protected void method_25426() {
        super.method_25426();
        managed.clear();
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
        this.rebuild();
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
    public void method_25393() {
        super.method_25393();
        if (++refreshTicks >= 20) {
            refreshTicks = 0;
            ModNetworking.requestTransportSnapshot(menu.nodePos());
        }
    }

    private int left() {
        return (this.field_22789 - PANEL_W) / 2;
    }

    private int top() {
        return (this.field_22790 - PANEL_H) / 2;
    }

    private void rebuild() {
        this.clearManaged();
        int left = left();
        int top = top();

        Page[] pages = Page.values();
        String[] labels = {"Overview", "Range", "Blocks", "Filter", "Channels", "Rates"};
        for (int i = 0; i < pages.length; i++) {
            Page target = pages[i];
            int y = top + 44 + i * 22;
            this.addManaged(new NodeButton(left + 8, y, TAB_W, 19, labels[i], () -> {
                page = target;
                rebuild();
            }, page == target));
        }
        this.addManaged(new NodeButton(left + PANEL_W - 24, top + 8, 16, 16, "x",
                this::method_25419, false));

        int cx = left + CONTENT_X;
        int cy = top + 46;

        if (page == Page.RANGE) {
                this.addManaged(button("-", cx, cy + 58, 28, 20, () -> changeRadius(-1)));
                this.addManaged(button("+", cx + 34, cy + 58, 28, 20, () -> changeRadius(1)));
                this.addManaged(button(
                        "Show " + (snapshot != null && snapshot.visualEnabled() ? "ON" : "OFF"),
                        cx + 72, cy + 58, CONTENT_W - 72, 20, () ->
                                ModNetworking.sendTransportAction(menu.nodePos(),
                                        TransportNodeActionPacket.TOGGLE_VISUAL, menu.nodePos(), 0)));
        } else if (page == Page.BLOCKS) {
                List<TransportNodeSnapshotPacket.Entry> entries = snapshot == null
                        ? Collections.emptyList() : snapshot.entries();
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
                    this.addManaged(button(label, cx + 8, y, CONTENT_W - 48, 18, () ->
                            ModNetworking.sendTransportAction(menu.nodePos(),
                                    TransportNodeActionPacket.CYCLE_STATE, entry.pos(), 0)));
                    this.addManaged(button(entry.visible() ? "On" : "Off",
                            cx + CONTENT_W - 36, y, 36, 18, () ->
                                    ModNetworking.sendTransportAction(menu.nodePos(),
                                            TransportNodeActionPacket.TOGGLE_BLOCK_VISUAL,
                                            entry.pos(), 0)));
                }
                List<TransportNodeSnapshotPacket.Entry> allEntries = snapshot == null
                        ? Collections.emptyList() : snapshot.entries();
                if (allEntries.size() > VISIBLE_ROWS) {
                    this.addManaged(button("Prev", cx + 8, cy + 14 + VISIBLE_ROWS * ROW_H,
                            56, 16, () -> {
                                scroll = Math.max(0, scroll - VISIBLE_ROWS);
                                rebuild();
                            }));
                    this.addManaged(button("Next", cx + 68, cy + 14 + VISIBLE_ROWS * ROW_H,
                            56, 16, () -> {
                                int max = Math.max(0, allEntries.size() - VISIBLE_ROWS);
                                scroll = Math.min(max, scroll + VISIBLE_ROWS);
                                rebuild();
                            }));
                }
        } else if (page == Page.FILTER) {
                String previous = filterInput == null ? "" : filterInput.method_1882();
                filterInput = new class_342(this.field_22793, cx + 8, cy + 12, CONTENT_W - 62, 20,
                        new class_2585("minecraft:diamond"));
                filterInput.method_1880(128);
                filterInput.method_1858(false);
                filterInput.method_1852(previous);
                this.addManaged(filterInput);
                this.addManaged(button("Add",
                        cx + CONTENT_W - 50, cy + 12, 50, 20, this::addFilter));

                List<String> filters = snapshot == null ? Collections.emptyList() : snapshot.filter();
                for (int i = 0; i < filters.size() && i < 5; i++) {
                    String id = filters.get(i);
                    this.addManaged(button("x " + id,
                            cx + 8, cy + 40 + i * 18, CONTENT_W - 16, 16, () -> {
                                List<String> next = new java.util.ArrayList<>(snapshot.filter());
                                next.remove(id);
                                ModNetworking.sendTransportFilter(menu.nodePos(), next);
                            }));
                }
        } else if (page == Page.CHANNELS) {
                boolean fluid = snapshot != null && snapshot.fluidEnabled();
                boolean energy = snapshot != null && snapshot.energyEnabled();
                this.addManaged(button(
                        "FLUID  " + (fluid ? "ON" : "OFF"),
                        cx + 8, cy + 34, CONTENT_W - 16, 22, () ->
                                ModNetworking.sendTransportAction(menu.nodePos(),
                                        TransportNodeActionPacket.TOGGLE_FLUID, menu.nodePos(), 0)));
                this.addManaged(new NodeButton(cx + 8, cy + 64, CONTENT_W - 16, 22,
                        "ENERGY unavailable (no 1.16.5 API)", () -> { }, false));
        } else if (page == Page.RATES) {
                int item = snapshot == null ? 8 : snapshot.itemRate();
                int fluid = snapshot == null ? 1000 : snapshot.fluidRate();
                int energy = snapshot == null ? 1000 : snapshot.energyRate();
                itemRateInput = rateInput(cx + 50, cy + 14, item);
                fluidRateInput = rateInput(cx + 50, cy + 54, fluid);
                energyRateInput = null;
                this.addManaged(itemRateInput);
                this.addManaged(fluidRateInput);
                this.addManaged(button("Set", cx + 154, cy + 14, 46, 20, () ->
                        applyRate(TransportNodeActionPacket.SET_ITEM_RATE, itemRateInput)));
                this.addManaged(button("Set", cx + 154, cy + 54, 46, 20, () ->
                        applyRate(TransportNodeActionPacket.SET_FLUID_RATE, fluidRateInput)));

        }
    }

    private void addFilter() {
        if (snapshot == null || !snapshot.editable() || filterInput == null) {
            return;
        }
        String value = filterInput.method_1882().trim();
        if (value.isEmpty() || snapshot.filter().size() >= 9 || snapshot.filter().contains(value)) {
            return;
        }
        List<String> next = new java.util.ArrayList<>(snapshot.filter());
        next.add(value);
        ModNetworking.sendTransportFilter(menu.nodePos(), next);
        filterInput.method_1852("");
    }

    private void changeRadius(int delta) {
        if (snapshot == null || !snapshot.editable()) {
            return;
        }
        int value = Math.max(1, Math.min(16, snapshot.radius() + delta));
        ModNetworking.sendTransportAction(menu.nodePos(), TransportNodeActionPacket.SET_RADIUS,
                menu.nodePos(), value);
    }

    private class_342 rateInput(int x, int y, int value) {
        class_342 input = new class_342(this.field_22793, x, y, 100, 20, new class_2585("1"));
        input.method_1880(10);
        input.method_1858(false);
        input.method_1852(String.valueOf(value));
        return input;
    }

    private void applyRate(int action, class_342 input) {
        if (snapshot == null || !snapshot.editable() || input == null) {
            return;
        }
        try {
            int value = Integer.parseInt(input.method_1882().trim());
            ModNetworking.sendTransportAction(menu.nodePos(), action, menu.nodePos(), value);
        } catch (NumberFormatException ignored) {
            // Leave the previous value on the server.
        }
    }

    @Override
    public void method_25394(class_4587 pose, int mouseX, int mouseY, float partialTick) {
        this.method_25420(pose);
        int left = left();
        int top = top();
        int cx = left + CONTENT_X;
        int cy = top + 46;

        class_332.method_25294(pose, left, top, left + PANEL_W, top + PANEL_H, BG);
        class_332.method_25294(pose, left + 1, top + 1, left + PANEL_W - 1, top + PANEL_H - 1, PANEL);
        class_332.method_25294(pose, left, top, left + PANEL_W, top + 1, BORDER);
        class_332.method_25294(pose, left, top + PANEL_H - 1, left + PANEL_W, top + PANEL_H, BORDER);
        class_332.method_25294(pose, left, top, left + 1, top + PANEL_H, BORDER);
        class_332.method_25294(pose, left + PANEL_W - 1, top, left + PANEL_W, top + PANEL_H, BORDER);

        this.method_25296(pose, left + 1, top + 1, left + PANEL_W - 1, top + 34,
                HEADER, 0xFF07111B);
        class_332.method_25294(pose, left + 8, top + 34, left + PANEL_W - 8, top + 35, ACCENT_SOFT);
        class_332.method_25294(pose, left + 8, top + 10, left + 12, top + 26, ACCENT);
        this.field_22793.method_1729(pose, "Transport Node", left + 18, top + 9, TEXT);
        this.field_22793.method_1729(pose, "TRANSPORT NODE", left + 18, top + 21, MUTED);
        this.field_22793.method_1729(pose, snapshot != null && snapshot.linked() ? "LINKED" : "STANDBY",
                left + PANEL_W - 82, top + 15,
                snapshot != null && snapshot.linked() ? GREEN : MUTED);

        class_332.method_25294(pose, left + 79, top + 38, left + 80, top + PANEL_H - 1, BORDER);
        renderTabs(pose, left, top);

        if (snapshot == null) {
            this.field_22793.method_1729(pose, "Syncing node data...", cx + 8, cy + 8, MUTED);
        } else {
            if (page == Page.OVERVIEW) {
                renderOverview(pose, cx, cy);
            } else if (page == Page.RANGE) {
                renderRange(pose, cx, cy);
            } else if (page == Page.BLOCKS) {
                renderBlocks(pose, cx, cy);
            } else if (page == Page.FILTER) {
                renderFilter(pose, cx, cy);
            } else if (page == Page.CHANNELS) {
                renderChannels(pose, cx, cy);
            } else if (page == Page.RATES) {
                renderRates(pose, cx, cy);
            }
        }

        class_332.method_25294(pose, left + 8, top + PANEL_H - 18, left + PANEL_W - 8,
                top + PANEL_H - 17, BORDER);
        this.field_22793.method_1729(pose, "Hold the connector to see the pairing beam",
                left + CONTENT_X + 8, top + PANEL_H - 13, MUTED);
        drawFrame(pose, left, top);
        super.method_25394(pose, mouseX, mouseY, partialTick);
    }

    private void drawFrame(class_4587 pose, int left, int top) {
        int right = left + PANEL_W;
        int bottom = top + PANEL_H;
        class_332.method_25294(pose, left, top, right, top + 2, BORDER);
        class_332.method_25294(pose, left, bottom - 2, right, bottom, BORDER);
        class_332.method_25294(pose, left, top, left + 2, bottom, BORDER);
        class_332.method_25294(pose, right - 2, top, right, bottom, BORDER);
        class_332.method_25294(pose, left, top, left + 2, top + 14, ACCENT);
        class_332.method_25294(pose, left, top, left + 14, top + 2, ACCENT);
        class_332.method_25294(pose, right - 2, bottom - 14, right, bottom, PURPLE);
        class_332.method_25294(pose, right - 14, bottom - 2, right, bottom, PURPLE);
    }

    private void renderTabs(class_4587 pose, int left, int top) {
        int y = top + 44;
        int index = page.ordinal();
        class_332.method_25294(pose, left + 6, y + index * 22 - 2, left + 6 + TAB_W + 4,
                y + index * 22 + 19, ACCENT_SOFT);
        class_332.method_25294(pose, left + 6, y + index * 22 - 2, left + 8,
                y + index * 22 + 19, ACCENT);
    }

    private void renderOverview(class_4587 pose, int cx, int cy) {
        boolean linked = snapshot.linked();
        class_332.method_25294(pose, cx + 8, cy + 8, cx + CONTENT_W - 8, cy + 28, 0x30000000);
        class_332.method_25294(pose, cx + 12, cy + 15, cx + 18, cy + 21, linked ? GREEN : MUTED);
        this.field_22793.method_1729(pose, linked ? "Linked" : "Not linked", cx + 24, cy + 14,
                linked ? GREEN : MUTED);
        this.field_22793.method_1729(pose, linked ? "Pair established" : "Use the connector to pair nodes",
                cx + 24, cy + 25, MUTED);

        int cardY = cy + 44;
        int cardW = (CONTENT_W - 24) / 3;
        card(pose, cx + 8, cardY, cardW, 42, "Radius", String.valueOf(snapshot.radius()), ACCENT);
        card(pose, cx + 8 + cardW + 4, cardY, cardW, 42, "Blocks",
                String.valueOf(snapshot.entries().size()), PURPLE);
        int channels = 1 + (snapshot.fluidEnabled() ? 1 : 0) + (snapshot.energyEnabled() ? 1 : 0);
        card(pose, cx + 8 + (cardW + 4) * 2, cardY, cardW, 42, "Channels",
                String.valueOf(channels), AMBER);

        this.field_22793.method_1729(pose, "ITEM always on", cx + 8, cy + 96, MUTED);
        this.field_22793.method_1729(pose, "FLUID " + (snapshot.fluidEnabled() ? "ON" : "OFF")
                + "   ENERGY " + (snapshot.energyEnabled() ? "ON" : "OFF"), cx + 8, cy + 110, TEXT);
    }

    private void card(class_4587 pose, int x, int y, int w, int h,
                      String label, String value, int color) {
        class_332.method_25294(pose, x, y, x + w, y + h, 0x40101C2A);
        class_332.method_25294(pose, x, y, x + 2, y + h, color);
        this.field_22793.method_1729(pose, label, x + 7, y + 7, MUTED);
        this.field_22793.method_1729(pose, value, x + 7, y + 22, color);
    }

    private void renderRange(class_4587 pose, int cx, int cy) {
        this.field_22793.method_1729(pose, "Scan radius", cx + 8, cy + 8, MUTED);
        this.field_22793.method_1729(pose, String.valueOf(snapshot.radius()), cx + 8, cy + 22, ACCENT);
        this.field_22793.method_1729(pose, "Cube - loaded chunks only", cx + 8, cy + 40, MUTED);
        this.field_22793.method_1729(pose, "The Show toggle controls the range and block boxes",
                cx + 8, cy + 92, MUTED);
        int max = snapshot.entries().size();
        this.field_22793.method_1729(pose, "Connected: " + max + " blocks", cx + 8, cy + 106, TEXT);
    }

    private void renderBlocks(class_4587 pose, int cx, int cy) {
        List<TransportNodeSnapshotPacket.Entry> entries = snapshot.entries();
        this.field_22793.method_1729(pose, "Connected blocks", cx + 8, cy - 2, MUTED);
        if (entries.isEmpty()) {
            this.field_22793.method_1729(pose, "No connected blocks", cx + 8, cy + 16, MUTED);
        }
        if (entries.size() > 64) {
            this.field_22793.method_1729(pose, "Too many blocks; showing a subset", cx + 8, cy + 102, AMBER);
        }
        for (int i = 0; i < Math.min(VISIBLE_ROWS, entries.size() - scroll); i++) {
            TransportNodeSnapshotPacket.Entry entry = entries.get(scroll + i);
            int y = cy + 12 + i * ROW_H;
            class_332.method_25294(pose, cx + 6, y, cx + 9, y + 18, stateColor(stateOf(entry.state())));
        }
        this.field_22793.method_1729(pose, "Left click state - eye toggles - scroll to page",
                cx + 8, cy + 118, MUTED);
    }

    private void renderFilter(class_4587 pose, int cx, int cy) {
        this.field_22793.method_1729(pose, "Item whitelist", cx + 8, cy - 2, MUTED);
        class_332.method_25294(pose, cx + 8, cy + 12, cx + CONTENT_W - 54, cy + 32, 0xFF0B1722);
        class_332.method_25294(pose, cx + 8, cy + 32, cx + CONTENT_W - 54, cy + 33, BORDER);
        this.field_22793.method_1729(pose, "Empty = allow all - max 9", cx + 8, cy + 74, MUTED);
    }

    private void renderChannels(class_4587 pose, int cx, int cy) {
        this.field_22793.method_1729(pose, "Independent channels", cx + 8, cy - 2, MUTED);
        this.field_22793.method_1729(pose, "FLUID blocks " + snapshot.fluidCount(),
                cx + 8, cy + 16, 0xFF55AAFF);
        this.field_22793.method_1729(pose, "ENERGY blocks " + snapshot.energyCount(),
                cx + 8, cy + 26, 0xFFFFAA55);
        this.field_22793.method_1729(pose, "ITEM always on - FLUID/ENERGY require both sides",
                cx + 8, cy + 92, MUTED);
        this.field_22793.method_1729(pose, "First enable inherits the current block directions",
                cx + 8, cy + 106, MUTED);
    }

    private void renderRates(class_4587 pose, int cx, int cy) {
        this.field_22793.method_1729(pose, "Rate per transfer", cx + 8, cy - 2, MUTED);
        this.field_22793.method_1729(pose, "ITEM", cx + 8, cy + 20, 0xFF55AAFF);
        this.field_22793.method_1729(pose, "FLUID", cx + 8, cy + 60, 0xFF55AAFF);
        this.field_22793.method_1729(pose, "ENERGY unavailable", cx + 8, cy + 100, 0xFFFFAA55);
        for (int y : new int[]{cy + 14, cy + 54}) {
            class_332.method_25294(pose, cx + 50, y, cx + 150, y + 20, 0xFF0B1722);
            class_332.method_25294(pose, cx + 50, y + 20, cx + 150, y + 21, BORDER);
        }
        this.field_22793.method_1729(pose, "Capped by config (int max)", cx + 8, cy + 122, MUTED);
    }

    private static int stateColor(NodeState state) {
        if (state == NodeState.INPUT) {
            return 0xFF55AAFF;
        }
        if (state == NodeState.OUTPUT) {
            return 0xFFFFAA55;
        }
        if (state == NodeState.MIXED) {
            return 0xFFAA55FF;
        }
        return 0xFF8EA4B8;
    }

    private static NodeState stateOf(byte value) {
        NodeState[] values = NodeState.values();
        return values[Math.max(0, Math.min(value, values.length - 1))];
    }


    @Override
    public TransportNodeMenu method_17577() {
        return menu;
    }

    @Override
    public boolean method_25421() {
        return false;
    }

    private NodeButton button(String text, int x, int y, int w, int h, Runnable action) {
        return new NodeButton(x, y, w, h, text, action, false);
    }

    private static final class NodeButton extends class_4185 {

        private final boolean highlighted;

        private NodeButton(int x, int y, int w, int h, String text, Runnable action,
                           boolean highlighted) {
            super(x, y, w, h, new class_2585(text), b -> action.run());
            this.highlighted = highlighted;
        }

        @Override
        public void method_25359(class_4587 pose, int mouseX, int mouseY, float partialTick) {
            int x = this.field_22760;
            int y = this.field_22761;
            int w = this.field_22758;
            int h = this.field_22759;
            boolean hover = method_25367() || method_25370();
            int fill = highlighted ? 0xFF17354B : hover ? 0xFF1C3042 : 0xFF122534;
            class_332.method_25294(pose, x, y, x + w, y + h, fill);
            class_332.method_25294(pose, x, y, x + w, y + 1, highlighted || hover ? ACCENT : BORDER);
            class_332.method_25294(pose, x, y + h - 1, x + w, y + h, BORDER);
            class_332.method_25294(pose, x, y, x + 1, y + h, highlighted ? ACCENT : BORDER);
            class_332.method_25294(pose, x + w - 1, y, x + w, y + h, BORDER);
            if (highlighted) {
                class_332.method_25294(pose, x, y, x + 3, y + h, ACCENT);
            }
            int color = field_22763 ? (highlighted || hover ? TEXT : 0xFFB8C9D9) : 0xFF607585;
            class_332.method_27534(pose, class_310.method_1551().field_1772, method_25369(),
                    x + w / 2, y + (h - 8) / 2, color);
        }
    }
}
