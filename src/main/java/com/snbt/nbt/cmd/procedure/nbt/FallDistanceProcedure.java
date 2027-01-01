package com.snbt.nbt.cmd.procedure.nbt;

import net.minecraft.entity.Entity;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;

public final class FallDistanceProcedure {
    private FallDistanceProcedure() {}

    public static int execute(ServerCommandSource source, Entity target, float value) {
        target.fallDistance = value;

        source.sendFeedback(() -> Text.translatable(
                "nbtmodify.fall_distance.success",
                target.getName().getString(),
                String.format("%.3f", value)), false);
        return 1;
    }
}