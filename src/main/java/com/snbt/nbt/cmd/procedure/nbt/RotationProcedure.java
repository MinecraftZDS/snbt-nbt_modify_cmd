package com.snbt.nbt.cmd.procedure.nbt;

import net.minecraft.entity.Entity;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;

public final class RotationProcedure {
    private RotationProcedure() {}

    public static int execute(ServerCommandSource source, Entity target, float yaw, float pitch) {
        // NaN / Infinity 归零
        if (Float.isNaN(yaw) || Float.isInfinite(yaw)) yaw = 0;
        if (Float.isNaN(pitch) || Float.isInfinite(pitch)) pitch = 0;

        // yaw: 环绕到 -180~180（对应"按照相同朝向重新限制到值域内"）
        yaw = MathHelper.wrapDegrees(yaw);
        // pitch: 钳制到 -90~90
        pitch = MathHelper.clamp(pitch, -90.0f, 90.0f);

        if (target instanceof ServerPlayerEntity player) {
            player.networkHandler.requestTeleport(
                    player.getX(), player.getY(), player.getZ(), yaw, pitch);
        } else {
            target.setYaw(yaw);
            target.setPitch(pitch);
            target.velocityDirty = true;
        }

        final float fy = yaw, fp = pitch;
        source.sendFeedback(() -> Text.translatable(
                "nbtmodify.rotation.success",
                target.getName().getString(),
                String.format("%.3f", fy),
                String.format("%.3f", fp)), false);
        return 1;
    }
}