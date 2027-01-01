package com.snbt.nbt.cmd.procedure.snbt.item;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.sound.SoundEvent;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.Optional;

public final class BreakSoundProcedure {
    private BreakSoundProcedure() {}

    public static int execute(ServerCommandSource source, Entity target, Identifier soundId) {
        if (!(target instanceof LivingEntity living)) {
            source.sendError(Text.translatable("snbtmodify.error.no_living_entity"));
            return 0;
        }

        ItemStack stack = living.getMainHandStack();
        if (stack.isEmpty()) {
            source.sendError(Text.translatable("snbtmodify.error.empty_hand"));
            return 0;
        }

        Registry<SoundEvent> registry = source.getServer().getRegistryManager()
                .getOptional(RegistryKeys.SOUND_EVENT).orElse(null);
        if (registry == null) {
            source.sendError(Text.translatable("snbtmodify.error.registry.sound_event"));
            return 0;
        }

        Optional<RegistryEntry.Reference<SoundEvent>> entry = registry.getEntry(soundId);
        if (entry.isEmpty()) {
            source.sendError(Text.translatable("snbtmodify.error.unknown_sound_event",
                    soundId.toString()));
            return 0;
        }

        stack.set(DataComponentTypes.BREAK_SOUND, entry.get());

        source.sendFeedback(() -> Text.translatable("snbtmodify.break_sound.success",
                target.getDisplayName(), Text.literal(soundId.toString())), true);
        return 1;
    }
}