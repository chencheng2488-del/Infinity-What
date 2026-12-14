package com.bandybus.infwhat.client.screen;

import com.bandybus.infwhat.menu.StorageControllerMenu;
import net.minecraft.class_1661;
import net.minecraft.class_2561;
import net.minecraft.class_2588;
import net.minecraft.class_310;
import net.minecraft.class_332;
import net.minecraft.class_3936;
import net.minecraft.class_4185;
import net.minecraft.class_437;
import net.minecraft.class_4587;

/** Dark instrument-panel screen for the Storage Controller. */
public class StorageControllerScreen extends class_437 implements class_3936<StorageControllerMenu> {

    private static final int W = 300;
    private static final int H = 190;
    private static final int BG = 0xF00D1520;
    private static final int PANEL = 0xF0162230;
    private static final int HEADER = 0xFF0B1A2A;
    private static final int BORDER = 0xFF2A4A66;
    private static final int ACCENT = 0xFF39D5FF;
    private static final int PURPLE = 0xFF9C7CFF;
    private static final int TEXT = 0xFFE6F1FF;
    private static final int MUTED = 0xFF8EA4B8;

    private final StorageControllerMenu menu;
    private int left;
    private int top;

    public StorageControllerScreen(StorageControllerMenu menu, class_1661 inventory, class_2561 title) {
        super(title);
        this.menu = menu;
    }

    @Override
    protected void method_25426() {
        this.left = (this.field_22789 - W) / 2;
        this.top = (this.field_22790 - H) / 2;
        this.method_25411(new PanelButton(left + 14, top + H - 36, 118, 22,
                new class_2588("gui.infwhat.storage.scan"), false, () ->
                this.field_22787.field_1761.method_2900(
                        this.menu.field_7763, StorageControllerMenu.BUTTON_RESCAN)));
        this.method_25411(new PanelButton(left + W - 104, top + H - 36, 90, 22,
                new class_2588("gui.done"), true, this::method_25419));
    }

    @Override
    public void method_25394(class_4587 pose, int mouseX, int mouseY, float partialTick) {
        this.method_25420(pose);
        class_332.method_25294(pose, left, top, left + W, top + H, BG);
        class_332.method_25294(pose, left + 1, top + 1, left + W - 1, top + H - 1, PANEL);
        class_332.method_25294(pose, left, top, left + W, top + 2, ACCENT);
        class_332.method_25294(pose, left, top + H - 2, left + W, top + H, ACCENT);
        class_332.method_25294(pose, left + 12, top + 38, left + W - 12, top + 39, BORDER);
        class_332.method_25294(pose, left + 12, top + 100, left + W - 12, top + 101, BORDER);

        this.field_22793.method_30883(pose, this.field_22785, left + 14, top + 14, TEXT);

        this.field_22793.method_30883(pose, new class_2588("gui.infwhat.storage.items"),
                left + 14, top + 50, ACCENT);
        this.field_22793.method_30883(pose, new class_2588("gui.infwhat.storage.sources",
                menu.data().method_17390(0)), left + 30, top + 68, MUTED);
        this.field_22793.method_30883(pose, new class_2588("gui.infwhat.storage.types",
                menu.data().method_17390(1)), left + 150, top + 68, MUTED);

        this.field_22793.method_30883(pose, new class_2588("gui.infwhat.storage.fluids"),
                left + 14, top + 112, PURPLE);
        this.field_22793.method_30883(pose, new class_2588("gui.infwhat.storage.sources",
                menu.data().method_17390(3)), left + 30, top + 130, MUTED);
        this.field_22793.method_30883(pose, new class_2588("gui.infwhat.storage.types",
                menu.data().method_17390(4)), left + 150, top + 130, MUTED);

        super.method_25394(pose, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean method_25421() {
        return false;
    }

    @Override
    public StorageControllerMenu method_17577() {
        return menu;
    }

    private static final class PanelButton extends class_4185 {
        private final boolean accent;

        private PanelButton(int x, int y, int w, int h, class_2561 text, boolean accent,
                            Runnable action) {
            super(x, y, w, h, text, b -> action.run());
            this.accent = accent;
        }

        @Override
        public void method_25359(class_4587 pose, int mouseX, int mouseY, float partialTick) {
            int x = this.field_22760;
            int y = this.field_22761;
            int w = this.field_22758;
            int h = this.field_22759;
            boolean hover = method_25367() || method_25370();
            int fill = hover ? 0xFF1C3042 : 0xFF122534;
            class_332.method_25294(pose, x, y, x + w, y + h, fill);
            class_332.method_25294(pose, x, y, x + w, y + 1, hover ? ACCENT : BORDER);
            class_332.method_25294(pose, x, y + h - 1, x + w, y + h, BORDER);
            class_332.method_25294(pose, x, y, x + 1, y + h, accent ? ACCENT : BORDER);
            class_332.method_25294(pose, x + w - 1, y, x + w, y + h, BORDER);
            int color = field_22763 ? (accent || hover ? TEXT : 0xFFB8C9D9) : 0xFF607585;
            class_332.method_27534(pose, class_310.method_1551().field_1772, method_25369(),
                    x + w / 2, y + (h - 8) / 2, color);
        }
    }
}
