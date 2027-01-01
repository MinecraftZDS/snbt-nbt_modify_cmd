package com.snbt.nbt.cmd.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.snbt.nbt.cmd.config.ModConfig;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.List;
import java.util.stream.Stream;

public final class HtmlFileManager {
    private HtmlFileManager() {}

    public static Path ensureFile(String content, boolean isSnbt, Path snbtDir) {
        try {
            Files.createDirectories(snbtDir);

            String hash = sha256(content + "|" + isSnbt);
            String marker = "<!--HASH:" + hash + "-->";

            // 扫描已有 html，找同 hash
            if (Files.exists(snbtDir)) {
                try (Stream<Path> stream = Files.list(snbtDir)) {
                    for (Path p : stream.filter(x -> x.toString().endsWith(".html")).toList()) {
                        try {
                            List<String> lines = Files.readAllLines(p, StandardCharsets.UTF_8);
                            if (!lines.isEmpty() && lines.get(0).equals(marker)) {
                                return p;  // 复用
                            }
                        } catch (IOException ignored) {}
                    }
                }
            }

            // 清空旧文件
            try (Stream<Path> stream = Files.list(snbtDir)) {
                stream.forEach(p -> {
                    try { Files.delete(p); } catch (IOException ignored) {}
                });
            }

            String fileName = System.currentTimeMillis() + ".html";
            Path file = snbtDir.resolve(fileName);
            String html = marker + "\n" + generateHtml(content, isSnbt, ModConfig.getInstance());
            Files.writeString(file, html, StandardCharsets.UTF_8);
            return file;
        } catch (IOException e) {
            return null;
        }
    }

    private static String generateHtml(String content, boolean isSnbt, ModConfig config) {
        String pretty = isSnbt ? content : indentJson(content, config.getIndentSpaces);
        List<SnbtHighlighter.Segment> segs = SnbtHighlighter.scan(pretty, isSnbt);
        StringBuilder body = new StringBuilder();
        for (SnbtHighlighter.Segment seg : segs) {
            String esc = escapeHtml(seg.text());
            if (seg.style().htmlColor.isEmpty()) {
                body.append(esc);
            } else {
                body.append("<span style=\"color:").append(seg.style().htmlColor)
                        .append("\">").append(esc).append("</span>");
            }
        }

        String ws = config.getAutoWrapHtml ? "pre-wrap" : "pre";

        return "<!DOCTYPE html>\n" +
                "<html>\n<head>\n<meta charset=\"UTF-8\">\n<title>SNBT Get</title>\n" +
                "<style>\n" +
                "body{background:#1e1e1e;color:#d4d4d4;font-family:'Consolas','Menlo',monospace;padding:16px;margin:0;}\n" +
                "pre{white-space:" + ws + ";margin:0;}\n" +
                "</style>\n</head>\n<body>\n<pre>" + body + "</pre>\n</body>\n</html>\n";
    }

    private static String indentJson(String compact, int spaces) {
        try {
            JsonElement el = JsonParser.parseString(compact);
            Gson gson = new GsonBuilder()
                    .setPrettyPrinting()
                    .disableHtmlEscaping()
                    .create();
            String pretty = gson.toJson(el);

            if (spaces != 2) {
                String[] lines = pretty.split("\n", -1);
                StringBuilder sb = new StringBuilder();
                for (int i = 0; i < lines.length; i++) {
                    String line = lines[i];
                    int lead = 0;
                    while (lead < line.length() && line.charAt(lead) == ' ') lead++;
                    int level = lead / 2;
                    sb.append(" ".repeat(level * spaces));
                    sb.append(line.substring(lead));
                    if (i < lines.length - 1) sb.append("\n");
                }
                return sb.toString();
            }
            return pretty;
        } catch (Exception e) {
            return compact;
        }
    }

    private static String escapeHtml(String s) {
        return s.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;");
    }

    private static String sha256(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] bytes = md.digest(input.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : bytes) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (Exception e) {
            return Integer.toHexString(input.hashCode());
        }
    }
}