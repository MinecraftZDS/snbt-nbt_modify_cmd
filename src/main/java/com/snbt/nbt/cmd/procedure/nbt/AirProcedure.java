package com.snbt.nbt.cmd.procedure.nbt;

import net.minecraft.entity.Entity;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;

public final class AirProcedure {
    private AirProcedure() {}

    private static final int MIN_AIR = -20;

    public static int execute(ServerCommandSource source, Entity target, int value) {
        int maxAir = target.getMaxAir();

        if (value < MIN_AIR || value > maxAir) {
            source.sendError(Text.translatable(
                    "nbtmodify.error.air_out_of_range", value, MIN_AIR, maxAir));
            return 0;
        }

        target.setAir(value);

        source.sendFeedback(() -> Text.translatable(
                "nbtmodify.air.success",
                target.getName().getString(),
                value,
                maxAir), false);
        return 1;
    }
}