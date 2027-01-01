package com.snbt.nbt.cmd.procedure.snbt.item;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.ConsumableComponent;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.item.ItemStack;
import net.minecraft.item.consume.ApplyEffectsConsumeEffect;
import net.minecraft.item.consume.ClearAllEffectsConsumeEffect;
import net.minecraft.item.consume.ConsumeEffect;
import net.minecraft.item.consume.RemoveEffectsConsumeEffect;
import net.minecraft.item.consume.TeleportRandomlyConsumeEffect;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.entry.RegistryEntryList;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.item.consume.UseAction;

import java.util.ArrayList;
import java.util.List;

public final class ConsumableProcedure {
    private ConsumableProcedure() {}

    public static final List<String> ANIMATIONS = List.of(
            "none", "eat", "drink", "block", "bow", "brush",
            "crossbow", "spear", "trident", "spyglass", "toot_horn", "bundle"
    );

    // ==================== 顶层属性 ====================

    public static int executeAnimation(ServerCommandSource source, Entity target, String value) {
        ItemStack stack = getStack(source, target);
        if (stack == null) return 0;
        UseAction action = parseAnimation(value); // 类型改为 UseAction
        if (action == null) {
            source.sendError(Text.translatable("snbtmodify.error.consumable.invalid_animation", value));
            return 0;
        }
        ConsumableComponent c = getOrCreate(stack);
        stack.set(DataComponentTypes.CONSUMABLE, new ConsumableComponent(
                c.consumeSeconds(), action, c.sound(), // 字段名改为 useAction 对应的构造函数参数
                c.hasConsumeParticles(), c.onConsumeEffects()));
        source.sendFeedback(() -> Text.translatable(
                "snbtmodify.consumable.animation.success",
                target.getName().getString(), value), false);
        return 1;
    }

    public static int executeConsumeSeconds(ServerCommandSource source, Entity target, float value) {
        ItemStack stack = getStack(source, target);
        if (stack == null) return 0;
        if (value <= 0.0f) {
            source.sendError(Text.translatable("snbtmodify.error.positive_value", value));
            return 0;
        }
        ConsumableComponent c = getOrCreate(stack);
        stack.set(DataComponentTypes.CONSUMABLE, new ConsumableComponent(
                value, c.useAction(), c.sound(), // 字段名改为 useAction()
                c.hasConsumeParticles(), c.onConsumeEffects()));
        source.sendFeedback(() -> Text.translatable(
                "snbtmodify.consumable.consume_seconds.success",
                target.getName().getString(), value), false);
        return 1;
    }

    public static int executeConsumeSound(ServerCommandSource source, Entity target, Identifier soundId) {
        ItemStack stack = getStack(source, target);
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
        ConsumableComponent c = getOrCreate(stack);
        stack.set(DataComponentTypes.CONSUMABLE, new ConsumableComponent(
            c.consumeSeconds(), c.useAction(), entry,
            c.hasConsumeParticles(), c.onConsumeEffects()));
        source.sendFeedback(() -> Text.translatable(
                "snbtmodify.consumable.consume_sound.success",
                target.getName().getString(), soundId.toString()), false);
        return 1;
    }

    public static int executeHasConsumeParticles(ServerCommandSource source, Entity target, boolean value) {
        ItemStack stack = getStack(source, target);
        if (stack == null) return 0;
        ConsumableComponent c = getOrCreate(stack);
        stack.set(DataComponentTypes.CONSUMABLE, new ConsumableComponent(
                c.consumeSeconds(), c.useAction(), c.sound(),
                value, c.onConsumeEffects()));
        source.sendFeedback(() -> Text.translatable(
                "snbtmodify.consumable.has_consume_particles.success",
                target.getName().getString(), String.valueOf(value)), false);
        return 1;
    }

    // ==================== on_consume_effects ====================

    public static int executeApplyEffectsAdd(ServerCommandSource source, Entity target,
                                             Identifier effectId, int amplifier, int duration,
                                             boolean showIcon, boolean showParticles, boolean ambient) {
        ItemStack stack = getStack(source, target);
        if (stack == null) return 0;
        RegistryEntry<StatusEffect> effectEntry = getStatusEffect(source, effectId);
        if (effectEntry == null) return 0;

        StatusEffectInstance instance = new StatusEffectInstance(
                effectEntry, duration, amplifier, ambient, showParticles, showIcon);
        ConsumableComponent c = getOrCreate(stack);
        List<ConsumeEffect> effects = new ArrayList<>(c.onConsumeEffects());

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

        stack.set(DataComponentTypes.CONSUMABLE, new ConsumableComponent(
                c.consumeSeconds(), c.useAction(), c.sound(), // 字段名改为 useAction()
                c.hasConsumeParticles(), effects));
        source.sendFeedback(() -> Text.translatable(
                "snbtmodify.consumable.apply_effects.add.success",
                target.getName().getString(), effectId.toString()), false);
        return 1;
    }

    public static int executeApplyEffectsRemove(ServerCommandSource source, Entity target, Identifier effectId) {
        ItemStack stack = getStack(source, target);
        if (stack == null) return 0;
        ConsumableComponent c = getOrCreate(stack);
        List<ConsumeEffect> effects = new ArrayList<>(c.onConsumeEffects());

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
            source.sendError(Text.translatable(
                    "snbtmodify.error.death_protection.effect_not_found", effectId.toString()));
            return 0;
        }

