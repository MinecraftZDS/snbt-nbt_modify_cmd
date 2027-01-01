package com.snbt.nbt.cmd.procedure.snbt.item;

import com.snbt.nbt.cmd.config.ModConfig;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.ItemEnchantmentsComponent;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

public final class StoredEnchantmentsProcedure {
    private StoredEnchantmentsProcedure() {}

    private static boolean checkEnchantedBook(ServerCommandSource source, ItemStack stack) {
        if (ModConfig.getInstance().restrictEnchantedBook && !stack.isOf(Items.ENCHANTED_BOOK)) {
            source.sendError(Text.translatable("snbtmodify.error.not_enchanted_book"));
            return false;
        }
        return true;
    }

    private static RegistryEntry<Enchantment> getEnchantment(ServerCommandSource source, Identifier id) {
        Registry<Enchantment> registry = source.getServer().getRegistryManager()
                .getOptional(RegistryKeys.ENCHANTMENT).orElse(null);
        if (registry == null) {
            source.sendError(Text.translatable("snbtmodify.error.registry.failed"));
            return null;
        }
        RegistryEntry<Enchantment> entry = registry.getEntry(id).orElse(null);
        if (entry == null) {
            source.sendError(Text.translatable("snbtmodify.error.unknown_enchantment", id.toString()));
        }
        return entry;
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
        if (!checkEnchantedBook(source, stack)) return null;
        return stack;
    }

    public static int executeAdd(ServerCommandSource source, Entity target, Identifier id, int level) {
        RegistryEntry<Enchantment> enchantment = getEnchantment(source, id);
        if (enchantment == null) return 0;

        ItemStack stack = getItemStack(target, source);
        if (stack == null) return 0;

        ItemEnchantmentsComponent old = stack.getOrDefault(DataComponentTypes.STORED_ENCHANTMENTS, ItemEnchantmentsComponent.DEFAULT);
        int current = old.getLevel(enchantment);
        int newLevel = Math.min(current + level, 255);
        EnchantmentHelper.apply(stack, builder -> builder.add(enchantment, newLevel));

        String name = enchantment.getKey().get().getValue().toString();
        source.sendFeedback(
                () -> Text.translatable("snbtmodify.stored_enchantments.add.success",
                        target.getName().getString(),
                        name,
                        newLevel),
                false
        );
        return 1;
    }

    public static int executeSet(ServerCommandSource source, Entity target, Identifier id, int level) {
        RegistryEntry<Enchantment> enchantment = getEnchantment(source, id);
        if (enchantment == null) return 0;

        ItemStack stack = getItemStack(target, source);
        if (stack == null) return 0;

        EnchantmentHelper.apply(stack, builder -> builder.add(enchantment, Math.min(level, 255)));

        String name = enchantment.getKey().get().getValue().toString();
        source.sendFeedback(
                () -> Text.translatable("snbtmodify.stored_enchantments.set.success",
                        target.getName().getString(),
                        name,
                        level),
                false
        );
        return 1;
    }

    public static int executeRemoveLevel(ServerCommandSource source, Entity target, Identifier id, int level) {
        RegistryEntry<Enchantment> enchantment = getEnchantment(source, id);
        if (enchantment == null) return 0;

        ItemStack stack = getItemStack(target, source);
        if (stack == null) return 0;

        ItemEnchantmentsComponent old = stack.getOrDefault(DataComponentTypes.STORED_ENCHANTMENTS, ItemEnchantmentsComponent.DEFAULT);
        int current = old.getLevel(enchantment);
        int newLevel = Math.max(0, current - level);

        if (newLevel <= 0) {
            EnchantmentHelper.apply(stack, builder -> builder.remove(entry -> entry.matchesKey(enchantment.getKey().get())));
        } else {
            EnchantmentHelper.apply(stack, builder -> builder.add(enchantment, newLevel));
        }

        String name = enchantment.getKey().get().getValue().toString();
        if (newLevel <= 0) {
            source.sendFeedback(
                    () -> Text.translatable("snbtmodify.stored_enchantments.remove.removed",
                            target.getName().getString(),
                            name),
                    false
            );
        } else {
            source.sendFeedback(
                    () -> Text.translatable("snbtmodify.stored_enchantments.remove.success",
                            target.getName().getString(),
                            name,
                            newLevel),
                    false
            );
        }
        return 1;
    }

    public static int executeDelete(ServerCommandSource source, Entity target, Identifier id) {
        RegistryEntry<Enchantment> enchantment = getEnchantment(source, id);
        if (enchantment == null) return 0;

        ItemStack stack = getItemStack(target, source);
        if (stack == null) return 0;

        EnchantmentHelper.apply(stack, builder -> builder.remove(entry -> entry.matchesKey(enchantment.getKey().get())));

        String name = enchantment.getKey().get().getValue().toString();
        source.sendFeedback(
                () -> Text.translatable("snbtmodify.stored_enchantments.delete.success",
                        target.getName().getString(),
                        name),
                false
        );
        return 1;
    }
}