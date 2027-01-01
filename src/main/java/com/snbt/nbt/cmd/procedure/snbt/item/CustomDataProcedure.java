package com.snbt.nbt.cmd.procedure.snbt.item;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.*;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;

public final class CustomDataProcedure {
    private CustomDataProcedure() {}

    private static NbtComponent getOrCreateComponent(ItemStack stack) {
        NbtComponent component = stack.get(DataComponentTypes.CUSTOM_DATA);
        if (component == null) {
            return NbtComponent.of(new NbtCompound());
        }
        return component;
    }

    private static NbtElement getByPath(NbtCompound root, String path) {
        String[] parts = path.split("\\.");
        NbtElement current = root;
        for (String key : parts) {
            if (current instanceof NbtCompound compound) {
                if (compound.contains(key)) {
                    current = compound.get(key);
                } else {
                    return null;
                }
            } else {
                return null;
            }
        }
        return current;
    }

    private static void setByPath(NbtCompound root, String path, NbtElement value) {
        String[] parts = path.split("\\.");
        NbtCompound current = root;
        for (int i = 0; i < parts.length - 1; i++) {
            String key = parts[i];
            if (current.contains(key) && current.get(key) instanceof NbtCompound) {
                current = (NbtCompound) current.get(key);
            } else {
                NbtCompound newCompound = new NbtCompound();
                current.put(key, newCompound);
                current = newCompound;
            }
        }
        current.put(parts[parts.length - 1], value);
    }

    private static boolean removeByPath(NbtCompound root, String path) {
        String[] parts = path.split("\\.");
        if (parts.length == 0) return false;
        NbtCompound current = root;
        for (int i = 0; i < parts.length - 1; i++) {
            String key = parts[i];
            if (current.contains(key) && current.get(key) instanceof NbtCompound) {
                current = (NbtCompound) current.get(key);
            } else {
                return false;
            }
        }
        if (current.contains(parts[parts.length - 1])) {
            current.remove(parts[parts.length - 1]);
            return true;
        }
        return false;
    }

    private static NbtElement parseSnbt(String snbt) throws Exception {
        StringNbtReader<NbtElement> reader = StringNbtReader.fromOps(NbtOps.INSTANCE);
        return reader.read(snbt);
    }

    private static NbtElement parseValue(ServerCommandSource source, String type, String valueStr) {
        try {
            return switch (type) {
                case "integer" -> {
                    try {
                        yield NbtInt.of(Integer.parseInt(valueStr));
                    } catch (NumberFormatException e) {
                        source.sendError(Text.translatable("snbtmodify.custom_data.error.invalid_integer", valueStr));
                        yield null;
                    }
                }
                case "float" -> {
                    try {
                        yield NbtFloat.of(Float.parseFloat(valueStr));
                    } catch (NumberFormatException e) {
                        source.sendError(Text.translatable("snbtmodify.custom_data.error.invalid_float", valueStr));
                        yield null;
                    }
                }
                case "boolean" -> {
                    if (valueStr.equalsIgnoreCase("true") || valueStr.equalsIgnoreCase("false")) {
                        yield NbtByte.of(Boolean.parseBoolean(valueStr) ? (byte) 1 : (byte) 0);
                    } else {
                        source.sendError(Text.translatable("snbtmodify.custom_data.error.invalid_boolean", valueStr));
                        yield null;
                    }
                }
                case "string" -> NbtString.of(valueStr);
                case "json" -> {
                    try {
                        yield parseSnbt(valueStr);
                    } catch (Exception e) {
                        source.sendError(Text.translatable("snbtmodify.custom_data.error.invalid_json", valueStr));
                        yield null;
                    }
                }
                default -> {
                    source.sendError(Text.translatable("snbtmodify.custom_data.error.unknown_type", type));
                    yield null;
                }
            };
        } catch (Exception e) {
            source.sendError(Text.literal("Unexpected error: " + e.getMessage()));
            return null;
        }
    }

