package com.snbt.nbt.cmd.procedure.snbt.item;

import net.minecraft.block.Block;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.BlockStateComponent;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.state.property.Property;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class BlockStateProcedure {
    private BlockStateProcedure() {}

    public static ItemStack getHeldItem(Entity target) {
        if (!(target instanceof LivingEntity living)) return null;
        return living.getMainHandStack();
    }

    private static Block getBlock(ItemStack stack) {
        if (stack.getItem() instanceof BlockItem blockItem) {
            return blockItem.getBlock();
        }
        return null;
    }

    public static int executeAdd(ServerCommandSource source, Entity target, String stateName, String value) {
        if (!(target instanceof LivingEntity living)) {
            source.sendError(Text.translatable("snbtmodify.error.no_living_entity"));
            return 0;
        }
        ItemStack stack = living.getMainHandStack();
        if (stack.isEmpty()) {
            source.sendError(Text.translatable("snbtmodify.error.empty_hand"));
            return 0;
        }

        Block block = getBlock(stack);
        if (block == null) {
            source.sendError(Text.translatable("snbtmodify.error.block_state.not_block_item"));
            return 0;
        }

        Property<?> property = block.getStateManager().getProperty(stateName);
        if (property == null) {
            source.sendError(Text.translatable("snbtmodify.error.block_state.unknown_state", stateName));
            return 0;
        }

        BlockStateComponent newComponent = applyProperty(stack, property, value);
        if (newComponent == null) {
            source.sendError(Text.translatable("snbtmodify.error.block_state.unknown_value", stateName, value));
            return 0;
        }

        stack.set(DataComponentTypes.BLOCK_STATE, newComponent);
        source.sendFeedback(() -> Text.translatable("snbtmodify.block_state.add.success",
                target.getName().getString(), stateName, value), false);
        return 1;
    }

    public static int executeRemove(ServerCommandSource source, Entity target, String stateName) {
        if (!(target instanceof LivingEntity living)) {
            source.sendError(Text.translatable("snbtmodify.error.no_living_entity"));
            return 0;
        }
        ItemStack stack = living.getMainHandStack();
        if (stack.isEmpty()) {
            source.sendError(Text.translatable("snbtmodify.error.empty_hand"));
            return 0;
        }

        BlockStateComponent component = stack.get(DataComponentTypes.BLOCK_STATE);
        if (component == null || !component.properties().containsKey(stateName)) {
            source.sendError(Text.translatable("snbtmodify.error.block_state.not_present_property", stateName));
            return 0;
        }

        Map<String, String> newMap = new java.util.HashMap<>(component.properties());
        newMap.remove(stateName);

        if (newMap.isEmpty()) {
            stack.remove(DataComponentTypes.BLOCK_STATE);
        } else {
            stack.set(DataComponentTypes.BLOCK_STATE, new BlockStateComponent(Map.copyOf(newMap)));
        }

        source.sendFeedback(() -> Text.translatable("snbtmodify.block_state.remove.success",
                target.getName().getString(), stateName), false);
        return 1;
    }

    @SuppressWarnings("unchecked")
    private static <T extends Comparable<T>> BlockStateComponent applyPropertyInternal(
            BlockStateComponent component, Property<T> property, String value) {
        return property.parse(value)
                .map(v -> component.with(property, v))
                .orElse(null);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static BlockStateComponent applyProperty(ItemStack stack, Property<?> property, String value) {
        BlockStateComponent old = stack.getOrDefault(DataComponentTypes.BLOCK_STATE, BlockStateComponent.DEFAULT);
        return applyPropertyInternal(old, (Property) property, value);
    }

    public static List<String> getPropertyNames(ItemStack stack) {
        Block block = getBlock(stack);
        if (block == null) return List.of();
        List<String> names = new ArrayList<>();
        for (Property<?> p : block.getStateManager().getProperties()) {
            names.add(p.getName());
        }
        return names;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static List<String> getPropertyValues(ItemStack stack, String stateName) {
        Block block = getBlock(stack);
        if (block == null) return List.of();
        Property<?> property = block.getStateManager().getProperty(stateName);
        if (property == null) return List.of();
        return getValuesInternal((Property) property);
    }

    private static <T extends Comparable<T>> List<String> getValuesInternal(Property<T> property) {
        List<String> values = new ArrayList<>();
        for (T v : property.getValues()) {
            values.add(property.name(v));
        }
        return values;
    }
}