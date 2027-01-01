package com.snbt.nbt.cmd.procedure.snbt.item;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

public final class ItemModelProcedure {
    private ItemModelProcedure() {}

    public static int execute(ServerCommandSource source, Entity target, String itemId) {
        if (!(target instanceof LivingEntity living)) {
            source.sendError(Text.translatable("snbtmodify.error.no_living_entity"));
            return 0;
        }

        ItemStack stack = living.getMainHandStack();
        if (stack.isEmpty()) {
            source.sendError(Text.translatable("snbtmodify.error.empty_hand"));
            return 0;
        }

        Identifier modelId = Identifier.of(itemId);
        stack.set(DataComponentTypes.ITEM_MODEL, modelId);

        source.sendFeedback(
                () -> Text.translatable("snbtmodify.command.item_model", target.getName().getString(), itemId),
                false
        );
        return 1;
    }
}