    public static int executeCreate(ServerCommandSource source, Entity target, String name, String type, String valueStr) {
        if (!(target instanceof LivingEntity living)) {
            source.sendError(Text.translatable("snbtmodify.error.no_living_entity"));
            return 0;
        }

        ItemStack stack = living.getMainHandStack();
        if (stack.isEmpty()) {
            source.sendError(Text.translatable("snbtmodify.error.empty_hand"));
            return 0;
        }

        NbtComponent oldComp = getOrCreateComponent(stack);
        NbtCompound root = oldComp.copyNbt();

        if (root.contains(name)) {
            source.sendError(Text.translatable("snbtmodify.custom_data.create.exists", name));
            return 0;
        }

        NbtElement value = parseValue(source, type, valueStr);
        if (value == null) {
            return 0;
        }

        root.put(name, value);
        stack.set(DataComponentTypes.CUSTOM_DATA, NbtComponent.of(root));

        source.sendFeedback(
                () -> Text.translatable("snbtmodify.custom_data.create.success",
                        target.getName().getString(),
                        name,
                        type),
                false
        );
        return 1;
    }

    public static int executeSet(ServerCommandSource source, Entity target, String path, String valueStr) {
        if (!(target instanceof LivingEntity living)) {
            source.sendError(Text.translatable("snbtmodify.error.no_living_entity"));
            return 0;
        }

        ItemStack stack = living.getMainHandStack();
        if (stack.isEmpty()) {
            source.sendError(Text.translatable("snbtmodify.error.empty_hand"));
            return 0;
        }

        NbtComponent oldComp = getOrCreateComponent(stack);
        NbtCompound root = oldComp.copyNbt();

        NbtElement value;
        try {
            value = NbtInt.of(Integer.parseInt(valueStr));
        } catch (NumberFormatException e1) {
            try {
                value = NbtFloat.of(Float.parseFloat(valueStr));
            } catch (NumberFormatException e2) {
                if (valueStr.equalsIgnoreCase("true") || valueStr.equalsIgnoreCase("false")) {
                    value = NbtByte.of(Boolean.parseBoolean(valueStr) ? (byte) 1 : (byte) 0);
                } else {
                    try {
                        value = parseSnbt(valueStr);
                    } catch (Exception e3) {
                        value = NbtString.of(valueStr);
                    }
                }
            }
        }

        setByPath(root, path, value);
        stack.set(DataComponentTypes.CUSTOM_DATA, NbtComponent.of(root));

        source.sendFeedback(
                () -> Text.translatable("snbtmodify.custom_data.set.success",
                        target.getName().getString(),
                        path),
                false
        );
        return 1;
    }

    public static int executeRemove(ServerCommandSource source, Entity target, String path) {
        if (!(target instanceof LivingEntity living)) {
            source.sendError(Text.translatable("snbtmodify.error.no_living_entity"));
            return 0;
        }

        ItemStack stack = living.getMainHandStack();
        if (stack.isEmpty()) {
            source.sendError(Text.translatable("snbtmodify.error.empty_hand"));
            return 0;
        }

        NbtComponent oldComp = getOrCreateComponent(stack);
        NbtCompound root = oldComp.copyNbt();

        boolean removed = removeByPath(root, path);
        if (!removed) {
            source.sendError(Text.translatable("snbtmodify.custom_data.remove.not_found", path));
            return 0;
        }

        stack.set(DataComponentTypes.CUSTOM_DATA, NbtComponent.of(root));

        source.sendFeedback(
                () -> Text.translatable("snbtmodify.custom_data.remove.success",
                        target.getName().getString(),
                        path),
                false
        );
        return 1;
    }

    public static int executeGet(ServerCommandSource source, Entity target, String path) {
        if (!(target instanceof LivingEntity living)) {
            source.sendError(Text.translatable("snbtmodify.error.no_living_entity"));
            return 0;
        }

        ItemStack stack = living.getMainHandStack();
        if (stack.isEmpty()) {
            source.sendError(Text.translatable("snbtmodify.error.empty_hand"));
            return 0;
        }

        NbtComponent oldComp = getOrCreateComponent(stack);
        NbtCompound root = oldComp.copyNbt();

        NbtElement element = getByPath(root, path);
        if (element == null) {
            source.sendError(Text.translatable("snbtmodify.custom_data.get.not_found", path));
            return 0;
        }

        String valueStr = element.asString().orElse(element.toString());
        source.sendFeedback(
                () -> Text.translatable("snbtmodify.custom_data.get.success",
                        target.getName().getString(),
                        path,
                        valueStr),
                false
        );
        return 1;
    }
}