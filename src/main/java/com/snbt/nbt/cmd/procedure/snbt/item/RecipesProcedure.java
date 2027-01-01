package com.snbt.nbt.cmd.procedure.snbt.item;

import com.snbt.nbt.cmd.config.ModConfig;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.recipe.Recipe;
import net.minecraft.recipe.RecipeEntry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public final class RecipesProcedure {
    private RecipesProcedure() {}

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
        if (ModConfig.getInstance().restrictKnowledgeBook && !stack.isOf(Items.KNOWLEDGE_BOOK)) {
            source.sendError(Text.translatable("snbtmodify.error.not_knowledge_book"));
            return null;
        }
        return stack;
    }

    @SuppressWarnings("unchecked")
    private static List<RegistryKey<Recipe<?>>> getRecipes(ItemStack stack) {
        List<RegistryKey<Recipe<?>>> recipes = (List<RegistryKey<Recipe<?>>>) (Object) stack.get(DataComponentTypes.RECIPES);
        if (recipes == null) return new ArrayList<>();
        return new ArrayList<>(recipes);
    }

    @SuppressWarnings("unchecked")
    private static void setRecipes(ItemStack stack, List<RegistryKey<Recipe<?>>> recipes) {
        if (recipes.isEmpty()) {
            stack.remove(DataComponentTypes.RECIPES);
        } else {
            stack.set(DataComponentTypes.RECIPES, (List<RegistryKey<Recipe<?>>>) (Object) recipes);
        }
    }

    public static int executeAdd(ServerCommandSource source, Entity target, Identifier recipeId) {
        ItemStack stack = getItemStack(target, source);
        if (stack == null) return 0;

        RegistryKey<Recipe<?>> key = RegistryKey.of(RegistryKeys.RECIPE, recipeId);
        List<RegistryKey<Recipe<?>>> recipes = getRecipes(stack);

        for (RegistryKey<Recipe<?>> existing : recipes) {
            if (existing.getValue().equals(recipeId)) {
                source.sendError(Text.translatable("snbtmodify.error.recipes.already_present", recipeId.toString()));
                return 0;
            }
        }
        recipes.add(key);
        setRecipes(stack, recipes);

        source.sendFeedback(() -> Text.translatable("snbtmodify.recipes.add.success",
                target.getName().getString(), recipeId.toString()), false);
        return 1;
    }

    public static int executeRemove(ServerCommandSource source, Entity target, Identifier recipeId) {
        ItemStack stack = getItemStack(target, source);
        if (stack == null) return 0;

        List<RegistryKey<Recipe<?>>> recipes = getRecipes(stack);
        boolean removed = recipes.removeIf(k -> k.getValue().equals(recipeId));
        if (!removed) {
            source.sendError(Text.translatable("snbtmodify.error.recipes.not_found", recipeId.toString()));
            return 0;
        }
        setRecipes(stack, recipes);

        source.sendFeedback(() -> Text.translatable("snbtmodify.recipes.remove.success",
                target.getName().getString(), recipeId.toString()), false);
        return 1;
    }

    public static int executeRemoveAll(ServerCommandSource source, Entity target) {
        ItemStack stack = getItemStack(target, source);
        if (stack == null) return 0;

        if (!stack.contains(DataComponentTypes.RECIPES)) {
            source.sendError(Text.translatable("snbtmodify.error.recipes.not_present"));
            return 0;
        }
        stack.remove(DataComponentTypes.RECIPES);

        source.sendFeedback(() -> Text.translatable("snbtmodify.recipes.remove_all.success",
                target.getName().getString()), false);
        return 1;
    }

    public static List<String> getRecipeIds(ServerCommandSource source) {
        Set<String> ids = new LinkedHashSet<>();
        try {
            for (RecipeEntry<?> entry : source.getServer().getRecipeManager().values()) {
                ids.add(entry.id().getValue().toString());
            }
        } catch (Throwable ignored) {}
        return new ArrayList<>(ids);
    }
}