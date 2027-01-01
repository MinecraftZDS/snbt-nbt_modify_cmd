package com.snbt.nbt.cmd.procedure.snbt.item;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;

public final class MaxDamageProcedure {
    private MaxDamageProcedure() {}

    public static int execute(ServerCommandSource source, Entity target, int maxDamage) {
        if (!(target instanceof LivingEntity living)) {
            source.sendError(Text.translatable("snbtmodify.error.no_living_entity"));
            return 0;
        }

        ItemStack stack = living.getMainHandStack();
        if (stack.isEmpty()) {
            source.sendError(Text.translatable("snbtmodify.error.empty_hand"));
            return 0;
        }

        stack.set(DataComponentTypes.MAX_DAMAGE, maxDamage);

        source.sendFeedback(
                () -> Text.translatable("snbtmodify.max_damage.success",
                        target.getName().getString(),
                        maxDamage),
                false
        );
        return 1;
    }
}