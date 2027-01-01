package com.snbt.nbt.cmd.argument;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import net.minecraft.block.Block;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.server.command.ServerCommandSource;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

public class BlockOrTagSuggestionProvider implements SuggestionProvider<ServerCommandSource> {
    public static final BlockOrTagSuggestionProvider INSTANCE = new BlockOrTagSuggestionProvider();

    private BlockOrTagSuggestionProvider() {}

    @Override
    public CompletableFuture<Suggestions> getSuggestions(CommandContext<ServerCommandSource> context,
                                                         SuggestionsBuilder builder) {
        try {
            Registry<Block> registry = context.getSource().getServer().getRegistryManager()
                    .getOptional(RegistryKeys.BLOCK).orElse(null);
            if (registry == null) return builder.buildFuture();

            String remaining = builder.getRemaining();
            boolean tagMode = remaining.startsWith("#");
            String prefix = tagMode ? "#" : "";
            String partial = (tagMode ? remaining.substring(1) : remaining).toLowerCase();

            if (tagMode) {
                // 补全标签
                Set<TagKey<Block>> tags = new LinkedHashSet<>();
                for (RegistryEntry<Block> entry : registry.streamEntries().toList()) {
                    try {
                        entry.streamTags().forEach(tags::add);
                    } catch (Throwable ignored) {}
                }
                for (TagKey<Block> tag : tags) {
                    String id = tag.id().toString();
                    if (id.toLowerCase().startsWith(partial)) {
                        builder.suggest("#" + id);
                    }
                }
            } else {
                // 补全方块
                for (RegistryEntry<Block> entry : registry.streamEntries().toList()) {
                    String id = entry.getKey().get().getValue().toString();
                    if (id.toLowerCase().startsWith(partial)) {
                        builder.suggest(id);
                    }
                }
            }
        } catch (Exception ignored) {}
        return builder.buildFuture();
    }
}