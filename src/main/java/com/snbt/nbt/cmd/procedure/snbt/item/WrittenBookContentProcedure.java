package com.snbt.nbt.cmd.procedure.snbt.item;

import com.snbt.nbt.cmd.config.ModConfig;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.WrittenBookContentComponent;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.RawFilteredPair;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;

public final class WrittenBookContentProcedure {
    private WrittenBookContentProcedure() {}

    private static WrittenBookContentComponent getOrCreate(ItemStack stack) {
        WrittenBookContentComponent component = stack.get(DataComponentTypes.WRITTEN_BOOK_CONTENT);
        if (component == null) {
            return new WrittenBookContentComponent(
                    RawFilteredPair.of(""),
                    "",
                    0,
                    new ArrayList<>(),
                    false
            );
        }
        return component;
    }

    private static void set(ItemStack stack, WrittenBookContentComponent component) {
        stack.set(DataComponentTypes.WRITTEN_BOOK_CONTENT, component);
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
        if (ModConfig.getInstance().restrictWrittenBook && !stack.isOf(Items.WRITTEN_BOOK)) {
            source.sendError(Text.translatable("snbtmodify.error.restrict.written_book"));
            return null;
        }
        return stack;
    }

    private static int resolveIndex(int index, int size) {
        return index < 0 ? size + index : index;
    }

    public static int executePagesAddFrontmost(ServerCommandSource source, Entity target, Text text) {
        ItemStack stack = getItemStack(target, source);
        if (stack == null) return 0;
        WrittenBookContentComponent old = getOrCreate(stack);
        List<RawFilteredPair<Text>> pages = new ArrayList<>(old.pages());
        pages.add(0, RawFilteredPair.of(text));
        set(stack, new WrittenBookContentComponent(old.title(), old.author(), old.generation(), pages, old.resolved()));
        source.sendFeedback(() -> Text.translatable("snbtmodify.written_book_content.pages.add.frontmost.success",
                target.getName().getString()), false);
        return 1;
    }

    public static int executePagesAddBackmost(ServerCommandSource source, Entity target, Text text) {
        ItemStack stack = getItemStack(target, source);
        if (stack == null) return 0;
        WrittenBookContentComponent old = getOrCreate(stack);
        List<RawFilteredPair<Text>> pages = new ArrayList<>(old.pages());
        pages.add(RawFilteredPair.of(text));
        set(stack, new WrittenBookContentComponent(old.title(), old.author(), old.generation(), pages, old.resolved()));
        source.sendFeedback(() -> Text.translatable("snbtmodify.written_book_content.pages.add.backmost.success",
                target.getName().getString()), false);
        return 1;
    }

    public static int executePagesAddComparedTo(ServerCommandSource source, Entity target, boolean left, int index, Text text) {
        ItemStack stack = getItemStack(target, source);
        if (stack == null) return 0;
        WrittenBookContentComponent old = getOrCreate(stack);
        List<RawFilteredPair<Text>> pages = new ArrayList<>(old.pages());
        int size = pages.size();
        if (size == 0) {
            source.sendError(Text.translatable("snbtmodify.error.written_book_content.empty"));
            return 0;
        }
        int resolved = resolveIndex(index, size);
        if (resolved < 0 || resolved >= size) {
            source.sendError(Text.translatable("snbtmodify.error.written_book_content.index_out_of_range", index, size));
            return 0;
        }
        int insertAt = left ? resolved : resolved + 1;
        pages.add(insertAt, RawFilteredPair.of(text));
        set(stack, new WrittenBookContentComponent(old.title(), old.author(), old.generation(), pages, old.resolved()));
        source.sendFeedback(() -> Text.translatable(left
                        ? "snbtmodify.written_book_content.pages.add.left.success"
                        : "snbtmodify.written_book_content.pages.add.right.success",
                target.getName().getString(), index), false);
        return 1;
    }

    public static int executePagesRemove(ServerCommandSource source, Entity target, int index) {
        ItemStack stack = getItemStack(target, source);
        if (stack == null) return 0;
        WrittenBookContentComponent old = getOrCreate(stack);
        List<RawFilteredPair<Text>> pages = new ArrayList<>(old.pages());
        int size = pages.size();
        int resolved = resolveIndex(index, size);
        if (resolved < 0 || resolved >= size) {
            source.sendError(Text.translatable("snbtmodify.error.written_book_content.index_out_of_range", index, size));
            return 0;
        }
        pages.remove(resolved);
        set(stack, new WrittenBookContentComponent(old.title(), old.author(), old.generation(), pages, old.resolved()));
        source.sendFeedback(() -> Text.translatable("snbtmodify.written_book_content.pages.remove.success",
                target.getName().getString(), index), false);
        return 1;
    }

    public static int executeAuthor(ServerCommandSource source, Entity target, String author) {
        ItemStack stack = getItemStack(target, source);
        if (stack == null) return 0;
        WrittenBookContentComponent old = getOrCreate(stack);
        set(stack, new WrittenBookContentComponent(old.title(), author, old.generation(), old.pages(), old.resolved()));
        source.sendFeedback(() -> Text.translatable("snbtmodify.written_book_content.author.success",
                target.getName().getString(), author), false);
        return 1;
    }

    public static int executeGeneration(ServerCommandSource source, Entity target, int generation) {
        ItemStack stack = getItemStack(target, source);
        if (stack == null) return 0;
        if (generation < 0 || generation > 3) {
            source.sendError(Text.translatable("snbtmodify.error.written_book_content.invalid_generation", generation));
            return 0;
        }
        WrittenBookContentComponent old = getOrCreate(stack);
        set(stack, new WrittenBookContentComponent(old.title(), old.author(), generation, old.pages(), old.resolved()));
        source.sendFeedback(() -> Text.translatable("snbtmodify.written_book_content.generation.success",
                target.getName().getString(), generation), false);
        return 1;
    }

    public static int executeTitle(ServerCommandSource source, Entity target, Text title) {
        ItemStack stack = getItemStack(target, source);
        if (stack == null) return 0;
        WrittenBookContentComponent old = getOrCreate(stack);
        set(stack, new WrittenBookContentComponent(RawFilteredPair.of(title.getString()), old.author(), old.generation(), old.pages(), old.resolved()));
        source.sendFeedback(() -> Text.translatable("snbtmodify.written_book_content.title.success",
                target.getName().getString(), title.getString()), false);
        return 1;
    }
}