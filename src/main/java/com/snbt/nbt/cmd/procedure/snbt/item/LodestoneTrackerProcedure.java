package com.snbt.nbt.cmd.procedure.snbt.item;

import com.snbt.nbt.cmd.config.ModConfig;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.LodestoneTrackerComponent;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.GlobalPos;
import net.minecraft.world.World;

import java.util.Optional;

public final class LodestoneTrackerProcedure {
    private LodestoneTrackerProcedure() {}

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
        if (ModConfig.getInstance().restrictCompass && !stack.isOf(Items.COMPASS)) {
            source.sendError(Text.translatable("snbtmodify.error.restrict.compass"));
            return null;
        }
        return stack;
    }

    private static LodestoneTrackerComponent getOrCreate(ItemStack stack) {
        LodestoneTrackerComponent component = stack.get(DataComponentTypes.LODESTONE_TRACKER);
        return component != null ? component : new LodestoneTrackerComponent(Optional.empty(), false);
    }

    public static int executeTargetDimension(ServerCommandSource source, Entity target, Identifier dimId) {
        ItemStack stack = getItemStack(target, source);
        if (stack == null) return 0;

        LodestoneTrackerComponent old = getOrCreate(stack);
        BlockPos pos = old.target().map(GlobalPos::pos).orElse(BlockPos.ORIGIN);
        RegistryKey<World> dimKey = RegistryKey.of(RegistryKeys.WORLD, dimId);
        GlobalPos newTarget = GlobalPos.create(dimKey, pos);

        LodestoneTrackerComponent newComponent = new LodestoneTrackerComponent(Optional.of(newTarget), old.tracked());
        stack.set(DataComponentTypes.LODESTONE_TRACKER, newComponent);

        source.sendFeedback(() -> Text.translatable("snbtmodify.lodestone_tracker.target.dimension.success",
                target.getName().getString(), dimId.toString()), false);
        return 1;
    }

    public static int executeTargetPos(ServerCommandSource source, Entity target, BlockPos pos) {
        ItemStack stack = getItemStack(target, source);
        if (stack == null) return 0;

        LodestoneTrackerComponent old = getOrCreate(stack);
        RegistryKey<World> dimKey = old.target().map(GlobalPos::dimension).orElse(World.OVERWORLD);
        GlobalPos newTarget = GlobalPos.create(dimKey, pos);

        LodestoneTrackerComponent newComponent = new LodestoneTrackerComponent(Optional.of(newTarget), old.tracked());
        stack.set(DataComponentTypes.LODESTONE_TRACKER, newComponent);

        source.sendFeedback(() -> Text.translatable("snbtmodify.lodestone_tracker.target.pos.success",
                target.getName().getString(), pos.toShortString()), false);
        return 1;
    }

    public static int executeTracked(ServerCommandSource source, Entity target, boolean tracked) {
        ItemStack stack = getItemStack(target, source);
        if (stack == null) return 0;

        LodestoneTrackerComponent old = getOrCreate(stack);
        LodestoneTrackerComponent newComponent = new LodestoneTrackerComponent(old.target(), tracked);
        stack.set(DataComponentTypes.LODESTONE_TRACKER, newComponent);

        source.sendFeedback(() -> Text.translatable("snbtmodify.lodestone_tracker.tracked.success",
                target.getName().getString(), tracked), false);
        return 1;
    }
}