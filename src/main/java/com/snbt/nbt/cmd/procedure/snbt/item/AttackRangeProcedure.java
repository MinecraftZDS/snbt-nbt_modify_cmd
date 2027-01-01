package com.snbt.nbt.cmd.procedure.snbt.item;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.AttackRangeComponent;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;

public final class AttackRangeProcedure {
    private AttackRangeProcedure() {}

    public enum Property {
        MIN_REACH(0.0f),
        MAX_REACH(3.0f),
        MIN_CREATIVE_REACH(0.0f),
        MAX_CREATIVE_REACH(5.0f),
        HITBOX_MARGIN(0.3f),
        MOB_FACTOR(1.0f);

        public final float defaultValue;
        Property(float defaultValue) {
            this.defaultValue = defaultValue;
        }
    }

    private static AttackRangeComponent createDefault() {
        return new AttackRangeComponent(
                Property.MIN_REACH.defaultValue,
                Property.MAX_REACH.defaultValue,
                Property.MIN_CREATIVE_REACH.defaultValue,
                Property.MAX_CREATIVE_REACH.defaultValue,
                Property.HITBOX_MARGIN.defaultValue,
                Property.MOB_FACTOR.defaultValue
        );
    }

    private static AttackRangeComponent getOrCreate(ItemStack stack) {
        AttackRangeComponent comp = stack.get(DataComponentTypes.ATTACK_RANGE);
        return comp != null ? comp : createDefault();
    }

    private static AttackRangeComponent withProperty(AttackRangeComponent old, Property property, float value) {
        return switch (property) {
            case MIN_REACH -> new AttackRangeComponent(
                    value,
                    old.maxRange(),
                    old.minCreativeRange(),
                    old.maxCreativeRange(),
                    old.hitboxMargin(),
                    old.mobFactor()
            );
            case MAX_REACH -> new AttackRangeComponent(
                    old.minRange(),
                    value,
                    old.minCreativeRange(),
                    old.maxCreativeRange(),
                    old.hitboxMargin(),
                    old.mobFactor()
            );
            case MIN_CREATIVE_REACH -> new AttackRangeComponent(
                    old.minRange(),
                    old.maxRange(),
                    value,
                    old.maxCreativeRange(),
                    old.hitboxMargin(),
                    old.mobFactor()
            );
            case MAX_CREATIVE_REACH -> new AttackRangeComponent(
                    old.minRange(),
                    old.maxRange(),
                    old.minCreativeRange(),
                    value,
                    old.hitboxMargin(),
                    old.mobFactor()
            );
            case HITBOX_MARGIN -> new AttackRangeComponent(
                    old.minRange(),
                    old.maxRange(),
                    old.minCreativeRange(),
                    old.maxCreativeRange(),
                    value,
                    old.mobFactor()
            );
            case MOB_FACTOR -> new AttackRangeComponent(
                    old.minRange(),
                    old.maxRange(),
                    old.minCreativeRange(),
                    old.maxCreativeRange(),
                    old.hitboxMargin(),
                    value
            );
        };
    }

    public static int executeSet(ServerCommandSource source, Entity target, Property property, float value) {
        if (!(target instanceof LivingEntity living)) {
            source.sendError(Text.translatable("snbtmodify.error.no_living_entity"));
            return 0;
        }

        ItemStack stack = living.getMainHandStack();
        if (stack.isEmpty()) {
            source.sendError(Text.translatable("snbtmodify.error.empty_hand"));
            return 0;
        }

        AttackRangeComponent old = getOrCreate(stack);
        AttackRangeComponent newComponent = withProperty(old, property, value);
        stack.set(DataComponentTypes.ATTACK_RANGE, newComponent);

        String propName = property.name().toLowerCase();
        source.sendFeedback(
                () -> Text.translatable("snbtmodify.attack_range.set.success",
                        target.getName().getString(),
                        propName,
                        value),
                false
        );
        return 1;
    }

    public static int executeReset(ServerCommandSource source, Entity target, Property property) {
        if (!(target instanceof LivingEntity living)) {
            source.sendError(Text.translatable("snbtmodify.error.no_living_entity"));
            return 0;
        }

        ItemStack stack = living.getMainHandStack();
        if (stack.isEmpty()) {
            source.sendError(Text.translatable("snbtmodify.error.empty_hand"));
            return 0;
        }

        AttackRangeComponent old = getOrCreate(stack);
        AttackRangeComponent newComponent = withProperty(old, property, property.defaultValue);
        stack.set(DataComponentTypes.ATTACK_RANGE, newComponent);

        String propName = property.name().toLowerCase();
        source.sendFeedback(
                () -> Text.translatable("snbtmodify.attack_range.reset.success",
                        target.getName().getString(),
                        propName,
                        property.defaultValue),
                false
        );
        return 1;
    }
}