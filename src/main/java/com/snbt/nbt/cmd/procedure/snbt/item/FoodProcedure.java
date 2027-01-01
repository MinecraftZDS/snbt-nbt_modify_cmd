package com.snbt.nbt.cmd.procedure.snbt.item;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.FoodComponent;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;

public final class FoodProcedure {
    private FoodProcedure() {}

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

    // 默认食物组件（类似普通食物：4 营养、2.4 饱和度）
    private static FoodComponent createDefault() {
        return new FoodComponent(4, 2.4f, false);
    }

    private static FoodComponent getOrCreate(ItemStack stack) {
        FoodComponent component = stack.get(DataComponentTypes.FOOD);
        return component != null ? component : createDefault();
    }

    private static void set(ItemStack stack, FoodComponent component) {
        stack.set(DataComponentTypes.FOOD, component);
    }

    // ----- can_always_eat <logic> -----
    public static int executeCanAlwaysEat(ServerCommandSource source, Entity target, boolean value) {
        ItemStack stack = getItemStack(target, source);
        if (stack == null) return 0;
        FoodComponent old = getOrCreate(stack);
        set(stack, new FoodComponent(old.nutrition(), old.saturation(), value));
        source.sendFeedback(() -> Text.translatable("snbtmodify.food.can_always_eat.success",
                target.getName().getString(), value), false);
        return 1;
    }

    // ----- nutrition <int> -----
    public static int executeNutrition(ServerCommandSource source, Entity target, int nutrition) {
        ItemStack stack = getItemStack(target, source);
        if (stack == null) return 0;
        if (nutrition < 0) {
            source.sendError(Text.translatable("snbtmodify.error.negative_value", nutrition));
            return 0;
        }
        FoodComponent old = getOrCreate(stack);
        set(stack, new FoodComponent(nutrition, old.saturation(), old.canAlwaysEat()));
        source.sendFeedback(() -> Text.translatable("snbtmodify.food.nutrition.success",
                target.getName().getString(), nutrition), false);
        return 1;
    }

    // ----- saturation <float> -----
    public static int executeSaturation(ServerCommandSource source, Entity target, float saturation) {
        ItemStack stack = getItemStack(target, source);
        if (stack == null) return 0;
        if (saturation < 0.0f) {
            source.sendError(Text.translatable("snbtmodify.error.negative_value", saturation));
            return 0;
        }
        FoodComponent old = getOrCreate(stack);
        set(stack, new FoodComponent(old.nutrition(), saturation, old.canAlwaysEat()));
        source.sendFeedback(() -> Text.translatable("snbtmodify.food.saturation.success",
                target.getName().getString(), saturation), false);
        return 1;
    }
}