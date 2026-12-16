package com.bandybus.infwhat.client.screen.json;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Multi-line UTF-16 text buffer with selection, used by the in-game JSON editor. */
public final class JsonTextBuffer {
    private final List<String> lines = new ArrayList<>();
    private int cursorLine;
    private int cursorColumn;
    private int desiredColumn = -1;
    private int anchorLine = -1;
    private int anchorColumn = -1;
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
        anchorLine = -1;
        anchorColumn = -1;
        dirty = false;
    }

    public String getText() {
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < lines.size(); i++) {
            if (i > 0) {
                builder.append('\n');
            }
            builder.append(lines.get(i));
        }
        return builder.toString();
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
        anchorLine = -1;
        anchorColumn = -1;
    }

    public boolean hasSelection() {
        return anchorLine >= 0 && (anchorLine != cursorLine || anchorColumn != cursorColumn);
    }

    public void selectAll() {
        anchorLine = 0;
        anchorColumn = 0;
        cursorLine = lines.size() - 1;
        cursorColumn = lines.get(cursorLine).length();
    }

    public String selectedText() {
        if (!hasSelection()) {
            return "";
        }
        int[] start = selectionStart();
        int[] end = selectionEnd();
        if (start[0] == end[0]) {
            return lines.get(start[0]).substring(start[1], end[1]);
        }
        StringBuilder out = new StringBuilder();
        out.append(lines.get(start[0]).substring(start[1]));
        for (int i = start[0] + 1; i < end[0]; i++) {
            out.append('\n').append(lines.get(i));
        }
        out.append('\n').append(lines.get(end[0]).substring(0, end[1]));
        return out.toString();
    }

    public int selectionStartLine() {
        return hasSelection() ? selectionStart()[0] : cursorLine;
    }

    public int selectionStartColumn() {
        return hasSelection() ? selectionStart()[1] : cursorColumn;
    }

    public int selectionEndLine() {
        return hasSelection() ? selectionEnd()[0] : cursorLine;
    }

    public int selectionEndColumn() {
        return hasSelection() ? selectionEnd()[1] : cursorColumn;
    }

    private int[] selectionStart() {
        if (anchorLine < cursorLine || (anchorLine == cursorLine && anchorColumn <= cursorColumn)) {
            return new int[]{anchorLine, anchorColumn};
        }
        return new int[]{cursorLine, cursorColumn};
    }

    private int[] selectionEnd() {
        if (anchorLine > cursorLine || (anchorLine == cursorLine && anchorColumn >= cursorColumn)) {
            return new int[]{anchorLine, anchorColumn};
        }
        return new int[]{cursorLine, cursorColumn};
    }

    public void deleteSelection() {
        if (!hasSelection()) {
            return;
        }
        int[] start = selectionStart();
        int[] end = selectionEnd();
        if (start[0] == end[0]) {
            String line = lines.get(start[0]);
            lines.set(start[0], line.substring(0, start[1]) + line.substring(end[1]));
        } else {
            String first = lines.get(start[0]).substring(0, start[1]);
            String last = lines.get(end[0]).substring(end[1]);
            for (int i = end[0]; i > start[0]; i--) {
                lines.remove(i);
            }
            lines.set(start[0], first + last);
        }
        cursorLine = start[0];
        cursorColumn = start[1];
        anchorLine = -1;
        anchorColumn = -1;
        desiredColumn = -1;
        dirty = true;
    }

    public void insert(String text) {
        if (text == null || text.isEmpty()) {
            return;
        }
        deleteSelection();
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
        String current = lines.get(cursorLine);
        String leading = current.substring(0, current.length() - current.replaceAll("^\\s+", "").length());
        String trimmed = current.trim();
        String extra = trimmed.endsWith("{") || trimmed.endsWith("[") ? "  " : "";
        insert("\n" + leading + extra);
    }

    public void backspace() {
        if (hasSelection()) {
            deleteSelection();
            return;
        }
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
        if (hasSelection()) {
            deleteSelection();
            return;
        }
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

    public void moveLeft(boolean extend) {
        beginOrClearSelection(extend);
        if (cursorColumn > 0) {
            cursorColumn--;
        } else if (cursorLine > 0) {
            cursorLine--;
            cursorColumn = lines.get(cursorLine).length();
        }
        desiredColumn = -1;
    }

    public void moveRight(boolean extend) {
        beginOrClearSelection(extend);
        if (cursorColumn < lines.get(cursorLine).length()) {
            cursorColumn++;
        } else if (cursorLine + 1 < lines.size()) {
            cursorLine++;
            cursorColumn = 0;
        }
        desiredColumn = -1;
    }

    public void moveUp(boolean extend) {
        if (cursorLine > 0) {
            beginOrClearSelection(extend);
            if (desiredColumn < 0) {
                desiredColumn = cursorColumn;
            }
            cursorLine--;
            cursorColumn = Math.min(desiredColumn, lines.get(cursorLine).length());
        }
    }

    public void moveDown(boolean extend) {
        if (cursorLine + 1 < lines.size()) {
            beginOrClearSelection(extend);
            if (desiredColumn < 0) {
                desiredColumn = cursorColumn;
            }
            cursorLine++;
            cursorColumn = Math.min(desiredColumn, lines.get(cursorLine).length());
        }
    }

    public void home(boolean extend) {
        beginOrClearSelection(extend);
        cursorColumn = 0;
        desiredColumn = -1;
    }

    public void end(boolean extend) {
        beginOrClearSelection(extend);
        cursorColumn = lines.get(cursorLine).length();
        desiredColumn = -1;
    }

    private void beginOrClearSelection(boolean extend) {
        if (extend) {
            if (anchorLine < 0) {
                anchorLine = cursorLine;
                anchorColumn = cursorColumn;
            }
        } else {
            anchorLine = -1;
            anchorColumn = -1;
        }
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}
