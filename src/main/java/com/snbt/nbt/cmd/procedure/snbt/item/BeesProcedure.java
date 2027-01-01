package com.snbt.nbt.cmd.procedure.snbt.item;

import com.snbt.nbt.cmd.config.ModConfig;
import net.minecraft.block.entity.BeehiveBlockEntity;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.BeesComponent;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.TypedEntityData;
import net.minecraft.entity.passive.BeeEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtByte;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtFloat;
import net.minecraft.nbt.NbtInt;
import net.minecraft.nbt.NbtString;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.storage.NbtWriteView;
import net.minecraft.text.Text;
import net.minecraft.util.ErrorReporter;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public final class BeesProcedure {
    private BeesProcedure() {}

    private static final Set<String> IGNORED_TAGS = Set.of(
            "Air", "drop_chances", "equipment", "Brain", "CanPickUpLoot",
            "DeathTime", "fall_distance", "FallFlying", "Fire",
            "HurtByTimestamp", "HurtTime", "LeftHanded", "Motion",
            "NoGravity", "OnGround", "PortalCooldown", "Pos", "Rotation",
            "sleeping_pos", "CannotEnterHiveTicks", "TicksSincePollination",
            "CropsGrownSincePollination", "hive_pos", "Passengers", "leash", "UUID"
    );

    private static final String KEY_MIN_TICKS = "min_ticks_in_hive";
    private static final String KEY_TICKS = "ticks_in_hive";

    public static ItemStack getHeldItem(Entity target) {
        if (!(target instanceof LivingEntity living)) return null;
        return living.getMainHandStack();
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
        if (ModConfig.getInstance().restrictBees
                && !stack.isOf(Items.BEEHIVE) && !stack.isOf(Items.BEE_NEST)) {
            source.sendError(Text.translatable("snbtmodify.error.restrict.bees"));
            return null;
        }
        return stack;
    }

    private static List<BeehiveBlockEntity.BeeData> getBees(ItemStack stack) {
        BeesComponent c = stack.get(DataComponentTypes.BEES);
        if (c == null) return new ArrayList<>();
        return new ArrayList<>(c.bees());
    }

    private static void setBees(ItemStack stack, List<BeehiveBlockEntity.BeeData> bees) {
        if (bees.isEmpty()) stack.remove(DataComponentTypes.BEES);
        else stack.set(DataComponentTypes.BEES, new BeesComponent(bees));
    }

    private static int resolveIndex(int index, int size) {
        return index < 0 ? size + index : index;
    }

    public static int executeAddComparedTo(ServerCommandSource source, Entity target, boolean left, int index, String args) {
        ItemStack stack = getItemStack(target, source);
        if (stack == null) return 0;

        BeehiveBlockEntity.BeeData beeData = parseBee(source, args);
        if (beeData == null) return 0;

        List<BeehiveBlockEntity.BeeData> bees = getBees(stack);
        int size = bees.size();
        if (size == 0) {
            source.sendError(Text.translatable("snbtmodify.error.bees.empty_data"));
            return 0;
        }
        int resolved = resolveIndex(index, size);
        if (resolved < 0 || resolved >= size) {
            source.sendError(Text.translatable("snbtmodify.error.bees.index_out_of_range", index, size));
            return 0;
        }
        int insertAt = left ? resolved : resolved + 1;
        bees.add(insertAt, beeData);
        setBees(stack, bees);
        source.sendFeedback(() -> Text.translatable(left
                        ? "snbtmodify.bees.add.left.success"
                        : "snbtmodify.bees.add.right.success",
                target.getName().getString(), index), false);
        return 1;
    }

    public static int executeAddFrontmost(ServerCommandSource source, Entity target, String args) {
        ItemStack stack = getItemStack(target, source);
        if (stack == null) return 0;
        BeehiveBlockEntity.BeeData beeData = parseBee(source, args);
        if (beeData == null) return 0;
        List<BeehiveBlockEntity.BeeData> bees = getBees(stack);
        bees.add(0, beeData);
        setBees(stack, bees);
        source.sendFeedback(() -> Text.translatable("snbtmodify.bees.add.frontmost.success",
                target.getName().getString()), false);
        return 1;
    }

    public static int executeAddBackmost(ServerCommandSource source, Entity target, String args) {
        ItemStack stack = getItemStack(target, source);
        if (stack == null) return 0;
        BeehiveBlockEntity.BeeData beeData = parseBee(source, args);
        if (beeData == null) return 0;
        List<BeehiveBlockEntity.BeeData> bees = getBees(stack);
        bees.add(beeData);
        setBees(stack, bees);
        source.sendFeedback(() -> Text.translatable("snbtmodify.bees.add.backmost.success",
                target.getName().getString()), false);
        return 1;
    }

    public static int executeRemove(ServerCommandSource source, Entity target, int index) {
        ItemStack stack = getItemStack(target, source);
        if (stack == null) return 0;
        List<BeehiveBlockEntity.BeeData> bees = getBees(stack);
        int size = bees.size();
        int resolved = resolveIndex(index, size);
        if (resolved < 0 || resolved >= size) {
            source.sendError(Text.translatable("snbtmodify.error.bees.index_out_of_range", index, size));
            return 0;
        }
        bees.remove(resolved);
        setBees(stack, bees);
        source.sendFeedback(() -> Text.translatable("snbtmodify.bees.remove.success",
                target.getName().getString(), index), false);
        return 1;
    }

    private static BeehiveBlockEntity.BeeData parseBee(ServerCommandSource source, String args) {
        List<String> tokens = tokenize(args);
        if (tokens.isEmpty()) {
            source.sendError(Text.translatable("snbtmodify.error.bees.empty_data"));
            return null;
        }
        NbtCompound nbt = new NbtCompound();
        int ticksInHive = 0, minTicksInHive = 0;
        int i = 0;
        while (i < tokens.size()) {
            String key = tokens.get(i);
            if (KEY_MIN_TICKS.equals(key) || KEY_TICKS.equals(key)) {
                if (i + 1 >= tokens.size()) { source.sendError(Text.translatable("snbtmodify.error.bees.missing_time_value", key)); return null; }
                int time;
                try { time = Integer.parseInt(tokens.get(i + 1)); }
                catch (NumberFormatException e) { source.sendError(Text.translatable("snbtmodify.error.invalid_duration", tokens.get(i + 1))); return null; }
                if (KEY_MIN_TICKS.equals(key)) minTicksInHive = time; else ticksInHive = time;
                i += 2; continue;
            }
            if (i + 1 >= tokens.size()) { source.sendError(Text.translatable("snbtmodify.error.bees.missing_value", key)); return null; }
            String value = tokens.get(i + 1);
            if (!IGNORED_TAGS.contains(key)) nbt.put(key, parseValue(value));
            i += 2;
        }
        TypedEntityData<EntityType<?>> entityData = TypedEntityData.create(EntityType.BEE, nbt);
        return new BeehiveBlockEntity.BeeData(entityData, ticksInHive, minTicksInHive);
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

    private static NbtElement parseValue(String value) {
        try { return NbtInt.of(Integer.parseInt(value)); }
        catch (NumberFormatException e1) {
            try { return NbtFloat.of(Float.parseFloat(value)); }
            catch (NumberFormatException e2) {
                if (value.equalsIgnoreCase("true") || value.equalsIgnoreCase("false"))
                    return NbtByte.of(Boolean.parseBoolean(value) ? (byte) 1 : (byte) 0);
                return NbtString.of(value);
            }
        }
    }

    public static List<String> getBeeNbtKeys(ServerCommandSource source) {
        try {
            BeeEntity bee = new BeeEntity(EntityType.BEE, source.getWorld());
            ErrorReporter reporter = new ErrorReporter.Impl();
            NbtWriteView view = NbtWriteView.create(reporter, source.getServer().getRegistryManager());
            bee.writeData(view);
            NbtCompound nbt = view.getNbt();
            Set<String> keys = new LinkedHashSet<>();
            for (String key : nbt.getKeys()) if (!IGNORED_TAGS.contains(key)) keys.add(key);
            return new ArrayList<>(keys);
        } catch (Throwable t) {
            return List.of();
        }
    }

    public static List<String> suggestKeys(String prefixWords, ServerCommandSource source) {
        List<String> completed = tokenize(prefixWords.trim());
        if (completed.size() % 2 == 1) return List.of();
        Set<String> used = new LinkedHashSet<>();
        for (int i = 0; i < completed.size(); i += 2) used.add(completed.get(i));
        List<String> result = new ArrayList<>();
        for (String key : getBeeNbtKeys(source)) if (!used.contains(key)) result.add(key);
        if (!used.contains(KEY_MIN_TICKS)) result.add(KEY_MIN_TICKS);
        if (!used.contains(KEY_TICKS)) result.add(KEY_TICKS);
        return result;
    }
}