package com.bandybus.infwhat.client.screen;

import com.bandybus.infwhat.InfinityWhat;
import com.bandybus.infwhat.block.RedstoneMode;
import com.bandybus.infwhat.block.entity.InfFluidGeneratorBlockEntity;
import com.bandybus.infwhat.config.InfinityWhatConfig;
import com.bandybus.infwhat.menu.InfFluidGeneratorMenu;
import com.bandybus.infwhat.network.ModNetworking;
import com.bandybus.infwhat.network.RateRejectReason;
import com.mojang.blaze3d.systems.RenderSystem;
import net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderHandler;
import net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderHandlerRegistry;
import net.minecraft.class_1041;
import net.minecraft.class_1058;
import net.minecraft.class_1109;
import net.minecraft.class_1159;
import net.minecraft.class_124;
import net.minecraft.class_1661;
import net.minecraft.class_1713;
import net.minecraft.class_1792;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_2338;
import net.minecraft.class_2350;
import net.minecraft.class_2378;
import net.minecraft.class_2561;
import net.minecraft.class_2585;
import net.minecraft.class_2588;
import net.minecraft.class_2680;
import net.minecraft.class_287;
import net.minecraft.class_289;
import net.minecraft.class_290;
import net.minecraft.class_2960;
import net.minecraft.class_332;
import net.minecraft.class_3417;
import net.minecraft.class_342;
import net.minecraft.class_3610;
import net.minecraft.class_3611;
import net.minecraft.class_3612;
import net.minecraft.class_4587;
import net.minecraft.class_465;
import org.lwjgl.glfw.GLFW;

import java.math.BigDecimal;

/** Fluid generator main page and its active-output I/O settings pages. */
public class InfFluidGeneratorScreen extends class_465<InfFluidGeneratorMenu> {

    public static final class_2960 TEXTURE =
            new class_2960(InfinityWhat.MOD_ID,
                    "textures/gui/container/inf_fluid_generator.png");
    private static final class_2960 IO_TEXTURE = new class_2960(
            InfinityWhat.MOD_ID, "textures/gui/container/inf_source_io.png");
    private static final class_2960 FACE_TEXTURE = new class_2960(
            InfinityWhat.MOD_ID, "textures/gui/container/inf_source_face.png");
    private static final class_2960 REDSTONE_TEXTURE = new class_2960(
            InfinityWhat.MOD_ID, "textures/gui/container/inf_source_redstone.png");
    private static final class_2960 BATCH_TEXTURE = new class_2960(
            InfinityWhat.MOD_ID, "textures/gui/container/inf_source_batch.png");

    private static final int GUI_WIDTH = 184;
    private static final int GUI_HEIGHT = 178;
    private static final int TEXTURE_WIDTH = GUI_WIDTH * 2;
    private static final int TEXTURE_HEIGHT = GUI_HEIGHT;

    private static final int TEXT_X = 44;
    private static final int TEXT_MAX_WIDTH = GUI_WIDTH - TEXT_X - 12;

    private static final int MAIN_CLEAR_X = 10;
    private static final int MAIN_CLEAR_Y = 68;
    private static final int MAIN_BUTTON_WIDTH = 80;
    private static final int MAIN_BUTTON_HEIGHT = 14;
    private static final int MAIN_IO_X = 94;

    private static final int IO_CLOSE_X = 160;
    private static final int IO_CLOSE_Y = 7;
    private static final int IO_CLOSE_WIDTH = 14;
    private static final int IO_CLOSE_HEIGHT = 12;
    private static final int IO_OUTPUT_X = 10;
    private static final int IO_OUTPUT_Y = 21;
    private static final int IO_OUTPUT_WIDTH = 164;
    private static final int IO_OUTPUT_HEIGHT = 13;
    private static final int IO_RATE_LABEL_BOX_LEFT = 12;
    private static final int IO_RATE_LABEL_BOX_RIGHT = 52;
    private static final int IO_RATE_LABEL_Y = 39;
    private static final int IO_RATE_FIELD_X = 58;
    private static final int IO_RATE_FIELD_RIGHT = 150;
    private static final int IO_RATE_FIELD_Y = 39;
    private static final int IO_RATE_FIELD_HEIGHT = 9;
    private static final int IO_RATE_APPLY_X = 155;
    private static final int IO_RATE_APPLY_Y = 37;
    private static final int IO_RATE_APPLY_WIDTH = 19;
    private static final int IO_RATE_APPLY_HEIGHT = 13;
    private static final int IO_MODE_X = 104;
    private static final int IO_MODE_Y = 7;
    private static final int IO_MODE_WIDTH = 50;
    private static final int IO_MODE_HEIGHT = 12;

    // Shared 3x2 face grid: simple mode toggles the face, advanced mode colors it and opens its
    // detail page on click.
    private static final int IO_SIDE_LEFT_X = 10;
    private static final int IO_SIDE_RIGHT_X = 94;
    private static final int IO_SIDE_WIDTH = 80;
    private static final int IO_SIDE_HEIGHT = 9;
    private static final int[] IO_SIDE_ROW_YS = {52, 63, 74};
    private static final class_2350[][] IO_SIDE_LAYOUT = {
            {class_2350.field_11033, class_2350.field_11036},
            {class_2350.field_11043, class_2350.field_11035},
            {class_2350.field_11039, class_2350.field_11034}
    };
    private static final class_2350[] IO_SIDE_ORDER = class_2350.values();

    private static final int DETAIL_BACK_X = 104;
    private static final int DETAIL_BACK_Y = 7;
    private static final int DETAIL_BACK_WIDTH = 50;
    private static final int DETAIL_BACK_HEIGHT = 12;
    private static final int DETAIL_RATE_LABEL_X = 14;
    private static final int DETAIL_RATE_X = 56;
    private static final int DETAIL_RATE_Y = 39;
    private static final int DETAIL_RATE_HEIGHT = 9;

    private static final int BUTTON_OFF = 0xFF303B42;
    private static final int BUTTON_ON = 0xFF256B43;
    private static final int BUTTON_HOVER = 0xFF456C83;
    private static final int FACE_ON_HOVER = 0xFF2E8050;
    private static final int FACE_OFF_HOVER = 0xFF3C4A52;
    private static final int BUTTON_BORDER = 0xFF070B0E;
    private static final int BUTTON_TEXT = 0xFFF0F5F7;
    private static final int COLOR_TITLE = 0xFFE9F1F4;
    private static final int COLOR_TEXT = 0xFF9FB8C2;

    // Persistent page tabs, drawn just above the GUI's top border so the accepted layout below
    // stays untouched.
    private static final int TAB_START_X = 8;
    private static final int TAB_TOP_Y = -13;
    private static final int TAB_HEIGHT = 13;
    private static final int TAB_GAP = 2;
    private static final int TAB_PADDING = 6;

    private static final int RS_MODE_Y = 21;
    private static final int RS_MODE_WIDTH = 41;
    private static final int RS_MODE_HEIGHT = 13;
    private static final int[] RS_MODE_X = {10, 51, 92, 133};
    private static final int RS_PULSE_ON_LABEL_Y = 39;
    private static final int RS_PULSE_OFF_LABEL_Y = 52;
    private static final int RS_PULSE_ON_FIELD_X = 58;
    private static final int RS_PULSE_ON_FIELD_RIGHT = 150;
    private static final int RS_PULSE_OFF_FIELD_X = 98;
    private static final int RS_PULSE_OFF_FIELD_RIGHT = 170;
    private static final int RS_PULSE_FIELD_HEIGHT = 9;
    private static final int RS_STATUS_Y = 65;
    private static final int RS_NOTE_Y = 78;
    private static final int RS_HELP_Y = 97;
    private static final int RS_HELP_LINE = 11;

    private static final int BATCH_LABEL_BOX_LEFT = 10;
    private static final int BATCH_LABEL_BOX_WIDTH = 42;
    private static final int BATCH_LABEL_Y = 39;
    private static final int BATCH_FIELD_X = 58;
    private static final int BATCH_FIELD_RIGHT = 150;
    private static final int BATCH_INFO_Y = 54;
    private static final int BATCH_NOTE_Y = 67;
    private static final int BATCH_HELP_Y = 97;
    private static final int BATCH_HELP_LINE = 11;

    private GeneratorPage page = GeneratorPage.MAIN;
    private boolean advancedMode;
    private int faceDetail = -1;
    private class_342 outputRateField;
    private final class_342[] sideRateFields = new class_342[IO_SIDE_ORDER.length];
    private class_342 pulseOnField;
    private class_342 pulseOffField;
    private class_342 batchSizeField;
    /** Field the player is currently typing in; protected from any server-driven refresh. */
    private class_342 editingField;
    private int refreshCooldown;
    private RateUnit rateUnit = RateUnit.PER_TICK;

    public InfFluidGeneratorScreen(InfFluidGeneratorMenu menu, class_1661 inventory, class_2561 title) {
        super(menu, inventory, title);
        this.field_2792 = GUI_WIDTH;
        this.field_2779 = GUI_HEIGHT;
        this.field_25267 = 12;
        this.field_25268 = 8;
        this.field_25269 = 12;
        this.field_25270 = 86;
    }

