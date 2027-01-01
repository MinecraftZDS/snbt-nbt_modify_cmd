package com.snbt.nbt.cmd.argument;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import net.minecraft.server.command.ServerCommandSource;

import java.util.concurrent.CompletableFuture;

public class HexColorSuggestionProvider implements SuggestionProvider<ServerCommandSource> {
    public static final HexColorSuggestionProvider INSTANCE = new HexColorSuggestionProvider();
    private static final String HEX = "0123456789abcdef";

    private HexColorSuggestionProvider() {}

    @Override
    public CompletableFuture<Suggestions> getSuggestions(CommandContext<ServerCommandSource> ctx,
                                                         SuggestionsBuilder builder) {
        String remaining = builder.getRemaining().toLowerCase();
        if (remaining.length() >= 6) return builder.buildFuture();
        for (int i = 0; i < remaining.length(); i++) {
            if (HEX.indexOf(remaining.charAt(i)) < 0) return builder.buildFuture();
        }
        for (int i = 0; i < HEX.length(); i++) {
            builder.suggest(remaining + HEX.charAt(i));
        }
        return builder.buildFuture();
    }
}