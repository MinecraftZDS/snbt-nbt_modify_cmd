package com.snbt.nbt.cmd.procedure.snbt.item;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.equipment.EquipmentAssetKeys;
import net.minecraft.item.equipment.trim.ArmorTrim;
import net.minecraft.item.equipment.trim.ArmorTrimAssets;
import net.minecraft.item.equipment.trim.ArmorTrimMaterial;
import net.minecraft.item.equipment.trim.ArmorTrimPattern;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class TrimProcedure {
    private TrimProcedure() {}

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

    private static ArmorTrim getOrCreateTrim(ItemStack stack, ServerCommandSource source) {
        ArmorTrim trim = stack.get(DataComponentTypes.TRIM);
        if (trim != null) return trim;

        Registry<ArmorTrimMaterial> matReg = source.getServer().getRegistryManager()
                .getOptional(RegistryKeys.TRIM_MATERIAL).orElse(null);
        Registry<ArmorTrimPattern> patReg = source.getServer().getRegistryManager()
                .getOptional(RegistryKeys.TRIM_PATTERN).orElse(null);
        if (matReg == null || patReg == null) {
            source.sendError(Text.translatable("snbtmodify.error.registry.trim"));
            return null;
        }

        RegistryEntry<ArmorTrimMaterial> defaultMat = matReg.streamEntries().findFirst().orElse(null);
        RegistryEntry<ArmorTrimPattern> defaultPat = patReg.streamEntries().findFirst().orElse(null);
        if (defaultMat == null || defaultPat == null) {
            source.sendError(Text.translatable("snbtmodify.error.trim.no_defaults"));
            return null;
        }

        return new ArmorTrim(defaultMat, defaultPat);
    }

    private static void setTrim(ItemStack stack, ArmorTrim trim) {
        stack.set(DataComponentTypes.TRIM, trim);
    }

    public static int executeMaterialDescription(ServerCommandSource source, Entity target, Text description) {
        ItemStack stack = getItemStack(target, source);
        if (stack == null) return 0;
        ArmorTrim old = getOrCreateTrim(stack, source);
        if (old == null) return 0;
        ArmorTrimMaterial oldMat = old.material().value();
        ArmorTrimMaterial newMat = new ArmorTrimMaterial(oldMat.assets(), description);
        setTrim(stack, new ArmorTrim(RegistryEntry.of(newMat), old.pattern()));
        source.sendFeedback(() -> Text.translatable("snbtmodify.trim.material.description.success",
                target.getName().getString()), false);
        return 1;
    }

    public static int executeMaterialAssetName(ServerCommandSource source, Entity target, String suffix) {
        ItemStack stack = getItemStack(target, source);
        if (stack == null) return 0;
        if (!Identifier.isPathValid(suffix)) {
            source.sendError(Text.translatable("snbtmodify.error.trim.invalid_suffix", suffix));
            return 0;
        }
        ArmorTrim old = getOrCreateTrim(stack, source);
        if (old == null) return 0;
        ArmorTrimMaterial oldMat = old.material().value();
        ArmorTrimAssets oldAssets = oldMat.assets();
        ArmorTrimAssets newAssets = new ArmorTrimAssets(
                new ArmorTrimAssets.AssetId(suffix), oldAssets.overrides());
        ArmorTrimMaterial newMat = new ArmorTrimMaterial(newAssets, oldMat.description());
        setTrim(stack, new ArmorTrim(RegistryEntry.of(newMat), old.pattern()));
        source.sendFeedback(() -> Text.translatable("snbtmodify.trim.material.asset_name.success",
                target.getName().getString(), suffix), false);
        return 1;
    }

    public static int executeMaterialPaletteId(ServerCommandSource source, Entity target, String suffix) {
        ItemStack stack = getItemStack(target, source);
        if (stack == null) return 0;
        if (!Identifier.isPathValid(suffix)) {
            source.sendError(Text.translatable("snbtmodify.error.trim.invalid_suffix", suffix));
            return 0;
        }
        ArmorTrim old = getOrCreateTrim(stack, source);
        if (old == null) return 0;
        ArmorTrimMaterial oldMat = old.material().value();
        ArmorTrimAssets oldAssets = oldMat.assets();

        Map<RegistryKey<net.minecraft.item.equipment.EquipmentAsset>, ArmorTrimAssets.AssetId> newOverrides = new HashMap<>();
        for (RegistryKey<net.minecraft.item.equipment.EquipmentAsset> key : allEquipmentAssetKeys()) {
            newOverrides.put(key, new ArmorTrimAssets.AssetId(suffix));
        }
        ArmorTrimAssets newAssets = new ArmorTrimAssets(oldAssets.base(), newOverrides);
        ArmorTrimMaterial newMat = new ArmorTrimMaterial(newAssets, oldMat.description());
        setTrim(stack, new ArmorTrim(RegistryEntry.of(newMat), old.pattern()));
        source.sendFeedback(() -> Text.translatable("snbtmodify.trim.material.palette_id.success",
                target.getName().getString(), suffix), false);
        return 1;
    }

    private static List<RegistryKey<net.minecraft.item.equipment.EquipmentAsset>> allEquipmentAssetKeys() {
        return List.of(
                EquipmentAssetKeys.IRON,
                EquipmentAssetKeys.COPPER,
                EquipmentAssetKeys.GOLD,
                EquipmentAssetKeys.DIAMOND,
                EquipmentAssetKeys.NETHERITE,
                EquipmentAssetKeys.TURTLE_SCUTE,
                EquipmentAssetKeys.ARMADILLO_SCUTE,
                EquipmentAssetKeys.LEATHER,
                EquipmentAssetKeys.ELYTRA
        );
    }

    public static int executePatternDescription(ServerCommandSource source, Entity target, Text description) {
        ItemStack stack = getItemStack(target, source);
        if (stack == null) return 0;
        ArmorTrim old = getOrCreateTrim(stack, source);
        if (old == null) return 0;
        ArmorTrimPattern oldPat = old.pattern().value();
        ArmorTrimPattern newPat = new ArmorTrimPattern(oldPat.assetId(), description, oldPat.decal());
        setTrim(stack, new ArmorTrim(old.material(), RegistryEntry.of(newPat)));
        source.sendFeedback(() -> Text.translatable("snbtmodify.trim.pattern.description.success",
                target.getName().getString()), false);
        return 1;
    }

    public static int executePatternAssetId(ServerCommandSource source, Entity target, Identifier assetId) {
        ItemStack stack = getItemStack(target, source);
        if (stack == null) return 0;
        ArmorTrim old = getOrCreateTrim(stack, source);
        if (old == null) return 0;
        ArmorTrimPattern oldPat = old.pattern().value();
        ArmorTrimPattern newPat = new ArmorTrimPattern(assetId, oldPat.description(), oldPat.decal());
        setTrim(stack, new ArmorTrim(old.material(), RegistryEntry.of(newPat)));
        source.sendFeedback(() -> Text.translatable("snbtmodify.trim.pattern.asset_id.success",
                target.getName().getString(), assetId.toString()), false);
        return 1;
    }

    public static int executePatternDecal(ServerCommandSource source, Entity target, boolean decal) {
        ItemStack stack = getItemStack(target, source);
        if (stack == null) return 0;
        ArmorTrim old = getOrCreateTrim(stack, source);
        if (old == null) return 0;
        ArmorTrimPattern oldPat = old.pattern().value();
        ArmorTrimPattern newPat = new ArmorTrimPattern(oldPat.assetId(), oldPat.description(), decal);
        setTrim(stack, new ArmorTrim(old.material(), RegistryEntry.of(newPat)));
        source.sendFeedback(() -> Text.translatable("snbtmodify.trim.pattern.decal.success",
                target.getName().getString(), decal), false);
        return 1;
    }

    public static List<String> getPatternAssetIds(ServerCommandSource source) {
        Registry<ArmorTrimPattern> registry = source.getServer().getRegistryManager()
                .getOptional(RegistryKeys.TRIM_PATTERN).orElse(null);
        if (registry == null) return List.of();
        Set<String> ids = new LinkedHashSet<>();
        for (ArmorTrimPattern pat : registry) {
            ids.add(pat.assetId().toString());
        }
        return new ArrayList<>(ids);
    }

    public static List<String> getMaterialSuffixes(ServerCommandSource source) {
        Registry<ArmorTrimMaterial> registry = source.getServer().getRegistryManager()
                .getOptional(RegistryKeys.TRIM_MATERIAL).orElse(null);
        if (registry == null) return List.of();
        Set<String> ids = new LinkedHashSet<>();
        for (ArmorTrimMaterial mat : registry) {
            ids.add(mat.assets().base().suffix());
            for (ArmorTrimAssets.AssetId override : mat.assets().overrides().values()) {
                ids.add(override.suffix());
            }
        }
        return new ArrayList<>(ids);
    }
}