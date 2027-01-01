package com.snbt.nbt.cmd.procedure;

import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;
import com.snbt.nbt.cmd.config.ModConfig;
import com.snbt.nbt.cmd.network.SnbtGetPayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import com.mojang.serialization.Codec;
import net.minecraft.component.ComponentType;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.RegistryOps;
import net.minecraft.util.Identifier;

public final class SnbtGetProcedure {
    private SnbtGetProcedure() {}

    public static int execute(ServerCommandSource source, Entity target) {
        if (!(source.getEntity() instanceof ServerPlayerEntity player)) {
            source.sendError(Text.translatable("snbtmodify.error.get.no_client"));
            return 0;
        }
        if (!(target instanceof LivingEntity living)) {
            source.sendError(Text.translatable("snbtmodify.error.no_living_entity"));
            return 0;
        }
        ItemStack stack = living.getMainHandStack();
        if (stack.isEmpty()) {
            source.sendError(Text.translatable("snbtmodify.error.empty_hand"));
            return 0;
        }

        ModConfig config = ModConfig.getInstance();
        boolean snbtMode = "snbt".equalsIgnoreCase(config.getOutputFormat);
        String content;
        try {
            if (snbtMode) {
                content = buildSnbt(stack);
            } else {
                JsonElement json = ItemStack.CODEC
                        .encodeStart(JsonOps.INSTANCE, stack)
                        .result().orElse(null);
                if (json == null) {
                    source.sendError(Text.translatable("snbtmodify.error.get.serialize_failed"));
                    return 0;
                }
                content = json.toString();
            }
        } catch (Exception e) {
            source.sendError(Text.translatable("snbtmodify.error.get.serialize_failed"));
            return 0;
        }

        ServerPlayNetworking.send(player, new SnbtGetPayload(content, snbtMode));
        return 1;
    }

    // ==================== SNBT 构建 ====================

    private static String buildSnbt(ItemStack stack) {
        NbtElement full = ItemStack.CODEC
                .encodeStart(NbtOps.INSTANCE, stack)
                .result().orElse(null);
        if (!(full instanceof NbtCompound root)) {
            return "[]";
        }
        NbtElement componentsElem = root.get("components");
        if (!(componentsElem instanceof NbtCompound components) || components.getKeys().isEmpty()) {
            return "[]";
        }
        return formatComponents(components);
    }

    /** 顶层：[minecraft:key=value, ...] */
    private static String formatComponents(NbtCompound components) {
        StringBuilder sb = new StringBuilder("[");
        boolean first = true;
        for (String key : components.getKeys()) {
            if (!first) sb.append(", ");
            first = false;
            sb.append(key).append('=').append(formatNbt(components.get(key)));
        }
        sb.append(']');
        return sb.toString();
    }

        // ==================== 指定单个组件 ====================

    public static int executeComponent(ServerCommandSource source, Entity target, Identifier componentId) {
        if (!(source.getEntity() instanceof ServerPlayerEntity player)) {
            source.sendError(Text.translatable("snbtmodify.error.get.no_client"));
            return 0;
        }
        if (!(target instanceof LivingEntity living)) {
            source.sendError(Text.translatable("snbtmodify.error.no_living_entity"));
            return 0;
        }
        ItemStack stack = living.getMainHandStack();
        if (stack.isEmpty()) {
            source.sendError(Text.translatable("snbtmodify.error.empty_hand"));
            return 0;
        }

        var registry = source.getServer().getRegistryManager()
                .getOptional(RegistryKeys.DATA_COMPONENT_TYPE).orElse(null);
        if (registry == null) {
            source.sendError(Text.translatable("snbtmodify.error.registry.component"));
            return 0;
        }
        ComponentType<?> type = registry.get(componentId);
        if (type == null) {
            source.sendError(Text.translatable("snbtmodify.error.unknown_component", componentId.toString()));
            return 0;
        }
        if (!stack.contains(type)) {
            source.sendError(Text.translatable("snbtmodify.error.component_not_present", componentId.toString()));
            return 0;
        }

        ModConfig config = ModConfig.getInstance();
        boolean snbtMode = "snbt".equalsIgnoreCase(config.getOutputFormat);
        String content;
        try {
            if (snbtMode) {
                var ops = RegistryOps.of(NbtOps.INSTANCE, source.getServer().getRegistryManager());
                NbtElement nbt = encodeComponentSnbt(type, stack, ops);
                if (nbt == null) {
                    source.sendError(Text.translatable("snbtmodify.error.get.serialize_failed"));
                    return 0;
                }
                content = componentId + "=" + nbt;
            } else {
                var ops = RegistryOps.of(JsonOps.INSTANCE, source.getServer().getRegistryManager());
                JsonElement json = encodeComponentJson(type, stack, ops);
                if (json == null) {
                    source.sendError(Text.translatable("snbtmodify.error.get.serialize_failed"));
                    return 0;
                }
                content = "\"" + componentId + "\":" + json;
            }
        } catch (Exception e) {
            source.sendError(Text.translatable("snbtmodify.error.get.serialize_failed"));
            return 0;
        }

        ServerPlayNetworking.send(player, new SnbtGetPayload(content, snbtMode));
        return 1;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static NbtElement encodeComponentSnbt(ComponentType<?> type, ItemStack stack,
                                                  RegistryOps<NbtElement> ops) {
        try {
            Object value = stack.get(type);
            if (value == null) return null;
            Codec codec = type.getCodec();
            return (NbtElement) codec.encodeStart(ops, value).result().orElse(null);
        } catch (Exception e) {
            return null;
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static JsonElement encodeComponentJson(ComponentType<?> type, ItemStack stack,
                                                   RegistryOps<JsonElement> ops) {
        try {
            Object value = stack.get(type);
            if (value == null) return null;
            Codec codec = type.getCodec();
            return (JsonElement) codec.encodeStart(ops, value).result().orElse(null);
        } catch (Exception e) {
            return null;
        }
    }

    /** 递归：Compound 用 {k:v, ...}，List 用 [v, ...]，标量用原 toString */
    private static String formatNbt(NbtElement element) {
        if (element instanceof NbtCompound compound) {
            StringBuilder sb = new StringBuilder("{");
            boolean first = true;
            for (String key : compound.getKeys()) {
                if (!first) sb.append(", ");
                first = false;
                sb.append(key).append(':').append(formatNbt(compound.get(key)));
            }
            sb.append('}');
            return sb.toString();
        }
        if (element instanceof NbtList list) {
            StringBuilder sb = new StringBuilder("[");
            for (int i = 0; i < list.size(); i++) {
                if (i > 0) sb.append(", ");
                sb.append(formatNbt(list.get(i)));
            }
            sb.append(']');
            return sb.toString();
        }
        return element.toString();
    }
}