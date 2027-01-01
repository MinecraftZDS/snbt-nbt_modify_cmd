package com.snbt.nbt.cmd.procedure.snbt.item;

import net.minecraft.block.Block;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.ToolComponent;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntryList;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class ToolProcedure {
    private ToolProcedure() {}

    // ==================== 顶层属性 ====================

    public static int executeCanDestroyBlocksInCreative(ServerCommandSource source, Entity target, boolean value) {
        ItemStack stack = getStack(source, target);
        if (stack == null) return 0;
        ToolComponent c = getOrCreate(stack);
        stack.set(DataComponentTypes.TOOL, new ToolComponent(
                c.rules(), c.defaultMiningSpeed(), c.damagePerBlock(), value));
        source.sendFeedback(() -> Text.translatable(
                "snbtmodify.tool.can_destroy_blocks_in_creative.success",
                target.getName().getString(), String.valueOf(value)), false);
        return 1;
    }

    public static int executeDamagePerBlock(ServerCommandSource source, Entity target, int value) {
        ItemStack stack = getStack(source, target);
        if (stack == null) return 0;
        ToolComponent c = getOrCreate(stack);
        stack.set(DataComponentTypes.TOOL, new ToolComponent(
                c.rules(), c.defaultMiningSpeed(), value, c.canDestroyBlocksInCreative()));
        source.sendFeedback(() -> Text.translatable(
                "snbtmodify.tool.damage_per_block.success",
                target.getName().getString(), value), false);
        return 1;
    }

    public static int executeDefaultMiningSpeed(ServerCommandSource source, Entity target, float value) {
        ItemStack stack = getStack(source, target);
        if (stack == null) return 0;
        ToolComponent c = getOrCreate(stack);
        stack.set(DataComponentTypes.TOOL, new ToolComponent(
                c.rules(), value, c.damagePerBlock(), c.canDestroyBlocksInCreative()));
        source.sendFeedback(() -> Text.translatable(
                "snbtmodify.tool.default_mining_speed.success",
                target.getName().getString(), value), false);
        return 1;
    }

    // ==================== rules ====================

    public static int executeRulesAdd(ServerCommandSource source, Entity target,
                                      String blockOrTag, float speed, boolean correctForDrop) {
        ItemStack stack = getStack(source, target);
        if (stack == null) return 0;
        RegistryEntryList<Block> blocks = resolveBlocks(source, blockOrTag);
        if (blocks == null) {
            source.sendError(Text.translatable("snbtmodify.error.unknown_block_or_tag", blockOrTag));
            return 0;
        }
        ToolComponent c = getOrCreate(stack);
        List<ToolComponent.Rule> rules = new ArrayList<>(c.rules());
        rules.add(new ToolComponent.Rule(blocks, Optional.of(speed), Optional.of(correctForDrop)));
        stack.set(DataComponentTypes.TOOL, new ToolComponent(
                List.copyOf(rules), c.defaultMiningSpeed(),
                c.damagePerBlock(), c.canDestroyBlocksInCreative()));
        source.sendFeedback(() -> Text.translatable(
                "snbtmodify.tool.rules.add.success",
                target.getName().getString(), blockOrTag, speed, String.valueOf(correctForDrop)), false);
        return 1;
    }

    public static int executeRulesRemove(ServerCommandSource source, Entity target, int index) {
        ItemStack stack = getStack(source, target);
        if (stack == null) return 0;
        ToolComponent c = getOrCreate(stack);
        List<ToolComponent.Rule> rules = new ArrayList<>(c.rules());
        if (index < 0 || index >= rules.size()) {
            source.sendError(Text.translatable("snbtmodify.error.tool.rules.index_out_of_range",
                    index, rules.size()));
            return 0;
        }
        rules.remove(index);
        stack.set(DataComponentTypes.TOOL, new ToolComponent(
                List.copyOf(rules), c.defaultMiningSpeed(),
                c.damagePerBlock(), c.canDestroyBlocksInCreative()));
        source.sendFeedback(() -> Text.translatable(
                "snbtmodify.tool.rules.remove.success",
                target.getName().getString(), index), false);
        return 1;
    }

    public static int executeRulesSetSpeed(ServerCommandSource source, Entity target, int index, float speed) {
        ItemStack stack = getStack(source, target);
        if (stack == null) return 0;
        ToolComponent c = getOrCreate(stack);
        List<ToolComponent.Rule> rules = new ArrayList<>(c.rules());
        if (index < 0 || index >= rules.size()) {
            source.sendError(Text.translatable("snbtmodify.error.tool.rules.index_out_of_range",
                    index, rules.size()));
            return 0;
        }
        ToolComponent.Rule old = rules.get(index);
        rules.set(index, new ToolComponent.Rule(old.blocks(), Optional.of(speed), old.correctForDrops()));
        stack.set(DataComponentTypes.TOOL, new ToolComponent(
                List.copyOf(rules), c.defaultMiningSpeed(),
                c.damagePerBlock(), c.canDestroyBlocksInCreative()));
        source.sendFeedback(() -> Text.translatable(
                "snbtmodify.tool.rules.set_speed.success",
                target.getName().getString(), index, speed), false);
        return 1;
    }

    public static int executeRulesSetCorrectForDrop(ServerCommandSource source, Entity target,
                                                    int index, boolean value) {
        ItemStack stack = getStack(source, target);
        if (stack == null) return 0;
        ToolComponent c = getOrCreate(stack);
        List<ToolComponent.Rule> rules = new ArrayList<>(c.rules());
        if (index < 0 || index >= rules.size()) {
            source.sendError(Text.translatable("snbtmodify.error.tool.rules.index_out_of_range",
                    index, rules.size()));
            return 0;
        }
        ToolComponent.Rule old = rules.get(index);
        rules.set(index, new ToolComponent.Rule(old.blocks(), old.speed(), Optional.of(value)));
        stack.set(DataComponentTypes.TOOL, new ToolComponent(
                List.copyOf(rules), c.defaultMiningSpeed(),
                c.damagePerBlock(), c.canDestroyBlocksInCreative()));
        source.sendFeedback(() -> Text.translatable(
                "snbtmodify.tool.rules.set_correct_for_drop.success",
                target.getName().getString(), index, String.valueOf(value)), false);
        return 1;
    }

    // ==================== helpers ====================

    private static ItemStack getStack(ServerCommandSource source, Entity target) {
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

    private static ToolComponent getOrCreate(ItemStack stack) {
        ToolComponent c = stack.get(DataComponentTypes.TOOL);
        return c != null ? c : new ToolComponent(List.of(), 1.0f, 1, false);
    }

    private static RegistryEntryList<Block> resolveBlocks(ServerCommandSource source, String input) {
        var registry = source.getServer().getRegistryManager().getOrThrow(RegistryKeys.BLOCK);
        if (input.startsWith("#")) {
            Identifier tagId = Identifier.tryParse(input.substring(1));
            if (tagId == null) return null;
            TagKey<Block> tagKey = TagKey.of(RegistryKeys.BLOCK, tagId);
            return registry.getOptional(tagKey).orElse(null);
        }
        Identifier blockId = Identifier.tryParse(input);
        if (blockId == null) return null;
        return registry.getEntry(blockId).map(RegistryEntryList::of).orElse(null);
    }
}