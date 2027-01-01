package com.snbt.nbt.cmd.procedure.nbt;

import net.minecraft.entity.Entity;
import net.minecraft.network.packet.s2c.play.EntityVelocityUpdateS2CPacket;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

public final class MotionProcedure {
    private MotionProcedure() {}

    public static int execute(ServerCommandSource source, Entity target, float x, float y, float z) {
        target.setVelocity(x, y, z);
        target.velocityDirty = true;

        if (target instanceof ServerPlayerEntity player) {
            player.networkHandler.sendPacket(new EntityVelocityUpdateS2CPacket(player));
        }

        source.sendFeedback(() -> Text.translatable(
                "nbtmodify.motion.success",
                target.getName().getString(),
                String.format("%.3f", x),
                String.format("%.3f", y),
                String.format("%.3f", z)), false);
        return 1;
    }
}