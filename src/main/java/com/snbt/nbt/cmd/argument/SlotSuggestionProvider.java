package com.snbt.nbt.cmd.argument;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import net.minecraft.server.command.ServerCommandSource;

import java.util.concurrent.CompletableFuture;

public class SlotSuggestionProvider implements SuggestionProvider<ServerCommandSource> {
    public static final SlotSuggestionProvider INSTANCE = new SlotSuggestionProvider();

    private SlotSuggestionProvider() {}

    @Override
    public CompletableFuture<Suggestions> getSuggestions(CommandContext<ServerCommandSource> context, SuggestionsBuilder builder) {
        String remaining = builder.getRemaining();
        String[] slots = {"head", "chest", "legs", "feet", "mainhand", "offhand"};
        for (String slot : slots) {
            if (slot.startsWith(remaining)) {
                builder.suggest(slot);
            }
        }
        return builder.buildFuture();
    }
}