package com.snbt.nbt.cmd.procedure.snbt.item;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;
import net.minecraft.util.Unit;

public final class GliderProcedure {
    private GliderProcedure() {}

    public static int execute(ServerCommandSource source, Entity target, boolean value) {
        if (!(target instanceof LivingEntity living)) {
            source.sendError(Text.translatable("snbtmodify.error.no_living_entity"));
            return 0;
        }

        ItemStack stack = living.getMainHandStack();
        if (stack.isEmpty()) {
            source.sendError(Text.translatable("snbtmodify.error.empty_hand"));
            return 0;
        }

        if (value) {
            stack.set(DataComponentTypes.GLIDER, Unit.INSTANCE);
        } else {
            stack.remove(DataComponentTypes.GLIDER);
        }

        source.sendFeedback(
                () -> Text.translatable("snbtmodify.glider.success",
                        target.getName().getString(),
                        value ? "true" : "false"),
                false
        );
        return 1;
    }
}