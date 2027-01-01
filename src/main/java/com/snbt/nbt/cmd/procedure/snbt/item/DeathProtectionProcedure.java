package com.snbt.nbt.cmd.procedure.snbt.item;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.DeathProtectionComponent;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.item.ItemStack;
import net.minecraft.item.consume.ApplyEffectsConsumeEffect;
import net.minecraft.item.consume.ClearAllEffectsConsumeEffect;
import net.minecraft.item.consume.ConsumeEffect;
import net.minecraft.item.consume.PlaySoundConsumeEffect;
import net.minecraft.item.consume.RemoveEffectsConsumeEffect;
import net.minecraft.item.consume.TeleportRandomlyConsumeEffect;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.entry.RegistryEntryList;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.sound.SoundEvent;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.List;

public final class DeathProtectionProcedure {
    private DeathProtectionProcedure() {}

    private static List<ConsumeEffect> getEffects(ItemStack stack) {
        DeathProtectionComponent component = stack.get(DataComponentTypes.DEATH_PROTECTION);
        if (component == null) return new ArrayList<>();
        return new ArrayList<>(component.deathEffects());
    }

    private static void setEffects(ItemStack stack, List<ConsumeEffect> effects) {
        if (effects.isEmpty()) {
            stack.remove(DataComponentTypes.DEATH_PROTECTION);
        } else {
            stack.set(DataComponentTypes.DEATH_PROTECTION, new DeathProtectionComponent(effects));
        }
    }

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

    private static RegistryEntry<StatusEffect> getStatusEffect(ServerCommandSource source, Identifier id) {
        Registry<StatusEffect> registry = source.getServer().getRegistryManager()
                .getOptional(RegistryKeys.STATUS_EFFECT).orElse(null);
        if (registry == null) {
            source.sendError(Text.translatable("snbtmodify.error.registry.status_effect"));
            return null;
        }
        RegistryEntry<StatusEffect> entry = registry.getEntry(id).orElse(null);
        if (entry == null) {
            source.sendError(Text.translatable("snbtmodify.error.unknown_status_effect", id.toString()));
        }
        return entry;
    }

    private static RegistryEntry<SoundEvent> getSoundEvent(ServerCommandSource source, Identifier id) {
        Registry<SoundEvent> registry = source.getServer().getRegistryManager()
                .getOptional(RegistryKeys.SOUND_EVENT).orElse(null);
        if (registry == null) {
            source.sendError(Text.translatable("snbtmodify.error.registry.sound_event"));
            return null;
        }
        RegistryEntry<SoundEvent> entry = registry.getEntry(id).orElse(null);
        if (entry == null) {
            source.sendError(Text.translatable("snbtmodify.error.unknown_sound_event", id.toString()));
        }
        return entry;
    }

    public static int executeApplyEffectsProbability(ServerCommandSource source, Entity target, float probability) {
        ItemStack stack = getItemStack(target, source);
        if (stack == null) return 0;
        if (probability < 0.0f || probability > 1.0f) {
            source.sendError(Text.translatable("snbtmodify.error.probability_out_of_range", probability));
            return 0;
        }
        List<ConsumeEffect> effects = getEffects(stack);
        boolean found = false;
        for (int i = effects.size() - 1; i >= 0; i--) {
            if (effects.get(i) instanceof ApplyEffectsConsumeEffect applyEffect) {
                effects.set(i, new ApplyEffectsConsumeEffect(applyEffect.effects(), probability));
                found = true;
                break;
            }
        }
        if (!found) {
            effects.add(new ApplyEffectsConsumeEffect(List.of(), probability));
        }
        setEffects(stack, effects);
        source.sendFeedback(() -> Text.translatable("snbtmodify.death_protection.apply_effects.probability.success",
                target.getName().getString(), probability), false);
        return 1;
    }

    public static int executeApplyEffectsAdd(ServerCommandSource source, Entity target,
                                             Identifier effectId, int amplifier, int duration,
                                             boolean showIcon, boolean showParticles, boolean ambient) {
        ItemStack stack = getItemStack(target, source);
        if (stack == null) return 0;
        RegistryEntry<StatusEffect> effectEntry = getStatusEffect(source, effectId);
        if (effectEntry == null) return 0;

        StatusEffectInstance instance = new StatusEffectInstance(effectEntry, duration, amplifier, ambient, showParticles, showIcon);
        List<ConsumeEffect> effects = getEffects(stack);
        boolean found = false;
        for (int i = effects.size() - 1; i >= 0; i--) {
            if (effects.get(i) instanceof ApplyEffectsConsumeEffect applyEffect) {
                List<StatusEffectInstance> newList = new ArrayList<>(applyEffect.effects());
                newList.add(instance);
                effects.set(i, new ApplyEffectsConsumeEffect(newList, applyEffect.probability()));
                found = true;
                break;
            }
        }
        if (!found) {
            effects.add(new ApplyEffectsConsumeEffect(List.of(instance), 1.0f));
        }
        setEffects(stack, effects);
        source.sendFeedback(() -> Text.translatable("snbtmodify.death_protection.apply_effects.add.success",
                target.getName().getString(), effectId.toString()), false);
        return 1;
    }

