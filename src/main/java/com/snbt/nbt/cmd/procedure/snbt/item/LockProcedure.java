package com.snbt.nbt.cmd.procedure.snbt.item;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.inventory.ContainerLock;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.predicate.NumberRange;
import net.minecraft.predicate.component.ComponentsPredicate;
import net.minecraft.predicate.item.ItemPredicate;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.entry.RegistryEntryList;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public final class LockProcedure {
    private LockProcedure() {}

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
        return stack;
    }

    private static ContainerLock getOrCreate(ItemStack stack) {
        ContainerLock old = stack.get(DataComponentTypes.LOCK);
        return old != null ? old : ContainerLock.EMPTY;
    }

    // ----- count <min> <max> -----
    public static int executeCount(ServerCommandSource source, Entity target, int min, int max) {
        ItemStack stack = getItemStack(target, source);
        if (stack == null) return 0;
        if (min < 0 || max < min) {
            source.sendError(Text.translatable("snbtmodify.error.lock.invalid_count_range", min, max));
            return 0;
        }

        ContainerLock old = getOrCreate(stack);
        ItemPredicate oldPred = old.predicate();
        ItemPredicate newPred = new ItemPredicate(
                oldPred.items(),
                NumberRange.IntRange.between(min, max),
                oldPred.components()
        );
        stack.set(DataComponentTypes.LOCK, new ContainerLock(newPred));

        source.sendFeedback(() -> Text.translatable("snbtmodify.lock.count.success",
                target.getName().getString(), min, max), false);
        return 1;
    }

    // ----- items add <item> -----
    public static int executeItemsAdd(ServerCommandSource source, Entity target, Identifier itemId) {
        ItemStack stack = getItemStack(target, source);
        if (stack == null) return 0;

        Registry<Item> registry = source.getServer().getRegistryManager()
                .getOptional(RegistryKeys.ITEM).orElse(null);
        if (registry == null) {
            source.sendError(Text.translatable("snbtmodify.error.registry.item"));
            return 0;
        }
        RegistryEntry<Item> entry = registry.getEntry(itemId).orElse(null);
        if (entry == null) {
            source.sendError(Text.translatable("snbtmodify.error.unknown_item", itemId.toString()));
            return 0;
        }

        ContainerLock old = getOrCreate(stack);
        ItemPredicate oldPred = old.predicate();

        List<RegistryEntry<Item>> list = new ArrayList<>();
        oldPred.items().ifPresent(entryList -> entryList.stream().forEach(list::add));
        for (RegistryEntry<Item> e : list) {
            if (e.matchesId(itemId)) {
                source.sendError(Text.translatable("snbtmodify.error.lock.item_already_present", itemId.toString()));
                return 0;
            }
        }
        list.add(entry);

        ItemPredicate newPred = new ItemPredicate(
                Optional.of(RegistryEntryList.of(list)),
                oldPred.count(),
                oldPred.components()
        );
        stack.set(DataComponentTypes.LOCK, new ContainerLock(newPred));

        source.sendFeedback(() -> Text.translatable("snbtmodify.lock.items.add.success",
                target.getName().getString(), itemId.toString()), false);
        return 1;
    }

    // ----- items remove <item> -----
    public static int executeItemsRemove(ServerCommandSource source, Entity target, Identifier itemId) {
        ItemStack stack = getItemStack(target, source);
        if (stack == null) return 0;

        ContainerLock old = stack.get(DataComponentTypes.LOCK);
        if (old == null || old.predicate().items().isEmpty()) {
            source.sendError(Text.translatable("snbtmodify.error.lock.not_present"));
            return 0;
        }

        ItemPredicate oldPred = old.predicate();
        List<RegistryEntry<Item>> list = new ArrayList<>();
        oldPred.items().get().stream().forEach(list::add);

        boolean removed = list.removeIf(e -> e.matchesId(itemId));
        if (!removed) {
            source.sendError(Text.translatable("snbtmodify.error.lock.item_not_found", itemId.toString()));
            return 0;
        }

        ItemPredicate newPred = new ItemPredicate(
                list.isEmpty() ? Optional.empty() : Optional.of(RegistryEntryList.of(list)),
                oldPred.count(),
                oldPred.components()
        );
        stack.set(DataComponentTypes.LOCK, new ContainerLock(newPred));

        source.sendFeedback(() -> Text.translatable("snbtmodify.lock.items.remove.success",
                target.getName().getString(), itemId.toString()), false);
        return 1;
    }

    // ----- components <components> -----
    public static int executeComponents(ServerCommandSource source, Entity target, String componentsStr) {
        source.sendError(Text.translatable("snbtmodify.error.lock.components_not_implemented"));
        return 0;
    }

    // ================= 补全 =================

    public static List<String> getItemIds(ServerCommandSource source) {
        Registry<Item> registry = source.getServer().getRegistryManager()
                .getOptional(RegistryKeys.ITEM).orElse(null);
        if (registry == null) return List.of();
        Set<String> ids = new LinkedHashSet<>();
        for (Identifier id : registry.getIds()) {
            ids.add(id.toString());
        }
        return new ArrayList<>(ids);
    }
}