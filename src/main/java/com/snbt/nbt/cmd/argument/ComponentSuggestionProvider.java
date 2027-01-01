package com.snbt.nbt.cmd.argument;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import net.minecraft.component.ComponentType;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.command.ServerCommandSource;

import java.util.Objects;
import java.util.concurrent.CompletableFuture;

public class ComponentSuggestionProvider implements SuggestionProvider<ServerCommandSource> {
    public static final ComponentSuggestionProvider INSTANCE = new ComponentSuggestionProvider();

    private ComponentSuggestionProvider() {}

    @Override
    public CompletableFuture<Suggestions> getSuggestions(CommandContext<ServerCommandSource> context, SuggestionsBuilder builder) {
        try {
            Registry<ComponentType<?>> registry = context.getSource().getServer().getRegistryManager()
                    .getOptional(RegistryKeys.DATA_COMPONENT_TYPE).orElse(null);
            if (registry != null) {
                for (ComponentType<?> type : registry) {
                    String id = Objects.requireNonNull(registry.getId(type), "Component type ID is null").toString();
                    if (id.startsWith(builder.getRemaining())) {
                        builder.suggest(id);
                    }
                }
            }
        } catch (Exception ignored) {}
        return builder.buildFuture();
    }
}