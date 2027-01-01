package com.snbt.nbt.cmd.block;

import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.listener.ClientPlayPacketListener;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.storage.ReadView;
import net.minecraft.storage.WriteView;
import net.minecraft.util.math.BlockPos;
import org.jetbrains.annotations.Nullable;

public class DebugBlockEntity extends BlockEntity {

    public boolean collision = true;
    public int brightness = 0;
    public int redstoneStrength = 0;
    public float destroyHardness = 0.0f;
    public float explosionResistance = 0.0f;

    public DebugBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlocks.DEBUG_BLOCK_ENTITY, pos, state);
    }

    // ==================== NBT 持久化 ====================

    @Override
    protected void writeData(WriteView view) {
        super.writeData(view);
        view.putBoolean("CollisionBox", collision);
        view.putInt("Brightness", brightness);
        view.putInt("RedstoneStrength", redstoneStrength);
        view.putFloat("DestroyHardness", destroyHardness);
        view.putFloat("ExplosionResistance", explosionResistance);
    }

    @Override
    protected void readData(ReadView view) {
        super.readData(view);
        this.collision = view.getBoolean("CollisionBox", true);
        this.brightness = view.getInt("Brightness", 0);
        this.redstoneStrength = view.getInt("RedstoneStrength", 0);
        this.destroyHardness = view.getFloat("DestroyHardness", 0.0f);
        this.explosionResistance = view.getFloat("ExplosionResistance", 0.0f);
    }

    // ==================== 同步给客户端 ====================

    @Override
    public NbtCompound toInitialChunkDataNbt(RegistryWrapper.WrapperLookup registries) {
        NbtCompound nbt = new NbtCompound();
        nbt.putBoolean("CollisionBox", collision);
        nbt.putInt("Brightness", brightness);
        nbt.putInt("RedstoneStrength", redstoneStrength);
        nbt.putFloat("DestroyHardness", destroyHardness);
        nbt.putFloat("ExplosionResistance", explosionResistance);
        return nbt;
    }

    @Nullable
    @Override
    public Packet<ClientPlayPacketListener> toUpdatePacket() {
        return BlockEntityUpdateS2CPacket.create(this);
    }
}