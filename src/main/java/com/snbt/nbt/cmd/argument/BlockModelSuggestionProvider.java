package com.snbt.nbt.cmd.argument;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import net.minecraft.server.command.ServerCommandSource;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

public class BlockModelSuggestionProvider implements SuggestionProvider<ServerCommandSource> {
    public static final BlockModelSuggestionProvider INSTANCE = new BlockModelSuggestionProvider();

    private static final Map<String, Object> ROOT = new LinkedHashMap<>();
    static {
        ROOT.put("RenderType", null);
        ROOT.put("Texture", faces());
        ROOT.put("Brightness", null);
        ROOT.put("CollisionBox", null);
        ROOT.put("RedstoneStrength", null);
        ROOT.put("BlockAttribute", attr());
        ROOT.put("Model", null);
    }

    private static Map<String, Object> faces() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("north", oneFace());
        m.put("south", oneFace());
        m.put("east", oneFace());
        m.put("west", oneFace());
        m.put("up", oneFace());
        m.put("down", oneFace());
        return m;
    }

    private static Map<String, Object> oneFace() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("type", null);
        m.put("texture", null);
        m.put("rotate", null);
        m.put("color", null);
        return m;
    }

    private static Map<String, Object> attr() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("ExplosionResistance", null);
        m.put("DestroyHardness", null);
        Map<String, Object> d = new LinkedHashMap<>();
        d.put("Type", null);
        d.put("Level", null);
        m.put("Destroy", d);
        return m;
    }

    private BlockModelSuggestionProvider() {}

    @Override
    @SuppressWarnings("unchecked")
    public CompletableFuture<Suggestions> getSuggestions(CommandContext<ServerCommandSource> ctx,
                                                         SuggestionsBuilder builder) {
        String value = builder.getRemaining();
        if (value.isEmpty()) return builder.buildFuture();

        ContextInfo ci = parseIncomplete(value);
        if (ci.path == null) return builder.buildFuture();

        Map<String, Object> node = ROOT;
        for (String p : ci.path) {
            Object c = node.get(p);
            if (!(c instanceof Map)) return builder.buildFuture();
            node = (Map<String, Object>) c;
        }

        String quote = ci.base.endsWith("\"") ? "" : "\"";
        for (String key : node.keySet()) {
            if (key.toLowerCase().startsWith(ci.prefix.toLowerCase())) {
                builder.suggest(ci.base + quote + key + "\": ");
            }
        }
        return builder.buildFuture();
    }

    // ==================== 解析器 ====================

    private static class ContextInfo {
        List<String> path;
        String prefix = "";
        String base = "";
    }

    private static ContextInfo parseIncomplete(String s) {
        ContextInfo r = new ContextInfo();
        r.base = s;
        r.path = new ArrayList<>();

        Deque<List<String>> stack = new ArrayDeque<>();
        List<String> path = new ArrayList<>();

        int i = 0, n = s.length();
        while (i < n) {
            char c = s.charAt(i);

            if (c == '{') {
                stack.push(new ArrayList<>(path));
                path = new ArrayList<>();
                i++;
                continue;
            }
            if (c == '}') {
                if (!stack.isEmpty()) path = stack.pop();
                i++;
                continue;
            }
            if (c == '"') {
                int j = i + 1;
                while (j < n && s.charAt(j) != '"') {
                    if (s.charAt(j) == '\\' && j + 1 < n) j++;
                    j++;
                }
                if (j >= n) {
                    // 未闭合字符串 = 正在输入 key
                    r.prefix = s.substring(i + 1);
                    r.base = s.substring(0, i + 1);
                    r.path = path;
                    return r;
                }
                String key = s.substring(i + 1, j);
                int k = j + 1;
                while (k < n && Character.isWhitespace(s.charAt(k))) k++;
                if (k < n && s.charAt(k) == ':') {
                    int m = k + 1;
                    while (m < n && Character.isWhitespace(s.charAt(m))) m++;
                    if (m < n && s.charAt(m) == '{') {
                        path.add(key);
                        i = m + 1;
                        continue;
                    }
                    i = skipValue(s, m);
                    continue;
                }
                i = j + 1;
                continue;
            }
            i++;
        }

        // 末尾是 { 或 ,（无正在输入的 key）
        if (stack.isEmpty() && path.isEmpty() && s.isEmpty()) return r;
        r.base = s;
        r.path = path;
        r.prefix = "";
        return r;
    }

    private static int skipValue(String s, int start) {
        int i = start, n = s.length();
        if (i >= n) return i;
        char c = s.charAt(i);
        if (c == '"') {
            i++;
            while (i < n && s.charAt(i) != '"') {
                if (s.charAt(i) == '\\' && i + 1 < n) i++;
                i++;
            }
            return i + 1;
        }
        if (c == '[') {
            int depth = 1;
            i++;
            while (i < n && depth > 0) {
                if (s.charAt(i) == '[') depth++;
                else if (s.charAt(i) == ']') depth--;
                i++;
            }
            return i;
        }
        while (i < n && ",}]".indexOf(s.charAt(i)) < 0) i++;
        return i;
    }
}