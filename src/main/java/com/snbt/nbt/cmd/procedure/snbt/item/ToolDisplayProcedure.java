package com.snbt.nbt.cmd.procedure.snbt.item;

import net.minecraft.component.ComponentType;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.TooltipDisplayComponent;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.LinkedHashSet;
import java.util.SequencedSet;

public final class ToolDisplayProcedure {
    private ToolDisplayProcedure() {}

    private static TooltipDisplayComponent getOrCreate(ItemStack stack) {
        TooltipDisplayComponent component = stack.get(DataComponentTypes.TOOLTIP_DISPLAY);
        return component != null ? component : TooltipDisplayComponent.DEFAULT;
    }

    public static int executeHideTooltip(ServerCommandSource source, Entity target, boolean hide) {
        if (!(target instanceof LivingEntity living)) {
            source.sendError(Text.translatable("snbtmodify.error.no_living_entity"));
            return 0;
        }

        ItemStack stack = living.getMainHandStack();
        if (stack.isEmpty()) {
            source.sendError(Text.translatable("snbtmodify.error.empty_hand"));
            return 0;
        }

        TooltipDisplayComponent old = getOrCreate(stack);
        TooltipDisplayComponent newComponent = new TooltipDisplayComponent(hide, old.hiddenComponents());
        stack.set(DataComponentTypes.TOOLTIP_DISPLAY, newComponent);

        source.sendFeedback(
                () -> Text.translatable("snbtmodify.tool_display.hide_tooltip.success",
                        target.getName().getString(),
                        hide ? Text.translatable("options.on") : Text.translatable("options.off")),
                false
        );
        return 1;
    }

    public static int executeHiddenComponentsAdd(ServerCommandSource source, Entity target, Identifier componentId) {
        if (!(target instanceof LivingEntity living)) {
            source.sendError(Text.translatable("snbtmodify.error.no_living_entity"));
            return 0;
        }

        ItemStack stack = living.getMainHandStack();
        if (stack.isEmpty()) {
            source.sendError(Text.translatable("snbtmodify.error.empty_hand"));
            return 0;
        }

        Registry<ComponentType<?>> registry = source.getServer().getRegistryManager()
                .getOptional(RegistryKeys.DATA_COMPONENT_TYPE).orElse(null);
        if (registry == null) {
            source.sendError(Text.translatable("snbtmodify.error.registry.component"));
            return 0;
        }

        ComponentType<?> type = registry.get(componentId);
        if (type == null) {
            source.sendError(Text.translatable("snbtmodify.error.unknown_component", componentId.toString()));
            return 0;
        }

        TooltipDisplayComponent old = getOrCreate(stack);
        SequencedSet<ComponentType<?>> newSet = new LinkedHashSet<>(old.hiddenComponents());
        if (!newSet.add(type)) {
            source.sendError(Text.translatable("snbtmodify.tool_display.hidden_components.already_present", componentId.toString()));
            return 0;
        }

        TooltipDisplayComponent newComponent = new TooltipDisplayComponent(old.hideTooltip(), newSet);
        stack.set(DataComponentTypes.TOOLTIP_DISPLAY, newComponent);

        source.sendFeedback(
                () -> Text.translatable("snbtmodify.tool_display.hidden_components.add.success",
                        target.getName().getString(),
                        componentId.toString()),
                false
        );
        return 1;
    }

    public static int executeHiddenComponentsRemove(ServerCommandSource source, Entity target, Identifier componentId) {
        if (!(target instanceof LivingEntity living)) {
            source.sendError(Text.translatable("snbtmodify.error.no_living_entity"));
            return 0;
        }

        ItemStack stack = living.getMainHandStack();
        if (stack.isEmpty()) {
            source.sendError(Text.translatable("snbtmodify.error.empty_hand"));
            return 0;
        }

        Registry<ComponentType<?>> registry = source.getServer().getRegistryManager()
                .getOptional(RegistryKeys.DATA_COMPONENT_TYPE).orElse(null);
        if (registry == null) {
            source.sendError(Text.translatable("snbtmodify.error.registry.component"));
            return 0;
        }

        ComponentType<?> type = registry.get(componentId);
        if (type == null) {
            source.sendError(Text.translatable("snbtmodify.error.unknown_component", componentId.toString()));
            return 0;
        }

        TooltipDisplayComponent old = getOrCreate(stack);
        SequencedSet<ComponentType<?>> newSet = new LinkedHashSet<>(old.hiddenComponents());
        if (!newSet.remove(type)) {
            source.sendError(Text.translatable("snbtmodify.tool_display.hidden_components.not_present", componentId.toString()));
            return 0;
        }

        TooltipDisplayComponent newComponent = new TooltipDisplayComponent(old.hideTooltip(), newSet);
        stack.set(DataComponentTypes.TOOLTIP_DISPLAY, newComponent);

        source.sendFeedback(
                () -> Text.translatable("snbtmodify.tool_display.hidden_components.remove.success",
                        target.getName().getString(),
                        componentId.toString()),
                false
        );
        return 1;
    }
}