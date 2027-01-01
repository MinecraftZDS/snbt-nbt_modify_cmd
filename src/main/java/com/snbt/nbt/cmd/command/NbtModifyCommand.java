package com.snbt.nbt.cmd.command;

import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.snbt.nbt.cmd.procedure.nbt.AirProcedure;
import com.snbt.nbt.cmd.procedure.nbt.BooleanNbtProcedure;
import com.snbt.nbt.cmd.procedure.nbt.FallDistanceProcedure;
import com.snbt.nbt.cmd.procedure.nbt.MotionProcedure;
import com.snbt.nbt.cmd.procedure.nbt.NoGravityProcedure;
import com.snbt.nbt.cmd.procedure.nbt.PosProcedure;
import com.snbt.nbt.cmd.procedure.nbt.RotationProcedure;

import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.command.argument.EntityArgumentType;
import net.minecraft.entity.Entity;
import net.minecraft.server.command.CommandManager;

public final class NbtModifyCommand {
    private NbtModifyCommand() {}

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            dispatcher.register(
                CommandManager.literal("nbt")
                    .then(CommandManager.literal("modify")
                        .then(CommandManager.argument("target", EntityArgumentType.entity())
                            // ===== motion =====
                            .then(CommandManager.literal("Motion")
                                .then(CommandManager.argument("x", FloatArgumentType.floatArg(-10.0f, 10.0f))
                                    .then(CommandManager.argument("y", FloatArgumentType.floatArg(-10.0f, 10.0f))
                                        .then(CommandManager.argument("z", FloatArgumentType.floatArg(-10.0f, 10.0f))
                                            .executes(ctx -> {
                                                Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                float x = FloatArgumentType.getFloat(ctx, "x");
                                                float y = FloatArgumentType.getFloat(ctx, "y");
                                                float z = FloatArgumentType.getFloat(ctx, "z");
                                                return MotionProcedure.execute(ctx.getSource(), target, x, y, z);
                                            })))))
                                                        // ===== NoGravity =====
                            .then(CommandManager.literal("NoGravity")
                                .then(CommandManager.argument("value", com.mojang.brigadier.arguments.BoolArgumentType.bool())
                                    .executes(ctx -> {
                                        Entity target = EntityArgumentType.getEntity(ctx, "target");
                                        boolean v = com.mojang.brigadier.arguments.BoolArgumentType.getBool(ctx, "value");
                                        return NoGravityProcedure.execute(ctx.getSource(), target, v);
                                    })))
                                                        // ===== Glowing =====
                            .then(CommandManager.literal("Glowing")
                                .then(CommandManager.argument("value", BoolArgumentType.bool())
                                    .executes(ctx -> {
                                        Entity target = EntityArgumentType.getEntity(ctx, "target");
                                        boolean v = BoolArgumentType.getBool(ctx, "value");
                                        return BooleanNbtProcedure.setGlowing(ctx.getSource(), target, v);
                                    })))
                            // ===== HasVisualFire =====
                            .then(CommandManager.literal("HasVisualFire")
                                .then(CommandManager.argument("value", BoolArgumentType.bool())
                                    .executes(ctx -> {
                                        Entity target = EntityArgumentType.getEntity(ctx, "target");
                                        boolean v = BoolArgumentType.getBool(ctx, "value");
                                        return BooleanNbtProcedure.setHasVisualFire(ctx.getSource(), target, v);
                                    })))
                            // ===== Invulnerable =====
                            .then(CommandManager.literal("Invulnerable")
                                .then(CommandManager.argument("value", BoolArgumentType.bool())
                                    .executes(ctx -> {
                                        Entity target = EntityArgumentType.getEntity(ctx, "target");
                                        boolean v = BoolArgumentType.getBool(ctx, "value");
                                        return BooleanNbtProcedure.setInvulnerable(ctx.getSource(), target, v);
                                    })))
                            // ===== OnGround =====
                            .then(CommandManager.literal("OnGround")
                                .then(CommandManager.argument("value", BoolArgumentType.bool())
                                    .executes(ctx -> {
                                        Entity target = EntityArgumentType.getEntity(ctx, "target");
                                        boolean v = BoolArgumentType.getBool(ctx, "value");
                                        return BooleanNbtProcedure.setOnGround(ctx.getSource(), target, v);
                                    })))
                                                        // ===== Air =====
                            .then(CommandManager.literal("Air")
                                .then(CommandManager.argument("value", IntegerArgumentType.integer(-20))
                                    .executes(ctx -> {
                                        Entity target = EntityArgumentType.getEntity(ctx, "target");
                                        int v = IntegerArgumentType.getInteger(ctx, "value");
                                        return AirProcedure.execute(ctx.getSource(), target, v);
                                    })))
                                                        // ===== fall_distance =====
                            .then(CommandManager.literal("fall_distance")
                                .then(CommandManager.argument("value", FloatArgumentType.floatArg(0.0f, Float.MAX_VALUE))
                                    .executes(ctx -> {
                                        Entity target = EntityArgumentType.getEntity(ctx, "target");
                                        float v = FloatArgumentType.getFloat(ctx, "value");
                                        return FallDistanceProcedure.execute(ctx.getSource(), target, v);
                                    })))
                                                        // ===== Pos =====
                            .then(CommandManager.literal("Pos")
                                .then(CommandManager.argument("x", DoubleArgumentType.doubleArg(-30000512.0, 30000512.0))
                                    .then(CommandManager.argument("y", DoubleArgumentType.doubleArg(-20000000.0, 20000000.0))
                                        .then(CommandManager.argument("z", DoubleArgumentType.doubleArg(-30000512.0, 30000512.0))
                                            .executes(ctx -> {
                                                Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                double x = DoubleArgumentType.getDouble(ctx, "x");
                                                double y = DoubleArgumentType.getDouble(ctx, "y");
                                                double z = DoubleArgumentType.getDouble(ctx, "z");
                                                return PosProcedure.execute(ctx.getSource(), target, x, y, z);
                                            })))))
                            // ===== Rotation =====
                            .then(CommandManager.literal("Rotation")
                                .then(CommandManager.argument("yaw", FloatArgumentType.floatArg(-180.0f, 180.0f))
                                    .then(CommandManager.argument("pitch", FloatArgumentType.floatArg(-90.0f, 90.0f))
                                        .executes(ctx -> {
                                            Entity target = EntityArgumentType.getEntity(ctx, "target");
                                            float yaw = FloatArgumentType.getFloat(ctx, "yaw");
                                            float pitch = FloatArgumentType.getFloat(ctx, "pitch");
                                            return RotationProcedure.execute(ctx.getSource(), target, yaw, pitch);
                                        }))))
                    ))
            );
        });
    }
}