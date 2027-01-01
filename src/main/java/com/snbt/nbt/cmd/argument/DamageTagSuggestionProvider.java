package com.snbt.nbt.cmd.argument;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import net.minecraft.entity.damage.DamageType;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.server.command.ServerCommandSource;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

public class DamageTagSuggestionProvider implements SuggestionProvider<ServerCommandSource> {
    public static final DamageTagSuggestionProvider INSTANCE = new DamageTagSuggestionProvider();
    private DamageTagSuggestionProvider() {}

    @Override
    public CompletableFuture<Suggestions> getSuggestions(CommandContext<ServerCommandSource> context, SuggestionsBuilder builder) {
        try {
            Registry<DamageType> registry = context.getSource().getServer().getRegistryManager()
                    .getOptional(RegistryKeys.DAMAGE_TYPE).orElse(null);
            if (registry != null) {
                // 收集所有 DamageType 的 tag
                Set<TagKey<DamageType>> tags = new LinkedHashSet<>();
                for (RegistryEntry<DamageType> entry : registry.streamEntries().toList()) {
                    try {
                        entry.streamTags().forEach(tags::add);
                    } catch (Throwable ignored) {
                        // 某些 entry 可能没有绑定 tags，跳过
                    }
                }

                String remaining = builder.getRemaining().toLowerCase();
                for (TagKey<DamageType> tag : tags) {
                    String id = tag.id().toString();
                    if (id.toLowerCase().startsWith(remaining)) {
                        builder.suggest(id);
                    }
                }
            }
        } catch (Exception ignored) {}
        return builder.buildFuture();
    }
}