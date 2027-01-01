package com.snbt.nbt.cmd.argument;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import net.minecraft.loot.LootTable;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.command.ServerCommandSource;

import java.util.concurrent.CompletableFuture;

public class LootTableSuggestionProvider implements SuggestionProvider<ServerCommandSource> {
    public static final LootTableSuggestionProvider INSTANCE = new LootTableSuggestionProvider();

    private LootTableSuggestionProvider() {}

    @Override
    public CompletableFuture<Suggestions> getSuggestions(CommandContext<ServerCommandSource> context, SuggestionsBuilder builder) {
        try {
            var server = context.getSource().getServer();

            var wrapperLookup = server.getReloadableRegistries().createRegistryLookup();

            var lootRegistry = wrapperLookup.getOptional(RegistryKeys.LOOT_TABLE).orElse(null);
            if (lootRegistry == null) {
                System.out.println("[SNBT] Loot table registry wrapper is null");
                return builder.buildFuture();
            }

            String remaining = builder.getRemaining().toLowerCase();
            int count = 0;
            for (RegistryEntry.Reference<LootTable> entry : lootRegistry.streamEntries().toList()) {
                RegistryKey<LootTable> key = entry.getKey().orElse(null);
                if (key == null) continue;
                String id = key.getValue().toString();
                if (id.toLowerCase().startsWith(remaining)) {
                    builder.suggest(id);
                    count++;
                }
            }
            System.out.println("[SNBT] Suggested " + count + " loot tables");

        } catch (Exception e) {
            System.out.println("[SNBT] Exception: " + e);
            e.printStackTrace();
        }
        return builder.buildFuture();
    }
}