    public static int executeApplyEffectsRemove(ServerCommandSource source, Entity target, Identifier effectId) {
        ItemStack stack = getItemStack(target, source);
        if (stack == null) return 0;
        List<ConsumeEffect> effects = getEffects(stack);
        boolean removed = false;
        for (int i = effects.size() - 1; i >= 0; i--) {
            if (effects.get(i) instanceof ApplyEffectsConsumeEffect applyEffect) {
                List<StatusEffectInstance> newList = new ArrayList<>(applyEffect.effects());
                if (newList.removeIf(inst -> inst.getEffectType().matchesId(effectId))) {
                    removed = true;
                    if (newList.isEmpty()) {
                        effects.remove(i);
                    } else {
                        effects.set(i, new ApplyEffectsConsumeEffect(newList, applyEffect.probability()));
                    }
                }
            }
        }
        if (!removed) {
            source.sendError(Text.translatable("snbtmodify.error.death_protection.effect_not_found", effectId.toString()));
            return 0;
        }
        setEffects(stack, effects);
        source.sendFeedback(() -> Text.translatable("snbtmodify.death_protection.apply_effects.remove.success",
                target.getName().getString(), effectId.toString()), false);
        return 1;
    }

    public static int executeRemoveEffectsAdd(ServerCommandSource source, Entity target, Identifier effectId) {
        ItemStack stack = getItemStack(target, source);
        if (stack == null) return 0;
        RegistryEntry<StatusEffect> effectEntry = getStatusEffect(source, effectId);
        if (effectEntry == null) return 0;

        RegistryEntryList<StatusEffect> holderSet = RegistryEntryList.of(List.of(effectEntry));
        List<ConsumeEffect> effects = getEffects(stack);
        effects.add(new RemoveEffectsConsumeEffect(holderSet));
        setEffects(stack, effects);
        source.sendFeedback(() -> Text.translatable("snbtmodify.death_protection.remove_effects.add.success",
                target.getName().getString(), effectId.toString()), false);
        return 1;
    }

    public static int executeRemoveEffectsRemove(ServerCommandSource source, Entity target, Identifier effectId) {
        ItemStack stack = getItemStack(target, source);
        if (stack == null) return 0;
        List<ConsumeEffect> effects = getEffects(stack);
        boolean removed = false;
        for (int i = effects.size() - 1; i >= 0; i--) {
            if (effects.get(i) instanceof RemoveEffectsConsumeEffect removeEffect) {
                if (removeEffect.effects().stream().anyMatch(entry -> entry.matchesId(effectId))) {
                    effects.remove(i);
                    removed = true;
                }
            }
        }
        if (!removed) {
            source.sendError(Text.translatable("snbtmodify.error.death_protection.remove_effect_not_found", effectId.toString()));
            return 0;
        }
        setEffects(stack, effects);
        source.sendFeedback(() -> Text.translatable("snbtmodify.death_protection.remove_effects.remove.success",
                target.getName().getString(), effectId.toString()), false);
        return 1;
    }

    public static int executeClearAllEffects(ServerCommandSource source, Entity target, String logic) {
        ItemStack stack = getItemStack(target, source);
        if (stack == null) return 0;
        List<ConsumeEffect> effects = getEffects(stack);
        if (logic.equalsIgnoreCase("add")) {
            effects.add(ClearAllEffectsConsumeEffect.INSTANCE);
        } else if (logic.equalsIgnoreCase("remove")) {
            effects.removeIf(e -> e instanceof ClearAllEffectsConsumeEffect);
        } else {
            source.sendError(Text.translatable("snbtmodify.error.invalid_logic", logic));
            return 0;
        }
        setEffects(stack, effects);
        source.sendFeedback(() -> Text.translatable("snbtmodify.death_protection.clear_all_effects.success",
                target.getName().getString(), logic), false);
        return 1;
    }

    public static int executePlaySoundSound(ServerCommandSource source, Entity target, Identifier soundId) {
        ItemStack stack = getItemStack(target, source);
        if (stack == null) return 0;
        RegistryEntry<SoundEvent> soundEntry = getSoundEvent(source, soundId);
        if (soundEntry == null) return 0;
        List<ConsumeEffect> effects = getEffects(stack);
        boolean found = false;
        for (int i = effects.size() - 1; i >= 0; i--) {
            if (effects.get(i) instanceof PlaySoundConsumeEffect) {
                effects.set(i, new PlaySoundConsumeEffect(soundEntry));
                found = true;
                break;
            }
        }
        if (!found) {
            effects.add(new PlaySoundConsumeEffect(soundEntry));
        }
        setEffects(stack, effects);
        source.sendFeedback(() -> Text.translatable("snbtmodify.death_protection.play_sound.sound.success",
                target.getName().getString(), soundId.toString()), false);
        return 1;
    }

    public static int executeTeleportRandomly(ServerCommandSource source, Entity target, float diameter) {
        ItemStack stack = getItemStack(target, source);
        if (stack == null) return 0;
        if (diameter < 0.0f) {
            source.sendError(Text.translatable("snbtmodify.error.diameter_negative", diameter));
            return 0;
        }
        List<ConsumeEffect> effects = getEffects(stack);
        effects.add(new TeleportRandomlyConsumeEffect(diameter));
        setEffects(stack, effects);
        source.sendFeedback(() -> Text.translatable("snbtmodify.death_protection.teleport_randomly.success",
                target.getName().getString(), diameter), false);
        return 1;
    }
}