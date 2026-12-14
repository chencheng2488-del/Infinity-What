package com.bandybus.infwhat.client.screen.json;

import java.util.ArrayList;
import java.util.List;

/** Small JSON tokenizer for syntax highlighting; never throws. */
public final class JsonTokenizer {
    public enum Type {
        KEY, STRING, NUMBER, LITERAL, PUNCTUATION, WHITESPACE, ERROR
    }

    public static final class Token {
        private final Type type;
        private final int start;
        private final int end;

        public Token(Type type, int start, int end) {
            this.type = type;
            this.start = start;
            this.end = end;
        }

        public Type type() {
            return type;
        }

        public int start() {
            return start;
        }

        public int end() {
            return end;
        }
    }

    private JsonTokenizer() {
    }

    public static List<Token> tokenizeLine(String line) {
        List<Token> tokens = new ArrayList<>();
        int i = 0;
        while (i < line.length()) {
            char c = line.charAt(i);
            if (Character.isWhitespace(c)) {
                int start = i;
                while (i < line.length() && Character.isWhitespace(line.charAt(i))) {
                    i++;
                }
                tokens.add(new Token(Type.WHITESPACE, start, i));
            } else if (c == '"') {
                int start = i;
                i++;
                boolean closed = false;
                while (i < line.length()) {
                    char ch = line.charAt(i);
                    if (ch == '\\' && i + 1 < line.length()) {
                        i += 2;
                        continue;
                    }
                    i++;
                    if (ch == '"') {
                        closed = true;
                        break;
                    }
                }
                Type type = closed ? Type.STRING : Type.ERROR;
                if (closed) {
                    int j = i;
                    while (j < line.length() && Character.isWhitespace(line.charAt(j))) {
                        j++;
                    }
                    if (j < line.length() && line.charAt(j) == ':') {
                        type = Type.KEY;
                    }
                }
                tokens.add(new Token(type, start, i));
            } else if (c == '{' || c == '}' || c == '[' || c == ']' || c == ':' || c == ',') {
                tokens.add(new Token(Type.PUNCTUATION, i, i + 1));
                i++;
            } else if (c == '-' || Character.isDigit(c)) {
                int start = i;
                i++;
                while (i < line.length()) {
                    char ch = line.charAt(i);
                    if (Character.isDigit(ch) || ch == '.' || ch == 'e' || ch == 'E'
                            || ch == '+' || ch == '-') {
                        i++;
                    } else {
                        break;
                    }
                }
                tokens.add(new Token(Type.NUMBER, start, i));
            } else if (Character.isLetter(c)) {
                int start = i;
                while (i < line.length() && Character.isLetter(line.charAt(i))) {
                    i++;
                }
                String word = line.substring(start, i);
                Type type = "true".equals(word) || "false".equals(word) || "null".equals(word)
                        ? Type.LITERAL : Type.ERROR;
                tokens.add(new Token(type, start, i));
            } else {
                tokens.add(new Token(Type.ERROR, i, i + 1));
                i++;
            }
        }
        return tokens;
    }
}
