package com.snbt.nbt.cmd.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockEntityProvider;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import org.jetbrains.annotations.Nullable;

public class DebugBlock extends Block implements BlockEntityProvider {
    public static final MapCodec<DebugBlock> CODEC = createCodec(DebugBlock::new);

    public DebugBlock(Settings settings) {
        super(settings);
    }

    @Override
    protected MapCodec<? extends Block> getCodec() {
        return CODEC;
    }

    @Nullable
    @Override
    public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new DebugBlockEntity(pos, state);
    }

    // ==================== 碰撞 ====================

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockView world, BlockPos pos, ShapeContext ctx) {
        DebugBlockEntity be = getBE(world, pos);
        if (be != null && !be.collision) {
            return VoxelShapes.empty();
        }
        return super.getCollisionShape(state, world, pos, ctx);
    }

    // ==================== 红石信号 ====================

    @Override
    public int getWeakRedstonePower(BlockState state, BlockView world, BlockPos pos, Direction direction) {
        DebugBlockEntity be = getBE(world, pos);
        return be != null ? be.redstoneStrength : 0;
    }

    @Override
    public int getStrongRedstonePower(BlockState state, BlockView world, BlockPos pos, Direction direction) {
        DebugBlockEntity be = getBE(world, pos);
        return be != null ? be.redstoneStrength : 0;
    }

    // ==================== 辅助 ====================

    public static DebugBlockEntity getBE(BlockView world, BlockPos pos) {
        BlockEntity be = world.getBlockEntity(pos);
        return be instanceof DebugBlockEntity dbe ? dbe : null;
    }
}