package com.snbt.nbt.cmd.procedure.snbt.item;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.RepairableComponent;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.entry.RegistryEntryList;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.List;

public final class RepairableProcedure {
    private RepairableProcedure() {}

    private static List<RegistryEntry<Item>> getItems(ItemStack stack) {
        RepairableComponent component = stack.get(DataComponentTypes.REPAIRABLE);
        if (component == null) return new ArrayList<>();
        List<RegistryEntry<Item>> list = new ArrayList<>();
        for (RegistryEntry<Item> entry : component.items()) {
            list.add(entry);
        }
        return list;
    }

    private static void setItems(ItemStack stack, List<RegistryEntry<Item>> items) {
        if (items.isEmpty()) {
            stack.remove(DataComponentTypes.REPAIRABLE);
        } else {
            stack.set(DataComponentTypes.REPAIRABLE, new RepairableComponent(RegistryEntryList.of(items)));
        }
    }

    private static RegistryEntry<Item> getItemEntry(ServerCommandSource source, Identifier id) {
        Registry<Item> registry = source.getServer().getRegistryManager()
                .getOptional(RegistryKeys.ITEM).orElse(null);
        if (registry == null) {
            source.sendError(Text.translatable("snbtmodify.error.registry.item"));
            return null;
        }
        RegistryEntry<Item> entry = registry.getEntry(id).orElse(null);
        if (entry == null) {
            source.sendError(Text.translatable("snbtmodify.error.unknown_item", id.toString()));
        }
        return entry;
    }

    public static int executeAdd(ServerCommandSource source, Entity target, Identifier itemId) {
        if (!(target instanceof LivingEntity living)) {
            source.sendError(Text.translatable("snbtmodify.error.no_living_entity"));
            return 0;
        }
        ItemStack stack = living.getMainHandStack();
        if (stack.isEmpty()) {
            source.sendError(Text.translatable("snbtmodify.error.empty_hand"));
            return 0;
        }

        RegistryEntry<Item> entry = getItemEntry(source, itemId);
        if (entry == null) return 0;

        List<RegistryEntry<Item>> items = getItems(stack);
        for (RegistryEntry<Item> existing : items) {
            if (existing.matchesId(itemId)) {
                source.sendError(Text.translatable("snbtmodify.error.repairable.already_present", itemId.toString()));
                return 0;
            }
        }
        items.add(entry);
        setItems(stack, items);

        source.sendFeedback(
                () -> Text.translatable("snbtmodify.repairable.add.success",
                        target.getName().getString(),
                        itemId.toString()),
                false
        );
        return 1;
    }

    public static int executeRemove(ServerCommandSource source, Entity target, Identifier itemId) {
        if (!(target instanceof LivingEntity living)) {
            source.sendError(Text.translatable("snbtmodify.error.no_living_entity"));
            return 0;
        }
        ItemStack stack = living.getMainHandStack();
        if (stack.isEmpty()) {
            source.sendError(Text.translatable("snbtmodify.error.empty_hand"));
            return 0;
        }

        if (!stack.contains(DataComponentTypes.REPAIRABLE)) {
            source.sendError(Text.translatable("snbtmodify.error.repairable.not_present"));
            return 0;
        }

        List<RegistryEntry<Item>> items = getItems(stack);
        boolean removed = items.removeIf(e -> e.matchesId(itemId));
        if (!removed) {
            source.sendError(Text.translatable("snbtmodify.error.repairable.not_present_item", itemId.toString()));
            return 0;
        }
        setItems(stack, items);

        source.sendFeedback(
                () -> Text.translatable("snbtmodify.repairable.remove.success",
                        target.getName().getString(),
                        itemId.toString()),
                false
        );
        return 1;
    }

    public static int executeRemoveAll(ServerCommandSource source, Entity target) {
        if (!(target instanceof LivingEntity living)) {
            source.sendError(Text.translatable("snbtmodify.error.no_living_entity"));
            return 0;
        }
        ItemStack stack = living.getMainHandStack();
        if (stack.isEmpty()) {
            source.sendError(Text.translatable("snbtmodify.error.empty_hand"));
            return 0;
        }

        if (!stack.contains(DataComponentTypes.REPAIRABLE)) {
            source.sendError(Text.translatable("snbtmodify.error.repairable.not_present"));
            return 0;
        }

        stack.remove(DataComponentTypes.REPAIRABLE);

        source.sendFeedback(
                () -> Text.translatable("snbtmodify.repairable.remove_all.success",
                        target.getName().getString()),
                false
        );
        return 1;
    }
}