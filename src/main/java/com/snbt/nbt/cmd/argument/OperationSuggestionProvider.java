package com.snbt.nbt.cmd.argument;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import net.minecraft.server.command.ServerCommandSource;

import java.util.concurrent.CompletableFuture;

public class OperationSuggestionProvider implements SuggestionProvider<ServerCommandSource> {
    public static final OperationSuggestionProvider INSTANCE = new OperationSuggestionProvider();

    private OperationSuggestionProvider() {}

    @Override
    public CompletableFuture<Suggestions> getSuggestions(CommandContext<ServerCommandSource> context, SuggestionsBuilder builder) {
        String remaining = builder.getRemaining();
        if ("add_value".startsWith(remaining)) builder.suggest("add_value");
        if ("add_multiplied_base".startsWith(remaining)) builder.suggest("add_multiplied_base");
        if ("add_multiplied_total".startsWith(remaining)) builder.suggest("add_multiplied_total");
        return builder.buildFuture();
    }
}