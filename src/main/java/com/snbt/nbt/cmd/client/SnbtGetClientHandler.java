package com.snbt.nbt.cmd.client;

import com.snbt.nbt.cmd.config.ModConfig;
import com.snbt.nbt.cmd.network.SnbtGetPayload;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.ClickEvent;
import net.minecraft.text.MutableText;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.awt.Desktop;
import java.net.URI;
import java.nio.file.Path;
import java.util.List;

public final class SnbtGetClientHandler {
    private SnbtGetClientHandler() {}

    public static void handle(SnbtGetPayload payload) {
        MinecraftClient client = MinecraftClient.getInstance();
        ModConfig config = ModConfig.getInstance();
        String content = payload.content();

        if (content.length() <= config.getMaxChars) {
            // 直接在聊天框显示
            List<SnbtHighlighter.Segment> segs = SnbtHighlighter.scan(content, payload.isSnbt());
            MutableText text = Text.empty();
            for (SnbtHighlighter.Segment seg : segs) {
                MutableText part = Text.literal(seg.text());
                if (!seg.style().htmlColor.isEmpty()) {
                    int rgb = Integer.parseInt(seg.style().htmlColor.substring(1), 16);
                    part.setStyle(Style.EMPTY.withColor(rgb));
                }
                text.append(part);
            }
            if (client.inGameHud != null) {
                client.inGameHud.getChatHud().addMessage(text);
            }
            return;
        }

        String mcVersion = net.fabricmc.loader.api.FabricLoader.getInstance()
                .getModContainer("minecraft")
                .map(c -> c.getMetadata().getVersion().getFriendlyString())
                .orElse("unknown");
        Path snbtDir = client.runDirectory.toPath()
                .resolve("versions")
                .resolve(mcVersion)
                .resolve("snbtget");
        Path file = HtmlFileManager.ensureFile(content, payload.isSnbt(), snbtDir);

        MutableText link = Text.literal("[单击显示完整内容]")
                .setStyle(Style.EMPTY
                        .withItalic(true)
                        .withColor(Formatting.GRAY)
                        .withClickEvent(new ClickEvent.OpenUrl(
                                URI.create("file:///" + file.toAbsolutePath().toString().replace("\\", "/"))
                        )));

        if (client.inGameHud != null) {
            client.inGameHud.getChatHud().addMessage(link);
        }
    }

    // 备用：如果 OpenUrl 被系统拒绝，可用这个强制打开
    @SuppressWarnings("unused")
    private static void forceOpen(Path file) {
        try {
            Desktop.getDesktop().browse(file.toUri());
        } catch (Exception ignored) {}
    }
}