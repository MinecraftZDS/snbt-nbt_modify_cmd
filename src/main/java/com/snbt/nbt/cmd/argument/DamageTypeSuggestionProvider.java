package com.snbt.nbt.cmd.argument;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import net.minecraft.entity.damage.DamageType;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.command.ServerCommandSource;

import java.util.concurrent.CompletableFuture;

public class DamageTypeSuggestionProvider implements SuggestionProvider<ServerCommandSource> {
    public static final DamageTypeSuggestionProvider INSTANCE = new DamageTypeSuggestionProvider();

    private DamageTypeSuggestionProvider() {}

    @Override
    public CompletableFuture<Suggestions> getSuggestions(CommandContext<ServerCommandSource> context, SuggestionsBuilder builder) {
        try {
            Registry<DamageType> registry = context.getSource().getServer().getRegistryManager()
                    .getOptional(RegistryKeys.DAMAGE_TYPE).orElse(null);
            if (registry != null) {
                for (RegistryEntry<DamageType> entry : registry.streamEntries().toList()) {
                    String id = entry.getKey().get().getValue().toString();
                    if (id.startsWith(builder.getRemaining())) {
                        builder.suggest(id);
                    }
                }
            }
        } catch (Exception ignored) {}
        return builder.buildFuture();
    }
}