package com.snbt.nbt.cmd.argument;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.util.Identifier;
import net.minecraft.world.dimension.DimensionOptions;

import java.util.concurrent.CompletableFuture;

public class DimensionSuggestionProvider implements SuggestionProvider<ServerCommandSource> {
    public static final DimensionSuggestionProvider INSTANCE = new DimensionSuggestionProvider();

    private DimensionSuggestionProvider() {}

    @Override
    public CompletableFuture<Suggestions> getSuggestions(CommandContext<ServerCommandSource> context, SuggestionsBuilder builder) {
        try {
            Registry<DimensionOptions> registry = context.getSource().getServer().getRegistryManager()
                    .getOptional(RegistryKeys.DIMENSION).orElse(null);
            if (registry != null) {
                String remaining = builder.getRemaining().toLowerCase();
                for (Identifier id : registry.getIds()) {
                    String idStr = id.toString();
                    if (idStr.toLowerCase().startsWith(remaining)) {
                        builder.suggest(idStr);
                    }
                }
            }
        } catch (Exception ignored) {}
        return builder.buildFuture();
    }
}