package com.snbt.nbt.cmd;

import com.snbt.nbt.cmd.argument.BlockOrTagArgumentType;
import com.snbt.nbt.cmd.block.ModBlocks;
import com.snbt.nbt.cmd.command.NbtModifyCommand;
import com.snbt.nbt.cmd.command.SnbtModifyCommand;
import com.snbt.nbt.cmd.network.SnbtGetPayload;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.ArgumentTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.util.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SnbtModifyCmdMod implements ModInitializer {
    public static final String MOD_ID = "snbt-nbt-manager";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        ArgumentTypeRegistry.registerArgumentType(
                Identifier.of(MOD_ID, "block_or_tag"),
                BlockOrTagArgumentType.class,
                BlockOrTagArgumentType.Serializer.INSTANCE
        );

        // S2C 网络包注册
        PayloadTypeRegistry.playS2C().register(SnbtGetPayload.ID, SnbtGetPayload.CODEC);

        SnbtModifyCommand.register();
        NbtModifyCommand.register();
        ModBlocks.register();
    }
}