package com.snbt.nbt.cmd.procedure.snbt.item;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.TypedEntityData;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtByte;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtFloat;
import net.minecraft.nbt.NbtInt;
import net.minecraft.nbt.NbtString;
import net.minecraft.registry.Registries;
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

public final class BlockEntityDataProcedure {
    private BlockEntityDataProcedure() {}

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
        return stack;
    }

    private static Registry<BlockEntityType<?>> getRegistry(ServerCommandSource source) {
        return source.getServer().getRegistryManager()
                .getOptional(RegistryKeys.BLOCK_ENTITY_TYPE).orElse(null);
    }

    public static int executeId(ServerCommandSource source, Entity target, Identifier id) {
        ItemStack stack = getItemStack(target, source);
        if (stack == null) return 0;

        Registry<BlockEntityType<?>> registry = getRegistry(source);
        if (registry == null) {
            source.sendError(Text.translatable("snbtmodify.error.registry.block_entity_type"));
            return 0;
        }
        BlockEntityType<?> type = registry.get(id);
        if (type == null) {
            source.sendError(Text.translatable("snbtmodify.error.unknown_block_entity_type", id.toString()));
            return 0;
        }

        TypedEntityData<BlockEntityType<?>> old = stack.get(DataComponentTypes.BLOCK_ENTITY_DATA);
        NbtCompound data = old != null ? old.copyNbtWithoutId() : new NbtCompound();

        stack.set(DataComponentTypes.BLOCK_ENTITY_DATA, TypedEntityData.create(type, data));

        source.sendFeedback(() -> Text.translatable("snbtmodify.block_entity_data.id.success",
                target.getName().getString(), id.toString()), false);
        return 1;
    }

    public static int executeAdd(ServerCommandSource source, Entity target, String key, String value) {
        ItemStack stack = getItemStack(target, source);
        if (stack == null) return 0;

        if ("id".equals(key)) {
            source.sendError(Text.translatable("snbtmodify.error.block_entity_data.use_id_subcommand"));
            return 0;
        }

        TypedEntityData<BlockEntityType<?>> old = stack.get(DataComponentTypes.BLOCK_ENTITY_DATA);
        if (old == null) {
            source.sendError(Text.translatable("snbtmodify.error.block_entity_data.not_present"));
            return 0;
        }

        NbtCompound data = old.copyNbtWithoutId();
        data.put(key, parseValue(value));

        stack.set(DataComponentTypes.BLOCK_ENTITY_DATA, TypedEntityData.create(old.getType(), data));

        source.sendFeedback(() -> Text.translatable("snbtmodify.block_entity_data.add.success",
                target.getName().getString(), key, value), false);
        return 1;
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

    public static List<String> getBlockEntityTypeIds(ServerCommandSource source) {
        Registry<BlockEntityType<?>> registry = getRegistry(source);
        if (registry == null) return List.of();
        List<String> ids = new ArrayList<>();
        for (Identifier id : registry.getIds()) {
            ids.add(id.toString());
        }
        return ids;
    }

    public static List<String> getNbtKeys(ItemStack stack, ServerCommandSource source) {
        Set<String> keys = new LinkedHashSet<>();
        keys.add("id");

        TypedEntityData<BlockEntityType<?>> data = stack.get(DataComponentTypes.BLOCK_ENTITY_DATA);
        if (data == null) return new ArrayList<>(keys);

        keys.addAll(data.copyNbtWithoutId().getKeys());

        keys.addAll(getDefaultKeys(data.getType(), source));

        return new ArrayList<>(keys);
    }

    private static List<String> getDefaultKeys(BlockEntityType<?> type, ServerCommandSource source) {
        try {
            Block block = null;
            for (Block b : Registries.BLOCK) {
                BlockState state = b.getDefaultState();
                if (type.supports(state)) {
                    block = b;
                    break;
                }
            }
            if (block == null) {
                return List.of();
            }

            BlockState state = block.getDefaultState();
            BlockEntity be = type.instantiate(BlockPos.ORIGIN, state);
            if (be == null) return List.of();

            ErrorReporter reporter = new ErrorReporter.Impl();
            NbtWriteView view = NbtWriteView.create(reporter, source.getServer().getRegistryManager());
            be.writeComponentlessData(view);
            NbtCompound nbt = view.getNbt();

            return new ArrayList<>(nbt.getKeys());
        } catch (Throwable t) {
            return List.of();
        }
    }

        public static int executeAddPath(ServerCommandSource source, Entity target,
                                     String key, String path, String value) {
        ItemStack stack = getItemStack(target, source);
        if (stack == null) return 0;

        if ("id".equals(key)) {
            source.sendError(Text.translatable("snbtmodify.error.block_entity_data.use_id_subcommand"));
            return 0;
        }

        TypedEntityData<BlockEntityType<?>> old = stack.get(DataComponentTypes.BLOCK_ENTITY_DATA);
        if (old == null) {
            source.sendError(Text.translatable("snbtmodify.error.block_entity_data.not_present"));
            return 0;
        }

        NbtCompound data = old.copyNbtWithoutId();

        // 取或创建 key 对应的复合
        NbtCompound keyCompound;
        if (data.contains(key) && data.get(key) instanceof NbtCompound c) {
            keyCompound = c;
        } else {
            keyCompound = new NbtCompound();
        }

        // 按 path 逐级创建/深入
        String[] parts = path.split("\\.");
        NbtCompound cur = keyCompound;
        for (int i = 0; i < parts.length - 1; i++) {
            String p = parts[i];
            if (cur.contains(p) && cur.get(p) instanceof NbtCompound c) {
                cur = c;
            } else {
                NbtCompound nc = new NbtCompound();
                cur.put(p, nc);
                cur = nc;
            }
        }
        cur.put(parts[parts.length - 1], parseValue(value));
        data.put(key, keyCompound);

        stack.set(DataComponentTypes.BLOCK_ENTITY_DATA, TypedEntityData.create(old.getType(), data));

        source.sendFeedback(() -> Text.translatable("snbtmodify.block_entity_data.add.success",
                target.getName().getString(), key + "." + path, value), false);
        return 1;
    }
}