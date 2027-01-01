package com.snbt.nbt.cmd.procedure.snbt.item;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;
import net.minecraft.util.Unit;

public final class UnbreakableProcedure {
    private UnbreakableProcedure() {}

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
            stack.set(DataComponentTypes.UNBREAKABLE, Unit.INSTANCE);
        } else {
            stack.remove(DataComponentTypes.UNBREAKABLE);
        }

        source.sendFeedback(
                () -> Text.translatable("snbtmodify.unbreakable.success",
                        target.getName().getString(),
                        value),
                false
        );
        return 1;
    }
}