package com.snbt.nbt.cmd.procedure.snbt.item;

import com.snbt.nbt.cmd.config.ModConfig;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.TypedEntityData;
import net.minecraft.item.ItemStack;
import net.minecraft.item.SpawnEggItem;
import net.minecraft.nbt.NbtByte;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtFloat;
import net.minecraft.nbt.NbtInt;
import net.minecraft.nbt.NbtString;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.storage.NbtWriteView;
import net.minecraft.text.Text;
import net.minecraft.util.ErrorReporter;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public final class EntityDataProcedure {
    private EntityDataProcedure() {}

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
        if (ModConfig.getInstance().restrictSpawnEgg
                && !(stack.getItem() instanceof SpawnEggItem)) {
            source.sendError(Text.translatable("snbtmodify.error.restrict.spawn_egg"));
            return null;
        }
        return stack;
    }

    private static Registry<EntityType<?>> getRegistry(ServerCommandSource source) {
        return source.getServer().getRegistryManager()
                .getOptional(RegistryKeys.ENTITY_TYPE).orElse(null);
    }

    public static int executeId(ServerCommandSource source, Entity target, Identifier id) {
        ItemStack stack = getItemStack(target, source);
        if (stack == null) return 0;

        Registry<EntityType<?>> registry = getRegistry(source);
        if (registry == null) {
            source.sendError(Text.translatable("snbtmodify.error.registry.entity_type"));
            return 0;
        }
        EntityType<?> type = registry.get(id);
        if (type == null) {
            source.sendError(Text.translatable("snbtmodify.error.unknown_entity_type", id.toString()));
            return 0;
        }

        TypedEntityData<EntityType<?>> old = stack.get(DataComponentTypes.ENTITY_DATA);
        NbtCompound data = old != null ? old.copyNbtWithoutId() : new NbtCompound();

        stack.set(DataComponentTypes.ENTITY_DATA, TypedEntityData.create(type, data));

        source.sendFeedback(() -> Text.translatable("snbtmodify.entity_data.id.success",
                target.getName().getString(), id.toString()), false);
        return 1;
    }

    public static int executeNbt(ServerCommandSource source, Entity target, String args) {
        ItemStack stack = getItemStack(target, source);
        if (stack == null) return 0;

        TypedEntityData<EntityType<?>> old = stack.get(DataComponentTypes.ENTITY_DATA);
        if (old == null) {
            source.sendError(Text.translatable("snbtmodify.error.entity_data.not_present"));
            return 0;
        }

        List<String> tokens = tokenize(args);
        if (tokens.isEmpty()) {
            source.sendError(Text.translatable("snbtmodify.error.entity_data.empty_data"));
            return 0;
        }

        NbtCompound nbt = old.copyNbtWithoutId();
        int i = 0;
        while (i < tokens.size()) {
            String key = tokens.get(i);
            if ("id".equals(key)) {
                source.sendError(Text.translatable("snbtmodify.error.entity_data.use_id_subcommand"));
                return 0;
            }
            if (i + 1 >= tokens.size()) {
                source.sendError(Text.translatable("snbtmodify.error.entity_data.missing_value", key));
                return 0;
            }
            nbt.put(key, parseValue(tokens.get(i + 1)));
            i += 2;
        }

        stack.set(DataComponentTypes.ENTITY_DATA, TypedEntityData.create(old.getType(), nbt));

        source.sendFeedback(() -> Text.translatable("snbtmodify.entity_data.nbt.success",
                target.getName().getString()), false);
        return 1;
    }

    public static List<String> tokenize(String s) {
        List<String> tokens = new ArrayList<>();
        if (s == null) return tokens;
        StringBuilder sb = new StringBuilder();
        boolean inQuotes = false;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '"') {
                inQuotes = !inQuotes;
            } else if (Character.isWhitespace(c) && !inQuotes) {
                if (sb.length() > 0) {
                    tokens.add(sb.toString());
                    sb.setLength(0);
                }
            } else {
                sb.append(c);
            }
        }
        if (sb.length() > 0) tokens.add(sb.toString());
        return tokens;
    }

    private static NbtElement parseValue(String value) {
        try {
            return NbtInt.of(Integer.parseInt(value));
        } catch (NumberFormatException e1) {
            try {
                return NbtFloat.of(Float.parseFloat(value));
            } catch (NumberFormatException e2) {
                if (value.equalsIgnoreCase("true") || value.equalsIgnoreCase("false")) {
                    return NbtByte.of(Boolean.parseBoolean(value) ? (byte) 1 : (byte) 0);
                }
                return NbtString.of(value);
            }
        }
    }

    public static List<String> getEntityTypeIds(ServerCommandSource source) {
        Registry<EntityType<?>> registry = getRegistry(source);
        if (registry == null) return List.of();
        List<String> ids = new ArrayList<>();
        for (Identifier id : registry.getIds()) {
            ids.add(id.toString());
        }
        return ids;
    }

    public static List<String> getEntityNbtKeys(EntityType<?> type, ServerCommandSource source) {
        try {
            Entity entity = type.create(
                    source.getWorld(),
                    null,
                    BlockPos.ORIGIN,
                    SpawnReason.COMMAND,
                    false,
                    false
            );
            if (entity == null) return List.of();

            ErrorReporter reporter = new ErrorReporter.Impl();
            NbtWriteView view = NbtWriteView.create(reporter, source.getServer().getRegistryManager());
            entity.writeData(view);
            NbtCompound nbt = view.getNbt();

            return new ArrayList<>(nbt.getKeys());
        } catch (Throwable t) {
            return List.of();
        }
    }

    public static List<String> suggestKeys(String prefixWords, ServerCommandSource source, EntityType<?> type) {
        List<String> completed = tokenize(prefixWords.trim());

        if (completed.size() % 2 == 1) {
            return List.of();
        }

        Set<String> used = new LinkedHashSet<>();
        for (int i = 0; i < completed.size(); i += 2) {
            used.add(completed.get(i));
        }

        List<String> result = new ArrayList<>();
        for (String key : getEntityNbtKeys(type, source)) {
            if (!used.contains(key) && !"id".equals(key)) result.add(key);
        }
        return result;
    }
}