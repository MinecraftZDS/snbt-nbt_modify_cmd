package com.snbt.nbt.cmd.procedure.snbt.item;

import com.snbt.nbt.cmd.config.ModConfig;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.FireworkExplosionComponent;
import net.minecraft.component.type.FireworksComponent;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;

public final class FireworkExplosionProcedure {
    private FireworkExplosionProcedure() {}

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
        if (ModConfig.getInstance().restrictFireworkStar && !stack.isOf(Items.FIREWORK_STAR)) {
            source.sendError(Text.translatable("snbtmodify.error.restrict.firework_star"));
            return null;
        }
        if (!stack.isOf(Items.FIREWORK_ROCKET) && !stack.isOf(Items.FIREWORK_STAR)) {
            source.sendError(Text.translatable("snbtmodify.error.not_firework"));
            return null;
        }
        return stack;
    }

    private static boolean isStar(ItemStack stack) {
        return stack.isOf(Items.FIREWORK_STAR);
    }

    private static FireworkExplosionComponent getFirstExplosion(ItemStack stack) {
        if (isStar(stack)) {
            return stack.get(DataComponentTypes.FIREWORK_EXPLOSION);
        } else {
            FireworksComponent c = stack.get(DataComponentTypes.FIREWORKS);
            if (c == null || c.explosions().isEmpty()) return null;
            return c.explosions().get(0);
        }
    }

    private static void setFirstExplosion(ItemStack stack, FireworkExplosionComponent explosion) {
        if (isStar(stack)) {
            stack.set(DataComponentTypes.FIREWORK_EXPLOSION, explosion);
        } else {
            FireworksComponent old = stack.get(DataComponentTypes.FIREWORKS);
            byte flight = (byte) (old != null ? old.flightDuration() : 1);
            List<FireworkExplosionComponent> explosions = new ArrayList<>();
            explosions.add(explosion);
            if (old != null) {
                List<FireworkExplosionComponent> existing = old.explosions();
                for (int i = 1; i < existing.size(); i++) {
                    explosions.add(existing.get(i));
                }
            }
            stack.set(DataComponentTypes.FIREWORKS, new FireworksComponent(flight, explosions));
        }
    }

    private static void removeFirstExplosion(ItemStack stack) {
        if (isStar(stack)) {
            stack.remove(DataComponentTypes.FIREWORK_EXPLOSION);
        } else {
            FireworksComponent old = stack.get(DataComponentTypes.FIREWORKS);
            if (old == null) return;
            List<FireworkExplosionComponent> explosions = new ArrayList<>(old.explosions());
            if (!explosions.isEmpty()) explosions.remove(0);
            stack.set(DataComponentTypes.FIREWORKS, new FireworksComponent(old.flightDuration(), explosions));
        }
    }

    public static int executeAdd(ServerCommandSource source, Entity target, String args) {
        ItemStack stack = getItemStack(target, source);
        if (stack == null) return 0;

        FireworkExplosionComponent explosion = FireworksProcedure.parseExplosionArgs(source, args);
        if (explosion == null) return 0;

        setFirstExplosion(stack, explosion);
        source.sendFeedback(() -> Text.translatable("snbtmodify.firework_explosion.set.success",
                target.getName().getString()), false);
        return 1;
    }

    public static int executeRemove(ServerCommandSource source, Entity target) {
        ItemStack stack = getItemStack(target, source);
        if (stack == null) return 0;

        if (getFirstExplosion(stack) == null) {
            source.sendError(Text.translatable("snbtmodify.error.firework_explosion.not_present"));
            return 0;
        }

        removeFirstExplosion(stack);
        source.sendFeedback(() -> Text.translatable("snbtmodify.firework_explosion.remove.success",
                target.getName().getString()), false);
        return 1;
    }
}