    @Override
    protected void method_25426() {
        super.method_25426();
        this.outputRateField = new class_342(this.field_22793,
                this.field_2776 + IO_RATE_FIELD_X, this.field_2800 + IO_RATE_FIELD_Y,
                IO_RATE_FIELD_RIGHT - IO_RATE_FIELD_X, IO_RATE_FIELD_HEIGHT,
                new class_2588("gui." + InfinityWhat.MOD_ID + ".io.rate.input"));
        this.outputRateField.method_1880(32);
        this.outputRateField.method_1868(BUTTON_TEXT);
        this.outputRateField.method_1858(false);
        this.outputRateField.method_1862(isIoPage());
        this.method_25429(this.outputRateField);

        for (int i = 0; i < this.sideRateFields.length; i++) {
            class_342 field = new class_342(this.field_22793,
                    this.field_2776 + DETAIL_RATE_X, this.field_2800 + DETAIL_RATE_Y,
                    IO_RATE_FIELD_RIGHT - DETAIL_RATE_X, DETAIL_RATE_HEIGHT,
                    new class_2588("gui." + InfinityWhat.MOD_ID + ".io.side.rate.input"));
            field.method_1880(32);
            field.method_1868(BUTTON_TEXT);
            field.method_1858(false);
            field.method_1862(false);
            this.sideRateFields[i] = field;
            this.method_25429(field);
        }
        this.pulseOnField = createPulseField(
                RS_PULSE_ON_FIELD_X, RS_PULSE_ON_FIELD_RIGHT, RS_PULSE_ON_LABEL_Y);
        this.pulseOffField = createPulseField(
                RS_PULSE_OFF_FIELD_X, RS_PULSE_OFF_FIELD_RIGHT, RS_PULSE_OFF_LABEL_Y);
        this.batchSizeField = new class_342(this.field_22793,
                this.field_2776 + BATCH_FIELD_X, this.field_2800 + BATCH_LABEL_Y,
                BATCH_FIELD_RIGHT - BATCH_FIELD_X, RS_PULSE_FIELD_HEIGHT,
                new class_2588("gui." + InfinityWhat.MOD_ID + ".batch.input"));
        this.batchSizeField.method_1880(2);
        this.batchSizeField.method_1868(BUTTON_TEXT);
        this.batchSizeField.method_1858(false);
        this.batchSizeField.method_1862(false);
        this.method_25429(this.batchSizeField);
        setPage(GeneratorPage.MAIN, -1);
    }

    private class_342 createPulseField(int x, int right, int y) {
        class_342 field = new class_342(this.field_22793,
                this.field_2776 + x, this.field_2800 + y,
                right - x, RS_PULSE_FIELD_HEIGHT,
                new class_2588("gui." + InfinityWhat.MOD_ID + ".redstone.pulse.input"));
        field.method_1880(5);
        field.method_1868(BUTTON_TEXT);
        field.method_1858(false);
        field.method_1862(false);
        this.method_25429(field);
        return field;
    }

    private void refreshOutputRateFields() {
        boolean mixed = this.field_2797.hasMixedSideRates();
        if (!this.outputRateField.method_25370() && this.outputRateField != this.editingField) {
            this.outputRateField.method_1852(mixed ? "" : formatUnitRate(this.field_2797.getUniformSideRateMb()));
            this.outputRateField.method_1887(mixed
                    ? new class_2588("gui." + InfinityWhat.MOD_ID + ".io.rate.mixed")
                            .getString()
                    : "");
        }
        for (int i = 0; i < this.sideRateFields.length; i++) {
            class_342 field = this.sideRateFields[i];
            if (!field.method_25370() && field != this.editingField) {
                field.method_1852(formatUnitRate(this.field_2797.getSideRateMb(IO_SIDE_ORDER[i])));
            }
        }
        if (!this.pulseOnField.method_25370() && this.pulseOnField != this.editingField) {
            this.pulseOnField.method_1852(Integer.toString(this.field_2797.getPulseOnTicks()));
        }
        if (!this.pulseOffField.method_25370() && this.pulseOffField != this.editingField) {
            this.pulseOffField.method_1852(Integer.toString(this.field_2797.getPulseOffTicks()));
        }
        if (!this.batchSizeField.method_25370() && this.batchSizeField != this.editingField) {
            this.batchSizeField.method_1852(Integer.toString(this.field_2797.getBatchSize()));
        }
    }

    private String rateLabelText() {
        return new class_2588("gui." + InfinityWhat.MOD_ID + ".io.rate.label").getString()
                + this.rateUnit.suffix();
    }

    private String formatUnitRate(long perTickMb) {
        return formatOutputRate(this.rateUnit.fromPerTick(perTickMb));
    }

    private boolean isInsideRateLabel(int x, int y, boolean detailPage) {
        if (detailPage) {
            return isInside(x, y, DETAIL_RATE_LABEL_X, DETAIL_RATE_Y - 1,
                    this.field_22793.method_1727(rateLabelText()), 10);
        }
        return isInside(x, y, IO_RATE_LABEL_BOX_LEFT, IO_RATE_LABEL_Y - 1,
                IO_RATE_LABEL_BOX_RIGHT - IO_RATE_LABEL_BOX_LEFT, 10);
    }

    private boolean isHoveringRateLabel(int mouseX, int mouseY, boolean detailPage) {
        return isInsideRateLabel(mouseX - this.field_2776, mouseY - this.field_2800, detailPage);
    }

    private void cycleRateUnit() {
        this.outputRateField.method_1876(false);
        for (class_342 field : this.sideRateFields) {
            field.method_1876(false);
        }
        this.editingField = null;
        this.rateUnit = this.rateUnit.next();
        refreshOutputRateFields();
    }

    private void setPage(GeneratorPage page, int faceDetail) {
        clearEditingField();
        this.page = page;
        this.faceDetail = page == GeneratorPage.FACE_DETAIL ? faceDetail : -1;
        this.field_2797.setPlayerSlotsVisible(page.showsInventory());
        if (page == GeneratorPage.MAIN) {
            this.outputRateField.method_1876(false);
        }
        refreshOutputRateFields();
        updateFieldVisibility();
    }

    private boolean isIoPage() {
        return this.page.isIoPage();
    }

    private boolean isFaceDetailPage() {
        return this.page.isFaceDetail();
    }

    private void updateFieldVisibility() {
        boolean ioList = this.page == GeneratorPage.IO_LIST;
        boolean redstone = this.page.isRedstone();
        boolean batch = this.page.isBatch();
        this.outputRateField.method_1862(ioList);
        if (!ioList) {
            this.outputRateField.method_1876(false);
        }
        this.pulseOnField.method_1862(redstone);
        this.pulseOffField.method_1862(redstone);
        if (!redstone) {
            this.pulseOnField.method_1876(false);
            this.pulseOffField.method_1876(false);
        }
        this.batchSizeField.method_1862(batch);
        if (!batch) {
            this.batchSizeField.method_1876(false);
        }
        updateSideFieldVisibility();
    }

    private void updateSideFieldVisibility() {
        for (int i = 0; i < this.sideRateFields.length; i++) {
            class_342 field = this.sideRateFields[i];
            boolean show = isFaceDetailPage() && this.faceDetail == i;
            if (show) {
                field.method_16872(this.field_2776 + DETAIL_RATE_X);
                field.field_22761 = this.field_2800 + DETAIL_RATE_Y;
                field.method_25358(IO_RATE_FIELD_RIGHT - DETAIL_RATE_X);
            }
            field.method_1862(show);
            if (!show) {
                field.method_1876(false);
            }
        }
    }

    /** The visible input field under the given GUI-relative point, or null. */
    private class_342 inputFieldAt(int x, int y) {
        if (this.page == GeneratorPage.IO_LIST
                && isInside(x, y, IO_RATE_FIELD_X, IO_RATE_FIELD_Y,
                        IO_RATE_FIELD_RIGHT - IO_RATE_FIELD_X, IO_RATE_FIELD_HEIGHT)) {
            return this.outputRateField;
        }
        if (this.page.isFaceDetail()
                && isInside(x, y, DETAIL_RATE_X, DETAIL_RATE_Y,
                        IO_RATE_FIELD_RIGHT - DETAIL_RATE_X, DETAIL_RATE_HEIGHT)) {
            return this.sideRateFields[this.faceDetail];
        }
        if (this.page.isRedstone()) {
            if (isInside(x, y, RS_PULSE_ON_FIELD_X, RS_PULSE_ON_LABEL_Y,
                    RS_PULSE_ON_FIELD_RIGHT - RS_PULSE_ON_FIELD_X, RS_PULSE_FIELD_HEIGHT)) {
                return this.pulseOnField;
            }
            if (isInside(x, y, RS_PULSE_OFF_FIELD_X, RS_PULSE_OFF_LABEL_Y,
                    RS_PULSE_OFF_FIELD_RIGHT - RS_PULSE_OFF_FIELD_X, RS_PULSE_FIELD_HEIGHT)) {
                return this.pulseOffField;
            }
        }
        if (this.page.isBatch()
                && isInside(x, y, BATCH_FIELD_X, BATCH_LABEL_Y,
                        BATCH_FIELD_RIGHT - BATCH_FIELD_X, RS_PULSE_FIELD_HEIGHT)) {
            return this.batchSizeField;
        }
        return null;
    }

    private void clearEditingField() {
        if (this.editingField != null) {
            this.editingField.method_1876(false);
            this.editingField = null;
            this.refreshCooldown = 10;
        }
    }

