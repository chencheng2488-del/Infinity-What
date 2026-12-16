package com.bandybus.infwhat.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;

/**
 * Text/rectangle helpers for the Loot Studio screens.
 *
 * <p>1.10.2 exposes {@code Minecraft.fontRendererObj}. Access it directly: the runtime
 * uses SRG names, so reflective lookup of the MCP field name returns null in production.</p>
 */
final class GuiCompat {

    private GuiCompat() {
    }

    static FontRenderer font() {
        return Minecraft.getMinecraft().fontRendererObj;
    }

    static int width(String text) {
        FontRenderer font = font();
        return font == null ? (text == null ? 0 : text.length() * 6)
                : font.getStringWidth(text == null ? "" : text);
    }

    static void text(String text, int x, int y, int color) {
        FontRenderer font = font();
        if (font != null) {
            font.drawStringWithShadow(text == null ? "" : text, x, y, color);
        }
    }

    static void rect(int left, int top, int right, int bottom, int color) {
        Gui.drawRect(left, top, right, bottom, color);
    }

    static String clip(String text, int maxWidth) {
        if (text == null) {
            return "";
        }
        if (width(text) <= maxWidth) {
            return text;
        }
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            if (width(out.toString() + text.charAt(i)) > maxWidth - width("...")) {
                break;
            }
            out.append(text.charAt(i));
        }
        return out.append("...").toString();
    }
}
