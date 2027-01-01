package com.snbt.nbt.cmd.procedure.snbt.item;

import net.minecraft.block.Block;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.BlockPredicatesComponent;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.predicate.BlockPredicate;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.entry.RegistryEntryList;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class CanPlaceOnProcedure {
    private CanPlaceOnProcedure() {}

    private static BlockPredicate createPredicate(ServerCommandSource source, Identifier blockId) {
        Registry<Block> registry = source.getServer().getRegistryManager()
                .getOptional(RegistryKeys.BLOCK).orElse(null);
        if (registry == null) {
            source.sendError(Text.translatable("snbtmodify.error.registry.block"));
            return null;
        }
        RegistryEntry<Block> blockEntry = registry.getEntry(blockId).orElse(null);
        if (blockEntry == null) {
            source.sendError(Text.translatable("snbtmodify.error.unknown_block", blockId.toString()));
            return null;
        }
        RegistryEntryList<Block> entryList = RegistryEntryList.of(List.of(blockEntry));
        return new BlockPredicate(
                Optional.of(entryList),
                Optional.empty(),
                Optional.empty(),
                net.minecraft.predicate.component.ComponentsPredicate.EMPTY
        );
    }

    public static int executeAdd(ServerCommandSource source, Entity target, Identifier blockId) {
        if (!(target instanceof LivingEntity living)) {
            source.sendError(Text.translatable("snbtmodify.error.no_living_entity"));
            return 0;
        }
        ItemStack stack = living.getMainHandStack();
        if (stack.isEmpty()) {
            source.sendError(Text.translatable("snbtmodify.error.empty_hand"));
            return 0;
        }

        BlockPredicate newPredicate = createPredicate(source, blockId);
        if (newPredicate == null) return 0;

        BlockPredicatesComponent oldComponent = stack.get(DataComponentTypes.CAN_PLACE_ON);
        List<BlockPredicate> predicates = new ArrayList<>();
        if (oldComponent != null) {
            try {
                java.lang.reflect.Field field = BlockPredicatesComponent.class.getDeclaredField("predicates");
                field.setAccessible(true);
                List<BlockPredicate> oldList = (List<BlockPredicate>) field.get(oldComponent);
                predicates.addAll(oldList);
            } catch (Exception e) {
                source.sendError(Text.literal("Failed to get existing predicates"));
                return 0;
            }
        }
        for (BlockPredicate p : predicates) {
            if (p.blocks().isPresent() && p.blocks().get().size() == 1 &&
                    p.blocks().get().get(0).matchesKey(newPredicate.blocks().get().get(0).getKey().get())) {
                source.sendError(Text.translatable("snbtmodify.error.block_already_present", blockId.toString()));
                return 0;
            }
        }
        predicates.add(newPredicate);
        BlockPredicatesComponent newComponent = new BlockPredicatesComponent(predicates);
        stack.set(DataComponentTypes.CAN_PLACE_ON, newComponent);

        source.sendFeedback(
                () -> Text.translatable("snbtmodify.can_place_on.add.success",
                        target.getName().getString(),
                        blockId.toString()),
                false
        );
        return 1;
    }

    public static int executeRemove(ServerCommandSource source, Entity target, Identifier blockId) {
        if (!(target instanceof LivingEntity living)) {
            source.sendError(Text.translatable("snbtmodify.error.no_living_entity"));
            return 0;
        }
        ItemStack stack = living.getMainHandStack();
        if (stack.isEmpty()) {
            source.sendError(Text.translatable("snbtmodify.error.empty_hand"));
            return 0;
        }

        BlockPredicatesComponent oldComponent = stack.get(DataComponentTypes.CAN_PLACE_ON);
        if (oldComponent == null) {
            source.sendError(Text.translatable("snbtmodify.error.component_not_present", "can_place_on"));
            return 0;
        }

        List<BlockPredicate> predicates = new ArrayList<>();
        try {
            java.lang.reflect.Field field = BlockPredicatesComponent.class.getDeclaredField("predicates");
            field.setAccessible(true);
            List<BlockPredicate> oldList = (List<BlockPredicate>) field.get(oldComponent);
            predicates.addAll(oldList);
        } catch (Exception e) {
            source.sendError(Text.literal("Failed to get existing predicates"));
            return 0;
        }

        boolean removed = predicates.removeIf(p -> {
            if (p.blocks().isPresent() && p.blocks().get().size() == 1) {
                RegistryEntry<Block> entry = p.blocks().get().get(0);
                return entry.matchesId(blockId);
            }
            return false;
        });

        if (!removed) {
            source.sendError(Text.translatable("snbtmodify.error.block_not_present", blockId.toString()));
            return 0;
        }

        BlockPredicatesComponent newComponent = new BlockPredicatesComponent(predicates);
        stack.set(DataComponentTypes.CAN_PLACE_ON, newComponent);

        source.sendFeedback(
                () -> Text.translatable("snbtmodify.can_place_on.remove.success",
                        target.getName().getString(),
                        blockId.toString()),
                false
        );
        return 1;
    }
}