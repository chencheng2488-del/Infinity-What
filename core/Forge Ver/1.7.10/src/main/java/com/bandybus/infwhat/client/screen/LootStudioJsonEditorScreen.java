package com.bandybus.infwhat.client.screen;

import com.bandybus.infwhat.client.screen.json.JsonTextBuffer;
import com.bandybus.infwhat.network.ModNetworking;
import com.google.gson.JsonParser;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * In-game JSON text editor for the Loot Studio (1.7.10).
 *
 * <p>1.7.10 has no text-area widget, so this screen renders {@link JsonTextBuffer} directly:
 * line numbers, cursor, scrolling and selection-aware editing. Ctrl+S validates the JSON and
 * sends it to the server; invalid JSON is rejected before anything is written.</p>
 */
public class LootStudioJsonEditorScreen extends GuiScreen {

    private static final int LINE_H = 10;
    private static final int TEXT_LEFT = 34;
    private static final int TEXT_TOP = 24;
    private static final int FOOTER = 22;
    private static final int BG = 0xFF1E1E1E;
    private static final int TEXT = 0xFFD4D4D4;
    private static final int MUTED = 0xFF858585;
    private static final int ERROR = 0xFFF44747;
    private static final int CURRENT_LINE = 0xFF2A2D2E;

    // LWJGL 2 key codes used by Minecraft 1.7.10.
    private static final int KEY_C = 46;
    private static final int KEY_X = 45;
    private static final int KEY_V = 47;
    private static final int KEY_A = 30;
    private static final int KEY_S = 31;
    private static final int KEY_Z = 44;
    private static final int KEY_Y = 21;

    private final LootStudioDetailScreen parent;
    private final String entity;
    private final JsonTextBuffer buffer;
    private final Deque<String> undoStack = new ArrayDeque<String>();
    private final Deque<String> redoStack = new ArrayDeque<String>();
    private int scrollLine;
    private int scrollColumn;
    private String status = "Ctrl+S save | Esc back";
    private boolean error;

    public LootStudioJsonEditorScreen(LootStudioDetailScreen parent, String entity, String json) {
        this.parent = parent;
        this.entity = entity;
        this.buffer = new JsonTextBuffer(json == null || json.trim().isEmpty() ? "{}" : json);
    }

    @Override
    public void initGui() {
        buttonList.add(new GuiButton(0, width - 108, 4, 50, 16, "Save"));
        buttonList.add(new GuiButton(1, width - 54, 4, 50, 16, "Back"));
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        if (button.id == 0) {
            save();
        } else if (button.id == 1) {
            closeEditor();
        }
    }

    private void closeEditor() {
        mc.displayGuiScreen(parent);
    }

    private int visibleLines() {
        return Math.max(1, (height - TEXT_TOP - FOOTER - 6) / LINE_H);
    }

    private void adjustScroll() {
        int visible = visibleLines();
        int cursorLine = buffer.getCursorLine();
        if (cursorLine < scrollLine) {
            scrollLine = cursorLine;
        } else if (cursorLine >= scrollLine + visible) {
            scrollLine = cursorLine - visible + 1;
        }
        scrollLine = Math.max(0, Math.min(scrollLine, Math.max(0, buffer.lineCount() - visible)));
        ensureColumnVisible();
    }

    private void ensureColumnVisible() {
        String line = buffer.line(buffer.getCursorLine());
        int cursor = Math.min(buffer.getCursorColumn(), line.length());
        int usable = Math.max(20, width - TEXT_LEFT - 8);
        scrollColumn = Math.max(0, Math.min(scrollColumn, cursor));
        while (scrollColumn < cursor && fontRendererObj.getStringWidth(line.substring(scrollColumn, cursor)) > usable) {
            scrollColumn++;
        }
        while (scrollColumn > 0 && fontRendererObj.getStringWidth(line.substring(scrollColumn, cursor)) > usable - 8) {
            scrollColumn--;
        }
    }

    private void pushUndo() {
        undoStack.push(buffer.getText());
        while (undoStack.size() > 100) {
            undoStack.removeLast();
        }
        redoStack.clear();
    }

    private void undo() {
        if (undoStack.isEmpty()) {
            return;
        }
        redoStack.push(buffer.getText());
        buffer.setText(undoStack.pop());
        status = "Undo";
        error = false;
    }

    private void redo() {
        if (redoStack.isEmpty()) {
            return;
        }
        undoStack.push(buffer.getText());
        buffer.setText(redoStack.pop());
        status = "Redo";
        error = false;
    }

