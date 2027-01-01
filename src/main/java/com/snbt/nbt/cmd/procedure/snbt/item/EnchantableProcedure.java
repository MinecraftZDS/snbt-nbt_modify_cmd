package com.snbt.nbt.cmd.procedure.snbt.item;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.EnchantableComponent;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;

public final class EnchantableProcedure {
    private EnchantableProcedure() {}

    public static int execute(ServerCommandSource source, Entity target, int value) {
        if (!(target instanceof LivingEntity living)) {
            source.sendError(Text.translatable("snbtmodify.error.no_living_entity"));
            return 0;
        }
        ItemStack stack = living.getMainHandStack();
        if (stack.isEmpty()) {
            source.sendError(Text.translatable("snbtmodify.error.empty_hand"));
            return 0;
        }
        if (value < 0) {
            source.sendError(Text.translatable("snbtmodify.error.negative_value", value));
            return 0;
        }

        stack.set(DataComponentTypes.ENCHANTABLE, new EnchantableComponent(value));

        source.sendFeedback(() -> Text.translatable("snbtmodify.enchantable.success",
                target.getName().getString(), value), false);
        return 1;
    }
}