    @Override
    protected void method_2389(class_4587 pose, float partialTick, int mouseX, int mouseY) {
        RenderSystem.color4f(1.0F, 1.0F, 1.0F, 1.0F);
        if (this.page.isSecondary()) {
            class_2960 texture = isFaceDetailPage() ? FACE_TEXTURE
                    : this.page.isRedstone() ? REDSTONE_TEXTURE
                    : this.page.isBatch() ? BATCH_TEXTURE : IO_TEXTURE;
            this.field_22787.method_1531().method_22813(texture);
            class_332.method_25290(pose, this.field_2776, this.field_2800, 0.0F, 0.0F,
                    GUI_WIDTH, GUI_HEIGHT, GUI_WIDTH, GUI_HEIGHT);
        } else {
            this.field_22787.method_1531().method_22813(TEXTURE);
            class_332.method_25290(pose, this.field_2776, this.field_2800, 0.0F, 0.0F,
                    this.field_2792, this.field_2779, TEXTURE_WIDTH, TEXTURE_HEIGHT);
        }
        if (this.page == GeneratorPage.MAIN) {
            renderFluid(pose);
        }
    }

    private void renderFluid(class_4587 pose) {
        class_3611 fluid = this.field_2797.getStoredFluid();
        if (fluid == class_3612.field_15906) {
            return;
        }

        FluidRenderHandler handler = FluidRenderHandlerRegistry.INSTANCE.get(fluid);
        if (handler == null) {
            return;
        }
        class_3610 state = fluid.method_15785();
        class_2338 tankPos = this.field_2797.getBlockEntity().method_11016();
        class_1058[] sprites = handler.getFluidSprites(this.field_22787.field_1687, tankPos, state);
        if (sprites == null || sprites.length == 0 || sprites[0] == null) {
            return;
        }
        class_1058 sprite = sprites[0];

        int fill = Math.round(InfFluidGeneratorMenu.TANK_HEIGHT * this.field_2797.getFillRatio());
        if (fill <= 0) {
            return;
        }

        int tint = handler.getFluidColor(this.field_22787.field_1687, tankPos, state);
        float alpha = ((tint >> 24) & 0xFF) / 255.0F;
        if (alpha <= 0.0F) {
            alpha = 1.0F;
        }
        float red = ((tint >> 16) & 0xFF) / 255.0F;
        float green = ((tint >> 8) & 0xFF) / 255.0F;
        float blue = (tint & 0xFF) / 255.0F;

        int x = this.field_2776 + InfFluidGeneratorMenu.TANK_X;
        int yBottom = this.field_2800 + InfFluidGeneratorMenu.TANK_Y + InfFluidGeneratorMenu.TANK_HEIGHT;
        int yTop = yBottom - fill;
        int tile = Math.max(1, sprite.method_4595());

        // Render the fluid at native texel scale and clip it to the framed tank interior.
        // 1.16.5 has no colour-tinting sprite blit overload, so each tile is drawn as a
        // POSITION_TEX_COLOR quad with the fluid tint baked into the vertex colours.
        RenderSystem.color4f(1.0F, 1.0F, 1.0F, 1.0F);
        enableScissor(x, yTop, x + InfFluidGeneratorMenu.TANK_WIDTH, yBottom);
        for (int drawn = 0; drawn < fill; drawn += tile) {
            int tileY = yBottom - drawn - tile;
            blitSpriteTinted(pose, sprite, x, tileY,
                    InfFluidGeneratorMenu.TANK_WIDTH, tile, red, green, blue, alpha);
        }
        // scissor disabled on this 1.16 version
    }

    /** 1.16.5 has no tinted sprite blit; draw the sprite as a POSITION_TEX_COLOR quad. */
    private void blitSpriteTinted(class_4587 pose, class_1058 sprite,
                                  int x, int y, int width, int height,
                                  float red, float green, float blue, float alpha) {
        RenderSystem.color4f(1.0F, 1.0F, 1.0F, 1.0F);
        this.field_22787.method_1531().method_22813(sprite.method_24119().method_24106());
        class_1159 matrix = pose.method_23760().method_23761();
        class_287 buffer = class_289.method_1348().method_1349();
        buffer.method_1328(7, class_290.field_1575);
        float u0 = sprite.method_4594();
        float u1 = sprite.method_4577();
        float v0 = sprite.method_4593();
        float v1 = sprite.method_4575();
        float z = this.method_25305();
        // POSITION_TEX_COLOR 的元素顺序是 Position → UV0 → Color，调用顺序必须一致。
        buffer.method_22918(matrix, x, y + height, z)
                .method_22913(u0, v1).method_22915(red, green, blue, alpha).method_1344();
        buffer.method_22918(matrix, x + width, y + height, z)
                .method_22913(u1, v1).method_22915(red, green, blue, alpha).method_1344();
        buffer.method_22918(matrix, x + width, y, z)
                .method_22913(u1, v0).method_22915(red, green, blue, alpha).method_1344();
        buffer.method_22918(matrix, x, y, z)
                .method_22913(u0, v0).method_22915(red, green, blue, alpha).method_1344();
        class_289.method_1348().method_1350();
    }

    /** Clips to a GUI-scaled rectangle; 1.18.2 only exposes the raw framebuffer form. */
    private void enableScissor(int x1, int y1, int x2, int y2) {
        class_1041 window = this.field_22787.method_22683();
        int height = window.method_4506();
        double scale = window.method_4495();
        // scissor disabled on this 1.16 version
    }

    @Override
    protected void method_2388(class_4587 pose, int mouseX, int mouseY) {
        if (this.page == GeneratorPage.MAIN) {
            this.field_22793.method_30883(pose, this.field_22785, this.field_25267, this.field_25268, COLOR_TITLE);
            this.field_22793.method_30883(pose, this.field_17410.method_5476(),
                    this.field_25269, this.field_25270, COLOR_TITLE);
        }
    }

    @Override
    public void method_25394(class_4587 pose, int mouseX, int mouseY, float partialTick) {
        if (this.editingField != null && this.editingField.method_1885()
                && !this.editingField.method_25370()) {
            this.editingField.method_1876(true);
        }
        this.method_25420(pose);
        // Keep JEI, FTB and other third-party controls in their original screen coordinates.
        super.method_25394(pose, mouseX, mouseY, partialTick);

        if (this.page.isSecondary()) {
            if (this.refreshCooldown > 0) {
                this.refreshCooldown--;
            } else {
                refreshOutputRateFields();
            }
        }
        if (isIoPage()) {
            renderIoPage(pose, mouseX, mouseY);
            this.outputRateField.method_25394(pose, mouseX, mouseY, partialTick);
            for (class_342 field : this.sideRateFields) {
                field.method_25394(pose, mouseX, mouseY, partialTick);
            }
        } else if (this.page.isRedstone()) {
            renderRedstonePage(pose, mouseX, mouseY);
            this.pulseOnField.method_25394(pose, mouseX, mouseY, partialTick);
            this.pulseOffField.method_25394(pose, mouseX, mouseY, partialTick);
        } else if (this.page.isBatch()) {
            renderBatchPage(pose, mouseX, mouseY);
            this.batchSizeField.method_25394(pose, mouseX, mouseY, partialTick);
        } else {
            renderFluidInfo(pose);
            renderMainButtons(pose, mouseX, mouseY);
        }

        renderTabs(pose, mouseX, mouseY);
        this.method_2380(pose, mouseX, mouseY);
        renderControlTooltip(pose, mouseX, mouseY);
    }

    private void renderTabs(class_4587 pose, int mouseX, int mouseY) {
        drawTab(pose, TAB_START_X, mainTabWidth(), mainTabLabel(),
                this.page == GeneratorPage.MAIN, mouseX, mouseY);
        drawTab(pose, ioTabX(), tabWidth(ioTabLabel()), ioTabLabel(),
                isIoPage(), mouseX, mouseY);
        drawTab(pose, redstoneTabX(), tabWidth(redstoneTabLabel()), redstoneTabLabel(),
                this.page.isRedstone(), mouseX, mouseY);
        drawTab(pose, batchTabX(), tabWidth(batchTabLabel()), batchTabLabel(),
                this.page.isBatch(), mouseX, mouseY);
    }

    private class_2561 mainTabLabel() {
        return new class_2588("gui." + InfinityWhat.MOD_ID + ".page.main");
    }

    private class_2561 ioTabLabel() {
        return new class_2588("gui." + InfinityWhat.MOD_ID + ".page.io");
    }

    private class_2561 redstoneTabLabel() {
        return new class_2588("gui." + InfinityWhat.MOD_ID + ".page.redstone");
    }

    private class_2561 batchTabLabel() {
        return new class_2588("gui." + InfinityWhat.MOD_ID + ".page.batch");
    }

    private int mainTabWidth() {
        return tabWidth(mainTabLabel());
    }

    private int ioTabX() {
        return TAB_START_X + mainTabWidth() + TAB_GAP;
    }

    private int redstoneTabX() {
        return ioTabX() + tabWidth(ioTabLabel()) + TAB_GAP;
    }

    private int batchTabX() {
        return redstoneTabX() + tabWidth(redstoneTabLabel()) + TAB_GAP;
    }

    private int tabWidth(class_2561 label) {
        return this.field_22793.method_27525(label) + TAB_PADDING * 2;
    }

    private void drawTab(class_4587 pose, int x, int width, class_2561 label,
                         boolean active, int mouseX, int mouseY) {
        int absoluteX = this.field_2776 + x;
        int absoluteY = this.field_2800 + TAB_TOP_Y;
        boolean hovered = isHovering(x, TAB_TOP_Y, width, TAB_HEIGHT, mouseX, mouseY);
        class_332.method_25294(pose, absoluteX - 1, absoluteY - 1, absoluteX + width + 1,
                absoluteY + TAB_HEIGHT, BUTTON_BORDER);
        int fill = hovered ? BUTTON_HOVER : (active ? BUTTON_ON : BUTTON_OFF);
        class_332.method_25294(pose, absoluteX, absoluteY, absoluteX + width,
                absoluteY + TAB_HEIGHT, fill);
        class_332.method_27534(pose, this.field_22793, label,
                absoluteX + width / 2, absoluteY + (TAB_HEIGHT - 8) / 2, BUTTON_TEXT);
    }

