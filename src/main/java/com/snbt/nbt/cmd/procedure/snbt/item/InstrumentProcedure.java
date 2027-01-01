package com.snbt.nbt.cmd.procedure.snbt.item;

import com.snbt.nbt.cmd.config.ModConfig;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.InstrumentComponent;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.Instrument;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public final class InstrumentProcedure {
    private InstrumentProcedure() {}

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
        if (ModConfig.getInstance().restrictGoatHorn && !stack.isOf(Items.GOAT_HORN)) {
            source.sendError(Text.translatable("snbtmodify.error.restrict.goat_horn"));
            return null;
        }
        return stack;
    }

    private static Instrument defaultInstrument() {
        return new Instrument(
                SoundEvents.BLOCK_NOTE_BLOCK_PLING,
                7.0f,
                256.0f,
                Text.empty()
        );
    }

    private static Instrument getCurrent(ItemStack stack, ServerCommandSource source) {
        InstrumentComponent component = stack.get(DataComponentTypes.INSTRUMENT);
        if (component == null) return defaultInstrument();

        Optional<RegistryEntry<Instrument>> entry =
                component.getInstrument(source.getServer().getRegistryManager());
        return entry.map(RegistryEntry::value).orElseGet(InstrumentProcedure::defaultInstrument);
    }

    private static void setInstrument(ItemStack stack, Instrument instrument) {
        stack.set(DataComponentTypes.INSTRUMENT,
                new InstrumentComponent(RegistryEntry.of(instrument)));
    }

    public static int executeDescription(ServerCommandSource source, Entity target, Text description) {
        ItemStack stack = getItemStack(target, source);
        if (stack == null) return 0;
        Instrument old = getCurrent(stack, source);
        setInstrument(stack, new Instrument(old.soundEvent(), old.useDuration(), old.range(), description));
        source.sendFeedback(() -> Text.translatable("snbtmodify.instrument.description.success",
                target.getName().getString()), false);
        return 1;
    }

    public static int executeSoundEvent(ServerCommandSource source, Entity target, Identifier soundId) {
        ItemStack stack = getItemStack(target, source);
        if (stack == null) return 0;

        Registry<SoundEvent> registry = source.getServer().getRegistryManager()
                .getOptional(RegistryKeys.SOUND_EVENT).orElse(null);
        if (registry == null) {
            source.sendError(Text.translatable("snbtmodify.error.registry.sound_event"));
            return 0;
        }
        RegistryEntry<SoundEvent> entry = registry.getEntry(soundId).orElse(null);
        if (entry == null) {
            source.sendError(Text.translatable("snbtmodify.error.unknown_sound_event", soundId.toString()));
            return 0;
        }

        Instrument old = getCurrent(stack, source);
        setInstrument(stack, new Instrument(entry, old.useDuration(), old.range(), old.description()));

        source.sendFeedback(() -> Text.translatable("snbtmodify.instrument.sound_event.success",
                target.getName().getString(), soundId.toString()), false);
        return 1;
    }

    public static int executeRange(ServerCommandSource source, Entity target, float range) {
        ItemStack stack = getItemStack(target, source);
        if (stack == null) return 0;
        if (range <= 0.0f) {
            source.sendError(Text.translatable("snbtmodify.error.positive_value", range));
            return 0;
        }
        Instrument old = getCurrent(stack, source);
        setInstrument(stack, new Instrument(old.soundEvent(), old.useDuration(), range, old.description()));
        source.sendFeedback(() -> Text.translatable("snbtmodify.instrument.range.success",
                target.getName().getString(), range), false);
        return 1;
    }

    public static int executeUseDuration(ServerCommandSource source, Entity target, float useDuration) {
        ItemStack stack = getItemStack(target, source);
        if (stack == null) return 0;
        if (useDuration <= 0.0f) {
            source.sendError(Text.translatable("snbtmodify.error.positive_value", useDuration));
            return 0;
        }
        Instrument old = getCurrent(stack, source);
        setInstrument(stack, new Instrument(old.soundEvent(), useDuration, old.range(), old.description()));
        source.sendFeedback(() -> Text.translatable("snbtmodify.instrument.use_duration.success",
                target.getName().getString(), useDuration), false);
        return 1;
    }

    public static List<String> getSoundEventIds(ServerCommandSource source) {
        Registry<SoundEvent> registry = source.getServer().getRegistryManager()
                .getOptional(RegistryKeys.SOUND_EVENT).orElse(null);
        if (registry == null) return List.of();
        Set<String> ids = new LinkedHashSet<>();
        for (Identifier id : registry.getIds()) {
            ids.add(id.toString());
        }
        return new ArrayList<>(ids);
    }
}