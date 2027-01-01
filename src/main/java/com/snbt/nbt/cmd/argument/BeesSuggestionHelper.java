package com.snbt.nbt.cmd.argument;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import com.snbt.nbt.cmd.procedure.snbt.item.BeesProcedure;

import net.minecraft.server.command.ServerCommandSource;

import java.util.concurrent.CompletableFuture;

public class BeesSuggestionHelper implements SuggestionProvider<ServerCommandSource> {
    public static final BeesSuggestionHelper INSTANCE = new BeesSuggestionHelper();
    private BeesSuggestionHelper() {}

    @Override
    public CompletableFuture<Suggestions> getSuggestions(CommandContext<ServerCommandSource> ctx, SuggestionsBuilder b) {
        try {
            String remaining = b.getRemaining();
            String prefixWords; String partialWord;
            if (remaining.isEmpty() || remaining.endsWith(" ")) { prefixWords = remaining; partialWord = ""; }
            else {
                int ls = remaining.lastIndexOf(' ');
                if (ls == -1) { prefixWords = ""; partialWord = remaining; }
                else { prefixWords = remaining.substring(0, ls + 1); partialWord = remaining.substring(ls + 1); }
            }
            for (String k : BeesProcedure.suggestKeys(prefixWords, ctx.getSource())) {
                if (k.toLowerCase().startsWith(partialWord.toLowerCase())) {
                    b.suggest(prefixWords + k);
                }
            }
        } catch (Exception ignored) {}
        return b.buildFuture();
    }
}