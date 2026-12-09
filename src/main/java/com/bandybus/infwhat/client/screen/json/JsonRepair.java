package com.bandybus.infwhat.client.screen.json;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/**
 * Best-effort JSON repair suggestions. Never mutates the caller's text and never
 * applies a change; the editor must show the diff and require an explicit action.
 */
public final class JsonRepair {
    public static final class Result {
        private final String repaired;
        private final List<String> issues;

        Result(String repaired, List<String> issues) {
            this.repaired = repaired;
            this.issues = issues;
        }

        public String repaired() {
            return repaired;
        }

        public List<String> issues() {
            return issues;
        }

        public boolean changed() {
            return !issues.isEmpty();
        }
    }

    private JsonRepair() {
    }

    public static Result suggest(String input) {
        List<String> issues = new ArrayList<String>();
        if (input == null) {
            input = "";
        }
        StringBuilder out = new StringBuilder(input.length() + 8);
        Deque<Character> stack = new ArrayDeque<Character>();
        boolean inString = false;
        boolean escaped = false;
        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);
            if (inString) {
                out.append(c);
                if (escaped) {
                    escaped = false;
                } else if (c == '\\') {
                    escaped = true;
                } else if (c == '"') {
                    inString = false;
                }
                continue;
            }
            if (c == '"') {
                inString = true;
                out.append(c);
            } else if (c == '{' || c == '[') {
                stack.push(c == '{' ? '}' : ']');
                out.append(c);
            } else if (c == '}' || c == ']') {
                if (!stack.isEmpty() && stack.peek() == c) {
                    stack.pop();
                } else {
                    issues.add("unexpected closing " + c + " at " + (i + 1));
                }
                out.append(c);
            } else if (c == ',') {
                out.append(c);
            } else {
                out.append(c);
            }
        }
        if (inString) {
            out.append('"');
            issues.add("unterminated string");
        }
        while (!stack.isEmpty()) {
            char expected = stack.pop();
            out.append(expected);
            issues.add("missing closing " + expected);
        }
        String repaired = removeTrailingCommas(out.toString());
        if (!repaired.equals(out.toString())) {
            issues.add("removed trailing comma");
        }
        return new Result(repaired, issues);
    }

    private static String removeTrailingCommas(String text) {
        StringBuilder out = new StringBuilder(text.length());
        boolean inString = false;
        boolean escaped = false;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (inString) {
                out.append(c);
                if (escaped) {
                    escaped = false;
                } else if (c == '\\') {
                    escaped = true;
                } else if (c == '"') {
                    inString = false;
                }
                continue;
            }
            if (c == '"') {
                inString = true;
                out.append(c);
                continue;
            }
            if (c == ',') {
                int j = i + 1;
                while (j < text.length() && Character.isWhitespace(text.charAt(j))) {
                    j++;
                }
                if (j < text.length() && (text.charAt(j) == '}' || text.charAt(j) == ']')) {
                    continue;
                }
            }
            out.append(c);
        }
        return out.toString();
    }

    /** Non-syntax problems that still make a loot table invalid or suspicious. */
    public static List<String> semanticIssues(String input) {
        List<String> issues = new ArrayList<String>();
        String text = input == null ? "" : input.trim();
        if (!text.startsWith("{")) {
            issues.add("root is not an object");
            return issues;
        }
        if (!text.contains("\"pools\"")) {
            issues.add("missing pools array");
        }
        int itemAt = text.indexOf("\"minecraft:item\"");
        while (itemAt >= 0) {
            int close = text.indexOf('}', itemAt);
            String entry = close < 0 ? text.substring(itemAt) : text.substring(itemAt, close);
            if (!entry.contains("\"name\"")) {
                issues.add("item entry missing name near offset " + itemAt);
                break;
            }
            itemAt = text.indexOf("\"minecraft:item\"", itemAt + 1);
        }
        if (text.matches("(?s).*}\\s*\\{.*")) {
            issues.add("possible missing comma between objects");
        }
        return issues;
    }

    /** Simple bracket report used by tests and diagnostics. */
    public static List<String> bracketIssues(String text) {
        List<String> issues = new ArrayList<String>();
        Deque<Character> stack = new ArrayDeque<Character>();
        boolean inString = false;
        boolean escaped = false;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (inString) {
                if (escaped) {
                    escaped = false;
                } else if (c == '\\') {
                    escaped = true;
                } else if (c == '"') {
                    inString = false;
                }
                continue;
            }
            if (c == '"') {
                inString = true;
            } else if (c == '{' || c == '[') {
                stack.push(c == '{' ? '}' : ']');
            } else if (c == '}' || c == ']') {
                if (stack.isEmpty() || stack.peek() != c) {
                    issues.add("unexpected " + c + " at " + (i + 1));
                } else {
                    stack.pop();
                }
            }
        }
        if (inString) {
            issues.add("unterminated string");
        }
        while (!stack.isEmpty()) {
            issues.add("missing " + stack.pop());
        }
        return issues;
    }
}
