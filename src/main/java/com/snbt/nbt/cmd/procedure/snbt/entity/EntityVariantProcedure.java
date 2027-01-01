package com.snbt.nbt.cmd.procedure.snbt.entity;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.snbt.nbt.cmd.config.ModConfig;
import net.minecraft.component.ComponentType;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.TypedEntityData;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.NbtString;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.RegistryOps;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.Map;

public final class EntityVariantProcedure {
    private EntityVariantProcedure() {}

    /** 变种组件 → 对应生物 id */
    private static final Map<String, String> VARIANT_TO_ENTITY = Map.ofEntries(
            Map.entry("axolotl/variant", "minecraft:axolotl"),
            Map.entry("cat/collar", "minecraft:cat"),
            Map.entry("cat/variant", "minecraft:cat"),
            Map.entry("chicken/variant", "minecraft:chicken"),
            Map.entry("cow/variant", "minecraft:cow"),
            Map.entry("fox/variant", "minecraft:fox"),
            Map.entry("frog/variant", "minecraft:frog"),
            Map.entry("horse/variant", "minecraft:horse"),
            Map.entry("llama/variant", "minecraft:llama"),
            Map.entry("mooshroom/variant", "minecraft:mooshroom"),
            Map.entry("painting/variant", "minecraft:painting"),
            Map.entry("parrot/variant", "minecraft:parrot"),
            Map.entry("pig/variant", "minecraft:pig"),
            Map.entry("rabbit/variant", "minecraft:rabbit"),
            Map.entry("salmon/size", "minecraft:salmon"),
            Map.entry("sheep/color", "minecraft:sheep"),
            Map.entry("shulker/color", "minecraft:shulker"),
            Map.entry("tropical_fish/base_color", "minecraft:tropical_fish"),
            Map.entry("tropical_fish/pattern", "minecraft:tropical_fish"),
            Map.entry("tropical_fish/pattern_color", "minecraft:tropical_fish"),
            Map.entry("villager/variant", "minecraft:villager"),
            Map.entry("wolf/collar", "minecraft:wolf"),
            Map.entry("wolf/variant", "minecraft:wolf"),
            Map.entry("zombie_nautilus/variant", "minecraft:zombie_nautilus")
    );

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static int execute(ServerCommandSource source, Entity target, String componentId, String value) {
        if (!(target instanceof LivingEntity living)) {
            source.sendError(Text.translatable("snbtmodify.error.no_living_entity"));
            return 0;
        }
        ItemStack stack = living.getMainHandStack();
        if (stack.isEmpty()) {
            source.sendError(Text.translatable("snbtmodify.error.empty_hand"));
            return 0;
        }

        // ===== 有效物品检查 =====
        if (ModConfig.getInstance().enforceValidItem) {
            String shortKey = componentId.startsWith("minecraft:")
                    ? componentId.substring("minecraft:".length())
                    : componentId;
            String expected = VARIANT_TO_ENTITY.get(shortKey);
            if (expected != null) {
                TypedEntityData<EntityType<?>> data = stack.get(DataComponentTypes.ENTITY_DATA);
                if (data == null) {
                    source.sendError(Text.translatable("snbtmodify.error.enforce_valid_item.no_entity_data",
                            expected));
                    return 0;
                }
                NbtCompound nbt = data.copyNbtWithoutId();
                // copyNbtWithoutId 去掉了 id，要重新从 type 拿
                Identifier actual = EntityType.getId(data.getType());
                if (!actual.toString().equals(expected)) {
                    source.sendError(Text.translatable("snbtmodify.error.enforce_valid_item.mismatch",
                            expected, actual.toString()));
                    return 0;
                }
            }
        }

        Identifier id = Identifier.tryParse(componentId);
        if (id == null) {
            source.sendError(Text.literal("Invalid component id: " + componentId));
            return 0;
        }

        Registry<ComponentType<?>> registry = source.getServer().getRegistryManager()
                .getOptional(RegistryKeys.DATA_COMPONENT_TYPE).orElse(null);
        if (registry == null) {
            source.sendError(Text.translatable("snbtmodify.error.registry.component"));
            return 0;
        }

        ComponentType<?> type = registry.get(id);
        if (type == null) {
            source.sendError(Text.translatable("snbtmodify.error.unknown_component", id.toString()));
            return 0;
        }

        try {
            Codec codec = type.getCodec();
            RegistryOps<NbtElement> ops = RegistryOps.of(NbtOps.INSTANCE,
                    source.getServer().getRegistryManager());

            DataResult<?> result = codec.parse(ops, NbtString.of(value));
            Object parsed = result.result().orElse(null);
            if (parsed == null) {
                source.sendError(Text.literal("Failed to parse value: " + value));
                return 0;
            }

            stack.set((ComponentType) type, parsed);
            source.sendFeedback(
                    () -> Text.translatable("snbtmodify.entity_variant.success",
                            target.getName().getString(), componentId, value),
                    false);
            return 1;
        } catch (Exception e) {
            source.sendError(Text.literal("Failed: " + e.getMessage()));
            return 0;
        }
    }
}