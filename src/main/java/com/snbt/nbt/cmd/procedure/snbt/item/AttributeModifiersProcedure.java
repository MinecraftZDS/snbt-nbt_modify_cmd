package com.snbt.nbt.cmd.procedure.snbt.item;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.AttributeModifierSlot;
import net.minecraft.component.type.AttributeModifiersComponent;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttribute;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.List;

public final class AttributeModifiersProcedure {
    private AttributeModifiersProcedure() {}

    private static RegistryEntry<EntityAttribute> getAttribute(ServerCommandSource source, Identifier id) {
        Registry<EntityAttribute> registry = source.getServer().getRegistryManager()
                .getOptional(RegistryKeys.ATTRIBUTE).orElse(null);
        if (registry == null) {
            source.sendError(Text.translatable("snbtmodify.error.registry.attribute"));
            return null;
        }
        RegistryEntry<EntityAttribute> entry = registry.getEntry(id).orElse(null);
        if (entry == null) {
            source.sendError(Text.translatable("snbtmodify.error.unknown_attribute", id.toString()));
        }
        return entry;
    }

    private static AttributeModifierSlot parseSlot(String slotName) {
        return switch (slotName.toLowerCase()) {
            case "head" -> AttributeModifierSlot.HEAD;
            case "chest" -> AttributeModifierSlot.CHEST;
            case "legs" -> AttributeModifierSlot.LEGS;
            case "feet" -> AttributeModifierSlot.FEET;
            case "mainhand" -> AttributeModifierSlot.MAINHAND;
            case "offhand" -> AttributeModifierSlot.OFFHAND;
            default -> null;
        };
    }

    private static EntityAttributeModifier.Operation parseOperation(String opName) {
        return switch (opName.toLowerCase()) {
            case "add_value" -> EntityAttributeModifier.Operation.ADD_VALUE;
            case "add_multiplied_base" -> EntityAttributeModifier.Operation.ADD_MULTIPLIED_BASE;
            case "add_multiplied_total" -> EntityAttributeModifier.Operation.ADD_MULTIPLIED_TOTAL;
            default -> null;
        };
    }

    // ----- add -----
    public static int executeAdd(
            ServerCommandSource source,
            Entity target,
            String idStr,
            Identifier attributeId,
            double amount,
            String opName,
            String slotName
    ) {
        if (!(target instanceof LivingEntity living)) {
            source.sendError(Text.translatable("snbtmodify.error.no_living_entity"));
            return 0;
        }

        ItemStack stack = living.getMainHandStack();
        if (stack.isEmpty()) {
            source.sendError(Text.translatable("snbtmodify.error.empty_hand"));
            return 0;
        }

        RegistryEntry<EntityAttribute> attribute = getAttribute(source, attributeId);
        if (attribute == null) return 0;

        EntityAttributeModifier.Operation operation = parseOperation(opName);
        if (operation == null) {
            source.sendError(Text.translatable("snbtmodify.error.invalid_operation", opName));
            return 0;
        }

        AttributeModifierSlot slot = parseSlot(slotName);
        if (slot == null) {
            source.sendError(Text.translatable("snbtmodify.error.invalid_slot", slotName));
            return 0;
        }

        Identifier modifierId = Identifier.tryParse(idStr);
        if (modifierId == null) {
            source.sendError(Text.translatable("snbtmodify.error.invalid_modifier_id", idStr));
            return 0;
        }

        EntityAttributeModifier modifier = new EntityAttributeModifier(modifierId, amount, operation);

        AttributeModifiersComponent old = stack.getOrDefault(DataComponentTypes.ATTRIBUTE_MODIFIERS, AttributeModifiersComponent.DEFAULT);
        List<AttributeModifiersComponent.Entry> entries = new ArrayList<>(old.modifiers());

        // 检查是否已存在相同 ID 的修饰符
        boolean exists = entries.stream().anyMatch(e -> e.modifier().id().equals(modifierId));
        if (exists) {
            source.sendError(Text.translatable("snbtmodify.attribute_modifiers.add.exists", idStr));
            return 0;
        }

        entries.add(new AttributeModifiersComponent.Entry(attribute, modifier, slot));
        AttributeModifiersComponent newComponent = new AttributeModifiersComponent(entries);
        stack.set(DataComponentTypes.ATTRIBUTE_MODIFIERS, newComponent);

        source.sendFeedback(
                () -> Text.translatable("snbtmodify.attribute_modifiers.add.success",
                        target.getName().getString(),
                        idStr,
                        attributeId.toString()),
                false
        );
        return 1;
    }

