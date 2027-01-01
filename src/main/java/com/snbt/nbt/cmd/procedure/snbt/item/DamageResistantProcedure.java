package com.snbt.nbt.cmd.procedure.snbt.item;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.DamageResistantComponent;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageType;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

public final class DamageResistantProcedure {
    private DamageResistantProcedure() {}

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

    public static int executeAdd(ServerCommandSource source, Entity target, Identifier tagId) {
        ItemStack stack = getItemStack(target, source);
        if (stack == null) return 0;

        TagKey<DamageType> tag = TagKey.of(RegistryKeys.DAMAGE_TYPE, tagId);
        stack.set(DataComponentTypes.DAMAGE_RESISTANT, new DamageResistantComponent(tag));

        source.sendFeedback(() -> Text.translatable("snbtmodify.damage_resistant.add.success",
                target.getName().getString(), tagId.toString()), false);
        return 1;
    }

    public static int executeRemove(ServerCommandSource source, Entity target, Identifier tagId) {
        ItemStack stack = getItemStack(target, source);
        if (stack == null) return 0;

        DamageResistantComponent old = stack.get(DataComponentTypes.DAMAGE_RESISTANT);
        if (old == null) {
            source.sendError(Text.translatable("snbtmodify.error.damage_resistant.not_present"));
            return 0;
        }

        if (!old.types().id().equals(tagId)) {
            source.sendError(Text.translatable("snbtmodify.error.damage_resistant.tag_mismatch",
                    tagId.toString(), old.types().id().toString()));
            return 0;
        }

        stack.remove(DataComponentTypes.DAMAGE_RESISTANT);
        source.sendFeedback(() -> Text.translatable("snbtmodify.damage_resistant.remove.success",
                target.getName().getString(), tagId.toString()), false);
        return 1;
    }
}