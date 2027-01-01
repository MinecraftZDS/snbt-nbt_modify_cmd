package com.snbt.nbt.cmd.procedure.snbt.item;

import com.snbt.nbt.cmd.config.ModConfig;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.PotionContentsComponent;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.potion.Potion;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class PotionContentsProcedure {
    private PotionContentsProcedure() {}

    private static boolean isPotionItem(Item item) {
        return item == Items.POTION ||
               item == Items.SPLASH_POTION ||
               item == Items.LINGERING_POTION ||
               item == Items.TIPPED_ARROW;
    }

    private static boolean checkPotionItem(ServerCommandSource source, ItemStack stack) {
        if (ModConfig.getInstance().restrictPotionItem) {
            if (stack.isEmpty() || !isPotionItem(stack.getItem())) {
                source.sendError(Text.translatable("snbtmodify.error.not_potion_item"));
                return false;
            }
        }
        return true;
    }

    public static int executePotion(ServerCommandSource source, Entity target, Identifier potionId) {
        if (!(target instanceof LivingEntity living)) {
            source.sendError(Text.translatable("snbtmodify.error.no_living_entity"));
            return 0;
        }

        ItemStack stack = living.getMainHandStack();

        if (!checkPotionItem(source, stack)) return 0;

        Registry<Potion> registry = source.getServer().getRegistryManager()
                .getOptional(RegistryKeys.POTION).orElse(null);
        if (registry == null) {
            source.sendError(Text.translatable("snbtmodify.error.registry.potion"));
            return 0;
        }

        RegistryEntry<Potion> potionEntry = registry.getEntry(potionId).orElse(null);
        if (potionEntry == null) {
            source.sendError(Text.translatable("snbtmodify.error.unknown_potion", potionId.toString()));
            return 0;
        }

        PotionContentsComponent component = new PotionContentsComponent(
                Optional.of(potionEntry),
                Optional.empty(),
                List.of(),
                Optional.empty()
        );
        stack.set(DataComponentTypes.POTION_CONTENTS, component);

        source.sendFeedback(
                () -> Text.translatable("snbtmodify.potion_contents.potion.success",
                        target.getName().getString(),
                        potionId.toString()),
                false
        );
        return 1;
    }

    public static int executeCustomColor(ServerCommandSource source, Entity target, int color) {
        if (!(target instanceof LivingEntity living)) {
            source.sendError(Text.translatable("snbtmodify.error.no_living_entity"));
            return 0;
        }

        ItemStack stack = living.getMainHandStack();

        if (!checkPotionItem(source, stack)) return 0;

        PotionContentsComponent old = stack.get(DataComponentTypes.POTION_CONTENTS);
        PotionContentsComponent component = new PotionContentsComponent(
                Optional.empty(),
                Optional.of(color & 0xFFFFFF),
                old != null ? old.customEffects() : List.of(),
                Optional.empty()
        );
        stack.set(DataComponentTypes.POTION_CONTENTS, component);

        source.sendFeedback(
                () -> Text.translatable("snbtmodify.potion_contents.custom.color.success",
                        target.getName().getString(),
                        String.format("#%06X", color & 0xFFFFFF)),
                false
        );
        return 1;
    }
    
    public static int executeEffectsAdd(
            ServerCommandSource source,
            Entity target,
            Identifier effectId,
            int amplifier,
            int duration,
            boolean showIcon,
            boolean showParticles,
            boolean ambient
    ) {
        if (!(target instanceof LivingEntity living)) {
            source.sendError(Text.translatable("snbtmodify.error.no_living_entity"));
            return 0;
        }

        ItemStack stack = living.getMainHandStack();

        if (!checkPotionItem(source, stack)) return 0;

        Registry<StatusEffect> registry = source.getServer().getRegistryManager()
                .getOptional(RegistryKeys.STATUS_EFFECT).orElse(null);
        if (registry == null) {
            source.sendError(Text.translatable("snbtmodify.error.registry.status_effect"));
            return 0;
        }

        RegistryEntry<StatusEffect> effectEntry = registry.getEntry(effectId).orElse(null);
        if (effectEntry == null) {
            source.sendError(Text.translatable("snbtmodify.error.unknown_status_effect", effectId.toString()));
            return 0;
        }

        PotionContentsComponent old = stack.get(DataComponentTypes.POTION_CONTENTS);
        List<StatusEffectInstance> newEffects = new ArrayList<>(old != null ? old.customEffects() : List.of());
        newEffects.removeIf(inst -> inst.getEffectType().matchesKey(effectEntry.getKey().get()));
        StatusEffectInstance instance = new StatusEffectInstance(
                effectEntry,
                duration,
                amplifier,
                ambient,
                showParticles,
                showIcon
        );
        newEffects.add(instance);

        PotionContentsComponent component = new PotionContentsComponent(
                Optional.empty(),
                old != null ? old.customColor() : Optional.empty(),
                newEffects,
                Optional.empty()
        );
        stack.set(DataComponentTypes.POTION_CONTENTS, component);

        source.sendFeedback(
                () -> Text.translatable("snbtmodify.potion_contents.custom.effects.add.success",
                        target.getName().getString(),
                        effectId.toString()),
                false
        );
        return 1;
    }

    public static int executeEffectsRemove(ServerCommandSource source, Entity target, Identifier effectId) {
        if (!(target instanceof LivingEntity living)) {
            source.sendError(Text.translatable("snbtmodify.error.no_living_entity"));
            return 0;
        }

        ItemStack stack = living.getMainHandStack();

        if (!checkPotionItem(source, stack)) return 0;

        Registry<StatusEffect> registry = source.getServer().getRegistryManager()
                .getOptional(RegistryKeys.STATUS_EFFECT).orElse(null);
        if (registry == null) {
            source.sendError(Text.translatable("snbtmodify.error.registry.status_effect"));
            return 0;
        }

        RegistryEntry<StatusEffect> effectEntry = registry.getEntry(effectId).orElse(null);
        if (effectEntry == null) {
            source.sendError(Text.translatable("snbtmodify.error.unknown_status_effect", effectId.toString()));
            return 0;
        }

        PotionContentsComponent old = stack.get(DataComponentTypes.POTION_CONTENTS);
        if (old == null) {
            source.sendError(Text.translatable("snbtmodify.error.potion_contents.not_present"));
            return 0;
        }

        List<StatusEffectInstance> newEffects = new ArrayList<>(old.customEffects());
        boolean removed = newEffects.removeIf(inst -> inst.getEffectType().matchesKey(effectEntry.getKey().get()));
        if (!removed) {
            source.sendError(Text.translatable("snbtmodify.error.effect_not_present", effectId.toString()));
            return 0;
        }

        PotionContentsComponent component = new PotionContentsComponent(
                Optional.empty(),
                old.customColor(),
                newEffects,
                Optional.empty()
        );
        stack.set(DataComponentTypes.POTION_CONTENTS, component);

        source.sendFeedback(
                () -> Text.translatable("snbtmodify.potion_contents.custom.effects.remove.success",
                        target.getName().getString(),
                        effectId.toString()),
                false
        );
        return 1;
    }
}