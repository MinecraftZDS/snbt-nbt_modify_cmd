package com.snbt.nbt.cmd.procedure.snbt.item;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.UseRemainderComponent;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;

public final class UseRemainderProcedure {
    private UseRemainderProcedure() {}

    public static int execute(ServerCommandSource source, Entity target, ItemStack remainder) {
        if (!(target instanceof LivingEntity living)) {
            source.sendError(Text.translatable("snbtmodify.error.no_living_entity"));
            return 0;
        }
        ItemStack stack = living.getMainHandStack();
        if (stack.isEmpty()) {
            source.sendError(Text.translatable("snbtmodify.error.empty_hand"));
            return 0;
        }

        stack.set(DataComponentTypes.USE_REMAINDER, new UseRemainderComponent(remainder));

        source.sendFeedback(() -> Text.translatable(
                "snbtmodify.use_remainder.success",
                target.getName().getString(),
                remainder.getName().getString(),
                remainder.getCount()), false);
        return 1;
    }
}