    // ----- set (覆盖或添加) -----
    public static int executeSet(
            ServerCommandSource source,
            Entity target,
            String idStr,
            Identifier attributeId,
            double amount,
            String opName,
            String slotName
    ) {
        if (!(target instanceof LivingEntity living)) {
            source.sendError(Text.translatable("snbtmodify.error.no_living_entity"));
            return 0;
        }

        ItemStack stack = living.getMainHandStack();
        if (stack.isEmpty()) {
            source.sendError(Text.translatable("snbtmodify.error.empty_hand"));
            return 0;
        }

        RegistryEntry<EntityAttribute> attribute = getAttribute(source, attributeId);
        if (attribute == null) return 0;

        EntityAttributeModifier.Operation operation = parseOperation(opName);
        if (operation == null) {
            source.sendError(Text.translatable("snbtmodify.error.invalid_operation", opName));
            return 0;
        }

        AttributeModifierSlot slot = parseSlot(slotName);
        if (slot == null) {
            source.sendError(Text.translatable("snbtmodify.error.invalid_slot", slotName));
            return 0;
        }

        Identifier modifierId = Identifier.tryParse(idStr);
        if (modifierId == null) {
            source.sendError(Text.translatable("snbtmodify.error.invalid_modifier_id", idStr));
            return 0;
        }

        EntityAttributeModifier modifier = new EntityAttributeModifier(modifierId, amount, operation);

        AttributeModifiersComponent old = stack.getOrDefault(DataComponentTypes.ATTRIBUTE_MODIFIERS, AttributeModifiersComponent.DEFAULT);
        List<AttributeModifiersComponent.Entry> entries = new ArrayList<>(old.modifiers());

        // 移除同 ID 的旧条目
        entries.removeIf(e -> e.modifier().id().equals(modifierId));

        entries.add(new AttributeModifiersComponent.Entry(attribute, modifier, slot));
        AttributeModifiersComponent newComponent = new AttributeModifiersComponent(entries);
        stack.set(DataComponentTypes.ATTRIBUTE_MODIFIERS, newComponent);

        source.sendFeedback(
                () -> Text.translatable("snbtmodify.attribute_modifiers.set.success",
                        target.getName().getString(),
                        idStr,
                        attributeId.toString()),
                false
        );
        return 1;
    }

    // ----- remove -----
    public static int executeRemove(ServerCommandSource source, Entity target, String idStr) {
        if (!(target instanceof LivingEntity living)) {
            source.sendError(Text.translatable("snbtmodify.error.no_living_entity"));
            return 0;
        }

        ItemStack stack = living.getMainHandStack();
        if (stack.isEmpty()) {
            source.sendError(Text.translatable("snbtmodify.error.empty_hand"));
            return 0;
        }

        Identifier modifierId = Identifier.tryParse(idStr);
        if (modifierId == null) {
            source.sendError(Text.translatable("snbtmodify.error.invalid_modifier_id", idStr));
            return 0;
        }

        AttributeModifiersComponent old = stack.getOrDefault(DataComponentTypes.ATTRIBUTE_MODIFIERS, AttributeModifiersComponent.DEFAULT);
        List<AttributeModifiersComponent.Entry> entries = new ArrayList<>(old.modifiers());

        boolean removed = entries.removeIf(e -> e.modifier().id().equals(modifierId));
        if (!removed) {
            source.sendError(Text.translatable("snbtmodify.attribute_modifiers.remove.not_found", idStr));
            return 0;
        }

        AttributeModifiersComponent newComponent = new AttributeModifiersComponent(entries);
        stack.set(DataComponentTypes.ATTRIBUTE_MODIFIERS, newComponent);

        source.sendFeedback(
                () -> Text.translatable("snbtmodify.attribute_modifiers.remove.success",
                        target.getName().getString(),
                        idStr),
                false
        );
        return 1;
    }
}