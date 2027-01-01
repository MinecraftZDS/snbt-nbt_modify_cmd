package com.snbt.nbt.cmd.client;

import java.util.ArrayList;
import java.util.List;

public final class SnbtHighlighter {
    private SnbtHighlighter() {}

    public enum Style {
        PLAIN("", ""),
        NUMBER("§6", "#ffaa00"),
        KEY("§b", "#55ffff"),
        VALUE("§a", "#55ff55"),
        BRACKET("§f", "#ffffff"),
        BOOL("§d", "#ff55ff"),
        PUNCT("§7", "#aaaaaa"),
        SNBT_KEY("§c", "#ff5555");

        public final String chatCode;
        public final String htmlColor;
        Style(String chatCode, String htmlColor) {
            this.chatCode = chatCode;
            this.htmlColor = htmlColor;
        }
    }

    public record Segment(String text, Style style) {}

    public static List<Segment> scan(String s, boolean snbt) {
        List<Segment> out = new ArrayList<>();
        int i = 0, n = s.length();
        while (i < n) {
            char c = s.charAt(i);

            if (Character.isWhitespace(c)) {
                int j = i;
                while (j < n && Character.isWhitespace(s.charAt(j))) j++;
                out.add(new Segment(s.substring(i, j), Style.PLAIN));
                i = j;
                continue;
            }
            if (c == '{' || c == '}' || c == '[' || c == ']') {
                out.add(new Segment(String.valueOf(c), Style.BRACKET));
                i++;
                continue;
            }
            if (c == ',' || c == ':') {
                out.add(new Segment(String.valueOf(c), Style.PUNCT));
                i++;
                continue;
            }
            if (c == '"') {
                int j = i + 1;
                while (j < n && s.charAt(j) != '"') {
                    if (s.charAt(j) == '\\' && j + 1 < n) j++;
                    j++;
                }
                if (j >= n) j = n - 1;
                String lit = s.substring(i, j + 1);
                int k = j + 1;
                while (k < n && Character.isWhitespace(s.charAt(k))) k++;
                boolean isKey = k < n && s.charAt(k) == ':';
                out.add(new Segment(lit, isKey ? Style.KEY : Style.VALUE));
                i = j + 1;
                continue;
            }
            // snbt 顶层 key：minecraft:xxx=  → 整段红
            if (snbt) {
                int eq = scanSnbtTopKey(s, i);
                if (eq != -1) {
                    out.add(new Segment(s.substring(i, eq + 1), Style.SNBT_KEY));
                    i = eq + 1;
                    continue;
                }
            }
            // 数字
            if (c == '-' || Character.isDigit(c)) {
                int j = i;
                while (j < n && (Character.isDigit(s.charAt(j)) || s.charAt(j) == '.'
                        || s.charAt(j) == 'e' || s.charAt(j) == 'E' || s.charAt(j) == '-'
                        || s.charAt(j) == '+')) j++;
                if (j < n && "bBsSlLfFdD".indexOf(s.charAt(j)) >= 0) j++;
                out.add(new Segment(s.substring(i, j), Style.NUMBER));
                i = j;
                continue;
            }
            // 普通 word（: 是分隔符，不属于 word）
            int j = i;
            while (j < n && !Character.isWhitespace(s.charAt(j))
                    && "{}[],\"=".indexOf(s.charAt(j)) < 0
                    && s.charAt(j) != ':') {
                j++;
            }
            if (j == i) {
                out.add(new Segment(String.valueOf(c), Style.PLAIN));
                i++;
                continue;
            }
            String word = s.substring(i, j);
            int k = j;
            while (k < n && Character.isWhitespace(s.charAt(k))) k++;
            if (k < n && s.charAt(k) == ':') {
                out.add(new Segment(word, Style.KEY));
            } else if (word.equals("true") || word.equals("false")) {
                out.add(new Segment(word, Style.BOOL));
            } else {
                out.add(new Segment(word, Style.VALUE));
            }
            i = j;
        }
        return out;
    }

    /** snbt 模式：匹配 `[a-zA-Z0-9_.:/\\-]+=`，返回 `=` 的下标；失败返回 -1 */
    private static int scanSnbtTopKey(String s, int start) {
        int i = start;
        int n = s.length();
        while (i < n) {
            char c = s.charAt(i);
            if ((c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z')
                    || (c >= '0' && c <= '9')
                    || c == '_' || c == '-' || c == '.' || c == ':' || c == '/') {
                i++;
                continue;
            }
            break;
        }
        if (i > start && i < n && s.charAt(i) == '=') {
            return i;
        }
        return -1;
    }
}