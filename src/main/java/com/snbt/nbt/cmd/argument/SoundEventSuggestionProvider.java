package com.snbt.nbt.cmd.argument;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import com.snbt.nbt.cmd.procedure.snbt.item.InstrumentProcedure;

import net.minecraft.server.command.ServerCommandSource;

import java.util.concurrent.CompletableFuture;

public class SoundEventSuggestionProvider implements SuggestionProvider<ServerCommandSource> {
    public static final SoundEventSuggestionProvider INSTANCE = new SoundEventSuggestionProvider();
    private SoundEventSuggestionProvider() {}

    @Override
    public CompletableFuture<Suggestions> getSuggestions(CommandContext<ServerCommandSource> context, SuggestionsBuilder builder) {
        try {
            String remaining = builder.getRemaining().toLowerCase();
            for (String id : InstrumentProcedure.getSoundEventIds(context.getSource())) {
                if (id.toLowerCase().startsWith(remaining)) builder.suggest(id);
            }
        } catch (Exception ignored) {}
        return builder.buildFuture();
    }
}