    private void renderFluidInfo(class_4587 pose) {
        class_3611 fluid = this.field_2797.getStoredFluid();
        if (fluid == class_3612.field_15906) {
            this.field_22793.method_30883(pose,
                    new class_2588("gui." + InfinityWhat.MOD_ID + ".empty"),
                    this.field_2776 + TEXT_X, this.field_2800 + 27, COLOR_TEXT);
            return;
        }

        class_2960 key = class_2378.field_11154.method_10221(fluid);
        String id = key == null ? "unknown" : key.toString();
        String amount;
        if (this.field_2797.isInfinite()) {
            amount = this.field_2797.getAmount() + " B";
        } else {
            amount = formatBuckets(this.field_2797.getAmount()) + " / "
                    + formatBuckets(InfinityWhatConfig.finiteCapacity()) + " B";
        }

        drawTruncated(pose,
                new class_2588("gui." + InfinityWhat.MOD_ID + ".fluid_name",
                        fluidDisplayName(fluid)),
                21, COLOR_TITLE);
        drawTruncated(pose,
                new class_2588("gui." + InfinityWhat.MOD_ID + ".fluid_id", id),
                34, COLOR_TEXT);
        drawTruncated(pose,
                new class_2588("gui." + InfinityWhat.MOD_ID + ".amount", amount),
                47, COLOR_TEXT);
    }

    /** 1.16.5 has no fluid display-name API; vanilla fluids can use their bucket item name. */
    private class_2561 fluidDisplayName(class_3611 fluid) {
        class_1792 bucket = fluid.method_15774();
        if (bucket != class_1802.field_8162 && bucket != class_1802.field_8550) {
            return new class_1799(bucket).method_7964();
        }
        class_2960 key = class_2378.field_11154.method_10221(fluid);
        return new class_2585(key == null ? "unknown" : key.toString());
    }

    private String formatBuckets(long millibuckets) {
        return BigDecimal.valueOf(millibuckets)
                .divide(BigDecimal.valueOf(1_000))
                .stripTrailingZeros()
                .toPlainString();
    }

    private String formatOutputRate(long millibuckets) {
        if (millibuckets % 1_000L == 0) {
            return formatBuckets(millibuckets) + " B";
        }
        return millibuckets + " mB";
    }

    private String truncate(String value, int maxWidth) {
        if (this.field_22793.method_1727(value) > maxWidth) {
            return this.field_22793.method_27523(value, maxWidth - this.field_22793.method_1727("...")) + "...";
        }
        return value;
    }

    private void drawTruncated(class_4587 pose, class_2561 text, int y, int color) {
        String value = text.getString();
        if (this.field_22793.method_1727(value) > TEXT_MAX_WIDTH) {
            value = this.field_22793.method_27523(value, TEXT_MAX_WIDTH - this.field_22793.method_1727("...")) + "...";
        }
        this.field_22793.method_1729(pose, value, this.field_2776 + TEXT_X, this.field_2800 + y, color);
    }

    private void renderMainButtons(class_4587 pose, int mouseX, int mouseY) {
        drawButton(pose, MAIN_CLEAR_X, MAIN_CLEAR_Y, MAIN_BUTTON_WIDTH, MAIN_BUTTON_HEIGHT,
                new class_2588("gui." + InfinityWhat.MOD_ID + ".fluid.clear"), false,
                isHovering(MAIN_CLEAR_X, MAIN_CLEAR_Y, MAIN_BUTTON_WIDTH, MAIN_BUTTON_HEIGHT, mouseX, mouseY));
        drawButton(pose, MAIN_IO_X, MAIN_CLEAR_Y, MAIN_BUTTON_WIDTH, MAIN_BUTTON_HEIGHT,
                new class_2588("gui." + InfinityWhat.MOD_ID + ".fluid.io.open"), false,
                isHovering(MAIN_IO_X, MAIN_CLEAR_Y, MAIN_BUTTON_WIDTH, MAIN_BUTTON_HEIGHT, mouseX, mouseY));
    }

    private void renderIoPage(class_4587 pose, int mouseX, int mouseY) {
        if (isFaceDetailPage()) {
            renderFaceDetail(pose, mouseX, mouseY);
        } else {
            renderIoList(pose, mouseX, mouseY);
        }
    }

    private void renderIoList(class_4587 pose, int mouseX, int mouseY) {
        String title = new class_2588("gui." + InfinityWhat.MOD_ID + ".io.title_total",
                formatUnitRate(this.field_2797.getTotalEffectiveRateMb()) + this.rateUnit.suffix())
                .getString();
        this.field_22793.method_1729(pose, truncate(title, IO_MODE_X - 16),
                this.field_2776 + 12, this.field_2800 + 8, BUTTON_TEXT);
        drawButton(pose, IO_MODE_X, IO_MODE_Y, IO_MODE_WIDTH, IO_MODE_HEIGHT,
                new class_2588("gui." + InfinityWhat.MOD_ID + ".io.mode."
                        + (this.advancedMode ? "simple" : "advanced")), false,
                isHovering(IO_MODE_X, IO_MODE_Y, IO_MODE_WIDTH, IO_MODE_HEIGHT, mouseX, mouseY));

        drawButton(pose, IO_CLOSE_X, IO_CLOSE_Y, IO_CLOSE_WIDTH, IO_CLOSE_HEIGHT,
                new class_2588("gui." + InfinityWhat.MOD_ID + ".fluid.io.back"), false,
                isHovering(IO_CLOSE_X, IO_CLOSE_Y, IO_CLOSE_WIDTH, IO_CLOSE_HEIGHT, mouseX, mouseY));
        drawButton(pose, IO_OUTPUT_X, IO_OUTPUT_Y, IO_OUTPUT_WIDTH, IO_OUTPUT_HEIGHT,
                new class_2588("gui." + InfinityWhat.MOD_ID + ".fluid.io.output."
                        + (this.field_2797.isOutputEnabled() ? "on" : "off")),
                this.field_2797.isOutputEnabled(),
                isHovering(IO_OUTPUT_X, IO_OUTPUT_Y, IO_OUTPUT_WIDTH, IO_OUTPUT_HEIGHT, mouseX, mouseY));

        String rateLabel = rateLabelText();
        int rateLabelX = IO_RATE_LABEL_BOX_LEFT + (IO_RATE_LABEL_BOX_RIGHT - IO_RATE_LABEL_BOX_LEFT
                - this.field_22793.method_1727(rateLabel)) / 2;
        this.field_22793.method_1729(pose, rateLabel,
                this.field_2776 + rateLabelX, this.field_2800 + IO_RATE_LABEL_Y,
                isHoveringRateLabel(mouseX, mouseY, false) ? 0xFFFFD27F : BUTTON_TEXT);
        drawButton(pose, IO_RATE_APPLY_X, IO_RATE_APPLY_Y,
                IO_RATE_APPLY_WIDTH, IO_RATE_APPLY_HEIGHT, new class_2585("✓"), false,
                isHovering(IO_RATE_APPLY_X, IO_RATE_APPLY_Y, IO_RATE_APPLY_WIDTH,
                        IO_RATE_APPLY_HEIGHT, mouseX, mouseY));

        for (int row = 0; row < IO_SIDE_LAYOUT.length; row++) {
            for (int column = 0; column < IO_SIDE_LAYOUT[row].length; column++) {
                class_2350 direction = IO_SIDE_LAYOUT[row][column];
                int x = column == 0 ? IO_SIDE_LEFT_X : IO_SIDE_RIGHT_X;
                int y = IO_SIDE_ROW_YS[row];
                boolean enabled = this.field_2797.isOutputSideEnabled(direction);
                boolean hovered = isHovering(x, y, IO_SIDE_WIDTH, IO_SIDE_HEIGHT, mouseX, mouseY);
                if (this.advancedMode) {
                    drawFaceButton(pose, x, y, IO_SIDE_WIDTH, IO_SIDE_HEIGHT,
                            direction, enabled, hovered);
                } else {
                    drawButton(pose, x, y, IO_SIDE_WIDTH, IO_SIDE_HEIGHT,
                            new class_2588("gui." + InfinityWhat.MOD_ID + ".fluid.io.side."
                                    + direction.method_10151() + (enabled ? ".on" : ".off")),
                            enabled, hovered);
                }
            }
        }
    }

