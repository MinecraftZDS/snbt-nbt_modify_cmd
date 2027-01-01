package com.snbt.nbt.cmd.procedure.snbt.item;

import net.minecraft.block.jukebox.JukeboxSong;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.JukeboxPlayableComponent;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.LazyRegistryEntryReference;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public final class JukeboxPlayableProcedure {
    private JukeboxPlayableProcedure() {}

    private static ItemStack getItemStack(Entity target, ServerCommandSource source) {
        if (!(target instanceof LivingEntity living)) {
            source.sendError(Text.translatable("snbtmodify.error.no_living_entity"));
            return null;
        }
        ItemStack stack = living.getMainHandStack();
        if (stack.isEmpty()) {
            source.sendError(Text.translatable("snbtmodify.error.empty_hand"));
            return null;
        }
        return stack;
    }

    // ----- execute <music> -----
    public static int execute(ServerCommandSource source, Entity target, Identifier songId) {
        ItemStack stack = getItemStack(target, source);
        if (stack == null) return 0;

        Registry<JukeboxSong> registry = source.getServer().getRegistryManager()
                .getOptional(RegistryKeys.JUKEBOX_SONG).orElse(null);
        if (registry == null) {
            source.sendError(Text.translatable("snbtmodify.error.registry.jukebox_song"));
            return 0;
        }

        RegistryEntry<JukeboxSong> entry = registry.getEntry(songId).orElse(null);
        if (entry == null) {
            source.sendError(Text.translatable("snbtmodify.error.unknown_jukebox_song", songId.toString()));
            return 0;
        }

        RegistryKey<JukeboxSong> key = entry.getKey().orElse(null);
        if (key == null) {
            source.sendError(Text.translatable("snbtmodify.error.no_registry_key"));
            return 0;
        }

        LazyRegistryEntryReference<JukeboxSong> ref = new LazyRegistryEntryReference<>(key);
        stack.set(DataComponentTypes.JUKEBOX_PLAYABLE, new JukeboxPlayableComponent(ref));

        source.sendFeedback(() -> Text.translatable("snbtmodify.jukebox_playable.success",
                target.getName().getString(), songId.toString()), false);
        return 1;
    }

    // ----- Tab 补全：从注册表动态获取所有音乐唱片 ID -----
    public static List<String> getJukeboxSongIds(ServerCommandSource source) {
        Registry<JukeboxSong> registry = source.getServer().getRegistryManager()
                .getOptional(RegistryKeys.JUKEBOX_SONG).orElse(null);
        if (registry == null) return List.of();
        Set<String> ids = new LinkedHashSet<>();
        for (Identifier id : registry.getIds()) {
            ids.add(id.toString());
        }
        return new ArrayList<>(ids);
    }
}