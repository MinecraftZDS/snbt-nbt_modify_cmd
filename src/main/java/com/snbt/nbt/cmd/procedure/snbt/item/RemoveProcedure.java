package com.snbt.nbt.cmd.procedure.snbt.item;

import net.minecraft.component.ComponentType;
import net.minecraft.component.ComponentMap;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

public final class RemoveProcedure {
    private RemoveProcedure() {}
    public static int execute(ServerCommandSource source, Entity target, Identifier componentId) {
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
        ComponentType<?> componentType = registry.get(componentId);
        if (componentType == null) {
            source.sendError(Text.translatable("snbtmodify.error.unknown_component", componentId.toString()));
            return 0;
        }
        if (!stack.contains(componentType)) {
            source.sendError(Text.translatable("snbtmodify.error.component_not_present", componentId.toString()));
            return 0;
        }
        stack.remove(componentType);
        source.sendFeedback(
                () -> Text.translatable("snbtmodify.remove.success",
                        target.getName().getString(),
                        componentId.toString()),
                false
        );
        return 1;
    }
    public static int executeAll(ServerCommandSource source, Entity target) {
        if (!(target instanceof LivingEntity living)) {
            source.sendError(Text.translatable("snbtmodify.error.no_living_entity"));
            return 0;
        }
        ItemStack stack = living.getMainHandStack();
        if (stack.isEmpty()) {
            source.sendError(Text.translatable("snbtmodify.error.empty_hand"));
            return 0;
        }
        ComponentMap components = stack.getComponents();
        if (components.isEmpty()) {
            source.sendError(Text.translatable("snbtmodify.error.no_components"));
            return 0;
        }
        for (ComponentType<?> type : components.getTypes()) {
            stack.remove(type);
        }
        source.sendFeedback(
                () -> Text.translatable("snbtmodify.remove.all.success",
                        target.getName().getString()),
                false
        );
        return 1;
    }
}