package com.snbt.nbt.cmd.procedure.snbt.item;

import com.snbt.nbt.cmd.config.ModConfig;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtByte;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtFloat;
import net.minecraft.nbt.NbtInt;
import net.minecraft.nbt.NbtLong;
import net.minecraft.nbt.NbtString;
import net.minecraft.registry.Registries;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public final class BucketEntityDataProcedure {
    private BucketEntityDataProcedure() {}

    private static final List<String> COMMON_TAGS = List.of(
            "Glowing", "Health", "Invulnerable", "NoAI", "NoGravity", "Silent"
    );
    private static final List<String> TADPOLE_TAGS = List.of("Age", "AgeLocked");
    private static final List<String> AXOLOTL_TAGS = List.of("Age", "AgeLocked", "HuntingCooldown");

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
        if (ModConfig.getInstance().restrictBucketEntityData && !isEntityBucket(stack)) {
            source.sendError(Text.translatable("snbtmodify.error.restrict.bucket_entity_data"));
            return null;
        }
        return stack;
    }

    private static boolean isEntityBucket(ItemStack stack) {
        return stack.isOf(Items.COD_BUCKET)
                || stack.isOf(Items.SALMON_BUCKET)
                || stack.isOf(Items.PUFFERFISH_BUCKET)
                || stack.isOf(Items.TROPICAL_FISH_BUCKET)
                || stack.isOf(Items.AXOLOTL_BUCKET)
                || stack.isOf(Items.TADPOLE_BUCKET);
    }

    private static NbtCompound getNbt(ItemStack stack) {
        NbtComponent component = stack.get(DataComponentTypes.BUCKET_ENTITY_DATA);
        if (component == null) return new NbtCompound();
        return component.copyNbt();
    }

    private static void setNbt(ItemStack stack, NbtCompound nbt) {
        if (nbt.isEmpty()) {
            stack.remove(DataComponentTypes.BUCKET_ENTITY_DATA);
        } else {
            stack.set(DataComponentTypes.BUCKET_ENTITY_DATA, NbtComponent.of(nbt));
        }
    }

    public static int executeSet(ServerCommandSource source, Entity target, String key, String value) {
        ItemStack stack = getItemStack(target, source);
        if (stack == null) return 0;

        if (ModConfig.getInstance().restrictBucketEntityData) {
            if (!getApplicableTags(stack).contains(key)) {
                source.sendError(Text.translatable("snbtmodify.error.bucket_entity_data.not_applicable", key));
                return 0;
            }
        }

        NbtCompound nbt = getNbt(stack);
        nbt.put(key, parseValue(value));
        setNbt(stack, nbt);

        source.sendFeedback(() -> Text.translatable("snbtmodify.bucket_entity_data.set.success",
                target.getName().getString(), key, value), false);
        return 1;
    }

    public static int executeRemove(ServerCommandSource source, Entity target, String key) {
        ItemStack stack = getItemStack(target, source);
        if (stack == null) return 0;

        NbtCompound nbt = getNbt(stack);
        if (!nbt.contains(key)) {
            source.sendError(Text.translatable("snbtmodify.error.bucket_entity_data.not_found", key));
            return 0;
        }
        nbt.remove(key);
        setNbt(stack, nbt);

        source.sendFeedback(() -> Text.translatable("snbtmodify.bucket_entity_data.remove.success",
                target.getName().getString(), key), false);
        return 1;
    }

    private static NbtElement parseValue(String value) {
        try { return NbtInt.of(Integer.parseInt(value)); }
        catch (NumberFormatException e1) {
            try { return NbtLong.of(Long.parseLong(value)); }
            catch (NumberFormatException e2) {
                try { return NbtFloat.of(Float.parseFloat(value)); }
                catch (NumberFormatException e3) {
                    if (value.equalsIgnoreCase("true") || value.equalsIgnoreCase("false"))
                        return NbtByte.of(Boolean.parseBoolean(value) ? (byte) 1 : (byte) 0);
                    return NbtString.of(value);
                }
            }
        }
    }

    public static List<String> getApplicableTags(ItemStack stack) {
        if (!ModConfig.getInstance().restrictBucketEntityData) {
            Set<String> all = new LinkedHashSet<>();
            all.addAll(COMMON_TAGS);
            all.addAll(TADPOLE_TAGS);
            all.addAll(AXOLOTL_TAGS);
            return new ArrayList<>(all);
        }

        Set<String> tags = new LinkedHashSet<>(COMMON_TAGS);
        String entityId = inferEntityId(stack);
        if ("minecraft:tadpole".equals(entityId)) {
            tags.addAll(TADPOLE_TAGS);
        } else if ("minecraft:axolotl".equals(entityId)) {
            tags.addAll(AXOLOTL_TAGS);
        }
        return new ArrayList<>(tags);
    }

    private static String inferEntityId(ItemStack stack) {
        try {
            var id = Registries.ITEM.getId(stack.getItem());
            String path = id.getPath();
            if (path.endsWith("_bucket")) {
                return id.getNamespace() + ":" + path.substring(0, path.length() - "_bucket".length());
            }
        } catch (Throwable ignored) {}
        return null;
    }
}