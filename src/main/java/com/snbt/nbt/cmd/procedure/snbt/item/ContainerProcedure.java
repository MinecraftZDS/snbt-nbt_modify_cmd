package com.snbt.nbt.cmd.procedure.snbt.item;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.ContainerComponent;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;
import net.minecraft.util.collection.DefaultedList;

public final class ContainerProcedure {
    private ContainerProcedure() {}

    public static int executeSet(ServerCommandSource source, Entity target, int slot, ItemStack itemStack) {
        if (!(target instanceof LivingEntity living)) {
            source.sendError(Text.translatable("snbtmodify.error.no_living_entity"));
            return 0;
        }

        ItemStack stack = living.getMainHandStack();
        if (stack.isEmpty()) {
            source.sendError(Text.translatable("snbtmodify.error.empty_hand"));
            return 0;
        }

        if (slot < 0 || slot > 26) {
            source.sendError(Text.translatable("snbtmodify.error.invalid_slot_range", slot));
            return 0;
        }

        ContainerComponent old = stack.getOrDefault(DataComponentTypes.CONTAINER, ContainerComponent.DEFAULT);

        DefaultedList<ItemStack> temp = DefaultedList.ofSize(27, ItemStack.EMPTY);
        old.copyTo(temp);

        temp.set(slot, itemStack.copy());

        ContainerComponent newComponent = ContainerComponent.fromStacks(temp);
        stack.set(DataComponentTypes.CONTAINER, newComponent);

        source.sendFeedback(
                () -> Text.translatable("snbtmodify.container.set.success",
                        target.getName().getString(),
                        slot,
                        itemStack.getName().getString(),
                        itemStack.getCount()),
                false
        );
        return 1;
    }
}