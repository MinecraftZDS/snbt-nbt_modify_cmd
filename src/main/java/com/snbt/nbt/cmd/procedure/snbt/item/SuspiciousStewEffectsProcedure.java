package com.snbt.nbt.cmd.procedure.snbt.item;

import com.snbt.nbt.cmd.config.ModConfig;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.SuspiciousStewEffectsComponent;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.List;

public final class SuspiciousStewEffectsProcedure {
    private SuspiciousStewEffectsProcedure() {}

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
        if (ModConfig.getInstance().restrictSuspiciousStew && !stack.isOf(Items.SUSPICIOUS_STEW)) {
            source.sendError(Text.translatable("snbtmodify.error.not_suspicious_stew"));
            return null;
        }
        return stack;
    }

    private static List<SuspiciousStewEffectsComponent.StewEffect> getEffects(ItemStack stack) {
        SuspiciousStewEffectsComponent component = stack.get(DataComponentTypes.SUSPICIOUS_STEW_EFFECTS);
        if (component == null) return new ArrayList<>();
        return new ArrayList<>(component.effects());
    }

    private static void setEffects(ItemStack stack, List<SuspiciousStewEffectsComponent.StewEffect> effects) {
        if (effects.isEmpty()) {
            stack.remove(DataComponentTypes.SUSPICIOUS_STEW_EFFECTS);
        } else {
            stack.set(DataComponentTypes.SUSPICIOUS_STEW_EFFECTS, new SuspiciousStewEffectsComponent(effects));
        }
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

    public static int executeAdd(ServerCommandSource source, Entity target, Identifier effectId, int duration) {
        ItemStack stack = getItemStack(target, source);
        if (stack == null) return 0;

        RegistryEntry<StatusEffect> effectEntry = getStatusEffect(source, effectId);
        if (effectEntry == null) return 0;

        List<SuspiciousStewEffectsComponent.StewEffect> effects = getEffects(stack);
        for (SuspiciousStewEffectsComponent.StewEffect existing : effects) {
            if (existing.effect().matchesId(effectId)) {
                source.sendError(Text.translatable("snbtmodify.error.suspicious_stew_effects.already_present", effectId.toString()));
                return 0;
            }
        }
        effects.add(new SuspiciousStewEffectsComponent.StewEffect(effectEntry, duration));
        setEffects(stack, effects);

        source.sendFeedback(() -> Text.translatable("snbtmodify.suspicious_stew_effects.add.success",
                target.getName().getString(), effectId.toString()), false);
        return 1;
    }

    public static int executeRemove(ServerCommandSource source, Entity target, Identifier effectId) {
        ItemStack stack = getItemStack(target, source);
        if (stack == null) return 0;

        List<SuspiciousStewEffectsComponent.StewEffect> effects = getEffects(stack);
        boolean removed = effects.removeIf(e -> e.effect().matchesId(effectId));
        if (!removed) {
            source.sendError(Text.translatable("snbtmodify.error.suspicious_stew_effects.not_found", effectId.toString()));
            return 0;
        }
        setEffects(stack, effects);

        source.sendFeedback(() -> Text.translatable("snbtmodify.suspicious_stew_effects.remove.success",
                target.getName().getString(), effectId.toString()), false);
        return 1;
    }
}