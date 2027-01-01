package com.snbt.nbt.cmd.procedure.snbt.item;

import net.minecraft.component.ComponentType;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;

public final class ItemNameProcedure {
    private ItemNameProcedure() {}

    public static int executeItemName(ServerCommandSource source, Entity target, Text text) {
        return execute(source, target, text, DataComponentTypes.ITEM_NAME, "item_name");
    }

    public static int executeCustomName(ServerCommandSource source, Entity target, Text text) {
        return execute(source, target, text, DataComponentTypes.CUSTOM_NAME, "custom_name");
    }

    private static int execute(ServerCommandSource source, Entity target, Text text, ComponentType<Text> component, String type) {
        if (!(target instanceof LivingEntity living)) {
            source.sendError(Text.translatable("snbtmodify.error.no_living_entity"));
            return 0;
        }

        ItemStack stack = living.getMainHandStack();
        if (stack.isEmpty()) {
            source.sendError(Text.translatable("snbtmodify.error.empty_hand"));
            return 0;
        }

        if (text == null || text.getString().isEmpty()) {
            stack.remove(component);
        } else {
            stack.set(component, text);
        }

        source.sendFeedback(
                () -> Text.translatable("snbtmodify." + type + ".success",
                        target.getName().getString(),
                        text != null ? text.getString() : ""),
                false
        );
        return 1;
    }
}