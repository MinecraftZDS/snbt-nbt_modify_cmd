package com.snbt.nbt.cmd.procedure.snbt.item;

import com.snbt.nbt.cmd.config.ModConfig;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.ChargedProjectilesComponent;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;

public final class ChargedProjectilesProcedure {
    private ChargedProjectilesProcedure() {}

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
        if (ModConfig.getInstance().restrictChargedProjectiles && !stack.isOf(Items.CROSSBOW)) {
            source.sendError(Text.translatable("snbtmodify.error.restrict.charged_projectiles"));
            return null;
        }
        return stack;
    }

    private static List<ItemStack> getProjectiles(ItemStack stack) {
        ChargedProjectilesComponent c = stack.get(DataComponentTypes.CHARGED_PROJECTILES);
        if (c == null) return new ArrayList<>();
        List<ItemStack> list = new ArrayList<>();
        c.getProjectiles().forEach(list::add);
        return list;
    }

    private static void setProjectiles(ItemStack stack, List<ItemStack> projectiles) {
        if (projectiles.isEmpty()) {
            stack.remove(DataComponentTypes.CHARGED_PROJECTILES);
        } else {
            stack.set(DataComponentTypes.CHARGED_PROJECTILES,
                    ChargedProjectilesComponent.of(projectiles));
        }
    }

    private static int resolveIndex(int index, int size) {
        return index < 0 ? size + index : index;
    }

    public static int executeAddComparedTo(ServerCommandSource source, Entity target, boolean left, int index, ItemStack item, int count) {
        ItemStack stack = getItemStack(target, source);
        if (stack == null) return 0;

        List<ItemStack> projectiles = getProjectiles(stack);
        int size = projectiles.size();
        if (size == 0) {
            source.sendError(Text.translatable("snbtmodify.error.charged_projectiles.empty"));
            return 0;
        }
        int resolved = resolveIndex(index, size);
        if (resolved < 0 || resolved >= size) {
            source.sendError(Text.translatable("snbtmodify.error.charged_projectiles.index_out_of_range", index, size));
            return 0;
        }
        int insertAt = left ? resolved : resolved + 1;
        ItemStack toAdd = item.copy();
        toAdd.setCount(count);
        projectiles.add(insertAt, toAdd);
        setProjectiles(stack, projectiles);
        source.sendFeedback(() -> Text.translatable(left
                        ? "snbtmodify.charged_projectiles.add.left.success"
                        : "snbtmodify.charged_projectiles.add.right.success",
                target.getName().getString(), index), false);
        return 1;
    }

    public static int executeAddFrontmost(ServerCommandSource source, Entity target, ItemStack item, int count) {
        ItemStack stack = getItemStack(target, source);
        if (stack == null) return 0;
        List<ItemStack> projectiles = getProjectiles(stack);
        ItemStack toAdd = item.copy();
        toAdd.setCount(count);
        projectiles.add(0, toAdd);
        setProjectiles(stack, projectiles);
        source.sendFeedback(() -> Text.translatable("snbtmodify.charged_projectiles.add.frontmost.success",
                target.getName().getString()), false);
        return 1;
    }

    public static int executeAddBackmost(ServerCommandSource source, Entity target, ItemStack item, int count) {
        ItemStack stack = getItemStack(target, source);
        if (stack == null) return 0;
        List<ItemStack> projectiles = getProjectiles(stack);
        ItemStack toAdd = item.copy();
        toAdd.setCount(count);
        projectiles.add(toAdd);
        setProjectiles(stack, projectiles);
        source.sendFeedback(() -> Text.translatable("snbtmodify.charged_projectiles.add.backmost.success",
                target.getName().getString()), false);
        return 1;
    }

    public static int executeRemove(ServerCommandSource source, Entity target, int index) {
        ItemStack stack = getItemStack(target, source);
        if (stack == null) return 0;
        List<ItemStack> projectiles = getProjectiles(stack);
        int size = projectiles.size();
        int resolved = resolveIndex(index, size);
        if (resolved < 0 || resolved >= size) {
            source.sendError(Text.translatable("snbtmodify.error.charged_projectiles.index_out_of_range", index, size));
            return 0;
        }
        projectiles.remove(resolved);
        setProjectiles(stack, projectiles);
        source.sendFeedback(() -> Text.translatable("snbtmodify.charged_projectiles.remove.success",
                target.getName().getString(), index), false);
        return 1;
    }
}