    private void renderFaceDetail(class_4587 pose, int mouseX, int mouseY) {
        class_2350 direction = IO_SIDE_ORDER[this.faceDetail];
        String title = new class_2588("gui." + InfinityWhat.MOD_ID + ".io.detail.title",
                new class_2588("gui." + InfinityWhat.MOD_ID + ".io.side.short."
                        + direction.method_10151())).getString();
        this.field_22793.method_1729(pose, truncate(title, DETAIL_BACK_X - 16),
                this.field_2776 + 12, this.field_2800 + 8, BUTTON_TEXT);
        drawButton(pose, DETAIL_BACK_X, DETAIL_BACK_Y, DETAIL_BACK_WIDTH, DETAIL_BACK_HEIGHT,
                new class_2588("gui." + InfinityWhat.MOD_ID + ".io.detail.back"), false,
                isHovering(DETAIL_BACK_X, DETAIL_BACK_Y, DETAIL_BACK_WIDTH, DETAIL_BACK_HEIGHT,
                        mouseX, mouseY));
        drawButton(pose, IO_CLOSE_X, IO_CLOSE_Y, IO_CLOSE_WIDTH, IO_CLOSE_HEIGHT,
                new class_2588("gui." + InfinityWhat.MOD_ID + ".fluid.io.back"), false,
                isHovering(IO_CLOSE_X, IO_CLOSE_Y, IO_CLOSE_WIDTH, IO_CLOSE_HEIGHT, mouseX, mouseY));
        drawButton(pose, IO_OUTPUT_X, IO_OUTPUT_Y, IO_OUTPUT_WIDTH, IO_OUTPUT_HEIGHT,
                new class_2588("gui." + InfinityWhat.MOD_ID + ".io.detail.output."
                        + (this.field_2797.isOutputSideEnabled(direction) ? "on" : "off")),
                this.field_2797.isOutputSideEnabled(direction), isHovering(IO_OUTPUT_X, IO_OUTPUT_Y,
                        IO_OUTPUT_WIDTH, IO_OUTPUT_HEIGHT, mouseX, mouseY));
        this.field_22793.method_1729(pose, rateLabelText(),
                this.field_2776 + DETAIL_RATE_LABEL_X, this.field_2800 + DETAIL_RATE_Y,
                isHoveringRateLabel(mouseX, mouseY, true) ? 0xFFFFD27F : BUTTON_TEXT);
        drawButton(pose, IO_RATE_APPLY_X, IO_RATE_APPLY_Y,
                IO_RATE_APPLY_WIDTH, IO_RATE_APPLY_HEIGHT,
                new class_2585("✓"), false, isHovering(IO_RATE_APPLY_X, IO_RATE_APPLY_Y,
                        IO_RATE_APPLY_WIDTH, IO_RATE_APPLY_HEIGHT, mouseX, mouseY));

        class_2338 pos = this.field_2797.getBlockEntity().method_11016().method_10093(direction);
        this.field_22793.method_1729(pose, truncate(new class_2588(
                        "gui." + InfinityWhat.MOD_ID + ".io.detail.facing", getNeighborName(direction)).getString(),
                        GUI_WIDTH - 24), this.field_2776 + 12, this.field_2800 + 56, BUTTON_TEXT);
        this.field_22793.method_1729(pose, truncate(new class_2588(
                        "gui." + InfinityWhat.MOD_ID + ".io.detail.id", getNeighborId(direction)).getString(),
                        GUI_WIDTH - 24), this.field_2776 + 12, this.field_2800 + 70, COLOR_TEXT);
        this.field_22793.method_1729(pose, new class_2588("gui." + InfinityWhat.MOD_ID + ".io.detail.pos",
                        pos.method_10263(), pos.method_10264(), pos.method_10260()).getString(),
                this.field_2776 + 12, this.field_2800 + 84, COLOR_TEXT);
        this.field_22793.method_30883(pose,
                new class_2588("gui." + InfinityWhat.MOD_ID + ".io.detail.hint"),
                this.field_2776 + 12, this.field_2800 + 137, COLOR_TEXT);
    }

    private void renderRedstonePage(class_4587 pose, int mouseX, int mouseY) {
        this.field_22793.method_1729(pose,
                truncate(new class_2588(
                        "gui." + InfinityWhat.MOD_ID + ".redstone.title").getString(),
                        IO_MODE_X - 16),
                this.field_2776 + 12, this.field_2800 + 8, BUTTON_TEXT);
        RedstoneMode mode = this.field_2797.getRedstoneMode();
        RedstoneMode[] modes = RedstoneMode.values();
        for (int i = 0; i < modes.length && i < RS_MODE_X.length; i++) {
            drawModeButton(pose, i, new class_2588("gui." + InfinityWhat.MOD_ID
                    + ".redstone.mode." + modes[i].key()), mode == modes[i], mouseX, mouseY);
        }
        drawCenteredInBox(pose,
                new class_2588("gui." + InfinityWhat.MOD_ID + ".redstone.pulse.on"),
                12, 40, RS_PULSE_ON_LABEL_Y);
        drawCenteredInBox(pose,
                new class_2588("gui." + InfinityWhat.MOD_ID + ".redstone.pulse.off"),
                10, 80, RS_PULSE_OFF_LABEL_Y);
        drawButton(pose, IO_RATE_APPLY_X, IO_RATE_APPLY_Y,
                IO_RATE_APPLY_WIDTH, IO_RATE_APPLY_HEIGHT,
                new class_2585("✓"), false, isHovering(IO_RATE_APPLY_X, IO_RATE_APPLY_Y,
                        IO_RATE_APPLY_WIDTH, IO_RATE_APPLY_HEIGHT, mouseX, mouseY));
        this.field_22793.method_1729(pose, truncate(redstoneStatus().getString(), 74),
                this.field_2776 + 14, this.field_2800 + RS_STATUS_Y, redstoneStatusColor());
        this.field_22793.method_1729(pose, truncate(new class_2588("gui." + InfinityWhat.MOD_ID
                        + ".redstone.comparator",
                        this.field_2797.getBlockEntity().getComparatorOutput()).getString(), 74),
                this.field_2776 + 98, this.field_2800 + RS_STATUS_Y, COLOR_TEXT);
        this.field_22793.method_1729(pose, truncate(new class_2588("gui." + InfinityWhat.MOD_ID
                        + ".redstone.pulse.note").getString(), 74),
                this.field_2776 + 14, this.field_2800 + RS_NOTE_Y, COLOR_TEXT);
        this.field_22793.method_1729(pose, truncate(new class_2588("gui." + InfinityWhat.MOD_ID
                        + ".redstone.pulse.range").getString(), 74),
                this.field_2776 + 98, this.field_2800 + RS_NOTE_Y, COLOR_TEXT);
        drawButton(pose, IO_CLOSE_X, IO_CLOSE_Y, IO_CLOSE_WIDTH, IO_CLOSE_HEIGHT,
                new class_2585("×"), false, isHovering(IO_CLOSE_X, IO_CLOSE_Y,
                        IO_CLOSE_WIDTH, IO_CLOSE_HEIGHT, mouseX, mouseY));
        for (int i = 0; i < 6; i++) {
            this.field_22793.method_1729(pose, truncate(new class_2588("gui." + InfinityWhat.MOD_ID
                            + ".redstone.help." + (i + 1)).getString(), 158),
                    this.field_2776 + 14, this.field_2800 + RS_HELP_Y + i * RS_HELP_LINE,
                    COLOR_TEXT);
        }
    }

    private void renderBatchPage(class_4587 pose, int mouseX, int mouseY) {
        this.field_22793.method_1729(pose,
                truncate(new class_2588(
                        "gui." + InfinityWhat.MOD_ID + ".batch.title").getString(),
                        IO_MODE_X - 16),
                this.field_2776 + 12, this.field_2800 + 8, BUTTON_TEXT);
        drawCenteredInBox(pose,
                new class_2588("gui." + InfinityWhat.MOD_ID + ".batch.label"),
                BATCH_LABEL_BOX_LEFT, BATCH_LABEL_BOX_WIDTH, BATCH_LABEL_Y);
        drawButton(pose, IO_RATE_APPLY_X, IO_RATE_APPLY_Y,
                IO_RATE_APPLY_WIDTH, IO_RATE_APPLY_HEIGHT,
                new class_2585("✓"), false, isHovering(IO_RATE_APPLY_X, IO_RATE_APPLY_Y,
                        IO_RATE_APPLY_WIDTH, IO_RATE_APPLY_HEIGHT, mouseX, mouseY));
        this.field_22793.method_1729(pose, truncate(new class_2588("gui." + InfinityWhat.MOD_ID
                        + ".batch.info.period", this.field_2797.getBatchSize()).getString(), 77),
                this.field_2776 + 12, this.field_2800 + BATCH_INFO_Y, BUTTON_TEXT);
        this.field_22793.method_1729(pose, truncate(new class_2588("gui." + InfinityWhat.MOD_ID
                        + ".batch.info.burst", formatOutputRate(
                                (long) this.field_2797.getBatchSize() * this.field_2797.getTotalEffectiveRateMb())).getString(), 77),
                this.field_2776 + 96, this.field_2800 + BATCH_INFO_Y, BUTTON_TEXT);
        this.field_22793.method_1729(pose, truncate(new class_2588("gui." + InfinityWhat.MOD_ID
                        + ".batch.note.once").getString(), 77),
                this.field_2776 + 12, this.field_2800 + BATCH_NOTE_Y, COLOR_TEXT);
        this.field_22793.method_1729(pose, truncate(new class_2588("gui." + InfinityWhat.MOD_ID
                        + ".batch.note.gated").getString(), 77),
                this.field_2776 + 96, this.field_2800 + BATCH_NOTE_Y, COLOR_TEXT);
        drawButton(pose, IO_CLOSE_X, IO_CLOSE_Y, IO_CLOSE_WIDTH, IO_CLOSE_HEIGHT,
                new class_2585("×"), false, isHovering(IO_CLOSE_X, IO_CLOSE_Y,
                        IO_CLOSE_WIDTH, IO_CLOSE_HEIGHT, mouseX, mouseY));
        for (int i = 0; i < 6; i++) {
            this.field_22793.method_1729(pose, truncate(new class_2588("gui." + InfinityWhat.MOD_ID
                            + ".batch.help." + (i + 1)).getString(), 158),
                    this.field_2776 + 14, this.field_2800 + BATCH_HELP_Y + i * BATCH_HELP_LINE,
                    COLOR_TEXT);
        }
    }

