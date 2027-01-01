package com.snbt.nbt.cmd.argument;

import com.google.gson.JsonObject;
import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import net.minecraft.command.CommandRegistryAccess;
import net.minecraft.command.argument.serialize.ArgumentSerializer;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;

import java.util.Collection;
import java.util.List;

public class BlockOrTagArgumentType implements ArgumentType<String> {
    private static final Collection<String> EXAMPLES = List.of(
            "minecraft:stone",
            "#minecraft:mineable/pickaxe"
    );
    private static final SimpleCommandExceptionType INVALID = new SimpleCommandExceptionType(
            Text.translatable("snbtmodify.error.unknown_block_or_tag", "%s")
    );

    private BlockOrTagArgumentType() {}

    public static BlockOrTagArgumentType blockOrTag() {
        return new BlockOrTagArgumentType();
    }

    public static String getBlockOrTag(CommandContext<ServerCommandSource> ctx, String name) {
        return ctx.getArgument(name, String.class);
    }

    @Override
    public String parse(StringReader reader) throws CommandSyntaxException {
        int start = reader.getCursor();
        StringBuilder sb = new StringBuilder();

        if (reader.canRead() && reader.peek() == '#') {
            sb.append('#');
            reader.skip();
        }
        while (reader.canRead() && isAllowed(reader.peek())) {
            sb.append(reader.read());
        }

        String result = sb.toString();
        if (result.isEmpty() || result.equals("#")) {
            reader.setCursor(start);
            throw INVALID.createWithContext(reader);
        }
        return result;
    }

    private static boolean isAllowed(char c) {
        return (c >= 'a' && c <= 'z')
                || (c >= '0' && c <= '9')
                || c == '_' || c == '-' || c == '.'
                || c == ':' || c == '/';
    }

    @Override
    public Collection<String> getExamples() {
        return EXAMPLES;
    }

    // ==================== 序列化器 ====================

    public static class Properties implements ArgumentSerializer.ArgumentTypeProperties<BlockOrTagArgumentType> {
        @Override
        public BlockOrTagArgumentType createType(CommandRegistryAccess registryAccess) {
            return BlockOrTagArgumentType.blockOrTag();
        }

        @Override
        public ArgumentSerializer<BlockOrTagArgumentType, ?> getSerializer() {
            return Serializer.INSTANCE;
        }
    }

    public static class Serializer implements ArgumentSerializer<BlockOrTagArgumentType, Properties> {
        public static final Serializer INSTANCE = new Serializer();

        private Serializer() {}

        @Override
        public void writePacket(Properties properties, PacketByteBuf buf) {
            // 无额外数据
        }

        @Override
        public Properties fromPacket(PacketByteBuf buf) {
            return new Properties();
        }

        @Override
        public void writeJson(Properties properties, JsonObject json) {
            // 无额外数据
        }

        @Override
        public Properties getArgumentTypeProperties(BlockOrTagArgumentType argumentType) {
            return new Properties();
        }
    }
}