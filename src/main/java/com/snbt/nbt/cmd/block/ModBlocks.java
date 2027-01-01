package com.snbt.nbt.cmd.block;

import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.util.Identifier;

public final class ModBlocks {
    private ModBlocks() {}

    public static final Identifier DEBUG_BLOCK_ID =
            Identifier.of("snbt-nbt-manager", "debug_block");

    public static final Block DEBUG_BLOCK = new DebugBlock(
            AbstractBlock.Settings.create()
                    .strength(1.5f, 6.0f)
                    .sounds(BlockSoundGroup.STONE)
                    .requiresTool()
                    .registryKey(RegistryKey.of(RegistryKeys.BLOCK, DEBUG_BLOCK_ID))
    );

    public static BlockEntityType<DebugBlockEntity> DEBUG_BLOCK_ENTITY;

    public static void register() {
        Registry.register(Registries.BLOCK, DEBUG_BLOCK_ID, DEBUG_BLOCK);

        Registry.register(Registries.ITEM, DEBUG_BLOCK_ID,
                new BlockItem(DEBUG_BLOCK, new Item.Settings()
                        .registryKey(RegistryKey.of(RegistryKeys.ITEM, DEBUG_BLOCK_ID))));

        DEBUG_BLOCK_ENTITY = Registry.register(
                Registries.BLOCK_ENTITY_TYPE,
                DEBUG_BLOCK_ID,
                FabricBlockEntityTypeBuilder.create(DebugBlockEntity::new, DEBUG_BLOCK).build()
        );
    }
}