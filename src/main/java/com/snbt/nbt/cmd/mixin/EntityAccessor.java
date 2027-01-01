package com.snbt.nbt.cmd.mixin;

import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Entity.class)
public interface EntityAccessor {

    /** 暴露 protected 的 setFlag，用于 HasVisualFire（flag index = 7） */
    @Invoker("setFlag")
    void invokeSetFlag(int index, boolean value);

    /** 暴露 protected 的 onGround 字段 */
    @Accessor("onGround")
    void setOnGroundField(boolean value);
}