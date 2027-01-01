package com.snbt.nbt.cmd.procedure.nbt;

import net.minecraft.entity.Entity;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

public final class PosProcedure {
    private PosProcedure() {}

    private static final double XZ_LIMIT = 30000512.0;
    private static final double Y_LIMIT = 20000000.0;

    public static int execute(ServerCommandSource source, Entity target, double x, double y, double z) {
        if (Double.isNaN(x) || Double.isNaN(y) || Double.isNaN(z)) {
            source.sendError(Text.translatable("nbtmodify.error.pos_nan"));
            return 0;
        }

        // 超出值域时钳制到边界（对应"被强制修改坐标以回到值域"）
        x = Math.max(-XZ_LIMIT, Math.min(XZ_LIMIT, x));
        y = Math.max(-Y_LIMIT, Math.min(Y_LIMIT, y));
        z = Math.max(-XZ_LIMIT, Math.min(XZ_LIMIT, z));

        if (target instanceof ServerPlayerEntity player) {
            // 玩家是客户端权威，要用 requestTeleport
            player.networkHandler.requestTeleport(x, y, z, player.getYaw(), player.getPitch());
        } else {
            target.setPos(x, y, z);
            target.velocityDirty = true;
        }

        final double fx = x, fy = y, fz = z;
        source.sendFeedback(() -> Text.translatable(
                "nbtmodify.pos.success",
                target.getName().getString(),
                String.format("%.3f", fx),
                String.format("%.3f", fy),
                String.format("%.3f", fz)), false);
        return 1;
    }
}