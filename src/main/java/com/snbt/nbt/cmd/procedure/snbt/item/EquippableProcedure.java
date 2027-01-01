package com.snbt.nbt.cmd.procedure.snbt.item;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.EquippableComponent;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.equipment.EquipmentAssetKeys;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.entry.RegistryEntryList;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public final class EquippableProcedure {
    private EquippableProcedure() {}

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

    private static EquippableComponent.Builder copyBuilder(EquippableComponent old, EquipmentSlot defaultSlot) {
        EquippableComponent.Builder b;
        if (old != null) {
            b = EquippableComponent.builder(old.slot());
            b.equipSound(old.equipSound());
            old.assetId().ifPresent(b::model);
            old.cameraOverlay().ifPresent(b::cameraOverlay);
            old.allowedEntities().ifPresent(b::allowedEntities);
            b.dispensable(old.dispensable());
            b.swappable(old.swappable());
            b.damageOnHurt(old.damageOnHurt());
            b.equipOnInteract(old.equipOnInteract());
            b.canBeSheared(old.canBeSheared());
            b.shearingSound(old.shearingSound());
        } else {
            b = EquippableComponent.builder(defaultSlot);
        }
        return b;
    }

    public static int executeAllowedEntitiesAdd(ServerCommandSource source, Entity target, Identifier entityId) {
        ItemStack stack = getItemStack(target, source);
        if (stack == null) return 0;

        Registry<EntityType<?>> registry = source.getServer().getRegistryManager()
                .getOptional(RegistryKeys.ENTITY_TYPE).orElse(null);
        if (registry == null) {
            source.sendError(Text.translatable("snbtmodify.error.registry.entity_type"));
            return 0;
        }
        RegistryEntry<EntityType<?>> entry = registry.getEntry(entityId).orElse(null);
        if (entry == null) {
            source.sendError(Text.translatable("snbtmodify.error.unknown_entity_type", entityId.toString()));
            return 0;
        }

        EquippableComponent old = stack.get(DataComponentTypes.EQUIPPABLE);
        List<RegistryEntry<EntityType<?>>> list = new ArrayList<>();
        if (old != null && old.allowedEntities().isPresent()) {
            old.allowedEntities().get().stream().forEach(list::add);
        }
        for (RegistryEntry<EntityType<?>> e : list) {
            if (e.matchesId(entityId)) {
                source.sendError(Text.translatable("snbtmodify.error.equippable.already_present", entityId.toString()));
                return 0;
            }
        }
        list.add(entry);

        EquippableComponent.Builder b = copyBuilder(old, EquipmentSlot.HEAD);
        b.allowedEntities(RegistryEntryList.of(list));
        stack.set(DataComponentTypes.EQUIPPABLE, b.build());

        source.sendFeedback(() -> Text.translatable("snbtmodify.equippable.allowed_entities.add.success",
                target.getName().getString(), entityId.toString()), false);
        return 1;
    }

    public static int executeAllowedEntitiesRemove(ServerCommandSource source, Entity target, Identifier entityId) {
        ItemStack stack = getItemStack(target, source);
        if (stack == null) return 0;

        EquippableComponent old = stack.get(DataComponentTypes.EQUIPPABLE);
        if (old == null || old.allowedEntities().isEmpty()) {
            source.sendError(Text.translatable("snbtmodify.error.equippable.not_present"));
            return 0;
        }

        List<RegistryEntry<EntityType<?>>> list = new ArrayList<>();
        old.allowedEntities().get().stream().forEach(list::add);

        boolean removed = list.removeIf(e -> e.matchesId(entityId));
        if (!removed) {
            source.sendError(Text.translatable("snbtmodify.error.equippable.not_found", entityId.toString()));
            return 0;
        }

        EquippableComponent.Builder b = copyBuilder(old, EquipmentSlot.HEAD);
        if (!list.isEmpty()) b.allowedEntities(RegistryEntryList.of(list));
        stack.set(DataComponentTypes.EQUIPPABLE, b.build());

        source.sendFeedback(() -> Text.translatable("snbtmodify.equippable.allowed_entities.remove.success",
                target.getName().getString(), entityId.toString()), false);
        return 1;
    }

    public static int executeAssetId(ServerCommandSource source, Entity target, Identifier assetId) {
        ItemStack stack = getItemStack(target, source);
        if (stack == null) return 0;

        RegistryKey<net.minecraft.item.equipment.EquipmentAsset> key =
                RegistryKey.of(EquipmentAssetKeys.REGISTRY_KEY, assetId);

        Registry<net.minecraft.item.equipment.EquipmentAsset> registry = source.getServer()
                .getRegistryManager()
                .getOptional(EquipmentAssetKeys.REGISTRY_KEY).orElse(null);
        if (registry == null) {
            source.sendError(Text.translatable("snbtmodify.error.registry.equipment_asset"));
            return 0;
        }
        if (!registry.contains(key)) {
            source.sendError(Text.translatable("snbtmodify.error.unknown_equipment_asset", assetId.toString()));
            return 0;
        }

        EquippableComponent old = stack.get(DataComponentTypes.EQUIPPABLE);
        EquippableComponent.Builder b = copyBuilder(old, EquipmentSlot.HEAD);
        b.model(key);
        stack.set(DataComponentTypes.EQUIPPABLE, b.build());

        source.sendFeedback(() -> Text.translatable("snbtmodify.equippable.asset_id.success",
                target.getName().getString(), assetId.toString()), false);
        return 1;
    }

    public static int executeAssetIdRemove(ServerCommandSource source, Entity target) {
        ItemStack stack = getItemStack(target, source);
        if (stack == null) return 0;

        EquippableComponent old = stack.get(DataComponentTypes.EQUIPPABLE);
        if (old == null) {
            source.sendError(Text.translatable("snbtmodify.error.equippable.not_present"));
            return 0;
        }
        if (old.assetId().isEmpty()) {
            source.sendError(Text.translatable("snbtmodify.error.equippable.asset_not_present"));
            return 0;
        }

        EquippableComponent.Builder b = EquippableComponent.builder(old.slot());
        b.equipSound(old.equipSound());
        old.cameraOverlay().ifPresent(b::cameraOverlay);
        old.allowedEntities().ifPresent(b::allowedEntities);
        b.dispensable(old.dispensable());
        b.swappable(old.swappable());
        b.damageOnHurt(old.damageOnHurt());
        b.equipOnInteract(old.equipOnInteract());
        b.canBeSheared(old.canBeSheared());
        b.shearingSound(old.shearingSound());

        stack.set(DataComponentTypes.EQUIPPABLE, b.build());
        source.sendFeedback(() -> Text.translatable("snbtmodify.equippable.asset_id.remove.success",
                target.getName().getString()), false);
        return 1;
    }

    public static int executeDamageOnHurt(ServerCommandSource source, Entity target, boolean value) {
        return modifyBoolean(source, target, "damage_on_hurt", value);
    }
    public static int executeEquipOnInteract(ServerCommandSource source, Entity target, boolean value) {
        return modifyBoolean(source, target, "equip_on_interact", value);
    }
    public static int executeDispensable(ServerCommandSource source, Entity target, boolean value) {
        return modifyBoolean(source, target, "dispensable", value);
    }
    public static int executeSwappable(ServerCommandSource source, Entity target, boolean value) {
        return modifyBoolean(source, target, "swappable", value);
    }

    private static int modifyBoolean(ServerCommandSource source, Entity target, String field, boolean value) {
        ItemStack stack = getItemStack(target, source);
        if (stack == null) return 0;

        EquippableComponent old = stack.get(DataComponentTypes.EQUIPPABLE);
        if (old == null) {
            source.sendError(Text.translatable("snbtmodify.error.equippable.not_present"));
            return 0;
        }

        EquippableComponent.Builder b = copyBuilder(old, EquipmentSlot.HEAD);
        switch (field) {
            case "damage_on_hurt" -> b.damageOnHurt(value);
            case "equip_on_interact" -> b.equipOnInteract(value);
            case "dispensable" -> b.dispensable(value);
            case "swappable" -> b.swappable(value);
        }

        stack.set(DataComponentTypes.EQUIPPABLE, b.build());
        source.sendFeedback(() -> Text.translatable("snbtmodify.equippable." + field + ".success",
                target.getName().getString(), value), false);
        return 1;
    }

    public static int executeSlot(ServerCommandSource source, Entity target, String slotName) {
        ItemStack stack = getItemStack(target, source);
        if (stack == null) return 0;

        EquipmentSlot slot = parseSlot(slotName);
        if (slot == null) {
            source.sendError(Text.translatable("snbtmodify.error.equippable.invalid_slot", slotName));
            return 0;
        }

        EquippableComponent old = stack.get(DataComponentTypes.EQUIPPABLE);
        EquippableComponent.Builder b = copyBuilder(old, slot);
        b = EquippableComponent.builder(slot);
        if (old != null) {
            b.equipSound(old.equipSound());
            old.assetId().ifPresent(b::model);
            old.cameraOverlay().ifPresent(b::cameraOverlay);
            old.allowedEntities().ifPresent(b::allowedEntities);
            b.dispensable(old.dispensable());
            b.swappable(old.swappable());
            b.damageOnHurt(old.damageOnHurt());
            b.equipOnInteract(old.equipOnInteract());
            b.canBeSheared(old.canBeSheared());
            b.shearingSound(old.shearingSound());
        }
        stack.set(DataComponentTypes.EQUIPPABLE, b.build());

        source.sendFeedback(() -> Text.translatable("snbtmodify.equippable.slot.success",
                target.getName().getString(), slotName), false);
        return 1;
    }

    private static EquipmentSlot parseSlot(String name) {
        return switch (name.toLowerCase()) {
            case "hand" -> EquipmentSlot.MAINHAND;
            case "body" -> EquipmentSlot.BODY;
            case "head" -> EquipmentSlot.HEAD;
            case "chest" -> EquipmentSlot.CHEST;
            case "legs" -> EquipmentSlot.LEGS;
            case "feet" -> EquipmentSlot.FEET;
            case "saddle" -> EquipmentSlot.SADDLE;
            default -> null;
        };
    }

    public static List<String> getEquippableEntityIds(ServerCommandSource source) {
        Registry<EntityType<?>> registry = source.getServer().getRegistryManager()
                .getOptional(RegistryKeys.ENTITY_TYPE).orElse(null);
        if (registry == null) return List.of();

        Set<String> ids = new LinkedHashSet<>();
        for (EntityType<?> type : registry) {
            try {
                Class<?> cls = type.getBaseClass();
                if (LivingEntity.class.isAssignableFrom(cls)) {
                    ids.add(registry.getId(type).toString());
                }
            } catch (Throwable ignored) {}
        }
        return new ArrayList<>(ids);
    }
}