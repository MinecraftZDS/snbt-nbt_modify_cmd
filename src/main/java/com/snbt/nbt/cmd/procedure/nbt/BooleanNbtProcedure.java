package com.snbt.nbt.cmd.procedure.nbt;

import com.snbt.nbt.cmd.mixin.EntityAccessor;
import net.minecraft.entity.Entity;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;

public final class BooleanNbtProcedure {
    private BooleanNbtProcedure() {}

    private static final int FLAG_HAS_VISUAL_FIRE = 7;

    public static int setGlowing(ServerCommandSource source, Entity target, boolean value) {
        target.setGlowing(value);
        feedback(source, target, "Glowing", value);
        return 1;
    }

    public static int setInvulnerable(ServerCommandSource source, Entity target, boolean value) {
        target.setInvulnerable(value);
        feedback(source, target, "Invulnerable", value);
        return 1;
    }

    public static int setHasVisualFire(ServerCommandSource source, Entity target, boolean value) {
        ((EntityAccessor) target).invokeSetFlag(FLAG_HAS_VISUAL_FIRE, value);
        feedback(source, target, "HasVisualFire", value);
        return 1;
    }

    public static int setOnGround(ServerCommandSource source, Entity target, boolean value) {
        ((EntityAccessor) target).setOnGroundField(value);
        feedback(source, target, "OnGround", value);
        return 1;
    }

    private static void feedback(ServerCommandSource source, Entity target,
                                 String field, boolean value) {
        source.sendFeedback(() -> Text.translatable(
                "nbtmodify.bool.success",
                field,
                target.getName().getString(),
                String.valueOf(value)), false);
    }
}