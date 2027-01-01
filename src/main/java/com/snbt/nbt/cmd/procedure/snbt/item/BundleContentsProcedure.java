package com.snbt.nbt.cmd.procedure.snbt.item;

import com.snbt.nbt.cmd.config.ModConfig;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.BundleContentsComponent;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;

public final class BundleContentsProcedure {
    private BundleContentsProcedure() {}

    private static ItemStack getItemStack(Entity target, ServerCommandSource source) {
        if (!(target instanceof LivingEntity living)) {
            source.sendError(Text.translatable("snbtmodify.error.no_living_entity"));
            return null;
        }
        ItemStack stack = living.getMainHandStack();
        if (stack.isEmpty()) {
            source.sendError(Text.translatable("snbtmodify.error.empty_hand"));
            return null;
        }
        if (ModConfig.getInstance().restrictBundleContents && !stack.isOf(Items.BUNDLE)) {
            source.sendError(Text.translatable("snbtmodify.error.restrict.bundle_contents"));
            return null;
        }
        return stack;
    }

    private static List<ItemStack> getContents(ItemStack stack) {
        BundleContentsComponent c = stack.get(DataComponentTypes.BUNDLE_CONTENTS);
        if (c == null) return new ArrayList<>();
        List<ItemStack> list = new ArrayList<>();
        c.stream().forEach(list::add);
        return list;
    }

    private static void setContents(ItemStack stack, List<ItemStack> contents) {
        if (contents.isEmpty()) {
            stack.remove(DataComponentTypes.BUNDLE_CONTENTS);
        } else {
            stack.set(DataComponentTypes.BUNDLE_CONTENTS, new BundleContentsComponent(contents));
        }
    }

    private static int resolveIndex(int index, int size) {
        return index < 0 ? size + index : index;
    }

    public static int executeAddComparedTo(ServerCommandSource source, Entity target, boolean left, int index, ItemStack item, int count) {
        ItemStack stack = getItemStack(target, source);
        if (stack == null) return 0;

        List<ItemStack> contents = getContents(stack);
        int size = contents.size();
        if (size == 0) {
            source.sendError(Text.translatable("snbtmodify.error.bundle_contents.empty"));
            return 0;
        }
        int resolved = resolveIndex(index, size);
        if (resolved < 0 || resolved >= size) {
            source.sendError(Text.translatable("snbtmodify.error.bundle_contents.index_out_of_range", index, size));
            return 0;
        }
        int insertAt = left ? resolved : resolved + 1;
        ItemStack toAdd = item.copy();
        toAdd.setCount(count);
        contents.add(insertAt, toAdd);
        setContents(stack, contents);

        source.sendFeedback(() -> Text.translatable(left
                        ? "snbtmodify.bundle_contents.add.left.success"
                        : "snbtmodify.bundle_contents.add.right.success",
                target.getName().getString(), index), false);
        return 1;
    }

    public static int executeAddFrontmost(ServerCommandSource source, Entity target, ItemStack item, int count) {
        ItemStack stack = getItemStack(target, source);
        if (stack == null) return 0;
        List<ItemStack> contents = getContents(stack);
        ItemStack toAdd = item.copy();
        toAdd.setCount(count);
        contents.add(0, toAdd);
        setContents(stack, contents);
        source.sendFeedback(() -> Text.translatable("snbtmodify.bundle_contents.add.frontmost.success",
                target.getName().getString()), false);
        return 1;
    }

    public static int executeAddBackmost(ServerCommandSource source, Entity target, ItemStack item, int count) {
        ItemStack stack = getItemStack(target, source);
        if (stack == null) return 0;
        List<ItemStack> contents = getContents(stack);
        ItemStack toAdd = item.copy();
        toAdd.setCount(count);
        contents.add(toAdd);
        setContents(stack, contents);
        source.sendFeedback(() -> Text.translatable("snbtmodify.bundle_contents.add.backmost.success",
                target.getName().getString()), false);
        return 1;
    }

    public static int executeRemove(ServerCommandSource source, Entity target, int index) {
        ItemStack stack = getItemStack(target, source);
        if (stack == null) return 0;
        List<ItemStack> contents = getContents(stack);
        int size = contents.size();
        int resolved = resolveIndex(index, size);
        if (resolved < 0 || resolved >= size) {
            source.sendError(Text.translatable("snbtmodify.error.bundle_contents.index_out_of_range", index, size));
            return 0;
        }
        contents.remove(resolved);
        setContents(stack, contents);
        source.sendFeedback(() -> Text.translatable("snbtmodify.bundle_contents.remove.success",
                target.getName().getString(), index), false);
        return 1;
    }
}