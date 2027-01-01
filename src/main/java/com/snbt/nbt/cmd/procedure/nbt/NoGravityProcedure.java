package com.snbt.nbt.cmd.procedure.nbt;

import net.minecraft.entity.Entity;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;

public final class NoGravityProcedure {
    private NoGravityProcedure() {}

    public static int execute(ServerCommandSource source, Entity target, boolean value) {
        target.setNoGravity(value);

        source.sendFeedback(() -> Text.translatable(
                "nbtmodify.nogravity.success",
                target.getName().getString(),
                String.valueOf(value)), false);
        return 1;
    }
}