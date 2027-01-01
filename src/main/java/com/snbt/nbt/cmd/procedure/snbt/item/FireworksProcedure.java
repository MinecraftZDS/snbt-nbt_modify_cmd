package com.snbt.nbt.cmd.procedure.snbt.item;

import com.snbt.nbt.cmd.config.ModConfig;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntList;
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

public final class FireworksProcedure {
    private FireworksProcedure() {}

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
        if (ModConfig.getInstance().restrictFireworkRocket && !stack.isOf(Items.FIREWORK_ROCKET)) {
            source.sendError(Text.translatable("snbtmodify.error.restrict.firework_rocket"));
            return null;
        }
        if (!stack.isOf(Items.FIREWORK_ROCKET) && !stack.isOf(Items.FIREWORK_STAR)) {
            source.sendError(Text.translatable("snbtmodify.error.not_firework"));
            return null;
        }
        return stack;
    }

    private static boolean isStar(ItemStack stack) { return stack.isOf(Items.FIREWORK_STAR); }

    public static List<FireworkExplosionComponent> getExplosions(ItemStack stack) {
        if (isStar(stack)) {
            FireworkExplosionComponent c = stack.get(DataComponentTypes.FIREWORK_EXPLOSION);
            if (c == null) return new ArrayList<>();
            List<FireworkExplosionComponent> list = new ArrayList<>();
            list.add(c);
            return list;
        } else {
            FireworksComponent c = stack.get(DataComponentTypes.FIREWORKS);
            if (c == null) return new ArrayList<>();
            return new ArrayList<>(c.explosions());
        }
    }

    public static void setExplosions(ItemStack stack, List<FireworkExplosionComponent> explosions) {
        if (isStar(stack)) {
            if (explosions.isEmpty()) stack.remove(DataComponentTypes.FIREWORK_EXPLOSION);
            else stack.set(DataComponentTypes.FIREWORK_EXPLOSION, explosions.get(0));
        } else {
            FireworksComponent old = stack.get(DataComponentTypes.FIREWORKS);
            byte flight = (byte) (old != null ? old.flightDuration() : 1);
            stack.set(DataComponentTypes.FIREWORKS, new FireworksComponent(flight, explosions));
        }
    }

    public static int executeFlightDuration(ServerCommandSource source, Entity target, int duration) {
        ItemStack stack = getItemStack(target, source);
        if (stack == null) return 0;
        if (isStar(stack)) {
            source.sendError(Text.translatable("snbtmodify.error.fireworks.no_flight_duration_on_star"));
            return 0;
        }
        if (duration < 0 || duration > 255) {
            source.sendError(Text.translatable("snbtmodify.error.fireworks.flight_duration_out_of_range", duration));
            return 0;
        }
        FireworksComponent old = stack.get(DataComponentTypes.FIREWORKS);
        List<FireworkExplosionComponent> explosions = old != null ? old.explosions() : List.of();
        stack.set(DataComponentTypes.FIREWORKS, new FireworksComponent((byte) duration, explosions));
        source.sendFeedback(() -> Text.translatable("snbtmodify.fireworks.flight_duration.success",
                target.getName().getString(), duration), false);
        return 1;
    }

    public static int executeExplosionsAddComparedTo(ServerCommandSource source, Entity target, boolean left, int index, String args) {
        ItemStack stack = getItemStack(target, source);
        if (stack == null) return 0;

        FireworkExplosionComponent explosion = parseExplosionArgs(source, args);
        if (explosion == null) return 0;

        List<FireworkExplosionComponent> explosions = getExplosions(stack);
        int size = explosions.size();

        if (isStar(stack)) {
            if (index != 0 && index != -1) {
                source.sendError(Text.translatable("snbtmodify.error.fireworks.star_index_must_be_zero", index));
                return 0;
            }
            if (size == 0) explosions.add(explosion);
            else explosions.set(0, explosion);
            setExplosions(stack, explosions);
            source.sendFeedback(() -> Text.translatable("snbtmodify.fireworks.explosions.add.success",
                    target.getName().getString(), 0), false);
            return 1;
        }

        int resolved = index < 0 ? size + index : index;
        if (resolved < 0 || resolved >= size) {
            source.sendError(Text.translatable("snbtmodify.error.fireworks.index_out_of_range", index, size));
            return 0;
        }
        int insertAt = left ? resolved : resolved + 1;
        explosions.add(insertAt, explosion);
        setExplosions(stack, explosions);
        source.sendFeedback(() -> Text.translatable(left
                        ? "snbtmodify.fireworks.explosions.add.left.success"
                        : "snbtmodify.fireworks.explosions.add.right.success",
                target.getName().getString(), index), false);
        return 1;
    }

    public static int executeExplosionsAddFrontmost(ServerCommandSource source, Entity target, String args) {
        ItemStack stack = getItemStack(target, source);
        if (stack == null) return 0;

        FireworkExplosionComponent explosion = parseExplosionArgs(source, args);
        if (explosion == null) return 0;

        List<FireworkExplosionComponent> explosions = getExplosions(stack);
        if (isStar(stack)) {
            if (explosions.isEmpty()) explosions.add(explosion);
            else explosions.set(0, explosion);
            setExplosions(stack, explosions);
        } else {
            explosions.add(0, explosion);
            setExplosions(stack, explosions);
        }
        source.sendFeedback(() -> Text.translatable("snbtmodify.fireworks.explosions.add.frontmost.success",
                target.getName().getString()), false);
        return 1;
    }

    public static int executeExplosionsAddBackmost(ServerCommandSource source, Entity target, String args) {
        ItemStack stack = getItemStack(target, source);
        if (stack == null) return 0;

        FireworkExplosionComponent explosion = parseExplosionArgs(source, args);
        if (explosion == null) return 0;

        List<FireworkExplosionComponent> explosions = getExplosions(stack);
        if (isStar(stack)) {
            if (explosions.isEmpty()) explosions.add(explosion);
            else explosions.set(0, explosion);
            setExplosions(stack, explosions);
        } else {
            explosions.add(explosion);
            setExplosions(stack, explosions);
        }
        source.sendFeedback(() -> Text.translatable("snbtmodify.fireworks.explosions.add.backmost.success",
                target.getName().getString()), false);
        return 1;
    }

    public static int executeExplosionsRemove(ServerCommandSource source, Entity target, int index) {
        ItemStack stack = getItemStack(target, source);
        if (stack == null) return 0;

        List<FireworkExplosionComponent> explosions = getExplosions(stack);
        int size = explosions.size();

        if (isStar(stack)) {
            if (index != 0 && index != -1) {
                source.sendError(Text.translatable("snbtmodify.error.fireworks.star_index_must_be_zero", index));
                return 0;
            }
            if (size == 0) {
                source.sendError(Text.translatable("snbtmodify.error.fireworks.index_out_of_range", index, 0));
                return 0;
            }
            setExplosions(stack, new ArrayList<>());
            source.sendFeedback(() -> Text.translatable("snbtmodify.fireworks.explosions.remove.success",
                    target.getName().getString(), 0), false);
            return 1;
        }

        int resolved = index < 0 ? size + index : index;
        if (resolved < 0 || resolved >= size) {
            source.sendError(Text.translatable("snbtmodify.error.fireworks.index_out_of_range", index, size));
            return 0;
        }
        explosions.remove(resolved);
        setExplosions(stack, explosions);
        source.sendFeedback(() -> Text.translatable("snbtmodify.fireworks.explosions.remove.success",
                target.getName().getString(), index), false);
        return 1;
    }

    public static FireworkExplosionComponent parseExplosionArgs(ServerCommandSource source, String args) {
        List<String> tokens = tokenize(args);
        if (tokens.isEmpty()) {
            source.sendError(Text.translatable("snbtmodify.error.fireworks.empty_explosion"));
            return null;
        }

        IntList colors = new IntArrayList();
        IntList fadeColors = new IntArrayList();
        boolean hasTrail = false;
        boolean hasTwinkle = false;
        FireworkExplosionComponent.Type shape = FireworkExplosionComponent.Type.SMALL_BALL;

        int i = 0;
        while (i < tokens.size()) {
            String key = tokens.get(i);
            switch (key) {
                case "colors", "fade_colors" -> {
                    if (i + 1 >= tokens.size()) {
                        source.sendError(Text.translatable("snbtmodify.error.fireworks.missing_rgb", key));
                        return null;
                    }
                    String hex = tokens.get(i + 1);
                    if (!isHexColor(hex)) {
                        source.sendError(Text.translatable("snbtmodify.error.fireworks.invalid_rgb"));
                        return null;
                    }
                    int color = Integer.parseInt(hex, 16);
                    if ("colors".equals(key)) colors.add(color);
                    else fadeColors.add(color);
                    i += 2;
                }

                case "has_trail", "has_twinkle" -> {
                    if (i + 1 >= tokens.size()) { source.sendError(Text.translatable("snbtmodify.error.fireworks.missing_value", key)); return null; }
                    String v = tokens.get(i + 1);
                    if (!v.equalsIgnoreCase("true") && !v.equalsIgnoreCase("false")) {
                        source.sendError(Text.translatable("snbtmodify.error.fireworks.invalid_boolean", v)); return null;
                    }
                    boolean b = Boolean.parseBoolean(v);
                    if ("has_trail".equals(key)) hasTrail = b; else hasTwinkle = b;
                    i += 2;
                }
                case "shape" -> {
                    if (i + 1 >= tokens.size()) { source.sendError(Text.translatable("snbtmodify.error.fireworks.missing_value", key)); return null; }
                    FireworkExplosionComponent.Type s = parseShape(tokens.get(i + 1));
                    if (s == null) { source.sendError(Text.translatable("snbtmodify.error.fireworks.invalid_shape", tokens.get(i + 1))); return null; }
                    shape = s; i += 2;
                }
                default -> { source.sendError(Text.translatable("snbtmodify.error.fireworks.unknown_key", key)); return null; }
            }
        }
        return new FireworkExplosionComponent(shape, colors, fadeColors, hasTrail, hasTwinkle);
    }

    public static FireworkExplosionComponent.Type parseShape(String name) {
        return switch (name.toLowerCase()) {
            case "small_ball" -> FireworkExplosionComponent.Type.SMALL_BALL;
            case "large_ball" -> FireworkExplosionComponent.Type.LARGE_BALL;
            case "star" -> FireworkExplosionComponent.Type.STAR;
            case "creeper" -> FireworkExplosionComponent.Type.CREEPER;
            case "burst" -> FireworkExplosionComponent.Type.BURST;
            default -> null;
        };
    }

    public static boolean isHexColor(String s) {
        if (s == null || s.length() != 6) return false;
        for (int i = 0; i < 6; i++) {
            char c = Character.toLowerCase(s.charAt(i));
            if ("0123456789abcdef".indexOf(c) < 0) return false;
        }
        return true;
    }

    public static List<String> tokenize(String s) {
        List<String> tokens = new ArrayList<>();
        if (s == null) return tokens;
        StringBuilder sb = new StringBuilder();
        boolean inQuotes = false;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '"') inQuotes = !inQuotes;
            else if (Character.isWhitespace(c) && !inQuotes) {
                if (sb.length() > 0) { tokens.add(sb.toString()); sb.setLength(0); }
            } else sb.append(c);
        }
        if (sb.length() > 0) tokens.add(sb.toString());
        return tokens;
    }

    public static List<String> suggestNext(String prefixWords) {
        List<String> tokens = tokenize(prefixWords.trim());
        if (tokens.isEmpty()) return List.of("colors", "fade_colors", "has_trail", "has_twinkle", "shape");

        int i = 0;
        String lastKey = null;
        while (i < tokens.size()) {
            String key = tokens.get(i);
            lastKey = key;
            int consumed;
            switch (key) {
                case "colors", "fade_colors" -> consumed = 2;      // key + 1 个 hex
                case "has_trail", "has_twinkle", "shape" -> consumed = 2;
                default -> consumed = 1;
            }
            if (i + consumed <= tokens.size()) { i += consumed; lastKey = null; } else break;
        }
        if (lastKey == null) return List.of("colors", "fade_colors", "has_trail", "has_twinkle", "shape");
        return switch (lastKey) {
            case "has_trail", "has_twinkle" -> List.of("true", "false");
            case "shape" -> List.of("small_ball", "large_ball", "star", "creeper", "burst");
            default -> List.of();
        };
    }
}