    private void drawModeButton(class_4587 pose, int index, class_2561 label,
                                boolean active, int mouseX, int mouseY) {
        int x = RS_MODE_X[index];
        int absoluteX = this.field_2776 + x;
        int absoluteY = this.field_2800 + RS_MODE_Y;
        boolean hovered = isHovering(x, RS_MODE_Y, RS_MODE_WIDTH, RS_MODE_HEIGHT, mouseX, mouseY);
        if (active || hovered) {
            class_332.method_25294(pose, absoluteX + 2, absoluteY + 2,
                    absoluteX + RS_MODE_WIDTH - 1, absoluteY + RS_MODE_HEIGHT - 1,
                    hovered ? BUTTON_HOVER : BUTTON_ON);
        }
        if (index > 0) {
            class_332.method_25294(pose, absoluteX, absoluteY, absoluteX + 1,
                    absoluteY + RS_MODE_HEIGHT, BUTTON_BORDER);
        }
        class_332.method_27534(pose, this.field_22793, label,
                absoluteX + RS_MODE_WIDTH / 2, absoluteY + (RS_MODE_HEIGHT - 8) / 2, BUTTON_TEXT);
    }

    private void drawCenteredInBox(class_4587 pose, class_2561 label,
                                   int boxX, int boxWidth, int y) {
        int x = boxX + (boxWidth - this.field_22793.method_27525(label)) / 2;
        this.field_22793.method_1729(pose, label.getString(), this.field_2776 + x, this.field_2800 + y, BUTTON_TEXT);
    }

    private int redstoneStatusColor() {
        if (!this.field_2797.isOutputEnabled() || this.field_2797.getTotalEffectiveRateMb() <= 0L) {
            return COLOR_TEXT;
        }
        return this.field_2797.getBlockEntity().isRedstoneAllowed() ? 0xFF7CE38B : 0xFFFFC66D;
    }

    private class_2561 redstoneStatus() {
        if (!this.field_2797.isOutputEnabled()) {
            return new class_2588(
                    "gui." + InfinityWhat.MOD_ID + ".redstone.status.output_off");
        }
        if (this.field_2797.getTotalEffectiveRateMb() <= 0L) {
            return new class_2588(
                    "gui." + InfinityWhat.MOD_ID + ".redstone.status.no_sides");
        }
        if (!this.field_2797.getBlockEntity().isRedstoneAllowed()) {
            switch (this.field_2797.getRedstoneMode()) {
                case HIGH:
                    return new class_2588(
                            "gui." + InfinityWhat.MOD_ID + ".redstone.status.waiting_signal");
                case LOW:
                    return new class_2588(
                            "gui." + InfinityWhat.MOD_ID + ".redstone.status.waiting_low");
                case PULSE:
                    return new class_2588(
                            "gui." + InfinityWhat.MOD_ID + ".redstone.status.pulse_off");
                default:
                    return new class_2588(
                            "gui." + InfinityWhat.MOD_ID + ".redstone.status.running");
            }
        }
        return new class_2588(
                "gui." + InfinityWhat.MOD_ID + ".redstone.status.running");
    }

    private void submitPulse() {
        try {
            int onTicks = Integer.parseInt(this.pulseOnField.method_1882().trim());
            int offTicks = Integer.parseInt(this.pulseOffField.method_1882().trim());
            if (onTicks < InfFluidGeneratorBlockEntity.MIN_PULSE_TICKS
                    || onTicks > InfFluidGeneratorBlockEntity.MAX_PULSE_TICKS
                    || offTicks < InfFluidGeneratorBlockEntity.MIN_PULSE_TICKS
                    || offTicks > InfFluidGeneratorBlockEntity.MAX_PULSE_TICKS) {
                throw new NumberFormatException();
            }
            ModNetworking.sendRedstone(this.field_2797.field_7763, true,
                    this.field_2797.getRedstoneMode().ordinal(), onTicks, offTicks);
            this.pulseOnField.method_1852(Integer.toString(onTicks));
            this.pulseOffField.method_1852(Integer.toString(offTicks));
        } catch (NumberFormatException exception) {
            showInvalidPulse();
        }
    }

    private void showInvalidPulse() {
        this.field_22787.field_1724.method_7353(new class_2588(
                "gui." + InfinityWhat.MOD_ID + ".redstone.pulse.invalid")
                .method_27692(class_124.field_1061), true);
    }

    private void submitBatch() {
        try {
            int size = Integer.parseInt(this.batchSizeField.method_1882().trim());
            if (size < InfFluidGeneratorBlockEntity.MIN_BATCH_SIZE
                    || size > InfFluidGeneratorBlockEntity.MAX_BATCH_SIZE) {
                throw new NumberFormatException();
            }
            ModNetworking.sendBatch(this.field_2797.field_7763, true, size);
            this.batchSizeField.method_1852(Integer.toString(size));
        } catch (NumberFormatException exception) {
            showInvalidBatch();
        }
    }

    private void showInvalidBatch() {
        this.field_22787.field_1724.method_7353(new class_2588(
                "gui." + InfinityWhat.MOD_ID + ".batch.invalid")
                .method_27692(class_124.field_1061), true);
    }

    private String getNeighborName(class_2350 direction) {
        if (this.field_22787.field_1687 == null) {
            return "-";
        }
        class_2338 pos = this.field_2797.getBlockEntity().method_11016().method_10093(direction);
        if (!this.field_22787.field_1687.method_8477(pos)) {
            return "-";
        }
        class_2680 state = this.field_22787.field_1687.method_8320(pos);
        return state.method_26215() ? "-" : state.method_26204().method_9518().getString();
    }

    private String getNeighborId(class_2350 direction) {
        if (this.field_22787.field_1687 == null) {
            return "-";
        }
        class_2338 pos = this.field_2797.getBlockEntity().method_11016().method_10093(direction);
        if (!this.field_22787.field_1687.method_8477(pos)) {
            return "-";
        }
        class_2680 state = this.field_22787.field_1687.method_8320(pos);
        return state.method_26215() ? "-" : class_2378.field_11146.method_10221(state.method_26204()).toString();
    }

    private void drawButton(class_4587 pose, int x, int y, int width, int height,
                            class_2561 label, boolean enabled, boolean hovered) {
        int absoluteX = this.field_2776 + x;
        int absoluteY = this.field_2800 + y;
        class_332.method_25294(pose, absoluteX - 1, absoluteY - 1, absoluteX + width + 1,
                absoluteY + height + 1, BUTTON_BORDER);
        int fill = hovered ? BUTTON_HOVER : (enabled ? BUTTON_ON : BUTTON_OFF);
        class_332.method_25294(pose, absoluteX, absoluteY, absoluteX + width, absoluteY + height, fill);
        class_332.method_27534(pose, this.field_22793, label,
                absoluteX + width / 2, absoluteY + (height - 8) / 2, BUTTON_TEXT);
    }

    /** Advanced-mode face button: color carries the on/off state, so no explicit switch text. */
    private void drawFaceButton(class_4587 pose, int x, int y, int width, int height,
                                class_2350 direction, boolean enabled, boolean hovered) {
        int absoluteX = this.field_2776 + x;
        int absoluteY = this.field_2800 + y;
        class_332.method_25294(pose, absoluteX - 1, absoluteY - 1, absoluteX + width + 1,
                absoluteY + height + 1, BUTTON_BORDER);
        int fill = enabled ? (hovered ? FACE_ON_HOVER : BUTTON_ON)
                : (hovered ? FACE_OFF_HOVER : BUTTON_OFF);
        class_332.method_25294(pose, absoluteX, absoluteY, absoluteX + width, absoluteY + height, fill);
        class_2561 label = new class_2588("gui." + InfinityWhat.MOD_ID + ".fluid.io.side."
                + direction.method_10151());
        class_332.method_27534(pose, this.field_22793, label, absoluteX + width / 2,
                absoluteY + (height - 8) / 2, BUTTON_TEXT);
    }