    private void save() {
        String json = buffer.getText();
        try {
            new JsonParser().parse(json);
        } catch (RuntimeException parseError) {
            error = true;
            String message = parseError.getMessage() == null
                    ? "invalid JSON" : parseError.getMessage();
            if (message.length() > 80) {
                message = message.substring(0, 80) + "...";
            }
            status = "JSON error: " + message;
            return;
        }
        ModNetworking.sendLootStudioSaveJson(entity, json);
        buffer.markSaved();
        status = "Saving...";
        error = false;
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawRect(0, 0, width, height, BG);
        fontRendererObj.drawString("Loot Studio JSON - " + entity, 6, 8, TEXT);
        int visible = visibleLines();
        int cursorLine = buffer.getCursorLine();
        for (int row = 0; row < visible; row++) {
            int lineIndex = scrollLine + row;
            if (lineIndex >= buffer.lineCount()) {
                break;
            }
            int y = TEXT_TOP + row * LINE_H;
            if (lineIndex == cursorLine) {
                drawRect(0, y - 1, width, y + LINE_H - 1, CURRENT_LINE);
            }
            String number = Integer.toString(lineIndex + 1);
            fontRendererObj.drawString(number, 28 - fontRendererObj.getStringWidth(number), y,
                    MUTED);
            String line = buffer.line(lineIndex);
            fontRendererObj.drawString(clip(line, width - TEXT_LEFT - 6), TEXT_LEFT, y, TEXT);
            if (lineIndex == cursorLine) {
                int column = Math.min(buffer.getCursorColumn(), line.length());
                int start = Math.min(scrollColumn, line.length());
                    int cursorX = TEXT_LEFT + fontRendererObj.getStringWidth(line.substring(start, Math.max(start, column)));
                drawRect(cursorX, y - 1, cursorX + 1, y + LINE_H - 1, 0xFFFFD700);
            }
        }
        fontRendererObj.drawString(status, 6, height - FOOTER + 2,
                error ? ERROR : 0xFFA0A0A0);
        fontRendererObj.drawString("Ctrl+C/X/V/A  Ctrl+Z/Y  Enter  Tab  PgUp/PgDn", 6,
                height - FOOTER + 12, MUTED);
        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    private String clip(String text, int maxWidth) {
        if (fontRendererObj.getStringWidth(text) <= maxWidth) {
            return text;
        }
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            if (fontRendererObj.getStringWidth(out.toString() + text.charAt(i))
                    > maxWidth - fontRendererObj.getStringWidth("...")) {
                break;
            }
            out.append(text.charAt(i));
        }
        return out.append("...").toString();
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) {
        boolean control = isCtrlKeyDown();
        if (control && keyCode == KEY_S) {
            save();
            return;
        }
        if (control && keyCode == KEY_C) {
            if (buffer.hasSelection()) {
                setClipboardString(buffer.selectedText());
                status = "Copied selection";
            }
            return;
        }
        if (control && keyCode == KEY_X) {
            if (buffer.hasSelection()) {
                setClipboardString(buffer.selectedText());
                pushUndo();
                buffer.deleteSelection();
                status = "Cut selection";
            }
            return;
        }
        if (control && keyCode == KEY_V) {
            String text = getClipboardString();
            if (text != null && !text.isEmpty()) {
                pushUndo();
                buffer.insert(text);
                status = "Pasted";
                error = false;
            }
            return;
        }
        if (control && keyCode == KEY_A) {
            buffer.selectAll();
            return;
        }
        if (control && keyCode == KEY_Z) {
            if (isShiftKeyDown()) {
                redo();
            } else {
                undo();
            }
            return;
        }
        if (control && keyCode == KEY_Y) {
            redo();
            return;
        }
        if (keyCode == 1) {
            closeEditor();
            return;
        }
        if (keyCode == 201) {
            scrollLine = Math.max(0, scrollLine - visibleLines());
            return;
        }
        if (keyCode == 209) {
            scrollLine = Math.min(Math.max(0, buffer.lineCount() - visibleLines()),
                    scrollLine + visibleLines());
            return;
        }
        switch (keyCode) {
            case 28:
            case 156:
                pushUndo();
                buffer.newline();
                break;
            case 14:
                pushUndo();
                buffer.backspace();
                break;
            case 211:
                pushUndo();
                buffer.delete();
                break;
            case 200:
                buffer.moveUp(isShiftKeyDown());
                break;
            case 208:
                buffer.moveDown(isShiftKeyDown());
                break;
            case 203:
                buffer.moveLeft(isShiftKeyDown());
                break;
            case 205:
                buffer.moveRight(isShiftKeyDown());
                break;
            case 199:
                buffer.home(isShiftKeyDown());
                break;
            case 207:
                buffer.end(isShiftKeyDown());
                break;
            case 15:
                pushUndo();
                buffer.insert("  ");
                break;
            default:
                if (typedChar >= 32 && typedChar != 127) {
                    pushUndo();
                    buffer.insert(String.valueOf(typedChar));
                } else {
                    super.keyTyped(typedChar, keyCode);
                    return;
                }
                break;
        }
        error = false;
        status = buffer.isDirty() ? "Modified" : status;
        adjustScroll();
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) {
        super.mouseClicked(mouseX, mouseY, button);
        if (mouseX >= TEXT_LEFT && mouseY >= TEXT_TOP && mouseY < height - FOOTER) {
            int line = scrollLine + (mouseY - TEXT_TOP) / LINE_H;
            if (line < 0 || line >= buffer.lineCount()) {
                return;
            }
            String text = buffer.line(line);
            int targetX = mouseX - TEXT_LEFT;
            int column = 0;
            int widthSoFar = 0;
            while (column < text.length()) {
                int charWidth = fontRendererObj.getStringWidth(text.substring(column, column + 1));
                if (widthSoFar + charWidth / 2 > targetX) {
                    break;
                }
                widthSoFar += charWidth;
                column++;
            }
            buffer.setCursor(line, column);
        }
    }

    @Override
    public void updateScreen() {
        super.updateScreen();
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }
    @Override
    public void handleMouseInput() {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel != 0) {
            boolean shift = Keyboard.isKeyDown(Keyboard.KEY_LSHIFT)
                    || Keyboard.isKeyDown(Keyboard.KEY_RSHIFT);
            if (shift) {
                scrollColumn = Math.max(0, scrollColumn - (int) Math.signum(wheel) * 4);
            } else {
                scrollLine = Math.max(0, Math.min(Math.max(0, buffer.lineCount() - 1),
                        scrollLine - (int) Math.signum(wheel) * 3));
            }
        }
    }

}

