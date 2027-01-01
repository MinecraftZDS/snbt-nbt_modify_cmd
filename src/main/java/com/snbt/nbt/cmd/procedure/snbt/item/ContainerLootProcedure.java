package com.snbt.nbt.cmd.procedure.snbt.item;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.ContainerLootComponent;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.loot.LootTable;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

public final class ContainerLootProcedure {
    private ContainerLootProcedure() {}

    public static int executeSeed(ServerCommandSource source, Entity target, int seed) {
        if (!(target instanceof LivingEntity living)) {
            source.sendError(Text.translatable("snbtmodify.error.no_living_entity"));
            return 0;
        }

        ItemStack stack = living.getMainHandStack();
        if (stack.isEmpty()) {
            source.sendError(Text.translatable("snbtmodify.error.empty_hand"));
            return 0;
        }

        ContainerLootComponent old = stack.get(DataComponentTypes.CONTAINER_LOOT);
        if (old == null) {
            source.sendError(Text.translatable("snbtmodify.error.container_loot.not_present"));
            return 0;
        }

        ContainerLootComponent newComponent = new ContainerLootComponent(old.lootTable(), seed);
        stack.set(DataComponentTypes.CONTAINER_LOOT, newComponent);

        source.sendFeedback(
                () -> Text.translatable("snbtmodify.container_loot.seed.success",
                        target.getName().getString(),
                        seed),
                false
        );
        return 1;
    }

    public static int executeLootTable(ServerCommandSource source, Entity target, Identifier lootTableId) {
        if (!(target instanceof LivingEntity living)) {
            source.sendError(Text.translatable("snbtmodify.error.no_living_entity"));
            return 0;
        }

        ItemStack stack = living.getMainHandStack();
        if (stack.isEmpty()) {
            source.sendError(Text.translatable("snbtmodify.error.empty_hand"));
            return 0;
        }

        RegistryKey<LootTable> key = RegistryKey.of(RegistryKeys.LOOT_TABLE, lootTableId);

        ContainerLootComponent old = stack.get(DataComponentTypes.CONTAINER_LOOT);
        long seed = old != null ? old.seed() : 0L;

        ContainerLootComponent newComponent = new ContainerLootComponent(key, seed);
        stack.set(DataComponentTypes.CONTAINER_LOOT, newComponent);

        source.sendFeedback(
                () -> Text.translatable("snbtmodify.container_loot.loot_table.success",
                        target.getName().getString(),
                        lootTableId.toString()),
                false
        );
        return 1;
    }
}