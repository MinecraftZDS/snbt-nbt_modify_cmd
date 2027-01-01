package com.snbt.nbt.cmd.procedure.snbt.item;

import com.snbt.nbt.cmd.config.ModConfig;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.WritableBookContentComponent;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.RawFilteredPair;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;

public final class WritableBookContentProcedure {
    private WritableBookContentProcedure() {}

    private static List<RawFilteredPair<String>> getPages(ItemStack stack) {
        WritableBookContentComponent component = stack.get(DataComponentTypes.WRITABLE_BOOK_CONTENT);
        if (component == null) return new ArrayList<>();
        return new ArrayList<>(component.pages());
    }

    private static void setPages(ItemStack stack, List<RawFilteredPair<String>> pages) {
        if (pages.isEmpty()) {
            stack.remove(DataComponentTypes.WRITABLE_BOOK_CONTENT);
        } else {
            stack.set(DataComponentTypes.WRITABLE_BOOK_CONTENT, new WritableBookContentComponent(pages));
        }
    }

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
        if (ModConfig.getInstance().restrictWritableBook && !stack.isOf(Items.WRITABLE_BOOK)) {
            source.sendError(Text.translatable("snbtmodify.error.restrict.writable_book"));
            return null;
        }
        return stack;
    }

    private static int resolveIndex(int index, int size) {
        return index < 0 ? size + index : index;
    }

    public static int executeAddFrontmost(ServerCommandSource source, Entity target, String text) {
        ItemStack stack = getItemStack(target, source);
        if (stack == null) return 0;
        List<RawFilteredPair<String>> pages = getPages(stack);
        pages.add(0, RawFilteredPair.of(text));
        setPages(stack, pages);
        source.sendFeedback(() -> Text.translatable("snbtmodify.writable_book_content.add.frontmost.success",
                target.getName().getString()), false);
        return 1;
    }

    public static int executeAddBackmost(ServerCommandSource source, Entity target, String text) {
        ItemStack stack = getItemStack(target, source);
        if (stack == null) return 0;
        List<RawFilteredPair<String>> pages = getPages(stack);
        pages.add(RawFilteredPair.of(text));
        setPages(stack, pages);
        source.sendFeedback(() -> Text.translatable("snbtmodify.writable_book_content.add.backmost.success",
                target.getName().getString()), false);
        return 1;
    }

    public static int executeAddComparedTo(ServerCommandSource source, Entity target, boolean left, int index, String text) {
        ItemStack stack = getItemStack(target, source);
        if (stack == null) return 0;
        List<RawFilteredPair<String>> pages = getPages(stack);
        int size = pages.size();
        if (size == 0) {
            source.sendError(Text.translatable("snbtmodify.error.writable_book_content.empty"));
            return 0;
        }
        int resolved = resolveIndex(index, size);
        if (resolved < 0 || resolved >= size) {
            source.sendError(Text.translatable("snbtmodify.error.writable_book_content.index_out_of_range", index, size));
            return 0;
        }
        int insertAt = left ? resolved : resolved + 1;
        pages.add(insertAt, RawFilteredPair.of(text));
        setPages(stack, pages);
        source.sendFeedback(() -> Text.translatable(left
                        ? "snbtmodify.writable_book_content.add.left.success"
                        : "snbtmodify.writable_book_content.add.right.success",
                target.getName().getString(), index), false);
        return 1;
    }

    public static int executeRemove(ServerCommandSource source, Entity target, int index) {
        ItemStack stack = getItemStack(target, source);
        if (stack == null) return 0;
        List<RawFilteredPair<String>> pages = getPages(stack);
        int size = pages.size();
        int resolved = resolveIndex(index, size);
        if (resolved < 0 || resolved >= size) {
            source.sendError(Text.translatable("snbtmodify.error.writable_book_content.index_out_of_range", index, size));
            return 0;
        }
        pages.remove(resolved);
        setPages(stack, pages);
        source.sendFeedback(() -> Text.translatable("snbtmodify.writable_book_content.remove.success",
                target.getName().getString(), index), false);
        return 1;
    }
}