    @Override
    public boolean method_25402(double mouseX, double mouseY, int button) {
        if (this.page == GeneratorPage.MAIN && (button == 0 || button == 1) && isOverTank(mouseX, mouseY)) {
            this.field_22787.field_1761.method_2906(this.field_2797.field_7763,
                    InfFluidGeneratorMenu.FLUID_SLOT_INDEX, button, class_1713.field_7790, this.field_22787.field_1724);
            return true;
        }

        int x = (int) mouseX - this.field_2776;
        int y = (int) mouseY - this.field_2800;
        if (button == 0) {
            class_342 field = inputFieldAt(x, y);
            if (field != null) {
                clearEditingField();
                this.editingField = field;
                field.method_1876(true);
                // Still dispatch through the vanilla screen so its focused listener is updated;
                // character input is routed through Screen.getFocused(), not the widget flag.
                return super.method_25402(mouseX, mouseY, button);
            }
            clearEditingField();
            if (isInside(x, y, TAB_START_X, TAB_TOP_Y, mainTabWidth(), TAB_HEIGHT)) {
                if (this.page.isSecondary()) {
                    playButtonSound();
                    returnToMainPage();
                }
                return true;
            }
            if (isInside(x, y, ioTabX(), TAB_TOP_Y, tabWidth(ioTabLabel()), TAB_HEIGHT)) {
                if (this.page != GeneratorPage.IO_LIST) {
                    playButtonSound();
                    setPage(GeneratorPage.IO_LIST, -1);
                }
                return true;
            }
            if (isInside(x, y, redstoneTabX(), TAB_TOP_Y, tabWidth(redstoneTabLabel()), TAB_HEIGHT)) {
                if (!this.page.isRedstone()) {
                    playButtonSound();
                    setPage(GeneratorPage.REDSTONE, -1);
                }
                return true;
            }
            if (isInside(x, y, batchTabX(), TAB_TOP_Y, tabWidth(batchTabLabel()), TAB_HEIGHT)) {
                if (!this.page.isBatch()) {
                    playButtonSound();
                    setPage(GeneratorPage.BATCH, -1);
                }
                return true;
            }
            if (this.page == GeneratorPage.MAIN) {
                if (isInside(x, y, MAIN_CLEAR_X, MAIN_CLEAR_Y, MAIN_BUTTON_WIDTH, MAIN_BUTTON_HEIGHT)) {
                    playButtonSound();
                    this.field_22787.field_1761.method_2900(
                            this.field_2797.field_7763, InfFluidGeneratorMenu.BUTTON_CLEAR_FLUID);
                    return true;
                }
                if (isInside(x, y, MAIN_IO_X, MAIN_CLEAR_Y, MAIN_BUTTON_WIDTH, MAIN_BUTTON_HEIGHT)) {
                    playButtonSound();
                    setPage(GeneratorPage.IO_LIST, -1);
                    return true;
                }
            } else if (this.page.isRedstone()) {
                RedstoneMode[] modes = RedstoneMode.values();
                for (int i = 0; i < modes.length && i < RS_MODE_X.length; i++) {
                    if (isInside(x, y, RS_MODE_X[i], RS_MODE_Y, RS_MODE_WIDTH, RS_MODE_HEIGHT)) {
                        playButtonSound();
                        this.field_22787.field_1761.method_2900(this.field_2797.field_7763,
                                InfFluidGeneratorMenu.BUTTON_REDSTONE_MODE_BASE + i);
                        return true;
                    }
                }
                if (isInside(x, y, IO_RATE_APPLY_X, IO_RATE_APPLY_Y,
                        IO_RATE_APPLY_WIDTH, IO_RATE_APPLY_HEIGHT)) {
                    playButtonSound();
                    submitPulse();
                    return true;
                }
                if (isInside(x, y, IO_CLOSE_X, IO_CLOSE_Y, IO_CLOSE_WIDTH, IO_CLOSE_HEIGHT)) {
                    playButtonSound();
                    returnToMainPage();
                    return true;
                }
            } else if (this.page.isBatch()) {
                if (isInside(x, y, IO_RATE_APPLY_X, IO_RATE_APPLY_Y,
                        IO_RATE_APPLY_WIDTH, IO_RATE_APPLY_HEIGHT)) {
                    playButtonSound();
                    submitBatch();
                    return true;
                }
                if (isInside(x, y, IO_CLOSE_X, IO_CLOSE_Y, IO_CLOSE_WIDTH, IO_CLOSE_HEIGHT)) {
                    playButtonSound();
                    returnToMainPage();
                    return true;
                }
            } else if (isFaceDetailPage()) {
                class_2350 direction = IO_SIDE_ORDER[this.faceDetail];
                if (isInsideRateLabel(x, y, true)) {
                    playButtonSound();
                    cycleRateUnit();
                    return true;
                }
                if (isInside(x, y, DETAIL_BACK_X, DETAIL_BACK_Y,
                        DETAIL_BACK_WIDTH, DETAIL_BACK_HEIGHT)) {
                    playButtonSound();
                    setPage(GeneratorPage.IO_LIST, -1);
                    return true;
                }
                if (isInside(x, y, IO_CLOSE_X, IO_CLOSE_Y, IO_CLOSE_WIDTH, IO_CLOSE_HEIGHT)) {
                    playButtonSound();
                    returnToMainPage();
                    return true;
                }
                if (isInside(x, y, IO_OUTPUT_X, IO_OUTPUT_Y, IO_OUTPUT_WIDTH, IO_OUTPUT_HEIGHT)) {
                    playButtonSound();
                    int buttonId = InfFluidGeneratorMenu.BUTTON_TOGGLE_SIDE_BASE
                            + direction.method_10146();
                    this.field_22787.field_1761.method_2900(this.field_2797.field_7763, buttonId);
                    return true;
                }
                if (isInside(x, y, IO_RATE_APPLY_X, IO_RATE_APPLY_Y,
                        IO_RATE_APPLY_WIDTH, IO_RATE_APPLY_HEIGHT)) {
                    playButtonSound();
                    submitSideRate(this.faceDetail);
                    return true;
                }
            } else {
                if (isInsideRateLabel(x, y, false)) {
                    playButtonSound();
                    cycleRateUnit();
                    return true;
                }
                if (isInside(x, y, IO_MODE_X, IO_MODE_Y, IO_MODE_WIDTH, IO_MODE_HEIGHT)) {
                    playButtonSound();
                    this.advancedMode = !this.advancedMode;
                    setPage(GeneratorPage.IO_LIST, -1);
                    return true;
                }
                if (isInside(x, y, IO_CLOSE_X, IO_CLOSE_Y, IO_CLOSE_WIDTH, IO_CLOSE_HEIGHT)) {
                    playButtonSound();
                    returnToMainPage();
                    return true;
                }
                if (isInside(x, y, IO_OUTPUT_X, IO_OUTPUT_Y, IO_OUTPUT_WIDTH, IO_OUTPUT_HEIGHT)) {
                    playButtonSound();
                    this.field_22787.field_1761.method_2900(
                            this.field_2797.field_7763, InfFluidGeneratorMenu.BUTTON_TOGGLE_OUTPUT);
                    return true;
                }
                if (isInside(x, y, IO_RATE_APPLY_X, IO_RATE_APPLY_Y,
                        IO_RATE_APPLY_WIDTH, IO_RATE_APPLY_HEIGHT)) {
                    playButtonSound();
                    submitOutputRate();
                    return true;
                }
                for (int row = 0; row < IO_SIDE_LAYOUT.length; row++) {
                    for (int column = 0; column < IO_SIDE_LAYOUT[row].length; column++) {
                        int sideX = column == 0 ? IO_SIDE_LEFT_X : IO_SIDE_RIGHT_X;
                        int sideY = IO_SIDE_ROW_YS[row];
                        if (isInside(x, y, sideX, sideY, IO_SIDE_WIDTH, IO_SIDE_HEIGHT)) {
                            playButtonSound();
                            class_2350 direction = IO_SIDE_LAYOUT[row][column];
                            if (this.advancedMode) {
                                setPage(GeneratorPage.FACE_DETAIL, direction.method_10146());
                            } else {
                                int buttonId = InfFluidGeneratorMenu.BUTTON_TOGGLE_SIDE_BASE
                                        + direction.method_10146();
                                this.field_22787.field_1761.method_2900(
                                        this.field_2797.field_7763, buttonId);
                            }
                            return true;
                        }
                    }
                }
            }
        }
        return super.method_25402(mouseX, mouseY, button);
    }

    @Override
    public boolean method_25404(int keyCode, int scanCode, int modifiers) {
        if (this.page.isSecondary() && keyCode == GLFW.GLFW_KEY_ESCAPE) {
            if (this.page.isFaceDetail()) {
                setPage(GeneratorPage.IO_LIST, -1);
            } else {
                returnToMainPage();
            }
            return true;
        }
        if (this.page == GeneratorPage.IO_LIST
                && (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER)) {
            playButtonSound();
            submitOutputRate();
            return true;
        }
        if (this.page.isFaceDetail()
                && (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER)) {
            playButtonSound();
            submitSideRate(this.faceDetail);
            return true;
        }
        if (this.page.isRedstone()
                && (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER)) {
            playButtonSound();
            submitPulse();
            return true;
        }
        if (this.page.isBatch()
                && (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER)) {
            playButtonSound();
            submitBatch();
            return true;
        }
        class_342 focusedField = focusedInputField();
        if (focusedField != null) {
            // While an input field is focused, swallow every other key so the inventory
            // key (E) and hotbar keys never close the GUI or swap items mid-typing.
            focusedField.method_25404(keyCode, scanCode, modifiers);
            return true;
        }
        return super.method_25404(keyCode, scanCode, modifiers);
    }

    private class_342 focusedInputField() {
        if (this.editingField != null && this.editingField.method_1885()) {
            this.editingField.method_1876(true);
            return this.editingField;
        }
        if (this.outputRateField != null && this.outputRateField.method_1885()
                && this.outputRateField.method_25370()) {
            return this.outputRateField;
        }
        for (class_342 field : this.sideRateFields) {
            if (field.method_1885() && field.method_25370()) {
                return field;
            }
        }
        if (this.pulseOnField != null && this.pulseOnField.method_1885()
                && this.pulseOnField.method_25370()) {
            return this.pulseOnField;
        }
        if (this.pulseOffField != null && this.pulseOffField.method_1885()
                && this.pulseOffField.method_25370()) {
            return this.pulseOffField;
        }
        if (this.batchSizeField != null && this.batchSizeField.method_1885()
                && this.batchSizeField.method_25370()) {
            return this.batchSizeField;
        }
        return null;
    }

    private void submitOutputRate() {
        submitRate(this.outputRateField, -1);
    }

    private void submitSideRate(int side) {
        submitRate(this.sideRateFields[side], side);
    }

    private void submitRate(class_342 field, int side) {
        try {
            long value = parseFluidAmount(field);
            if (value < 0) throw new NumberFormatException();
            if (!this.rateUnit.isExact(value)) {
                field.method_1852("");
                this.field_22787.field_1724.method_7353(new class_2588(
                        "gui." + InfinityWhat.MOD_ID + ".io.rate.inexact",
                        Long.toString(this.rateUnit.ticksPerUnit()))
                        .method_27692(class_124.field_1061), true);
                return;
            }
            long perTick = this.rateUnit.toPerTick(value);
            if (perTick > InfFluidGeneratorBlockEntity.MAX_OUTPUT_RATE_MB) {
                throw new NumberFormatException();
            }
            ModNetworking.sendOutputRate(this.field_2797.field_7763, true, side, perTick);
        } catch (NumberFormatException | ArithmeticException exception) {
            field.method_1852("");
            showInvalidFluidRate();
        }
    }