        stack.set(DataComponentTypes.CONSUMABLE, new ConsumableComponent(
                c.consumeSeconds(), c.useAction(), c.sound(), // 字段名改为 useAction()
                c.hasConsumeParticles(), effects));
        source.sendFeedback(() -> Text.translatable(
                "snbtmodify.consumable.apply_effects.remove.success",
                target.getName().getString(), effectId.toString()), false);
        return 1;
    }

    public static int executeClearAllEffects(ServerCommandSource source, Entity target, boolean value) {
        ItemStack stack = getStack(source, target);
        if (stack == null) return 0;
        ConsumableComponent c = getOrCreate(stack);
        List<ConsumeEffect> effects = new ArrayList<>(c.onConsumeEffects());
        if (value) {
            effects.add(ClearAllEffectsConsumeEffect.INSTANCE);
        } else {
            if (!effects.removeIf(e -> e instanceof ClearAllEffectsConsumeEffect)) {
                source.sendError(Text.translatable("snbtmodify.error.consumable.clear_all_not_present"));
                return 0;
            }
        }
        stack.set(DataComponentTypes.CONSUMABLE, new ConsumableComponent(
                c.consumeSeconds(), c.useAction(), c.sound(), // 字段名改为 useAction()
                c.hasConsumeParticles(), effects));
        source.sendFeedback(() -> Text.translatable(
                "snbtmodify.consumable.clear_all_effects.success",
                target.getName().getString(), String.valueOf(value)), false);
        return 1;
    }

    public static int executeRemoveEffectsAdd(ServerCommandSource source, Entity target, Identifier effectId) {
        ItemStack stack = getStack(source, target);
        if (stack == null) return 0;
        RegistryEntry<StatusEffect> effectEntry = getStatusEffect(source, effectId);
        if (effectEntry == null) return 0;

        RegistryEntryList<StatusEffect> holderSet = RegistryEntryList.of(List.of(effectEntry));
        ConsumableComponent c = getOrCreate(stack);
        List<ConsumeEffect> effects = new ArrayList<>(c.onConsumeEffects());
        effects.add(new RemoveEffectsConsumeEffect(holderSet));
        stack.set(DataComponentTypes.CONSUMABLE, new ConsumableComponent(
                c.consumeSeconds(), c.useAction(), c.sound(), // 字段名改为 useAction()
                c.hasConsumeParticles(), effects));
        source.sendFeedback(() -> Text.translatable(
                "snbtmodify.consumable.remove_effects.add.success",
                target.getName().getString(), effectId.toString()), false);
        return 1;
    }

    public static int executeRemoveEffectsRemove(ServerCommandSource source, Entity target, Identifier effectId) {
        ItemStack stack = getStack(source, target);
        if (stack == null) return 0;
        ConsumableComponent c = getOrCreate(stack);
        List<ConsumeEffect> effects = new ArrayList<>(c.onConsumeEffects());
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
            source.sendError(Text.translatable(
                    "snbtmodify.error.death_protection.remove_effect_not_found", effectId.toString()));
            return 0;
        }
        stack.set(DataComponentTypes.CONSUMABLE, new ConsumableComponent(
                c.consumeSeconds(), c.useAction(), c.sound(), // 字段名改为 useAction()
                c.hasConsumeParticles(), effects));
        source.sendFeedback(() -> Text.translatable(
                "snbtmodify.consumable.remove_effects.remove.success",
                target.getName().getString(), effectId.toString()), false);
        return 1;
    }

    public static int executeTeleportRandomly(ServerCommandSource source, Entity target, float diameter) {
        ItemStack stack = getStack(source, target);
        if (stack == null) return 0;
        if (diameter < 0.0f) {
            source.sendError(Text.translatable("snbtmodify.error.diameter_negative", diameter));
            return 0;
        }
        ConsumableComponent c = getOrCreate(stack);
        List<ConsumeEffect> effects = new ArrayList<>(c.onConsumeEffects());
        effects.add(new TeleportRandomlyConsumeEffect(diameter));
        stack.set(DataComponentTypes.CONSUMABLE, new ConsumableComponent(
                c.consumeSeconds(), c.useAction(), c.sound(), // 字段名改为 useAction()
                c.hasConsumeParticles(), effects));
        source.sendFeedback(() -> Text.translatable(
                "snbtmodify.consumable.teleport_randomly.success",
                target.getName().getString(), diameter), false);
        return 1;
    }

    // ==================== helpers ====================

    private static ItemStack getStack(ServerCommandSource source, Entity target) {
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

    private static ConsumableComponent getOrCreate(ItemStack stack) {
        ConsumableComponent c = stack.get(DataComponentTypes.CONSUMABLE);
        return c != null ? c : new ConsumableComponent(
                1.6f,
                UseAction.EAT, // 使用 UseAction.EAT
                SoundEvents.ENTITY_GENERIC_EAT,
                true,
                List.of()
        );
    }

    private static UseAction parseAnimation(String name) { // 返回类型改为 UseAction
        return switch (name.toLowerCase()) {
            case "none" -> UseAction.NONE;
            case "eat" -> UseAction.EAT;
            case "drink" -> UseAction.DRINK;
            case "block" -> UseAction.BLOCK;
            case "bow" -> UseAction.BOW;
            case "brush" -> UseAction.BRUSH;
            case "crossbow" -> UseAction.CROSSBOW;
            case "spear" -> UseAction.SPEAR; // 1.21.11 中已存在
            case "trident" -> UseAction.TRIDENT; // 1.21.11 中已存在
            case "spyglass" -> UseAction.SPYGLASS;
            case "toot_horn" -> UseAction.TOOT_HORN;
            case "bundle" -> UseAction.BUNDLE;
            default -> null;
        };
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
}