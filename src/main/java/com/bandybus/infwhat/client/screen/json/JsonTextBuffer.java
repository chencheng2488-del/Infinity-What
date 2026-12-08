package com.bandybus.infwhat.client.screen.json;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Multi-line UTF-16 text buffer used by the in-game JSON editor. */
public final class JsonTextBuffer {
    private final List<String> lines = new ArrayList<>();
    private int cursorLine;
    private int cursorColumn;
    private int desiredColumn = -1;
    private boolean dirty;

    public JsonTextBuffer() {
        lines.add("");
    }

    public JsonTextBuffer(String text) {
        setText(text);
    }

    public void setText(String text) {
        lines.clear();
        if (text == null || text.isEmpty()) {
            lines.add("");
        } else {
            String[] split = text.replace("\r\n", "\n").replace('\r', '\n').split("\n", -1);
            Collections.addAll(lines, split);
        }
        cursorLine = 0;
        cursorColumn = 0;
        desiredColumn = -1;
        dirty = false;
    }

    public String getText() {
        return String.join("\n", lines);
    }

    public List<String> getLines() {
        return Collections.unmodifiableList(lines);
    }

    public int lineCount() {
        return lines.size();
    }

    public String line(int index) {
        return lines.get(index);
    }

    public int getCursorLine() {
        return cursorLine;
    }

    public int getCursorColumn() {
        return cursorColumn;
    }

    public boolean isDirty() {
        return dirty;
    }

    public void markSaved() {
        dirty = false;
    }

    public void setCursor(int line, int column) {
        cursorLine = clamp(line, 0, lines.size() - 1);
        cursorColumn = clamp(column, 0, lines.get(cursorLine).length());
        desiredColumn = -1;
    }

    public void insert(String text) {
        if (text == null || text.isEmpty()) {
            return;
        }
        String normalized = text.replace("\r\n", "\n").replace('\r', '\n');
        String[] parts = normalized.split("\n", -1);
        String current = lines.get(cursorLine);
        String prefix = current.substring(0, cursorColumn);
        String suffix = current.substring(cursorColumn);
        if (parts.length == 1) {
            lines.set(cursorLine, prefix + parts[0] + suffix);
            cursorColumn += parts[0].length();
        } else {
            lines.set(cursorLine, prefix + parts[0]);
            for (int i = 1; i < parts.length - 1; i++) {
                lines.add(cursorLine + i, parts[i]);
            }
            lines.add(cursorLine + parts.length - 1, parts[parts.length - 1] + suffix);
            cursorLine += parts.length - 1;
            cursorColumn = parts[parts.length - 1].length();
        }
        desiredColumn = -1;
        dirty = true;
    }

    public void newline() {
        insert("\n");
    }

    public void backspace() {
        if (cursorColumn > 0) {
            String current = lines.get(cursorLine);
            lines.set(cursorLine, current.substring(0, cursorColumn - 1) + current.substring(cursorColumn));
            cursorColumn--;
            dirty = true;
        } else if (cursorLine > 0) {
            String current = lines.remove(cursorLine);
            cursorLine--;
            cursorColumn = lines.get(cursorLine).length();
            lines.set(cursorLine, lines.get(cursorLine) + current);
            dirty = true;
        }
        desiredColumn = -1;
    }

    public void delete() {
        String current = lines.get(cursorLine);
        if (cursorColumn < current.length()) {
            lines.set(cursorLine, current.substring(0, cursorColumn) + current.substring(cursorColumn + 1));
            dirty = true;
        } else if (cursorLine + 1 < lines.size()) {
            String next = lines.remove(cursorLine + 1);
            lines.set(cursorLine, current + next);
            dirty = true;
        }
        desiredColumn = -1;
    }

    public void moveLeft() {
        if (cursorColumn > 0) {
            cursorColumn--;
        } else if (cursorLine > 0) {
            cursorLine--;
            cursorColumn = lines.get(cursorLine).length();
        }
        desiredColumn = -1;
    }

    public void moveRight() {
        if (cursorColumn < lines.get(cursorLine).length()) {
            cursorColumn++;
        } else if (cursorLine + 1 < lines.size()) {
            cursorLine++;
            cursorColumn = 0;
        }
        desiredColumn = -1;
    }

    public void moveUp() {
        if (cursorLine > 0) {
            if (desiredColumn < 0) {
                desiredColumn = cursorColumn;
            }
            cursorLine--;
            cursorColumn = Math.min(desiredColumn, lines.get(cursorLine).length());
        }
    }

    public void moveDown() {
        if (cursorLine + 1 < lines.size()) {
            if (desiredColumn < 0) {
                desiredColumn = cursorColumn;
            }
            cursorLine++;
            cursorColumn = Math.min(desiredColumn, lines.get(cursorLine).length());
        }
    }

    public void home() {
        cursorColumn = 0;
        desiredColumn = -1;
    }

    public void end() {
        cursorColumn = lines.get(cursorLine).length();
        desiredColumn = -1;
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}