    private long parseFluidAmount(class_342 field) {
        String value = field.method_1882().trim().toLowerCase(java.util.Locale.ROOT).replace(" ", "");
        long amount;
        if (value.endsWith("mb")) {
            amount = new BigDecimal(value.substring(0, value.length() - 2)).longValueExact();
        } else if (value.endsWith("b")) {
            amount = new BigDecimal(value.substring(0, value.length() - 1))
                    .multiply(BigDecimal.valueOf(1_000)).longValueExact();
        } else {
            // Unitless values are interpreted as millibuckets.
            amount = new BigDecimal(value).longValueExact();
        }
        return amount;
    }

    private void showInvalidFluidRate() {
        this.field_22787.field_1724.method_7353(new class_2588(
                "gui." + InfinityWhat.MOD_ID + ".io.rate.invalid_fluid")
                .method_27692(class_124.field_1061), true);
    }

    public int getContainerId() {
        return this.field_2797.field_7763;
    }

    private void playButtonSound() {
        this.field_22787.method_1483().method_4873(
                class_1109.method_4758(class_3417.field_15015, 1.0F));
    }

    public void onOutputRateResult(int side, boolean success, long amount, RateRejectReason reason) {
        this.refreshCooldown = 10;
        if (side >= 0 && side < this.sideRateFields.length) {
            class_342 field = this.sideRateFields[side];
            if (field != this.editingField) {
                field.method_1852(success ? formatUnitRate(amount) : "");
            }
        } else {
            if (this.outputRateField != this.editingField) {
                this.outputRateField.method_1852(success ? formatUnitRate(amount) : "");
            }
            if (success) {
                for (class_342 field : this.sideRateFields) {
                    if (field != this.editingField) {
                        field.method_1852(formatUnitRate(amount));
                    }
                }
            }
        }
        if (success) {
            this.field_22787.field_1724.method_7353(new class_2588(
                    "gui." + InfinityWhat.MOD_ID + ".io.rate.saved")
                    .method_27692(class_124.field_1060), true);
        } else {
            this.field_22787.field_1724.method_7353(fluidRateRejectMessage(reason)
                    .method_27661().method_27692(class_124.field_1061), true);
        }
    }

    private class_2561 fluidRateRejectMessage(RateRejectReason reason) {
        switch (reason) {
            case LIMIT_SIDE:
                return new class_2588(
                        "gui." + InfinityWhat.MOD_ID + ".io.rate.limit_side",
                        formatUnitRate(InfinityWhatConfig.maxFluidRatePerSideMb())
                                + this.rateUnit.suffix());
            case LIMIT_TOTAL:
                return new class_2588(
                        "gui." + InfinityWhat.MOD_ID + ".io.rate.limit_total",
                        formatUnitRate(InfinityWhatConfig.maxFluidTotalRateMb())
                                + this.rateUnit.suffix());
            case INVALID:
                return new class_2588(
                        "gui." + InfinityWhat.MOD_ID + ".io.rate.invalid_fluid");
            default:
                return new class_2588(
                        "gui." + InfinityWhat.MOD_ID + ".io.rate.rejected");
        }
    }

    private void returnToMainPage() {
        setPage(GeneratorPage.MAIN, -1);
    }

    private boolean isOverTank(double mouseX, double mouseY) {
        int x = this.field_2776 + InfFluidGeneratorMenu.TANK_X;
        int y = this.field_2800 + InfFluidGeneratorMenu.TANK_Y;
        return mouseX >= x && mouseX < x + InfFluidGeneratorMenu.TANK_WIDTH
                && mouseY >= y && mouseY < y + InfFluidGeneratorMenu.TANK_HEIGHT;
    }

    private void renderControlTooltip(class_4587 pose, int mouseX, int mouseY) {
        int x = mouseX - this.field_2776;
        int y = mouseY - this.field_2800;
        class_2561 tooltip = null;
        if (this.page == GeneratorPage.MAIN && isInside(x, y, MAIN_CLEAR_X, MAIN_CLEAR_Y,
                MAIN_BUTTON_WIDTH, MAIN_BUTTON_HEIGHT)) {
            tooltip = new class_2588("gui." + InfinityWhat.MOD_ID + ".fluid.clear.tooltip");
        } else if (this.page == GeneratorPage.MAIN && isInside(x, y, MAIN_IO_X, MAIN_CLEAR_Y,
                MAIN_BUTTON_WIDTH, MAIN_BUTTON_HEIGHT)) {
            tooltip = new class_2588("gui." + InfinityWhat.MOD_ID + ".fluid.io.tooltip");
        } else if (this.page.isRedstone() && isInside(x, y, RS_MODE_X[0], RS_MODE_Y,
                RS_MODE_X[RS_MODE_X.length - 1] + RS_MODE_WIDTH - RS_MODE_X[0], RS_MODE_HEIGHT)) {
            tooltip = new class_2588("gui." + InfinityWhat.MOD_ID + ".redstone.mode.tooltip");
        } else if (this.page.isRedstone()
                && (isInside(x, y, RS_PULSE_ON_FIELD_X, RS_PULSE_ON_LABEL_Y,
                        RS_PULSE_ON_FIELD_RIGHT - RS_PULSE_ON_FIELD_X, RS_PULSE_FIELD_HEIGHT)
                    || isInside(x, y, RS_PULSE_OFF_FIELD_X, RS_PULSE_OFF_LABEL_Y,
                        RS_PULSE_OFF_FIELD_RIGHT - RS_PULSE_OFF_FIELD_X, RS_PULSE_FIELD_HEIGHT))) {
            tooltip = new class_2588("gui." + InfinityWhat.MOD_ID + ".redstone.pulse.tooltip");
        } else if (this.page.isBatch() && isInside(x, y, BATCH_FIELD_X, BATCH_LABEL_Y,
                BATCH_FIELD_RIGHT - BATCH_FIELD_X, RS_PULSE_FIELD_HEIGHT)) {
            tooltip = new class_2588("gui." + InfinityWhat.MOD_ID + ".batch.tooltip");
        } else if (isIoPage() && isInside(x, y, IO_OUTPUT_X, IO_OUTPUT_Y,
                IO_OUTPUT_WIDTH, IO_OUTPUT_HEIGHT)) {
            tooltip = new class_2588("gui." + InfinityWhat.MOD_ID + ".fluid.io.output.tooltip");
        } else if (isIoPage() && isFaceDetailPage() && isInsideRateLabel(x, y, true)) {
            tooltip = new class_2588("gui." + InfinityWhat.MOD_ID + ".io.rate.unit.tooltip",
                    this.rateUnit.suffix());
        } else if (isIoPage() && !isFaceDetailPage() && isInsideRateLabel(x, y, false)) {
            tooltip = new class_2588("gui." + InfinityWhat.MOD_ID + ".io.rate.unit.tooltip",
                    this.rateUnit.suffix());
        } else if (isIoPage() && !isFaceDetailPage() && isInside(x, y, IO_RATE_FIELD_X,
                IO_RATE_FIELD_Y, IO_RATE_FIELD_RIGHT - IO_RATE_FIELD_X, IO_RATE_FIELD_HEIGHT)) {
            tooltip = new class_2588("gui." + InfinityWhat.MOD_ID + ".io.rate.fluid.tooltip");
        } else if (isIoPage() && isInside(x, y, IO_CLOSE_X, IO_CLOSE_Y,
                IO_CLOSE_WIDTH, IO_CLOSE_HEIGHT)) {
            tooltip = new class_2588("gui." + InfinityWhat.MOD_ID + ".fluid.io.back.tooltip");
        } else if (isIoPage() && !isFaceDetailPage()
                && isInside(x, y, IO_MODE_X, IO_MODE_Y, IO_MODE_WIDTH, IO_MODE_HEIGHT)) {
            tooltip = new class_2588("gui." + InfinityWhat.MOD_ID + ".io.mode.tooltip");
        } else if (isIoPage() && !isFaceDetailPage() && this.advancedMode) {
            class_2350 direction = getHoveredFace(x, y);
            if (direction != null) {
                tooltip = new class_2588("gui." + InfinityWhat.MOD_ID + ".io.neighbor.tooltip",
                        getNeighborName(direction), getNeighborId(direction));
            }
        }
        if (tooltip != null) {
            this.method_25424(pose, tooltip, mouseX, mouseY);
        }
    }

    private class_2350 getHoveredFace(int x, int y) {
        for (int row = 0; row < IO_SIDE_LAYOUT.length; row++) {
            for (int column = 0; column < IO_SIDE_LAYOUT[row].length; column++) {
                int sideX = column == 0 ? IO_SIDE_LEFT_X : IO_SIDE_RIGHT_X;
                if (isInside(x, y, sideX, IO_SIDE_ROW_YS[row], IO_SIDE_WIDTH, IO_SIDE_HEIGHT)) {
                    return IO_SIDE_LAYOUT[row][column];
                }
            }
        }
        return null;
    }

    private boolean isHovering(int x, int y, int width, int height, int mouseX, int mouseY) {
        return isInside(mouseX - this.field_2776, mouseY - this.field_2800, x, y, width, height);
    }

    private static boolean isInside(int x, int y, int left, int top, int width, int height) {
        return x >= left && x < left + width && y >= top && y < top + height;
    }
}
