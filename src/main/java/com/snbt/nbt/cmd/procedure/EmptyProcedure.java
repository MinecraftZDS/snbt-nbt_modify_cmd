package com.snbt.nbt.cmd.procedure;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import net.minecraft.component.ComponentType;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtByte;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtDouble;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtFloat;
import net.minecraft.nbt.NbtInt;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtLong;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.NbtString;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.RegistryOps;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

public final class EmptyProcedure {
    private EmptyProcedure() {}

    /** overwrite 模式：无条件设为空值 */
    public static int executeOverwrite(ServerCommandSource source, Entity target, Identifier componentId) {
        return execute(source, target, componentId, true);
    }

    /** strict 模式：组件已存在时报错，否则设为空值 */
    public static int executeStrict(ServerCommandSource source, Entity target, Identifier componentId) {
        return execute(source, target, componentId, false);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static int execute(ServerCommandSource source, Entity target,
                               Identifier componentId, boolean overwrite) {
        if (!(target instanceof LivingEntity living)) {
            source.sendError(Text.translatable("snbtmodify.error.no_living_entity"));
            return 0;
        }
        ItemStack stack = living.getMainHandStack();
        if (stack.isEmpty()) {
            source.sendError(Text.translatable("snbtmodify.error.empty_hand"));
            return 0;
        }

        Registry<ComponentType<?>> registry = source.getServer().getRegistryManager()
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

        if (!overwrite && stack.contains(type)) {
            source.sendError(Text.translatable(
                    "snbtmodify.error.empty.already_present", componentId.toString()));
            return 0;
        }

        Codec codec = type.getCodec();
        RegistryOps<NbtElement> ops = RegistryOps.of(NbtOps.INSTANCE,
                source.getServer().getRegistryManager());

        NbtElement[] candidates = {
                new NbtCompound(),
                new NbtList(),
                NbtString.of(""),
                NbtInt.of(0),
                NbtFloat.of(0.0f),
                NbtDouble.of(0.0d),
                NbtLong.of(0L),
                NbtByte.of((byte) 0),
        };

        for (NbtElement candidate : candidates) {
            try {
                DataResult<?> result = codec.parse(ops, candidate);
                Object parsed = result.result().orElse(null);
                if (parsed != null) {
                    stack.set((ComponentType) type, parsed);
                    source.sendFeedback(() -> Text.translatable(
                            "snbtmodify.success.empty",
                            target.getName().getString(),
                            componentId.toString()), false);
                    return 1;
                }
            } catch (Exception ignored) {}
        }

        source.sendError(Text.translatable("snbtmodify.error.empty.failed",
                componentId.toString()));
        return 0;
    }
}