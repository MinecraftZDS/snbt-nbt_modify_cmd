package com.snbt.nbt.cmd.argument;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.command.ServerCommandSource;

import java.util.concurrent.CompletableFuture;

public class EnchantmentSuggestionProvider implements SuggestionProvider<ServerCommandSource> {
    public static final EnchantmentSuggestionProvider INSTANCE = new EnchantmentSuggestionProvider();

    private EnchantmentSuggestionProvider() {}

    @Override
    public CompletableFuture<Suggestions> getSuggestions(CommandContext<ServerCommandSource> context, SuggestionsBuilder builder) {
        try {
            var registryManager = context.getSource().getServer().getRegistryManager();
            Registry<Enchantment> registry = registryManager.getOptional(RegistryKeys.ENCHANTMENT).orElse(null);
            if (registry != null) {
                for (RegistryEntry<Enchantment> entry : registry.streamEntries().toList()) {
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