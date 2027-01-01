package com.snbt.nbt.cmd.procedure.snbt.item;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;
import net.minecraft.util.Rarity;

public final class RarityProcedure {
    private RarityProcedure() {}

    public static int execute(ServerCommandSource source, Entity target, String rarityName) {
        if (!(target instanceof LivingEntity living)) {
            source.sendError(Text.translatable("snbtmodify.error.no_living_entity"));
            return 0;
        }

        ItemStack stack = living.getMainHandStack();
        if (stack.isEmpty()) {
            source.sendError(Text.translatable("snbtmodify.error.empty_hand"));
            return 0;
        }

        Rarity rarity = switch (rarityName.toLowerCase()) {
            case "common" -> Rarity.COMMON;
            case "uncommon" -> Rarity.UNCOMMON;
            case "rare" -> Rarity.RARE;
            case "epic" -> Rarity.EPIC;
            default -> {
                source.sendError(Text.translatable("snbtmodify.error.invalid_rarity", rarityName));
                yield null;
            }
        };
        if (rarity == null) return 0;

        stack.set(DataComponentTypes.RARITY, rarity);

        source.sendFeedback(
                () -> Text.translatable("snbtmodify.rarity.success",
                        target.getName().getString(),
                        rarityName),
                false
        );
        return 1;
    }
}