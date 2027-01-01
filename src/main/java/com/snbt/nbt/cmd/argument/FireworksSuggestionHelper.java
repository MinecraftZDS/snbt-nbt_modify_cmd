package com.snbt.nbt.cmd.argument;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import com.snbt.nbt.cmd.procedure.snbt.item.FireworksProcedure;
import net.minecraft.server.command.ServerCommandSource;

import java.util.List;
import java.util.concurrent.CompletableFuture;

public class FireworksSuggestionHelper implements SuggestionProvider<ServerCommandSource> {
    public static final FireworksSuggestionHelper INSTANCE = new FireworksSuggestionHelper();
    private static final String HEX = "0123456789abcdef";

    private FireworksSuggestionHelper() {}

    @Override
    public CompletableFuture<Suggestions> getSuggestions(CommandContext<ServerCommandSource> ctx, SuggestionsBuilder b) {
        try {
            String remaining = b.getRemaining();
            String prefixWords; String partialWord;
            if (remaining.isEmpty() || remaining.endsWith(" ")) {
                prefixWords = remaining; partialWord = "";
            } else {
                int ls = remaining.lastIndexOf(' ');
                if (ls == -1) { prefixWords = ""; partialWord = remaining; }
                else { prefixWords = remaining.substring(0, ls + 1); partialWord = remaining.substring(ls + 1); }
            }

            // ===== hex 逐位补全 =====
            List<String> tokens = FireworksProcedure.tokenize(prefixWords.trim());
            String lastKey = tokens.isEmpty() ? null : tokens.get(tokens.size() - 1);
            boolean hexMode = ("colors".equals(lastKey) || "fade_colors".equals(lastKey))
                    && partialWord.length() < 6
                    && isHexPartial(partialWord);

            if (hexMode) {
                for (int i = 0; i < HEX.length(); i++) {
                    String c = HEX.substring(i, i + 1);
                    if (c.startsWith(partialWord.toLowerCase())) {
                        b.suggest(prefixWords + partialWord + c);
                    }
                }
                return b.buildFuture();
            }

            // ===== 常规补全 =====
            for (String c : FireworksProcedure.suggestNext(prefixWords)) {
                if (c.toLowerCase().startsWith(partialWord.toLowerCase())) {
                    b.suggest(prefixWords + c);
                }
            }
        } catch (Exception ignored) {}
        return b.buildFuture();
    }

    private static boolean isHexPartial(String s) {
        for (int i = 0; i < s.length(); i++) {
            if (HEX.indexOf(Character.toLowerCase(s.charAt(i))) < 0) return false;
        }
        return true;
    }
}