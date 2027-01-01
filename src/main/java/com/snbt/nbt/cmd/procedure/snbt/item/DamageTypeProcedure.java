package com.snbt.nbt.cmd.procedure.snbt.item;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageType;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.LazyRegistryEntryReference;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

public final class DamageTypeProcedure {
    private DamageTypeProcedure() {}

    public static int execute(ServerCommandSource source, Entity target, Identifier id) {
        if (!(target instanceof LivingEntity living)) {
            source.sendError(Text.translatable("snbtmodify.error.no_living_entity"));
            return 0;
        }

        ItemStack stack = living.getMainHandStack();
        if (stack.isEmpty()) {
            source.sendError(Text.translatable("snbtmodify.error.empty_hand"));
            return 0;
        }

        Registry<DamageType> registry = source.getServer().getRegistryManager()
                .getOptional(RegistryKeys.DAMAGE_TYPE).orElse(null);
        if (registry == null) {
            source.sendError(Text.translatable("snbtmodify.error.registry.damage_type"));
            return 0;
        }

        RegistryEntry<DamageType> entry = registry.getEntry(id).orElse(null);
        if (entry == null) {
            source.sendError(Text.translatable("snbtmodify.error.unknown_damage_type", id.toString()));
            return 0;
        }

        RegistryKey<DamageType> key = entry.getKey().orElse(null);
        if (key == null) {
            source.sendError(Text.translatable("snbtmodify.error.no_registry_key"));
            return 0;
        }

        LazyRegistryEntryReference<DamageType> ref = new LazyRegistryEntryReference<>(key);

        stack.set(DataComponentTypes.DAMAGE_TYPE, ref);

        source.sendFeedback(
                () -> Text.translatable("snbtmodify.damage_type.success",
                        target.getName().getString(),
                        id.toString()),
                false
        );
        return 1;
    }
}