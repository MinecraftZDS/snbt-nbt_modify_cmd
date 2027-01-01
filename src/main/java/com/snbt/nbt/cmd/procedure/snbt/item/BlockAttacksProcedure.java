package com.snbt.nbt.cmd.procedure.snbt.item;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.BlocksAttacksComponent;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageType;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.List;
import java.util.Optional;

public final class BlockAttacksProcedure {
    private BlockAttacksProcedure() {}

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

    private static BlocksAttacksComponent createDefault() {
        return new BlocksAttacksComponent(
                0.0f,
                1.0f,
                List.of(new BlocksAttacksComponent.DamageReduction(90.0F, Optional.empty(), 0.0F, 1.0F)),
                BlocksAttacksComponent.ItemDamage.DEFAULT,
                Optional.empty(),
                Optional.empty(),
                Optional.empty()
        );
    }

    private static BlocksAttacksComponent getOrCreate(ItemStack stack) {
        BlocksAttacksComponent component = stack.get(DataComponentTypes.BLOCKS_ATTACKS);
        return component != null ? component : createDefault();
    }

    private static BlocksAttacksComponent with(
            BlocksAttacksComponent old,
            Float blockDelaySeconds,
            Float disableCooldownScale,
            Optional<TagKey<DamageType>> bypassedBy
    ) {
        return new BlocksAttacksComponent(
                blockDelaySeconds != null ? blockDelaySeconds : old.blockDelaySeconds(),
                disableCooldownScale != null ? disableCooldownScale : old.disableCooldownScale(),
                old.damageReductions(),
                old.itemDamage(),
                bypassedBy != null ? bypassedBy : old.bypassedBy(),
                old.blockSound(),
                old.disableSound()
        );
    }

    public static int executeBlockDelaySeconds(ServerCommandSource source, Entity target, float seconds) {
        ItemStack stack = getItemStack(target, source);
        if (stack == null) return 0;
        if (seconds < 0.0f) {
            source.sendError(Text.translatable("snbtmodify.error.negative_value", seconds));
            return 0;
        }
        BlocksAttacksComponent old = getOrCreate(stack);
        BlocksAttacksComponent newComponent = with(old, seconds, null, null);
        stack.set(DataComponentTypes.BLOCKS_ATTACKS, newComponent);
        source.sendFeedback(() -> Text.translatable("snbtmodify.block_attacks.block_delay_seconds.success",
                target.getName().getString(), seconds), false);
        return 1;
    }

    public static int executeDisableCooldownScale(ServerCommandSource source, Entity target, float scale) {
        ItemStack stack = getItemStack(target, source);
        if (stack == null) return 0;
        if (scale < 0.0f) {
            source.sendError(Text.translatable("snbtmodify.error.negative_value", scale));
            return 0;
        }
        BlocksAttacksComponent old = getOrCreate(stack);
        BlocksAttacksComponent newComponent = with(old, null, scale, null);
        stack.set(DataComponentTypes.BLOCKS_ATTACKS, newComponent);
        source.sendFeedback(() -> Text.translatable("snbtmodify.block_attacks.disable_cooldown_scale.success",
                target.getName().getString(), scale), false);
        return 1;
    }

    public static int executeBypassedByAdd(ServerCommandSource source, Entity target, Identifier tagId) {
        ItemStack stack = getItemStack(target, source);
        if (stack == null) return 0;

        TagKey<DamageType> tag = TagKey.of(RegistryKeys.DAMAGE_TYPE, tagId);
        BlocksAttacksComponent old = getOrCreate(stack);

        BlocksAttacksComponent newComponent = with(old, null, null, Optional.of(tag));
        stack.set(DataComponentTypes.BLOCKS_ATTACKS, newComponent);

        source.sendFeedback(() -> Text.translatable("snbtmodify.block_attacks.bypassed_by.add.success",
                target.getName().getString(), tagId.toString()), false);
        return 1;
    }

    public static int executeBypassedByRemove(ServerCommandSource source, Entity target) {
        ItemStack stack = getItemStack(target, source);
        if (stack == null) return 0;

        BlocksAttacksComponent old = getOrCreate(stack);
        if (old.bypassedBy().isEmpty()) {
            source.sendError(Text.translatable("snbtmodify.error.block_attacks.bypassed_by.not_present"));
            return 0;
        }

        BlocksAttacksComponent newComponent = with(old, null, null, Optional.empty());
        stack.set(DataComponentTypes.BLOCKS_ATTACKS, newComponent);

        source.sendFeedback(() -> Text.translatable("snbtmodify.block_attacks.bypassed_by.remove.success",
                target.getName().getString()), false);
        return 1;
    }
}