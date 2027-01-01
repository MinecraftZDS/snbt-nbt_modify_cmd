package com.snbt.nbt.cmd.procedure.snbt.item;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.LoreComponent;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;

public final class LoreProcedure {
    private LoreProcedure() {}

    private static List<Text> getLore(ItemStack stack) {
        LoreComponent component = stack.get(DataComponentTypes.LORE);
        if (component == null) return new ArrayList<>();
        return new ArrayList<>(component.lines());
    }

    private static void setLore(ItemStack stack, List<Text> lore) {
        if (lore.isEmpty()) {
            stack.remove(DataComponentTypes.LORE);
        } else {
            stack.set(DataComponentTypes.LORE, new LoreComponent(lore));
        }
    }

    // 把显示索引解析成实际数组索引
    // index >= 0: 从上往下 (0 = 第一行)
    // index < 0: 从下往上 (-1 = 最后一行)
    private static int resolveIndex(int index, int size) {
        return index < 0 ? size + index : index;
    }

    // ----- add frontmost -----
    public static int executeAddFrontmost(ServerCommandSource source, Entity target, Text text) {
        if (!(target instanceof LivingEntity living)) {
            source.sendError(Text.translatable("snbtmodify.error.no_living_entity"));
            return 0;
        }
        ItemStack stack = living.getMainHandStack();
        if (stack.isEmpty()) {
            source.sendError(Text.translatable("snbtmodify.error.empty_hand"));
            return 0;
        }

        List<Text> lore = getLore(stack);
        lore.add(0, text);
        setLore(stack, lore);

        source.sendFeedback(
                () -> Text.translatable("snbtmodify.lore.add.frontmost.success",
                        target.getName().getString()),
                false
        );
        return 1;
    }

    // ----- add backmost -----
    public static int executeAddBackmost(ServerCommandSource source, Entity target, Text text) {
        if (!(target instanceof LivingEntity living)) {
            source.sendError(Text.translatable("snbtmodify.error.no_living_entity"));
            return 0;
        }
        ItemStack stack = living.getMainHandStack();
        if (stack.isEmpty()) {
            source.sendError(Text.translatable("snbtmodify.error.empty_hand"));
            return 0;
        }

        List<Text> lore = getLore(stack);
        lore.add(text);
        setLore(stack, lore);

        source.sendFeedback(
                () -> Text.translatable("snbtmodify.lore.add.backmost.success",
                        target.getName().getString()),
                false
        );
        return 1;
    }

    // ----- add left/right compared to <index> -----
    public static int executeAddComparedTo(ServerCommandSource source, Entity target, boolean left, int index, Text text) {
        if (!(target instanceof LivingEntity living)) {
            source.sendError(Text.translatable("snbtmodify.error.no_living_entity"));
            return 0;
        }
        ItemStack stack = living.getMainHandStack();
        if (stack.isEmpty()) {
            source.sendError(Text.translatable("snbtmodify.error.empty_hand"));
            return 0;
        }

        List<Text> lore = getLore(stack);
        int size = lore.size();
        if (size == 0) {
            source.sendError(Text.translatable("snbtmodify.error.lore.empty"));
            return 0;
        }

        int resolved = resolveIndex(index, size);
        if (resolved < 0 || resolved >= size) {
            source.sendError(Text.translatable("snbtmodify.error.lore.index_out_of_range_single", index, size));
            return 0;
        }

        int insertAt = left ? resolved : resolved + 1;
        lore.add(insertAt, text);
        setLore(stack, lore);

        source.sendFeedback(
                () -> Text.translatable(left
                                ? "snbtmodify.lore.add.left.success"
                                : "snbtmodify.lore.add.right.success",
                        target.getName().getString(),
                        index),
                false
        );
        return 1;
    }

    // ----- remove <index> -----
    public static int executeRemove(ServerCommandSource source, Entity target, int index) {
        if (!(target instanceof LivingEntity living)) {
            source.sendError(Text.translatable("snbtmodify.error.no_living_entity"));
            return 0;
        }
        ItemStack stack = living.getMainHandStack();
        if (stack.isEmpty()) {
            source.sendError(Text.translatable("snbtmodify.error.empty_hand"));
            return 0;
        }

        List<Text> lore = getLore(stack);
        int size = lore.size();
        int resolved = resolveIndex(index, size);
        if (resolved < 0 || resolved >= size) {
            source.sendError(Text.translatable("snbtmodify.error.lore.index_out_of_range_single", index, size));
            return 0;
        }

        lore.remove(resolved);
        setLore(stack, lore);

        source.sendFeedback(
                () -> Text.translatable("snbtmodify.lore.remove.success",
                        target.getName().getString(),
                        index),
                false
        );
        return 1;
    }
}