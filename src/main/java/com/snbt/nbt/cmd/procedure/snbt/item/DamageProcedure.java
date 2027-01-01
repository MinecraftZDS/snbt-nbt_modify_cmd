package com.snbt.nbt.cmd.procedure.snbt.item;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;

public final class DamageProcedure {
    private DamageProcedure() {}

    public static int execute(ServerCommandSource source, Entity target, int damage) {
        if (!(target instanceof LivingEntity living)) {
            source.sendError(Text.translatable("snbtmodify.error.no_living_entity"));
            return 0;
        }

        ItemStack stack = living.getMainHandStack();
        if (stack.isEmpty()) {
            source.sendError(Text.translatable("snbtmodify.error.empty_hand"));
            return 0;
        }

        stack.set(DataComponentTypes.DAMAGE, damage);

        source.sendFeedback(
                () -> Text.translatable("snbtmodify.damage.success",
                        target.getName().getString(),
                        damage),
                false
        );
        return 1;
    }
}