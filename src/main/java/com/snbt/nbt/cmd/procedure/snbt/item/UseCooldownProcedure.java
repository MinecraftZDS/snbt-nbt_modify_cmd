package com.snbt.nbt.cmd.procedure.snbt.item;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.UseCooldownComponent;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.Optional;

public final class UseCooldownProcedure {
    private UseCooldownProcedure() {}

    public static int executeSeconds(ServerCommandSource source, Entity target, float seconds) {
        if (seconds <= 0) {
            source.sendError(Text.translatable("snbtmodify.error.use_cooldown.seconds_positive"));
            return 0;
        }

        if (!(target instanceof LivingEntity living)) {
            source.sendError(Text.translatable("snbtmodify.error.no_living_entity"));
            return 0;
        }

        ItemStack stack = living.getMainHandStack();
        if (stack.isEmpty()) {
            source.sendError(Text.translatable("snbtmodify.error.empty_hand"));
            return 0;
        }

        UseCooldownComponent old = stack.get(DataComponentTypes.USE_COOLDOWN);
        Optional<Identifier> group = old != null ? old.cooldownGroup() : Optional.empty();
        UseCooldownComponent component = new UseCooldownComponent(seconds, group);
        stack.set(DataComponentTypes.USE_COOLDOWN, component);

        source.sendFeedback(
                () -> Text.translatable("snbtmodify.use_cooldown.seconds.success",
                        target.getName().getString(),
                        seconds),
                false
        );
        return 1;
    }

    public static int executeGroupSet(ServerCommandSource source, Entity target, String group) {
        if (!(target instanceof LivingEntity living)) {
            source.sendError(Text.translatable("snbtmodify.error.no_living_entity"));
            return 0;
        }

        ItemStack stack = living.getMainHandStack();
        if (stack.isEmpty()) {
            source.sendError(Text.translatable("snbtmodify.error.empty_hand"));
            return 0;
        }

        UseCooldownComponent old = stack.get(DataComponentTypes.USE_COOLDOWN);
        float seconds = old != null ? old.seconds() : 0.0f;
        Identifier groupId = Identifier.tryParse(group);
        if (groupId == null) {
            source.sendError(Text.translatable("snbtmodify.error.invalid_cooldown_group", group));
            return 0;
        }
        UseCooldownComponent component = new UseCooldownComponent(seconds, Optional.of(groupId));
        stack.set(DataComponentTypes.USE_COOLDOWN, component);

        source.sendFeedback(
                () -> Text.translatable("snbtmodify.use_cooldown.group.set.success",
                        target.getName().getString(),
                        group),
                false
        );
        return 1;
    }

    public static int executeGroupRemove(ServerCommandSource source, Entity target) {
        if (!(target instanceof LivingEntity living)) {
            source.sendError(Text.translatable("snbtmodify.error.no_living_entity"));
            return 0;
        }

        ItemStack stack = living.getMainHandStack();
        if (stack.isEmpty()) {
            source.sendError(Text.translatable("snbtmodify.error.empty_hand"));
            return 0;
        }

        UseCooldownComponent old = stack.get(DataComponentTypes.USE_COOLDOWN);
        if (old == null) {
            source.sendError(Text.translatable("snbtmodify.error.use_cooldown.not_present"));
            return 0;
        }

        if (old.cooldownGroup().isEmpty()) {
            source.sendError(Text.translatable("snbtmodify.error.use_cooldown.no_group"));
            return 0;
        }

        UseCooldownComponent newComponent = new UseCooldownComponent(old.seconds(), Optional.empty());
        stack.set(DataComponentTypes.USE_COOLDOWN, newComponent);

        source.sendFeedback(
                () -> Text.translatable("snbtmodify.use_cooldown.group.remove.success",
                        target.getName().getString()),
                false
        );
        return 1;
    }
}