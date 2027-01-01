package com.snbt.nbt.cmd.command;

import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.snbt.nbt.cmd.argument.*;
import com.snbt.nbt.cmd.procedure.snbt.item.*;
import com.snbt.nbt.cmd.procedure.snbt.entity.*;
import com.snbt.nbt.cmd.procedure.EmptyProcedure;
import com.snbt.nbt.cmd.procedure.SnbtGetProcedure;

import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.command.argument.*;
import net.minecraft.component.ComponentType;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.TypedEntityData;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;

import java.util.Objects;

public final class SnbtModifyCommand {
    private SnbtModifyCommand() {}

        private static final String[] DYE_COLORS = {
            "white", "orange", "magenta", "light_blue", "yellow", "lime",
            "pink", "gray", "light_gray", "cyan", "purple", "blue",
            "brown", "green", "red", "black"
    };

    private static String fullId(String shortName) {
        return shortName.contains(":") ? shortName : "minecraft:" + shortName;
    }

    private static com.mojang.brigadier.builder.LiteralArgumentBuilder<ServerCommandSource> enumVariant(
            String shortName, String... values) {
        String full = fullId(shortName);
        return CommandManager.literal(shortName + "=")
                .then(CommandManager.argument("value", StringArgumentType.word())
                        .suggests((ctx, b) -> {
                            for (String v : values) b.suggest(v);
                            return b.buildFuture();
                        })
                        .executes(ctx -> {
                            Entity target = EntityArgumentType.getEntity(ctx, "target");
                            String v = StringArgumentType.getString(ctx, "value");
                            return EntityVariantProcedure.execute(ctx.getSource(), target, full, v);
                        }));
    }

    private static com.mojang.brigadier.builder.LiteralArgumentBuilder<ServerCommandSource> idVariant(
            String shortName) {
        String full = fullId(shortName);
        return CommandManager.literal(shortName + "=")
                .then(CommandManager.argument("value", IdentifierArgumentType.identifier())
                        .executes(ctx -> {
                            Entity target = EntityArgumentType.getEntity(ctx, "target");
                            Identifier id = ctx.getArgument("value", Identifier.class);
                            return EntityVariantProcedure.execute(ctx.getSource(), target, full, id.toString());
                        }));
    }

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            dispatcher.register(
                CommandManager.literal("snbt")
                    .then(CommandManager.literal("modify")
                        .then(CommandManager.argument("target", EntityArgumentType.entity())
                            .then(CommandManager.literal("item")
                                // ===== item_model= =====
                                .then(CommandManager.literal("item_model=")
                                    .then(CommandManager.argument("item", ItemStackArgumentType.itemStack(registryAccess))
                                        .executes(ctx -> {
                                            Entity target = EntityArgumentType.getEntity(ctx, "target");
                                            ItemStackArgument arg = ItemStackArgumentType.getItemStackArgument(ctx, "item");
                                            String id = Registries.ITEM.getId(arg.getItem()).toString();
                                            return ItemModelProcedure.execute(ctx.getSource(), target, id);
                                        })))

                                // ===== damage= =====
                                .then(CommandManager.literal("damage=")
                                    .then(CommandManager.argument("amount", IntegerArgumentType.integer(0, Integer.MAX_VALUE))
                                        .executes(ctx -> {
                                            Entity target = EntityArgumentType.getEntity(ctx, "target");
                                            int amount = IntegerArgumentType.getInteger(ctx, "amount");
                                            return DamageProcedure.execute(ctx.getSource(), target, amount);
                                        })))

                                // ===== max_damage= =====
                                .then(CommandManager.literal("max_damage=")
                                    .then(CommandManager.argument("amount", IntegerArgumentType.integer(0, Integer.MAX_VALUE))
                                        .executes(ctx -> {
                                            Entity target = EntityArgumentType.getEntity(ctx, "target");
                                            int amount = IntegerArgumentType.getInteger(ctx, "amount");
                                            return MaxDamageProcedure.execute(ctx.getSource(), target, amount);
                                        })))

                                // ===== max_stack_size= =====
                                .then(CommandManager.literal("max_stack_size=")
                                    .then(CommandManager.argument("amount", IntegerArgumentType.integer(1, 99))
                                        .executes(ctx -> {
                                            Entity target = EntityArgumentType.getEntity(ctx, "target");
                                            int amount = IntegerArgumentType.getInteger(ctx, "amount");
                                            return MaxStackSizeProcedure.execute(ctx.getSource(), target, amount);
                                        })))

                                // ===== rarity= =====
                                .then(CommandManager.literal("rarity=")
                                    .then(CommandManager.argument("level", StringArgumentType.word())
                                        .suggests((ctx, b) -> { b.suggest("common"); b.suggest("uncommon"); b.suggest("rare"); b.suggest("epic"); return b.buildFuture(); })
                                        .executes(ctx -> {
                                            Entity target = EntityArgumentType.getEntity(ctx, "target");
                                            String level = StringArgumentType.getString(ctx, "level");
                                            return RarityProcedure.execute(ctx.getSource(), target, level);
                                        })))

                                // ===== damage_type= =====
                                .then(CommandManager.literal("damage_type=")
                                    .then(CommandManager.argument("type", IdentifierArgumentType.identifier())
                                        .suggests(DamageTypeSuggestionProvider.INSTANCE)
                                        .executes(ctx -> {
                                            Entity target = EntityArgumentType.getEntity(ctx, "target");
                                            Identifier id = ctx.getArgument("type", Identifier.class);
                                            return DamageTypeProcedure.execute(ctx.getSource(), target, id);
                                        })))

                                // ===== item_name= =====
                                .then(CommandManager.literal("item_name=")
                                    .then(CommandManager.argument("text", TextArgumentType.text(registryAccess))
                                        .executes(ctx -> {
                                            Entity target = EntityArgumentType.getEntity(ctx, "target");
                                            Text text = TextArgumentType.getTextArgument(ctx, "text");
                                            return ItemNameProcedure.executeItemName(ctx.getSource(), target, text);
                                        })))

                                // ===== custom_name= =====
                                .then(CommandManager.literal("custom_name=")
                                    .then(CommandManager.argument("text", TextArgumentType.text(registryAccess))
                                        .executes(ctx -> {
                                            Entity target = EntityArgumentType.getEntity(ctx, "target");
                                            Text text = TextArgumentType.getTextArgument(ctx, "text");
                                            return ItemNameProcedure.executeCustomName(ctx.getSource(), target, text);
                                        })))

                                // ===== can_place_on= =====
                                .then(CommandManager.literal("can_place_on=")
                                    .then(CommandManager.literal("add")
                                        .then(CommandManager.argument("block", IdentifierArgumentType.identifier())
                                            .suggests(BlockSuggestionProvider.INSTANCE)
                                            .executes(ctx -> {
                                                Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                Identifier id = ctx.getArgument("block", Identifier.class);
                                                return CanPlaceOnProcedure.executeAdd(ctx.getSource(), target, id);
                                            })))
                                    .then(CommandManager.literal("remove")
                                        .then(CommandManager.argument("block", IdentifierArgumentType.identifier())
                                            .suggests(BlockSuggestionProvider.INSTANCE)
                                            .executes(ctx -> {
                                                Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                Identifier id = ctx.getArgument("block", Identifier.class);
                                                return CanPlaceOnProcedure.executeRemove(ctx.getSource(), target, id);
                                            }))))

                                // ===== can_break= =====
                                .then(CommandManager.literal("can_break=")
                                    .then(CommandManager.literal("add")
                                        .then(CommandManager.argument("block", IdentifierArgumentType.identifier())
                                            .suggests(BlockSuggestionProvider.INSTANCE)
                                            .executes(ctx -> {
                                                Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                Identifier id = ctx.getArgument("block", Identifier.class);
                                                return CanBreakProcedure.executeAdd(ctx.getSource(), target, id);
                                            })))
                                    .then(CommandManager.literal("remove")
                                        .then(CommandManager.argument("block", IdentifierArgumentType.identifier())
                                            .suggests(BlockSuggestionProvider.INSTANCE)
                                            .executes(ctx -> {
                                                Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                Identifier id = ctx.getArgument("block", Identifier.class);
                                                return CanBreakProcedure.executeRemove(ctx.getSource(), target, id);
                                            }))))

                                // ===== enchantment_glint_override= =====
                                .then(CommandManager.literal("enchantment_glint_override=")
                                    .then(CommandManager.argument("value", BoolArgumentType.bool())
                                        .executes(ctx -> {
                                            Entity target = EntityArgumentType.getEntity(ctx, "target");
                                            boolean v = BoolArgumentType.getBool(ctx, "value");
                                            return EnchantmentGlintOverrideProcedure.execute(ctx.getSource(), target, v);
                                        })))

                                // ===== glider= =====
                                .then(CommandManager.literal("glider=")
                                    .then(CommandManager.argument("value", BoolArgumentType.bool())
                                        .executes(ctx -> {
                                            Entity target = EntityArgumentType.getEntity(ctx, "target");
                                            boolean v = BoolArgumentType.getBool(ctx, "value");
                                            return GliderProcedure.execute(ctx.getSource(), target, v);
                                        })))

                                // ===== unbreakable= =====
                                .then(CommandManager.literal("unbreakable=")
                                    .then(CommandManager.argument("value", BoolArgumentType.bool())
                                        .executes(ctx -> {
                                            Entity target = EntityArgumentType.getEntity(ctx, "target");
                                            boolean v = BoolArgumentType.getBool(ctx, "value");
                                            return UnbreakableProcedure.execute(ctx.getSource(), target, v);
                                        })))

                                // ===== use_cooldown= =====
                                .then(CommandManager.literal("use_cooldown=")
                                    .then(CommandManager.literal("seconds")
                                        .then(CommandManager.argument("seconds", FloatArgumentType.floatArg(0.01f, Float.MAX_VALUE))
                                            .executes(ctx -> {
                                                Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                float s = FloatArgumentType.getFloat(ctx, "seconds");
                                                return UseCooldownProcedure.executeSeconds(ctx.getSource(), target, s);
                                            })))
                                    .then(CommandManager.literal("cooldown_group")
                                        .then(CommandManager.literal("set")
                                            .then(CommandManager.argument("group", StringArgumentType.word())
                                                .executes(ctx -> {
                                                    Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                    String g = StringArgumentType.getString(ctx, "group");
                                                    return UseCooldownProcedure.executeGroupSet(ctx.getSource(), target, g);
                                                })))
                                        .then(CommandManager.literal("remove")
                                            .executes(ctx -> {
                                                Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                return UseCooldownProcedure.executeGroupRemove(ctx.getSource(), target);
                                            }))))

                                // ===== potion_contents= =====
                                .then(CommandManager.literal("potion_contents=")
                                    .then(CommandManager.literal("potion")
                                        .then(CommandManager.argument("potion", IdentifierArgumentType.identifier())
                                            .suggests(PotionSuggestionProvider.INSTANCE)
                                            .executes(ctx -> {
                                                Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                Identifier id = ctx.getArgument("potion", Identifier.class);
                                                return PotionContentsProcedure.executePotion(ctx.getSource(), target, id);
                                            })))
                                    .then(CommandManager.literal("custom")
                                        .then(CommandManager.literal("color")
                                            .then(CommandManager.argument("hex", StringArgumentType.word())
                                                .suggests(HexColorSuggestionProvider.INSTANCE)
                                                .executes(ctx -> {
                                                    Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                    String hex = StringArgumentType.getString(ctx, "hex").toLowerCase();
                                                    if (hex.length() != 6) {
                                                        ctx.getSource().sendError(Text.translatable(
                                                                "snbtmodify.error.invalid_hex_color", hex));
                                                        return 0;
                                                    }
                                                    int color;
                                                    try {
                                                        color = Integer.parseInt(hex, 16);
                                                    } catch (NumberFormatException e) {
                                                        ctx.getSource().sendError(Text.translatable(
                                                                "snbtmodify.error.invalid_hex_color", hex));
                                                        return 0;
                                                    }
                                                    return PotionContentsProcedure.executeCustomColor(
                                                            ctx.getSource(), target, color);
                                                })))
                                        .then(CommandManager.literal("effects")
                                            .then(CommandManager.literal("add")
                                                .then(CommandManager.argument("effect", IdentifierArgumentType.identifier())
                                                    .suggests(StatusEffectSuggestionProvider.INSTANCE)
                                                    .then(CommandManager.argument("amplifier", IntegerArgumentType.integer(0, 255))
                                                        .then(CommandManager.argument("duration", IntegerArgumentType.integer(0, Integer.MAX_VALUE))
                                                            .then(CommandManager.argument("show_icon", BoolArgumentType.bool())
                                                                .then(CommandManager.argument("show_particle", BoolArgumentType.bool())
                                                                    .then(CommandManager.argument("ambient", BoolArgumentType.bool())
                                                                        .executes(ctx -> {
                                                                            Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                                            Identifier id = ctx.getArgument("effect", Identifier.class);
                                                                            int amp = IntegerArgumentType.getInteger(ctx, "amplifier");
                                                                            int dur = IntegerArgumentType.getInteger(ctx, "duration");
                                                                            boolean si = BoolArgumentType.getBool(ctx, "show_icon");
                                                                            boolean sp = BoolArgumentType.getBool(ctx, "show_particle");
                                                                            boolean amb = BoolArgumentType.getBool(ctx, "ambient");
                                                                            return PotionContentsProcedure.executeEffectsAdd(ctx.getSource(), target, id, amp, dur, si, sp, amb);
                                                                        }))))))))
                                            .then(CommandManager.literal("remove")
                                                .then(CommandManager.argument("effect", IdentifierArgumentType.identifier())
                                                    .suggests(StatusEffectSuggestionProvider.INSTANCE)
                                                    .executes(ctx -> {
                                                        Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                        Identifier id = ctx.getArgument("effect", Identifier.class);
                                                        return PotionContentsProcedure.executeEffectsRemove(ctx.getSource(), target, id);
                                                    }))))))

                                // ===== tool_display= =====
                                .then(CommandManager.literal("tool_display=")
                                    .then(CommandManager.literal("hide_tooltip")
                                        .then(CommandManager.argument("value", BoolArgumentType.bool())
                                            .executes(ctx -> {
                                                Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                boolean v = BoolArgumentType.getBool(ctx, "value");
                                                return ToolDisplayProcedure.executeHideTooltip(ctx.getSource(), target, v);
                                            })))
                                    .then(CommandManager.literal("hidden_components")
                                        .then(CommandManager.literal("add")
                                            .then(CommandManager.argument("component", IdentifierArgumentType.identifier())
                                                .suggests(ComponentSuggestionProvider.INSTANCE)
                                                .executes(ctx -> {
                                                    Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                    Identifier id = ctx.getArgument("component", Identifier.class);
                                                    return ToolDisplayProcedure.executeHiddenComponentsAdd(ctx.getSource(), target, id);
                                                })))
                                        .then(CommandManager.literal("remove")
                                            .then(CommandManager.argument("component", IdentifierArgumentType.identifier())
                                                .suggests(ComponentSuggestionProvider.INSTANCE)
                                                .executes(ctx -> {
                                                    Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                    Identifier id = ctx.getArgument("component", Identifier.class);
                                                    return ToolDisplayProcedure.executeHiddenComponentsRemove(ctx.getSource(), target, id);
                                                })))))

                                // ===== custom_data= =====
                                .then(CommandManager.literal("custom_data=")
                                    .then(CommandManager.literal("create")
                                        .then(CommandManager.argument("name", StringArgumentType.word())
                                            .then(CommandManager.argument("type", StringArgumentType.word())
                                                .suggests((ctx, b) -> { b.suggest("integer"); b.suggest("float"); b.suggest("boolean"); b.suggest("string"); b.suggest("json"); return b.buildFuture(); })
                                                .then(CommandManager.argument("value", StringArgumentType.greedyString())
                                                    .executes(ctx -> {
                                                        Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                        String name = StringArgumentType.getString(ctx, "name");
                                                        String type = StringArgumentType.getString(ctx, "type");
                                                        String value = StringArgumentType.getString(ctx, "value");
                                                        return CustomDataProcedure.executeCreate(ctx.getSource(), target, name, type, value);
                                                    })))))
                                    .then(CommandManager.literal("set")
                                        .then(CommandManager.argument("path", StringArgumentType.word())
                                            .then(CommandManager.argument("value", StringArgumentType.greedyString())
                                                .executes(ctx -> {
                                                    Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                    String path = StringArgumentType.getString(ctx, "path");
                                                    String value = StringArgumentType.getString(ctx, "value");
                                                    return CustomDataProcedure.executeSet(ctx.getSource(), target, path, value);
                                                }))))
                                    .then(CommandManager.literal("remove")
                                        .then(CommandManager.argument("path", StringArgumentType.word())
                                            .executes(ctx -> {
                                                Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                String path = StringArgumentType.getString(ctx, "path");
                                                return CustomDataProcedure.executeRemove(ctx.getSource(), target, path);
                                            })))
                                    .then(CommandManager.literal("get")
                                        .then(CommandManager.argument("path", StringArgumentType.word())
                                            .executes(ctx -> {
                                                Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                String path = StringArgumentType.getString(ctx, "path");
                                                return CustomDataProcedure.executeGet(ctx.getSource(), target, path);
                                            }))))

                                // ===== attack_range= =====
                                .then(CommandManager.literal("attack_range=")
                                    .then(CommandManager.argument("property", StringArgumentType.word())
                                        .suggests((ctx, b) -> { b.suggest("min_reach"); b.suggest("max_reach"); b.suggest("min_creative_reach"); b.suggest("max_creative_reach"); b.suggest("hitbox_margin"); b.suggest("mob_factor"); return b.buildFuture(); })
                                        .then(CommandManager.literal("set")
                                            .then(CommandManager.argument("value", FloatArgumentType.floatArg(0.0f, Float.MAX_VALUE))
                                                .executes(ctx -> {
                                                    Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                    String prop = StringArgumentType.getString(ctx, "property");
                                                    float v = FloatArgumentType.getFloat(ctx, "value");
                                                    AttackRangeProcedure.Property p = parseProperty(prop);
                                                    if (p == null) { ctx.getSource().sendError(Text.translatable("snbtmodify.error.invalid_property", prop)); return 0; }
                                                    return AttackRangeProcedure.executeSet(ctx.getSource(), target, p, v);
                                                })))
                                        .then(CommandManager.literal("reset")
                                            .executes(ctx -> {
                                                Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                String prop = StringArgumentType.getString(ctx, "property");
                                                AttackRangeProcedure.Property p = parseProperty(prop);
                                                if (p == null) { ctx.getSource().sendError(Text.translatable("snbtmodify.error.invalid_property", prop)); return 0; }
                                                return AttackRangeProcedure.executeReset(ctx.getSource(), target, p);
                                            }))))

                                // ===== enchantments= =====
                                .then(CommandManager.literal("enchantments=")
                                    .then(CommandManager.literal("add")
                                        .then(CommandManager.argument("enchantment", IdentifierArgumentType.identifier())
                                            .suggests(EnchantmentSuggestionProvider.INSTANCE)
                                            .then(CommandManager.argument("level", IntegerArgumentType.integer(1, 255))
                                                .executes(ctx -> {
                                                    Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                    Identifier id = ctx.getArgument("enchantment", Identifier.class);
                                                    int lv = IntegerArgumentType.getInteger(ctx, "level");
                                                    return EnchantmentsProcedure.executeAdd(ctx.getSource(), target, id, lv);
                                                }))))
                                    .then(CommandManager.literal("set")
                                        .then(CommandManager.argument("enchantment", IdentifierArgumentType.identifier())
                                            .suggests(EnchantmentSuggestionProvider.INSTANCE)
                                            .then(CommandManager.argument("level", IntegerArgumentType.integer(1, 255))
                                                .executes(ctx -> {
                                                    Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                    Identifier id = ctx.getArgument("enchantment", Identifier.class);
                                                    int lv = IntegerArgumentType.getInteger(ctx, "level");
                                                    return EnchantmentsProcedure.executeSet(ctx.getSource(), target, id, lv);
                                                }))))
                                    .then(CommandManager.literal("remove")
                                        .then(CommandManager.argument("enchantment", IdentifierArgumentType.identifier())
                                            .suggests(EnchantmentSuggestionProvider.INSTANCE)
                                            .then(CommandManager.argument("level", IntegerArgumentType.integer(1, 255))
                                                .executes(ctx -> {
                                                    Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                    Identifier id = ctx.getArgument("enchantment", Identifier.class);
                                                    int lv = IntegerArgumentType.getInteger(ctx, "level");
                                                    return EnchantmentsProcedure.executeRemoveLevel(ctx.getSource(), target, id, lv);
                                                }))))
                                    .then(CommandManager.literal("delete")
                                        .then(CommandManager.argument("enchantment", IdentifierArgumentType.identifier())
                                            .suggests(EnchantmentSuggestionProvider.INSTANCE)
                                            .executes(ctx -> {
                                                Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                Identifier id = ctx.getArgument("enchantment", Identifier.class);
                                                return EnchantmentsProcedure.executeDelete(ctx.getSource(), target, id);
                                            }))))

                                // ===== stored_enchantments= =====
                                .then(CommandManager.literal("stored_enchantments=")
                                    .then(CommandManager.literal("add")
                                        .then(CommandManager.argument("enchantment", IdentifierArgumentType.identifier())
                                            .suggests(EnchantmentSuggestionProvider.INSTANCE)
                                            .then(CommandManager.argument("level", IntegerArgumentType.integer(1, 255))
                                                .executes(ctx -> {
                                                    Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                    Identifier id = ctx.getArgument("enchantment", Identifier.class);
                                                    int lv = IntegerArgumentType.getInteger(ctx, "level");
                                                    return StoredEnchantmentsProcedure.executeAdd(ctx.getSource(), target, id, lv);
                                                }))))
                                    .then(CommandManager.literal("set")
                                        .then(CommandManager.argument("enchantment", IdentifierArgumentType.identifier())
                                            .suggests(EnchantmentSuggestionProvider.INSTANCE)
                                            .then(CommandManager.argument("level", IntegerArgumentType.integer(1, 255))
                                                .executes(ctx -> {
                                                    Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                    Identifier id = ctx.getArgument("enchantment", Identifier.class);
                                                    int lv = IntegerArgumentType.getInteger(ctx, "level");
                                                    return StoredEnchantmentsProcedure.executeSet(ctx.getSource(), target, id, lv);
                                                }))))
                                    .then(CommandManager.literal("remove")
                                        .then(CommandManager.argument("enchantment", IdentifierArgumentType.identifier())
                                            .suggests(EnchantmentSuggestionProvider.INSTANCE)
                                            .then(CommandManager.argument("level", IntegerArgumentType.integer(1, 255))
                                                .executes(ctx -> {
                                                    Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                    Identifier id = ctx.getArgument("enchantment", Identifier.class);
                                                    int lv = IntegerArgumentType.getInteger(ctx, "level");
                                                    return StoredEnchantmentsProcedure.executeRemoveLevel(ctx.getSource(), target, id, lv);
                                                }))))
                                    .then(CommandManager.literal("delete")
                                        .then(CommandManager.argument("enchantment", IdentifierArgumentType.identifier())
                                            .suggests(EnchantmentSuggestionProvider.INSTANCE)
                                            .executes(ctx -> {
                                                Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                Identifier id = ctx.getArgument("enchantment", Identifier.class);
                                                return StoredEnchantmentsProcedure.executeDelete(ctx.getSource(), target, id);
                                            }))))

                                // ===== container= =====
                                .then(CommandManager.literal("container=")
                                    .then(CommandManager.literal("set")
                                        .then(CommandManager.argument("slot", IntegerArgumentType.integer(0, 26))
                                            .then(CommandManager.argument("item", ItemStackArgumentType.itemStack(registryAccess))
                                                .then(CommandManager.argument("count", IntegerArgumentType.integer(1, 99))
                                                    .executes(ctx -> {
                                                        Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                        int slot = IntegerArgumentType.getInteger(ctx, "slot");
                                                        ItemStackArgument arg = ItemStackArgumentType.getItemStackArgument(ctx, "item");
                                                        int count = IntegerArgumentType.getInteger(ctx, "count");
                                                        ItemStack stack = arg.createStack(count, false);
                                                        return ContainerProcedure.executeSet(ctx.getSource(), target, slot, stack);
                                                    }))))))

                                // ===== container_loot= =====
                                .then(CommandManager.literal("container_loot=")
                                    .then(CommandManager.literal("seed")
                                        .then(CommandManager.argument("seed", IntegerArgumentType.integer())
                                            .executes(ctx -> {
                                                Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                int seed = IntegerArgumentType.getInteger(ctx, "seed");
                                                return ContainerLootProcedure.executeSeed(ctx.getSource(), target, seed);
                                            })))
                                    .then(CommandManager.literal("loot_table")
                                        .then(CommandManager.argument("loot_table", IdentifierArgumentType.identifier())
                                            .suggests(LootTableSuggestionProvider.INSTANCE)
                                            .executes(ctx -> {
                                                Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                Identifier id = ctx.getArgument("loot_table", Identifier.class);
                                                return ContainerLootProcedure.executeLootTable(ctx.getSource(), target, id);
                                            }))))

                                // ===== lore= =====
                                .then(CommandManager.literal("lore=")
                                    .then(CommandManager.literal("add")
                                        .then(CommandManager.literal("left")
                                            .then(CommandManager.literal("compared").then(CommandManager.literal("to")
                                                .then(CommandManager.argument("index", IntegerArgumentType.integer())
                                                    .then(CommandManager.argument("text", TextArgumentType.text(registryAccess))
                                                        .executes(ctx -> {
                                                            Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                            int i = IntegerArgumentType.getInteger(ctx, "index");
                                                            Text t = TextArgumentType.getTextArgument(ctx, "text");
                                                            return LoreProcedure.executeAddComparedTo(ctx.getSource(), target, true, i, t);
                                                        }))))))
                                        .then(CommandManager.literal("right")
                                            .then(CommandManager.literal("compared").then(CommandManager.literal("to")
                                                .then(CommandManager.argument("index", IntegerArgumentType.integer())
                                                    .then(CommandManager.argument("text", TextArgumentType.text(registryAccess))
                                                        .executes(ctx -> {
                                                            Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                            int i = IntegerArgumentType.getInteger(ctx, "index");
                                                            Text t = TextArgumentType.getTextArgument(ctx, "text");
                                                            return LoreProcedure.executeAddComparedTo(ctx.getSource(), target, false, i, t);
                                                        }))))))
                                        .then(CommandManager.literal("frontmost")
                                            .then(CommandManager.argument("text", TextArgumentType.text(registryAccess))
                                                .executes(ctx -> {
                                                    Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                    Text t = TextArgumentType.getTextArgument(ctx, "text");
                                                    return LoreProcedure.executeAddFrontmost(ctx.getSource(), target, t);
                                                })))
                                        .then(CommandManager.literal("backmost")
                                            .then(CommandManager.argument("text", TextArgumentType.text(registryAccess))
                                                .executes(ctx -> {
                                                    Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                    Text t = TextArgumentType.getTextArgument(ctx, "text");
                                                    return LoreProcedure.executeAddBackmost(ctx.getSource(), target, t);
                                                }))))
                                    .then(CommandManager.literal("remove")
                                        .then(CommandManager.argument("index", IntegerArgumentType.integer())
                                            .executes(ctx -> {
                                                Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                int i = IntegerArgumentType.getInteger(ctx, "index");
                                                return LoreProcedure.executeRemove(ctx.getSource(), target, i);
                                            }))))

                                // ===== bundle_contents= =====
                                .then(CommandManager.literal("bundle_contents=")
                                    .then(CommandManager.literal("add")
                                        .then(CommandManager.literal("left")
                                            .then(CommandManager.literal("compared").then(CommandManager.literal("to")
                                                .then(CommandManager.argument("index", IntegerArgumentType.integer())
                                                    .then(CommandManager.argument("item", ItemStackArgumentType.itemStack(registryAccess))
                                                        .then(CommandManager.argument("count", IntegerArgumentType.integer(1, 99))
                                                            .executes(ctx -> {
                                                                Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                                int idx = IntegerArgumentType.getInteger(ctx, "index");
                                                                ItemStackArgument arg = ItemStackArgumentType.getItemStackArgument(ctx, "item");
                                                                int count = IntegerArgumentType.getInteger(ctx, "count");
                                                                ItemStack stack = arg.createStack(1, false);
                                                                return BundleContentsProcedure.executeAddComparedTo(ctx.getSource(), target, true, idx, stack, count);
                                                            })))))))
                                        .then(CommandManager.literal("right")
                                            .then(CommandManager.literal("compared").then(CommandManager.literal("to")
                                                .then(CommandManager.argument("index", IntegerArgumentType.integer())
                                                    .then(CommandManager.argument("item", ItemStackArgumentType.itemStack(registryAccess))
                                                        .then(CommandManager.argument("count", IntegerArgumentType.integer(1, 99))
                                                            .executes(ctx -> {
                                                                Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                                int idx = IntegerArgumentType.getInteger(ctx, "index");
                                                                ItemStackArgument arg = ItemStackArgumentType.getItemStackArgument(ctx, "item");
                                                                int count = IntegerArgumentType.getInteger(ctx, "count");
                                                                ItemStack stack = arg.createStack(1, false);
                                                                return BundleContentsProcedure.executeAddComparedTo(ctx.getSource(), target, false, idx, stack, count);
                                                            })))))))
                                        .then(CommandManager.literal("frontmost")
                                            .then(CommandManager.argument("item", ItemStackArgumentType.itemStack(registryAccess))
                                                .then(CommandManager.argument("count", IntegerArgumentType.integer(1, 99))
                                                    .executes(ctx -> {
                                                        Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                        ItemStackArgument arg = ItemStackArgumentType.getItemStackArgument(ctx, "item");
                                                        int count = IntegerArgumentType.getInteger(ctx, "count");
                                                        ItemStack stack = arg.createStack(1, false);
                                                        return BundleContentsProcedure.executeAddFrontmost(ctx.getSource(), target, stack, count);
                                                    }))))
                                        .then(CommandManager.literal("backmost")
                                            .then(CommandManager.argument("item", ItemStackArgumentType.itemStack(registryAccess))
                                                .then(CommandManager.argument("count", IntegerArgumentType.integer(1, 99))
                                                    .executes(ctx -> {
                                                        Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                        ItemStackArgument arg = ItemStackArgumentType.getItemStackArgument(ctx, "item");
                                                        int count = IntegerArgumentType.getInteger(ctx, "count");
                                                        ItemStack stack = arg.createStack(1, false);
                                                        return BundleContentsProcedure.executeAddBackmost(ctx.getSource(), target, stack, count);
                                                    })))))
                                    .then(CommandManager.literal("remove")
                                        .then(CommandManager.argument("index", IntegerArgumentType.integer())
                                            .executes(ctx -> {
                                                Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                int idx = IntegerArgumentType.getInteger(ctx, "index");
                                                return BundleContentsProcedure.executeRemove(ctx.getSource(), target, idx);
                                            }))))

                                // ===== charged_projectiles= =====
                                .then(CommandManager.literal("charged_projectiles=")
                                    .then(CommandManager.literal("add")
                                        .then(CommandManager.literal("left")
                                            .then(CommandManager.literal("compared").then(CommandManager.literal("to")
                                                .then(CommandManager.argument("index", IntegerArgumentType.integer())
                                                    .then(CommandManager.argument("item", ItemStackArgumentType.itemStack(registryAccess))
                                                        .then(CommandManager.argument("count", IntegerArgumentType.integer(1, 99))
                                                            .executes(ctx -> {
                                                                Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                                int idx = IntegerArgumentType.getInteger(ctx, "index");
                                                                ItemStackArgument arg = ItemStackArgumentType.getItemStackArgument(ctx, "item");
                                                                int count = IntegerArgumentType.getInteger(ctx, "count");
                                                                ItemStack stack = arg.createStack(1, false);
                                                                return ChargedProjectilesProcedure.executeAddComparedTo(ctx.getSource(), target, true, idx, stack, count);
                                                            })))))))
                                        .then(CommandManager.literal("right")
                                            .then(CommandManager.literal("compared").then(CommandManager.literal("to")
                                                .then(CommandManager.argument("index", IntegerArgumentType.integer())
                                                    .then(CommandManager.argument("item", ItemStackArgumentType.itemStack(registryAccess))
                                                        .then(CommandManager.argument("count", IntegerArgumentType.integer(1, 99))
                                                            .executes(ctx -> {
                                                                Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                                int idx = IntegerArgumentType.getInteger(ctx, "index");
                                                                ItemStackArgument arg = ItemStackArgumentType.getItemStackArgument(ctx, "item");
                                                                int count = IntegerArgumentType.getInteger(ctx, "count");
                                                                ItemStack stack = arg.createStack(1, false);
                                                                return ChargedProjectilesProcedure.executeAddComparedTo(ctx.getSource(), target, false, idx, stack, count);
                                                            })))))))
                                        .then(CommandManager.literal("frontmost")
                                            .then(CommandManager.argument("item", ItemStackArgumentType.itemStack(registryAccess))
                                                .then(CommandManager.argument("count", IntegerArgumentType.integer(1, 99))
                                                    .executes(ctx -> {
                                                        Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                        ItemStackArgument arg = ItemStackArgumentType.getItemStackArgument(ctx, "item");
                                                        int count = IntegerArgumentType.getInteger(ctx, "count");
                                                        ItemStack stack = arg.createStack(1, false);
                                                        return ChargedProjectilesProcedure.executeAddFrontmost(ctx.getSource(), target, stack, count);
                                                    }))))
                                        .then(CommandManager.literal("backmost")
                                            .then(CommandManager.argument("item", ItemStackArgumentType.itemStack(registryAccess))
                                                .then(CommandManager.argument("count", IntegerArgumentType.integer(1, 99))
                                                    .executes(ctx -> {
                                                        Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                        ItemStackArgument arg = ItemStackArgumentType.getItemStackArgument(ctx, "item");
                                                        int count = IntegerArgumentType.getInteger(ctx, "count");
                                                        ItemStack stack = arg.createStack(1, false);
                                                        return ChargedProjectilesProcedure.executeAddBackmost(ctx.getSource(), target, stack, count);
                                                    })))))
                                    .then(CommandManager.literal("remove")
                                        .then(CommandManager.argument("index", IntegerArgumentType.integer())
                                            .executes(ctx -> {
                                                Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                int idx = IntegerArgumentType.getInteger(ctx, "index");
                                                return ChargedProjectilesProcedure.executeRemove(ctx.getSource(), target, idx);
                                            }))))

                                // ===== repairable= =====
                                .then(CommandManager.literal("repairable=")
                                    .then(CommandManager.literal("add")
                                        .then(CommandManager.argument("item", ItemStackArgumentType.itemStack(registryAccess))
                                            .executes(ctx -> {
                                                Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                Item item = ItemStackArgumentType.getItemStackArgument(ctx, "item").getItem();
                                                Identifier id = Registries.ITEM.getId(item);
                                                return RepairableProcedure.executeAdd(ctx.getSource(), target, id);
                                            })))
                                    .then(CommandManager.literal("remove")
                                        .then(CommandManager.argument("item", ItemStackArgumentType.itemStack(registryAccess))
                                            .executes(ctx -> {
                                                Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                Item item = ItemStackArgumentType.getItemStackArgument(ctx, "item").getItem();
                                                Identifier id = Registries.ITEM.getId(item);
                                                return RepairableProcedure.executeRemove(ctx.getSource(), target, id);
                                            })))
                                    .then(CommandManager.literal("remove_all")
                                        .executes(ctx -> {
                                            Entity target = EntityArgumentType.getEntity(ctx, "target");
                                            return RepairableProcedure.executeRemoveAll(ctx.getSource(), target);
                                        })))

                                // ===== death_protection= =====
                                .then(CommandManager.literal("death_protection=")
                                    .then(CommandManager.literal("apply_effects")
                                        .then(CommandManager.literal("probability")
                                            .then(CommandManager.argument("probability", FloatArgumentType.floatArg(0.0f, 1.0f))
                                                .executes(ctx -> {
                                                    Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                    float p = FloatArgumentType.getFloat(ctx, "probability");
                                                    return DeathProtectionProcedure.executeApplyEffectsProbability(ctx.getSource(), target, p);
                                                })))
                                        .then(CommandManager.literal("effects")
                                            .then(CommandManager.literal("add")
                                                .then(CommandManager.argument("effect", IdentifierArgumentType.identifier())
                                                    .suggests(StatusEffectSuggestionProvider.INSTANCE)
                                                    .then(CommandManager.argument("amplifier", IntegerArgumentType.integer(0, 255))
                                                        .then(CommandManager.argument("duration", StringArgumentType.word())
                                                            .suggests((ctx, b) -> { b.suggest("infinite"); return b.buildFuture(); })
                                                            .then(CommandManager.argument("show_icon", BoolArgumentType.bool())
                                                                .then(CommandManager.argument("show_particle", BoolArgumentType.bool())
                                                                    .then(CommandManager.argument("ambient", BoolArgumentType.bool())
                                                                        .executes(ctx -> {
                                                                            Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                                            Identifier id = ctx.getArgument("effect", Identifier.class);
                                                                            int amp = IntegerArgumentType.getInteger(ctx, "amplifier");
                                                                            String durStr = StringArgumentType.getString(ctx, "duration");
                                                                            int dur;
                                                                            if ("infinite".equalsIgnoreCase(durStr)) dur = -1;
                                                                            else { try { dur = Integer.parseInt(durStr); if (dur < 0) throw new NumberFormatException(); } catch (NumberFormatException e) { ctx.getSource().sendError(Text.translatable("snbtmodify.error.invalid_duration", durStr)); return 0; } }
                                                                            boolean si = BoolArgumentType.getBool(ctx, "show_icon");
                                                                            boolean sp = BoolArgumentType.getBool(ctx, "show_particle");
                                                                            boolean amb = BoolArgumentType.getBool(ctx, "ambient");
                                                                            return DeathProtectionProcedure.executeApplyEffectsAdd(ctx.getSource(), target, id, amp, dur, si, sp, amb);
                                                                        }))))))))
                                            .then(CommandManager.literal("remove")
                                                .then(CommandManager.argument("effect", IdentifierArgumentType.identifier())
                                                    .suggests(StatusEffectSuggestionProvider.INSTANCE)
                                                    .executes(ctx -> {
                                                        Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                        Identifier id = ctx.getArgument("effect", Identifier.class);
                                                        return DeathProtectionProcedure.executeApplyEffectsRemove(ctx.getSource(), target, id);
                                                    })))))
                                    .then(CommandManager.literal("remove_effects")
                                        .then(CommandManager.literal("add")
                                            .then(CommandManager.argument("effect", IdentifierArgumentType.identifier())
                                                .suggests(StatusEffectSuggestionProvider.INSTANCE)
                                                .executes(ctx -> {
                                                    Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                    Identifier id = ctx.getArgument("effect", Identifier.class);
                                                    return DeathProtectionProcedure.executeRemoveEffectsAdd(ctx.getSource(), target, id);
                                                })))
                                        .then(CommandManager.literal("remove")
                                            .then(CommandManager.argument("effect", IdentifierArgumentType.identifier())
                                                .suggests(StatusEffectSuggestionProvider.INSTANCE)
                                                .executes(ctx -> {
                                                    Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                    Identifier id = ctx.getArgument("effect", Identifier.class);
                                                    return DeathProtectionProcedure.executeRemoveEffectsRemove(ctx.getSource(), target, id);
                                                }))))
                                    .then(CommandManager.literal("clear_all_effects")
                                        .then(CommandManager.argument("logic", StringArgumentType.word())
                                            .suggests((ctx, b) -> { b.suggest("add"); b.suggest("remove"); return b.buildFuture(); })
                                            .executes(ctx -> {
                                                Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                String logic = StringArgumentType.getString(ctx, "logic");
                                                return DeathProtectionProcedure.executeClearAllEffects(ctx.getSource(), target, logic);
                                            })))
                                    .then(CommandManager.literal("play_sound")
                                        .then(CommandManager.literal("sound")
                                            .then(CommandManager.argument("sound", IdentifierArgumentType.identifier())
                                                .executes(ctx -> {
                                                    Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                    Identifier id = ctx.getArgument("sound", Identifier.class);
                                                    return DeathProtectionProcedure.executePlaySoundSound(ctx.getSource(), target, id);
                                                }))))
                                    .then(CommandManager.literal("teleport_randomly")
                                        .then(CommandManager.argument("diameter", FloatArgumentType.floatArg(0.0f, Float.MAX_VALUE))
                                            .executes(ctx -> {
                                                Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                float d = FloatArgumentType.getFloat(ctx, "diameter");
                                                return DeathProtectionProcedure.executeTeleportRandomly(ctx.getSource(), target, d);
                                            }))))

                                // ===== writable_book_content= =====
                                .then(CommandManager.literal("writable_book_content=")
                                    .then(CommandManager.literal("add")
                                        .then(CommandManager.literal("left")
                                            .then(CommandManager.literal("compared").then(CommandManager.literal("to")
                                                .then(CommandManager.argument("index", IntegerArgumentType.integer())
                                                    .then(CommandManager.argument("text", StringArgumentType.greedyString())
                                                        .executes(ctx -> {
                                                            Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                            int i = IntegerArgumentType.getInteger(ctx, "index");
                                                            String t = StringArgumentType.getString(ctx, "text");
                                                            return WritableBookContentProcedure.executeAddComparedTo(ctx.getSource(), target, true, i, t);
                                                        }))))))
                                        .then(CommandManager.literal("right")
                                            .then(CommandManager.literal("compared").then(CommandManager.literal("to")
                                                .then(CommandManager.argument("index", IntegerArgumentType.integer())
                                                    .then(CommandManager.argument("text", StringArgumentType.greedyString())
                                                        .executes(ctx -> {
                                                            Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                            int i = IntegerArgumentType.getInteger(ctx, "index");
                                                            String t = StringArgumentType.getString(ctx, "text");
                                                            return WritableBookContentProcedure.executeAddComparedTo(ctx.getSource(), target, false, i, t);
                                                        }))))))
                                        .then(CommandManager.literal("frontmost")
                                            .then(CommandManager.argument("text", StringArgumentType.greedyString())
                                                .executes(ctx -> {
                                                    Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                    String t = StringArgumentType.getString(ctx, "text");
                                                    return WritableBookContentProcedure.executeAddFrontmost(ctx.getSource(), target, t);
                                                })))
                                        .then(CommandManager.literal("backmost")
                                            .then(CommandManager.argument("text", StringArgumentType.greedyString())
                                                .executes(ctx -> {
                                                    Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                    String t = StringArgumentType.getString(ctx, "text");
                                                    return WritableBookContentProcedure.executeAddBackmost(ctx.getSource(), target, t);
                                                }))))
                                    .then(CommandManager.literal("remove")
                                        .then(CommandManager.argument("index", IntegerArgumentType.integer())
                                            .executes(ctx -> {
                                                Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                int i = IntegerArgumentType.getInteger(ctx, "index");
                                                return WritableBookContentProcedure.executeRemove(ctx.getSource(), target, i);
                                            }))))

                                // ===== written_book_content= =====
                                .then(CommandManager.literal("written_book_content=")
                                    .then(CommandManager.literal("pages")
                                        .then(CommandManager.literal("add")
                                            .then(CommandManager.literal("left")
                                                .then(CommandManager.literal("compared").then(CommandManager.literal("to")
                                                    .then(CommandManager.argument("index", IntegerArgumentType.integer())
                                                        .then(CommandManager.argument("text", TextArgumentType.text(registryAccess))
                                                            .executes(ctx -> {
                                                                Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                                int i = IntegerArgumentType.getInteger(ctx, "index");
                                                                Text t = TextArgumentType.getTextArgument(ctx, "text");
                                                                return WrittenBookContentProcedure.executePagesAddComparedTo(ctx.getSource(), target, true, i, t);
                                                            }))))))
                                            .then(CommandManager.literal("right")
                                                .then(CommandManager.literal("compared").then(CommandManager.literal("to")
                                                    .then(CommandManager.argument("index", IntegerArgumentType.integer())
                                                        .then(CommandManager.argument("text", TextArgumentType.text(registryAccess))
                                                            .executes(ctx -> {
                                                                Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                                int i = IntegerArgumentType.getInteger(ctx, "index");
                                                                Text t = TextArgumentType.getTextArgument(ctx, "text");
                                                                return WrittenBookContentProcedure.executePagesAddComparedTo(ctx.getSource(), target, false, i, t);
                                                            }))))))
                                            .then(CommandManager.literal("frontmost")
                                                .then(CommandManager.argument("text", TextArgumentType.text(registryAccess))
                                                    .executes(ctx -> {
                                                        Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                        Text t = TextArgumentType.getTextArgument(ctx, "text");
                                                        return WrittenBookContentProcedure.executePagesAddFrontmost(ctx.getSource(), target, t);
                                                    })))
                                            .then(CommandManager.literal("backmost")
                                                .then(CommandManager.argument("text", TextArgumentType.text(registryAccess))
                                                    .executes(ctx -> {
                                                        Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                        Text t = TextArgumentType.getTextArgument(ctx, "text");
                                                        return WrittenBookContentProcedure.executePagesAddBackmost(ctx.getSource(), target, t);
                                                    }))))
                                        .then(CommandManager.literal("remove")
                                            .then(CommandManager.argument("index", IntegerArgumentType.integer())
                                                .executes(ctx -> {
                                                    Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                    int i = IntegerArgumentType.getInteger(ctx, "index");
                                                    return WrittenBookContentProcedure.executePagesRemove(ctx.getSource(), target, i);
                                                }))))
                                    .then(CommandManager.literal("author")
                                        .then(CommandManager.argument("author", StringArgumentType.greedyString())
                                            .executes(ctx -> {
                                                Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                String a = StringArgumentType.getString(ctx, "author");
                                                return WrittenBookContentProcedure.executeAuthor(ctx.getSource(), target, a);
                                            })))
                                    .then(CommandManager.literal("generation")
                                        .then(CommandManager.argument("generation", IntegerArgumentType.integer(0, 3))
                                            .executes(ctx -> {
                                                Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                int g = IntegerArgumentType.getInteger(ctx, "generation");
                                                return WrittenBookContentProcedure.executeGeneration(ctx.getSource(), target, g);
                                            })))
                                    .then(CommandManager.literal("title")
                                        .then(CommandManager.argument("title", TextArgumentType.text(registryAccess))
                                            .executes(ctx -> {
                                                Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                Text t = TextArgumentType.getTextArgument(ctx, "title");
                                                return WrittenBookContentProcedure.executeTitle(ctx.getSource(), target, t);
                                            }))))

                                // ===== block_attacks= =====
                                .then(CommandManager.literal("block_attacks=")
                                    .then(CommandManager.literal("block_delay_seconds")
                                        .then(CommandManager.argument("seconds", FloatArgumentType.floatArg(0.0f, Float.MAX_VALUE))
                                            .executes(ctx -> {
                                                Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                float s = FloatArgumentType.getFloat(ctx, "seconds");
                                                return BlockAttacksProcedure.executeBlockDelaySeconds(ctx.getSource(), target, s);
                                            })))
                                    .then(CommandManager.literal("disable_cooldown_scale")
                                        .then(CommandManager.argument("scale", FloatArgumentType.floatArg(0.0f, Float.MAX_VALUE))
                                            .executes(ctx -> {
                                                Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                float s = FloatArgumentType.getFloat(ctx, "scale");
                                                return BlockAttacksProcedure.executeDisableCooldownScale(ctx.getSource(), target, s);
                                            })))
                                    .then(CommandManager.literal("bypassed_by")
                                        .then(CommandManager.literal("add")
                                            .then(CommandManager.argument("tag", IdentifierArgumentType.identifier())
                                                .executes(ctx -> {
                                                    Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                    Identifier id = ctx.getArgument("tag", Identifier.class);
                                                    return BlockAttacksProcedure.executeBypassedByAdd(ctx.getSource(), target, id);
                                                })))
                                        .then(CommandManager.literal("remove")
                                            .executes(ctx -> {
                                                Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                return BlockAttacksProcedure.executeBypassedByRemove(ctx.getSource(), target);
                                            }))))

                                // ===== profile= =====
                                .then(CommandManager.literal("profile=")
                                    .then(CommandManager.argument("name", StringArgumentType.word())
                                        .executes(ctx -> {
                                            Entity target = EntityArgumentType.getEntity(ctx, "target");
                                            String name = StringArgumentType.getString(ctx, "name");
                                            return ProfileProcedure.execute(ctx.getSource(), target, name);
                                        })))

                                // ===== lodestone_tracker= =====
                                .then(CommandManager.literal("lodestone_tracker=")
                                    .then(CommandManager.literal("target")
                                        .then(CommandManager.literal("dimension")
                                            .then(CommandManager.argument("dim", IdentifierArgumentType.identifier())
                                                .suggests(DimensionSuggestionProvider.INSTANCE)
                                                .executes(ctx -> {
                                                    Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                    Identifier id = ctx.getArgument("dim", Identifier.class);
                                                    return LodestoneTrackerProcedure.executeTargetDimension(ctx.getSource(), target, id);
                                                })))
                                        .then(CommandManager.literal("pos")
                                            .then(CommandManager.argument("position", BlockPosArgumentType.blockPos())
                                                .executes(ctx -> {
                                                    Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                    BlockPos pos = BlockPosArgumentType.getBlockPos(ctx, "position");
                                                    return LodestoneTrackerProcedure.executeTargetPos(ctx.getSource(), target, pos);
                                                }))))
                                    .then(CommandManager.literal("tracked")
                                        .then(CommandManager.argument("logic", BoolArgumentType.bool())
                                            .executes(ctx -> {
                                                Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                boolean v = BoolArgumentType.getBool(ctx, "logic");
                                                return LodestoneTrackerProcedure.executeTracked(ctx.getSource(), target, v);
                                            }))))

                                // ===== firework_explosion= =====
                                .then(CommandManager.literal("firework_explosion=")
                                    .then(CommandManager.literal("add")
                                        .then(CommandManager.argument("args", StringArgumentType.greedyString())
                                            .suggests(FireworksSuggestionHelper.INSTANCE)
                                            .executes(ctx -> {
                                                Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                String args = StringArgumentType.getString(ctx, "args");
                                                return FireworkExplosionProcedure.executeAdd(ctx.getSource(), target, args);
                                            })))
                                    .then(CommandManager.literal("remove")
                                        .executes(ctx -> {
                                            Entity target = EntityArgumentType.getEntity(ctx, "target");
                                            return FireworkExplosionProcedure.executeRemove(ctx.getSource(), target);
                                        })))

                                // ===== fireworks= =====
                                .then(CommandManager.literal("fireworks=")
                                    .then(CommandManager.literal("flight_duration")
                                        .then(CommandManager.argument("duration", IntegerArgumentType.integer(0, 255))
                                            .executes(ctx -> {
                                                Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                int d = IntegerArgumentType.getInteger(ctx, "duration");
                                                return FireworksProcedure.executeFlightDuration(ctx.getSource(), target, d);
                                            })))
                                    .then(CommandManager.literal("explosions")
                                        .then(CommandManager.literal("add")
                                            .then(CommandManager.literal("left")
                                                .then(CommandManager.literal("compared").then(CommandManager.literal("to")
                                                    .then(CommandManager.argument("index", IntegerArgumentType.integer())
                                                        .then(CommandManager.argument("args", StringArgumentType.greedyString())
                                                            .suggests(FireworksSuggestionHelper.INSTANCE)
                                                            .executes(ctx -> {
                                                                Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                                int idx = IntegerArgumentType.getInteger(ctx, "index");
                                                                String args = StringArgumentType.getString(ctx, "args");
                                                                return FireworksProcedure.executeExplosionsAddComparedTo(ctx.getSource(), target, true, idx, args);
                                                            }))))))
                                            .then(CommandManager.literal("right")
                                                .then(CommandManager.literal("compared").then(CommandManager.literal("to")
                                                    .then(CommandManager.argument("index", IntegerArgumentType.integer())
                                                        .then(CommandManager.argument("args", StringArgumentType.greedyString())
                                                            .suggests(FireworksSuggestionHelper.INSTANCE)
                                                            .executes(ctx -> {
                                                                Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                                int idx = IntegerArgumentType.getInteger(ctx, "index");
                                                                String args = StringArgumentType.getString(ctx, "args");
                                                                return FireworksProcedure.executeExplosionsAddComparedTo(ctx.getSource(), target, false, idx, args);
                                                            }))))))
                                            .then(CommandManager.literal("frontmost")
                                                .then(CommandManager.argument("args", StringArgumentType.greedyString())
                                                    .suggests(FireworksSuggestionHelper.INSTANCE)
                                                    .executes(ctx -> {
                                                        Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                        String args = StringArgumentType.getString(ctx, "args");
                                                        return FireworksProcedure.executeExplosionsAddFrontmost(ctx.getSource(), target, args);
                                                    })))
                                            .then(CommandManager.literal("backmost")
                                                .then(CommandManager.argument("args", StringArgumentType.greedyString())
                                                    .suggests(FireworksSuggestionHelper.INSTANCE)
                                                    .executes(ctx -> {
                                                        Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                        String args = StringArgumentType.getString(ctx, "args");
                                                        return FireworksProcedure.executeExplosionsAddBackmost(ctx.getSource(), target, args);
                                                    }))))
                                        .then(CommandManager.literal("remove")
                                            .then(CommandManager.argument("index", IntegerArgumentType.integer())
                                                .executes(ctx -> {
                                                    Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                    int idx = IntegerArgumentType.getInteger(ctx, "index");
                                                    return FireworksProcedure.executeExplosionsRemove(ctx.getSource(), target, idx);
                                                })))))

                                // ===== block_state= =====
                                .then(CommandManager.literal("block_state=")
                                    .then(CommandManager.literal("add")
                                        .then(CommandManager.argument("state", StringArgumentType.word())
                                            .suggests((ctx, b) -> {
                                                try {
                                                    Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                    ItemStack stack = BlockStateProcedure.getHeldItem(target);
                                                    if (stack != null) {
                                                        String remaining = b.getRemaining().toLowerCase();
                                                        for (String n : BlockStateProcedure.getPropertyNames(stack))
                                                            if (n.toLowerCase().startsWith(remaining)) b.suggest(n);
                                                    }
                                                } catch (Exception ignored) {}
                                                return b.buildFuture();
                                            })
                                            .then(CommandManager.argument("value", StringArgumentType.word())
                                                .suggests((ctx, b) -> {
                                                    try {
                                                        Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                        String stateName = StringArgumentType.getString(ctx, "state");
                                                        ItemStack stack = BlockStateProcedure.getHeldItem(target);
                                                        if (stack != null) {
                                                            String remaining = b.getRemaining().toLowerCase();
                                                            for (String v : BlockStateProcedure.getPropertyValues(stack, stateName))
                                                                if (v.toLowerCase().startsWith(remaining)) b.suggest(v);
                                                        }
                                                    } catch (Exception ignored) {}
                                                    return b.buildFuture();
                                                })
                                                .executes(ctx -> {
                                                    Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                    String s = StringArgumentType.getString(ctx, "state");
                                                    String v = StringArgumentType.getString(ctx, "value");
                                                    return BlockStateProcedure.executeAdd(ctx.getSource(), target, s, v);
                                                }))))
                                    .then(CommandManager.literal("remove")
                                        .then(CommandManager.argument("state", StringArgumentType.word())
                                            .executes(ctx -> {
                                                Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                String s = StringArgumentType.getString(ctx, "state");
                                                return BlockStateProcedure.executeRemove(ctx.getSource(), target, s);
                                            }))))

                                // ===== block_entity_data= =====
                                .then(CommandManager.literal("block_entity_data=")
                                    .then(CommandManager.literal("id")
                                        .then(CommandManager.argument("block_entity", IdentifierArgumentType.identifier())
                                            .suggests((ctx, b) -> {
                                                try {
                                                    String remaining = b.getRemaining().toLowerCase();
                                                    for (String id : BlockEntityDataProcedure.getBlockEntityTypeIds(ctx.getSource()))
                                                        if (id.toLowerCase().startsWith(remaining)) b.suggest(id);
                                                } catch (Exception ignored) {}
                                                return b.buildFuture();
                                            })
                                            .executes(ctx -> {
                                                Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                Identifier id = ctx.getArgument("block_entity", Identifier.class);
                                                return BlockEntityDataProcedure.executeId(ctx.getSource(), target, id);
                                            })))
                                    .then(CommandManager.literal("add")
                                        .then(CommandManager.argument("key", StringArgumentType.word())
                                            .suggests((ctx, b) -> {
                                                try {
                                                    Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                    ItemStack stack = BlockEntityDataProcedure.getHeldItem(target);
                                                    if (stack != null) {
                                                        String remaining = b.getRemaining().toLowerCase();
                                                        for (String k : BlockEntityDataProcedure.getNbtKeys(stack, ctx.getSource()))
                                                            if (k.toLowerCase().startsWith(remaining)) b.suggest(k);
                                                    }
                                                } catch (Exception ignored) {}
                                                return b.buildFuture();
                                            })
                                            .then(CommandManager.argument("json", StringArgumentType.greedyString())
                                                .suggests(BlockModelSuggestionProvider.INSTANCE)
                                                .executes(ctx -> {
                                                    Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                    String key = StringArgumentType.getString(ctx, "key");
                                                    String json = StringArgumentType.getString(ctx, "json");
                                                    return BlockEntityDataProcedure.executeAdd(ctx.getSource(), target, key, json);
                                                })))))
                                // ===== bees= =====
                                .then(CommandManager.literal("bees=")
                                    .then(CommandManager.literal("add")
                                        .then(CommandManager.literal("left")
                                            .then(CommandManager.literal("compared").then(CommandManager.literal("to")
                                                .then(CommandManager.argument("index", IntegerArgumentType.integer())
                                                    .then(CommandManager.argument("args", StringArgumentType.greedyString())
                                                        .suggests(BeesSuggestionHelper.INSTANCE)
                                                        .executes(ctx -> {
                                                            Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                            int idx = IntegerArgumentType.getInteger(ctx, "index");
                                                            String args = StringArgumentType.getString(ctx, "args");
                                                            return BeesProcedure.executeAddComparedTo(ctx.getSource(), target, true, idx, args);
                                                        }))))))
                                        .then(CommandManager.literal("right")
                                            .then(CommandManager.literal("compared").then(CommandManager.literal("to")
                                                .then(CommandManager.argument("index", IntegerArgumentType.integer())
                                                    .then(CommandManager.argument("args", StringArgumentType.greedyString())
                                                        .suggests(BeesSuggestionHelper.INSTANCE)
                                                        .executes(ctx -> {
                                                            Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                            int idx = IntegerArgumentType.getInteger(ctx, "index");
                                                            String args = StringArgumentType.getString(ctx, "args");
                                                            return BeesProcedure.executeAddComparedTo(ctx.getSource(), target, false, idx, args);
                                                        }))))))
                                        .then(CommandManager.literal("frontmost")
                                            .then(CommandManager.argument("args", StringArgumentType.greedyString())
                                                .suggests(BeesSuggestionHelper.INSTANCE)
                                                .executes(ctx -> {
                                                    Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                    String args = StringArgumentType.getString(ctx, "args");
                                                    return BeesProcedure.executeAddFrontmost(ctx.getSource(), target, args);
                                                })))
                                        .then(CommandManager.literal("backmost")
                                            .then(CommandManager.argument("args", StringArgumentType.greedyString())
                                                .suggests(BeesSuggestionHelper.INSTANCE)
                                                .executes(ctx -> {
                                                    Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                    String args = StringArgumentType.getString(ctx, "args");
                                                    return BeesProcedure.executeAddBackmost(ctx.getSource(), target, args);
                                                }))))
                                    .then(CommandManager.literal("remove")
                                        .then(CommandManager.argument("index", IntegerArgumentType.integer())
                                            .executes(ctx -> {
                                                Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                int idx = IntegerArgumentType.getInteger(ctx, "index");
                                                return BeesProcedure.executeRemove(ctx.getSource(), target, idx);
                                            }))))

                                // ===== entity_data= =====
                                .then(CommandManager.literal("entity_data=")
                                    .then(CommandManager.literal("id")
                                        .then(CommandManager.argument("entity", IdentifierArgumentType.identifier())
                                            .suggests((ctx, b) -> {
                                                try {
                                                    String remaining = b.getRemaining().toLowerCase();
                                                    for (String id : EntityDataProcedure.getEntityTypeIds(ctx.getSource()))
                                                        if (id.toLowerCase().startsWith(remaining)) b.suggest(id);
                                                } catch (Exception ignored) {}
                                                return b.buildFuture();
                                            })
                                            .executes(ctx -> {
                                                Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                Identifier id = ctx.getArgument("entity", Identifier.class);
                                                return EntityDataProcedure.executeId(ctx.getSource(), target, id);
                                            })))
                                    .then(CommandManager.literal("nbt")
                                        .then(CommandManager.argument("args", StringArgumentType.greedyString())
                                            .suggests((ctx, b) -> {
                                                try {
                                                    Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                    ItemStack stack = EntityDataProcedure.getHeldItem(target);
                                                    if (stack == null) return b.buildFuture();
                                                    TypedEntityData<EntityType<?>> data = stack.get(DataComponentTypes.ENTITY_DATA);
                                                    if (data == null) return b.buildFuture();
                                                    String remaining = b.getRemaining();
                                                    String prefixWords; String partialWord;
                                                    if (remaining.isEmpty() || remaining.endsWith(" ")) { prefixWords = remaining; partialWord = ""; }
                                                    else { int ls = remaining.lastIndexOf(' '); if (ls == -1) { prefixWords = ""; partialWord = remaining; } else { prefixWords = remaining.substring(0, ls + 1); partialWord = remaining.substring(ls + 1); } }
                                                    for (String k : EntityDataProcedure.suggestKeys(prefixWords, ctx.getSource(), data.getType()))
                                                        if (k.toLowerCase().startsWith(partialWord.toLowerCase())) b.suggest(prefixWords + k);
                                                } catch (Exception ignored) {}
                                                return b.buildFuture();
                                            })
                                            .executes(ctx -> {
                                                Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                String args = StringArgumentType.getString(ctx, "args");
                                                return EntityDataProcedure.executeNbt(ctx.getSource(), target, args);
                                            }))))

                                // ===== food= =====
                                .then(CommandManager.literal("food=")
                                    .then(CommandManager.literal("can_always_eat")
                                        .then(CommandManager.argument("logic", BoolArgumentType.bool())
                                            .executes(ctx -> {
                                                Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                boolean v = BoolArgumentType.getBool(ctx, "logic");
                                                return FoodProcedure.executeCanAlwaysEat(ctx.getSource(), target, v);
                                            })))
                                    .then(CommandManager.literal("nutrition")
                                        .then(CommandManager.argument("nutrition", IntegerArgumentType.integer(0, 1024))
                                            .executes(ctx -> {
                                                Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                int n = IntegerArgumentType.getInteger(ctx, "nutrition");
                                                return FoodProcedure.executeNutrition(ctx.getSource(), target, n);
                                            })))
                                    .then(CommandManager.literal("saturation")
                                        .then(CommandManager.argument("saturation", FloatArgumentType.floatArg(0.0f, 1024.0f))
                                            .executes(ctx -> {
                                                Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                float s = FloatArgumentType.getFloat(ctx, "saturation");
                                                return FoodProcedure.executeSaturation(ctx.getSource(), target, s);
                                            }))))

                                // ===== recipes= =====
                                .then(CommandManager.literal("recipes=")
                                    .then(CommandManager.literal("add")
                                        .then(CommandManager.argument("recipe", IdentifierArgumentType.identifier())
                                            .suggests((ctx, b) -> {
                                                try {
                                                    String remaining = b.getRemaining().toLowerCase();
                                                    for (String id : RecipesProcedure.getRecipeIds(ctx.getSource()))
                                                        if (id.toLowerCase().startsWith(remaining)) b.suggest(id);
                                                } catch (Exception ignored) {}
                                                return b.buildFuture();
                                            })
                                            .executes(ctx -> {
                                                Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                Identifier id = ctx.getArgument("recipe", Identifier.class);
                                                return RecipesProcedure.executeAdd(ctx.getSource(), target, id);
                                            })))
                                    .then(CommandManager.literal("remove")
                                        .then(CommandManager.argument("recipe", IdentifierArgumentType.identifier())
                                            .suggests((ctx, b) -> {
                                                try {
                                                    String remaining = b.getRemaining().toLowerCase();
                                                    for (String id : RecipesProcedure.getRecipeIds(ctx.getSource()))
                                                        if (id.toLowerCase().startsWith(remaining)) b.suggest(id);
                                                } catch (Exception ignored) {}
                                                return b.buildFuture();
                                            })
                                            .executes(ctx -> {
                                                Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                Identifier id = ctx.getArgument("recipe", Identifier.class);
                                                return RecipesProcedure.executeRemove(ctx.getSource(), target, id);
                                            })))
                                    .then(CommandManager.literal("remove_all")
                                        .executes(ctx -> {
                                            Entity target = EntityArgumentType.getEntity(ctx, "target");
                                            return RecipesProcedure.executeRemoveAll(ctx.getSource(), target);
                                        })))

                                // ===== suspicious_stew_effects= =====
                                .then(CommandManager.literal("suspicious_stew_effects=")
                                    .then(CommandManager.literal("add")
                                        .then(CommandManager.argument("effect", IdentifierArgumentType.identifier())
                                            .suggests(StatusEffectSuggestionProvider.INSTANCE)
                                            .then(CommandManager.argument("duration", StringArgumentType.word())
                                                .suggests((ctx, b) -> { b.suggest("infinite"); return b.buildFuture(); })
                                                .executes(ctx -> {
                                                    Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                    Identifier id = ctx.getArgument("effect", Identifier.class);
                                                    String durStr = StringArgumentType.getString(ctx, "duration");
                                                    int dur;
                                                    if ("infinite".equalsIgnoreCase(durStr)) dur = -1;
                                                    else { try { dur = Integer.parseInt(durStr); if (dur < 0) throw new NumberFormatException(); } catch (NumberFormatException e) { ctx.getSource().sendError(Text.translatable("snbtmodify.error.invalid_duration", durStr)); return 0; } }
                                                    return SuspiciousStewEffectsProcedure.executeAdd(ctx.getSource(), target, id, dur);
                                                }))))
                                    .then(CommandManager.literal("remove")
                                        .then(CommandManager.argument("effect", IdentifierArgumentType.identifier())
                                            .suggests(StatusEffectSuggestionProvider.INSTANCE)
                                            .executes(ctx -> {
                                                Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                Identifier id = ctx.getArgument("effect", Identifier.class);
                                                return SuspiciousStewEffectsProcedure.executeRemove(ctx.getSource(), target, id);
                                            }))))

                                // ===== trim= =====
                                .then(CommandManager.literal("trim=")
                                    .then(CommandManager.literal("material")
                                        .then(CommandManager.literal("description")
                                            .then(CommandManager.argument("text", TextArgumentType.text(registryAccess))
                                                .executes(ctx -> {
                                                    Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                    Text t = TextArgumentType.getTextArgument(ctx, "text");
                                                    return TrimProcedure.executeMaterialDescription(ctx.getSource(), target, t);
                                                })))
                                        .then(CommandManager.literal("asset_name")
                                            .then(CommandManager.argument("suffix", StringArgumentType.word())
                                                .suggests((ctx, b) -> {
                                                    try {
                                                        String remaining = b.getRemaining().toLowerCase();
                                                        for (String s : TrimProcedure.getMaterialSuffixes(ctx.getSource()))
                                                            if (s.toLowerCase().startsWith(remaining)) b.suggest(s);
                                                    } catch (Exception ignored) {}
                                                    return b.buildFuture();
                                                })
                                                .executes(ctx -> {
                                                    Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                    String s = StringArgumentType.getString(ctx, "suffix");
                                                    return TrimProcedure.executeMaterialAssetName(ctx.getSource(), target, s);
                                                })))
                                        .then(CommandManager.literal("palette_id")
                                            .then(CommandManager.argument("suffix", StringArgumentType.word())
                                                .suggests((ctx, b) -> {
                                                    try {
                                                        String remaining = b.getRemaining().toLowerCase();
                                                        for (String s : TrimProcedure.getMaterialSuffixes(ctx.getSource()))
                                                            if (s.toLowerCase().startsWith(remaining)) b.suggest(s);
                                                    } catch (Exception ignored) {}
                                                    return b.buildFuture();
                                                })
                                                .executes(ctx -> {
                                                    Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                    String s = StringArgumentType.getString(ctx, "suffix");
                                                    return TrimProcedure.executeMaterialPaletteId(ctx.getSource(), target, s);
                                                }))))
                                    .then(CommandManager.literal("pattern")
                                        .then(CommandManager.literal("description")
                                            .then(CommandManager.argument("text", TextArgumentType.text(registryAccess))
                                                .executes(ctx -> {
                                                    Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                    Text t = TextArgumentType.getTextArgument(ctx, "text");
                                                    return TrimProcedure.executePatternDescription(ctx.getSource(), target, t);
                                                })))
                                        .then(CommandManager.literal("asset_id")
                                            .then(CommandManager.argument("asset_id", IdentifierArgumentType.identifier())
                                                .suggests((ctx, b) -> {
                                                    try {
                                                        String remaining = b.getRemaining().toLowerCase();
                                                        for (String id : TrimProcedure.getPatternAssetIds(ctx.getSource()))
                                                            if (id.toLowerCase().startsWith(remaining)) b.suggest(id);
                                                    } catch (Exception ignored) {}
                                                    return b.buildFuture();
                                                })
                                                .executes(ctx -> {
                                                    Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                    Identifier id = ctx.getArgument("asset_id", Identifier.class);
                                                    return TrimProcedure.executePatternAssetId(ctx.getSource(), target, id);
                                                })))
                                        .then(CommandManager.literal("decal")
                                            .then(CommandManager.argument("decal", BoolArgumentType.bool())
                                                .executes(ctx -> {
                                                    Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                    boolean v = BoolArgumentType.getBool(ctx, "decal");
                                                    return TrimProcedure.executePatternDecal(ctx.getSource(), target, v);
                                                })))))
                                // ===== damage_resistant= =====
                                .then(CommandManager.literal("damage_resistant=")
                                    .then(CommandManager.literal("add")
                                        .then(CommandManager.argument("damage", IdentifierArgumentType.identifier())
                                            .suggests(DamageTagSuggestionProvider.INSTANCE)
                                            .executes(ctx -> {
                                                Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                Identifier id = ctx.getArgument("damage", Identifier.class);
                                                return DamageResistantProcedure.executeAdd(ctx.getSource(), target, id);
                                            })))
                                    .then(CommandManager.literal("remove")
                                        .then(CommandManager.argument("damage", IdentifierArgumentType.identifier())
                                            .suggests(DamageTagSuggestionProvider.INSTANCE)
                                            .executes(ctx -> {
                                                Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                Identifier id = ctx.getArgument("damage", Identifier.class);
                                                return DamageResistantProcedure.executeRemove(ctx.getSource(), target, id);
                                            }))))
                                // ===== enchantable= =====
                                .then(CommandManager.literal("enchantable=")
                                    .then(CommandManager.argument("value", IntegerArgumentType.integer(0, Integer.MAX_VALUE))
                                        .executes(ctx -> {
                                            Entity target = EntityArgumentType.getEntity(ctx, "target");
                                            int v = IntegerArgumentType.getInteger(ctx, "value");
                                            return EnchantableProcedure.execute(ctx.getSource(), target, v);
                                        })))
                                // ===== equippable= =====
                                .then(CommandManager.literal("equippable=")
                                    // allowed_entities add|remove <entity>
                                    .then(CommandManager.literal("allowed_entities")
                                        .then(CommandManager.literal("add")
                                            .then(CommandManager.argument("entity", IdentifierArgumentType.identifier())
                                                .suggests((ctx, b) -> {
                                                    try {
                                                        String remaining = b.getRemaining().toLowerCase();
                                                        for (String id : EquippableProcedure.getEquippableEntityIds(ctx.getSource()))
                                                            if (id.toLowerCase().startsWith(remaining)) b.suggest(id);
                                                    } catch (Exception ignored) {}
                                                    return b.buildFuture();
                                                })
                                                .executes(ctx -> {
                                                    Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                    Identifier id = ctx.getArgument("entity", Identifier.class);
                                                    return EquippableProcedure.executeAllowedEntitiesAdd(ctx.getSource(), target, id);
                                                })))
                                        .then(CommandManager.literal("remove")
                                            .then(CommandManager.argument("entity", IdentifierArgumentType.identifier())
                                                .suggests((ctx, b) -> {
                                                    try {
                                                        String remaining = b.getRemaining().toLowerCase();
                                                        for (String id : EquippableProcedure.getEquippableEntityIds(ctx.getSource()))
                                                            if (id.toLowerCase().startsWith(remaining)) b.suggest(id);
                                                    } catch (Exception ignored) {}
                                                    return b.buildFuture();
                                                })
                                                .executes(ctx -> {
                                                    Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                    Identifier id = ctx.getArgument("entity", Identifier.class);
                                                    return EquippableProcedure.executeAllowedEntitiesRemove(ctx.getSource(), target, id);
                                                }))))
                                    // asset_id <str> | remove
                                    .then(CommandManager.literal("asset_id")
                                        .then(CommandManager.argument("asset_id", IdentifierArgumentType.identifier())
                                            .executes(ctx -> {
                                                Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                Identifier id = ctx.getArgument("asset_id", Identifier.class);
                                                return EquippableProcedure.executeAssetId(ctx.getSource(), target, id);
                                            }))
                                        .then(CommandManager.literal("remove")
                                            .executes(ctx -> {
                                                Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                return EquippableProcedure.executeAssetIdRemove(ctx.getSource(), target);
                                            })))
                                    // damage_on_hurt <boolean>
                                    .then(CommandManager.literal("damage_on_hurt")
                                        .then(CommandManager.argument("value", BoolArgumentType.bool())
                                            .executes(ctx -> {
                                                Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                boolean v = BoolArgumentType.getBool(ctx, "value");
                                                return EquippableProcedure.executeDamageOnHurt(ctx.getSource(), target, v);
                                            })))
                                    // equip_on_interact <boolean>
                                    .then(CommandManager.literal("equip_on_interact")
                                        .then(CommandManager.argument("value", BoolArgumentType.bool())
                                            .executes(ctx -> {
                                                Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                boolean v = BoolArgumentType.getBool(ctx, "value");
                                                return EquippableProcedure.executeEquipOnInteract(ctx.getSource(), target, v);
                                            })))
                                    // dispensable <boolean>
                                    .then(CommandManager.literal("dispensable")
                                        .then(CommandManager.argument("value", BoolArgumentType.bool())
                                            .executes(ctx -> {
                                                Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                boolean v = BoolArgumentType.getBool(ctx, "value");
                                                return EquippableProcedure.executeDispensable(ctx.getSource(), target, v);
                                            })))
                                    // swappable <boolean>
                                    .then(CommandManager.literal("swappable")
                                        .then(CommandManager.argument("value", BoolArgumentType.bool())
                                            .executes(ctx -> {
                                                Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                boolean v = BoolArgumentType.getBool(ctx, "value");
                                                return EquippableProcedure.executeSwappable(ctx.getSource(), target, v);
                                            })))
                                    // slot <slot>
                                    .then(CommandManager.literal("slot")
                                        .then(CommandManager.argument("slot", StringArgumentType.word())
                                            .suggests((ctx, b) -> {
                                                b.suggest("hand");
                                                b.suggest("body");
                                                b.suggest("head");
                                                b.suggest("chest");
                                                b.suggest("legs");
                                                b.suggest("feet");
                                                b.suggest("saddle");
                                                return b.buildFuture();
                                            })
                                            .executes(ctx -> {
                                                Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                String s = StringArgumentType.getString(ctx, "slot");
                                                return EquippableProcedure.executeSlot(ctx.getSource(), target, s);
                                            }))))
                                // ===== jukebox_playable= =====
                                .then(CommandManager.literal("jukebox_playable=")
                                    .then(CommandManager.argument("music", IdentifierArgumentType.identifier())
                                        .suggests(JukeboxSongSuggestionProvider.INSTANCE)
                                        .executes(ctx -> {
                                            Entity target = EntityArgumentType.getEntity(ctx, "target");
                                            Identifier id = ctx.getArgument("music", Identifier.class);
                                            return JukeboxPlayableProcedure.execute(ctx.getSource(), target, id);
                                        })))
                                // ===== instrument= =====
                                .then(CommandManager.literal("instrument=")
                                    .then(CommandManager.literal("description")
                                        .then(CommandManager.argument("text", TextArgumentType.text(registryAccess))
                                            .executes(ctx -> {
                                                Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                Text t = TextArgumentType.getTextArgument(ctx, "text");
                                                return InstrumentProcedure.executeDescription(ctx.getSource(), target, t);
                                            })))
                                    .then(CommandManager.literal("sound_event")
                                        .then(CommandManager.literal("sound_id")
                                            .then(CommandManager.argument("sound", IdentifierArgumentType.identifier())
                                                .suggests(SoundEventSuggestionProvider.INSTANCE)
                                                .executes(ctx -> {
                                                    Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                    Identifier id = ctx.getArgument("sound", Identifier.class);
                                                    return InstrumentProcedure.executeSoundEvent(ctx.getSource(), target, id);
                                                }))))
                                    .then(CommandManager.literal("range")
                                        .then(CommandManager.argument("value", FloatArgumentType.floatArg(0.01f, Float.MAX_VALUE))
                                            .executes(ctx -> {
                                                Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                float v = FloatArgumentType.getFloat(ctx, "value");
                                                return InstrumentProcedure.executeRange(ctx.getSource(), target, v);
                                            })))
                                    .then(CommandManager.literal("use_duration")
                                        .then(CommandManager.argument("value", FloatArgumentType.floatArg(0.01f, Float.MAX_VALUE))
                                            .executes(ctx -> {
                                                Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                float v = FloatArgumentType.getFloat(ctx, "value");
                                                return InstrumentProcedure.executeUseDuration(ctx.getSource(), target, v);
                                            }))))
                                // ===== bucket_entity_data= =====
                                .then(CommandManager.literal("bucket_entity_data=")
                                    // set <key> <value>
                                    .then(CommandManager.literal("set")
                                        .then(CommandManager.argument("key", StringArgumentType.word())
                                            .suggests((ctx, b) -> {
                                                try {
                                                    Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                    ItemStack stack = BucketEntityDataProcedure.getHeldItem(target);
                                                    if (stack != null) {
                                                        String remaining = b.getRemaining().toLowerCase();
                                                        for (String k : BucketEntityDataProcedure.getApplicableTags(stack)) {
                                                            if (k.toLowerCase().startsWith(remaining)) b.suggest(k);
                                                        }
                                                    }
                                                } catch (Exception ignored) {}
                                                return b.buildFuture();
                                            })
                                            .then(CommandManager.argument("value", StringArgumentType.greedyString())
                                                .executes(ctx -> {
                                                    Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                    String key = StringArgumentType.getString(ctx, "key");
                                                    String value = StringArgumentType.getString(ctx, "value");
                                                    return BucketEntityDataProcedure.executeSet(ctx.getSource(), target, key, value);
                                                }))))
                                    // remove <key>
                                    .then(CommandManager.literal("remove")
                                        .then(CommandManager.argument("key", StringArgumentType.word())
                                            .suggests((ctx, b) -> {
                                                try {
                                                    Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                    ItemStack stack = BucketEntityDataProcedure.getHeldItem(target);
                                                    if (stack != null) {
                                                        String remaining = b.getRemaining().toLowerCase();
                                                        for (String k : BucketEntityDataProcedure.getApplicableTags(stack)) {
                                                            if (k.toLowerCase().startsWith(remaining)) b.suggest(k);
                                                        }
                                                    }
                                                } catch (Exception ignored) {}
                                                return b.buildFuture();
                                            })
                                            .executes(ctx -> {
                                                Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                String key = StringArgumentType.getString(ctx, "key");
                                                return BucketEntityDataProcedure.executeRemove(ctx.getSource(), target, key);
                                            }))))
                                // ===== lock= =====
                                .then(CommandManager.literal("lock=")
                                    // components <components>
                                    .then(CommandManager.literal("components")
                                        .then(CommandManager.argument("components", StringArgumentType.greedyString())
                                            .executes(ctx -> {
                                                Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                String s = StringArgumentType.getString(ctx, "components");
                                                return LockProcedure.executeComponents(ctx.getSource(), target, s);
                                            })))
                                    // count <min> <max>
                                    .then(CommandManager.literal("count")
                                        .then(CommandManager.argument("min", IntegerArgumentType.integer(0, 99))
                                            .then(CommandManager.argument("max", IntegerArgumentType.integer(0, 99))
                                                .executes(ctx -> {
                                                    Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                    int min = IntegerArgumentType.getInteger(ctx, "min");
                                                    int max = IntegerArgumentType.getInteger(ctx, "max");
                                                    return LockProcedure.executeCount(ctx.getSource(), target, min, max);
                                                }))))
                                    // items add|remove <item>
                                    .then(CommandManager.literal("items")
                                        .then(CommandManager.literal("add")
                                            .then(CommandManager.argument("item", ItemStackArgumentType.itemStack(registryAccess))
                                                .executes(ctx -> {
                                                    Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                    Item item = ItemStackArgumentType.getItemStackArgument(ctx, "item").getItem();
                                                    Identifier id = Registries.ITEM.getId(item);
                                                    return LockProcedure.executeItemsAdd(ctx.getSource(), target, id);
                                                })))
                                        .then(CommandManager.literal("remove")
                                            .then(CommandManager.argument("item", ItemStackArgumentType.itemStack(registryAccess))
                                                .executes(ctx -> {
                                                    Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                    Item item = ItemStackArgumentType.getItemStackArgument(ctx, "item").getItem();
                                                    Identifier id = Registries.ITEM.getId(item);
                                                    return LockProcedure.executeItemsRemove(ctx.getSource(), target, id);
                                                })))))
                                // ===== break_sound= =====
                                .then(CommandManager.literal("break_sound=")
                                    .then(CommandManager.argument("sound", IdentifierArgumentType.identifier())
                                        .suggests(SoundEventSuggestionProvider.INSTANCE)
                                        .executes(ctx -> {
                                            Entity target = EntityArgumentType.getEntity(ctx, "target");
                                            Identifier id = ctx.getArgument("sound", Identifier.class);
                                            return BreakSoundProcedure.execute(ctx.getSource(), target, id);
                                        })))
                                // ===== tool= =====
                                .then(CommandManager.literal("tool=")
                                    .then(CommandManager.literal("can_destroy_blocks_in_creative")
                                        .then(CommandManager.argument("value", BoolArgumentType.bool())
                                            .executes(ctx -> {
                                                Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                boolean v = BoolArgumentType.getBool(ctx, "value");
                                                return ToolProcedure.executeCanDestroyBlocksInCreative(ctx.getSource(), target, v);
                                            })))
                                    .then(CommandManager.literal("damage_per_block")
                                        .then(CommandManager.argument("value", IntegerArgumentType.integer(0, Integer.MAX_VALUE))
                                            .executes(ctx -> {
                                                Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                int v = IntegerArgumentType.getInteger(ctx, "value");
                                                return ToolProcedure.executeDamagePerBlock(ctx.getSource(), target, v);
                                            })))
                                    .then(CommandManager.literal("default_mining_speed")
                                        .then(CommandManager.argument("value", FloatArgumentType.floatArg(0.0f, Float.MAX_VALUE))
                                            .executes(ctx -> {
                                                Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                float v = FloatArgumentType.getFloat(ctx, "value");
                                                return ToolProcedure.executeDefaultMiningSpeed(ctx.getSource(), target, v);
                                            })))
                                    .then(CommandManager.literal("rules")
                                        .then(CommandManager.literal("add")
                                            .then(CommandManager.argument("block", BlockOrTagArgumentType.blockOrTag())
                                            .suggests(BlockOrTagSuggestionProvider.INSTANCE)
                                                .then(CommandManager.argument("speed", FloatArgumentType.floatArg(0.0f, Float.MAX_VALUE))
                                                    .then(CommandManager.argument("correct_for_drop", BoolArgumentType.bool())
                                                        .executes(ctx -> {
                                                            Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                            String block = StringArgumentType.getString(ctx, "block");
                                                            float speed = FloatArgumentType.getFloat(ctx, "speed");
                                                            boolean cfd = BoolArgumentType.getBool(ctx, "correct_for_drop");
                                                            return ToolProcedure.executeRulesAdd(ctx.getSource(), target, block, speed, cfd);
                                                        })))))
                                        .then(CommandManager.literal("remove")
                                            .then(CommandManager.argument("index", IntegerArgumentType.integer(0))
                                                .executes(ctx -> {
                                                    Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                    int idx = IntegerArgumentType.getInteger(ctx, "index");
                                                    return ToolProcedure.executeRulesRemove(ctx.getSource(), target, idx);
                                                })))
                                        .then(CommandManager.literal("set")
                                            .then(CommandManager.argument("index", IntegerArgumentType.integer(0))
                                                .then(CommandManager.literal("speed")
                                                    .then(CommandManager.argument("value", FloatArgumentType.floatArg(0.0f, Float.MAX_VALUE))
                                                        .executes(ctx -> {
                                                            Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                            int idx = IntegerArgumentType.getInteger(ctx, "index");
                                                            float v = FloatArgumentType.getFloat(ctx, "value");
                                                            return ToolProcedure.executeRulesSetSpeed(ctx.getSource(), target, idx, v);
                                                        })))
                                                .then(CommandManager.literal("correct_for_drop")
                                                    .then(CommandManager.argument("value", BoolArgumentType.bool())
                                                        .executes(ctx -> {
                                                            Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                            int idx = IntegerArgumentType.getInteger(ctx, "index");
                                                            boolean v = BoolArgumentType.getBool(ctx, "value");
                                                            return ToolProcedure.executeRulesSetCorrectForDrop(ctx.getSource(), target, idx, v);
                                                        })))))))
                                // ===== consumable= =====
                                .then(CommandManager.literal("consumable=")
                                    .then(CommandManager.literal("animation")
                                        .then(CommandManager.argument("value", StringArgumentType.word())
                                            .suggests((ctx, b) -> {
                                                for (String s : ConsumableProcedure.ANIMATIONS) b.suggest(s);
                                                return b.buildFuture();
                                            })
                                            .executes(ctx -> {
                                                Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                String v = StringArgumentType.getString(ctx, "value");
                                                return ConsumableProcedure.executeAnimation(ctx.getSource(), target, v);
                                            })))
                                    .then(CommandManager.literal("consume_seconds")
                                        .then(CommandManager.argument("value", FloatArgumentType.floatArg(0.0f, Float.MAX_VALUE))
                                            .executes(ctx -> {
                                                Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                float v = FloatArgumentType.getFloat(ctx, "value");
                                                return ConsumableProcedure.executeConsumeSeconds(ctx.getSource(), target, v);
                                            })))
                                    .then(CommandManager.literal("consume_sound")
                                        .then(CommandManager.argument("sound", IdentifierArgumentType.identifier())
                                            .suggests(SoundEventSuggestionProvider.INSTANCE)
                                            .executes(ctx -> {
                                                Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                Identifier id = ctx.getArgument("sound", Identifier.class);
                                                return ConsumableProcedure.executeConsumeSound(ctx.getSource(), target, id);
                                            })))
                                    .then(CommandManager.literal("has_consume_particles")
                                        .then(CommandManager.argument("value", BoolArgumentType.bool())
                                            .executes(ctx -> {
                                                Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                boolean v = BoolArgumentType.getBool(ctx, "value");
                                                return ConsumableProcedure.executeHasConsumeParticles(ctx.getSource(), target, v);
                                            })))
                                    .then(CommandManager.literal("on_consume_effects")
                                        .then(CommandManager.literal("apply_effects")
                                            .then(CommandManager.literal("add")
                                                .then(CommandManager.argument("effect", IdentifierArgumentType.identifier())
                                                    .suggests(StatusEffectSuggestionProvider.INSTANCE)
                                                    .then(CommandManager.argument("amplifier", IntegerArgumentType.integer(0, 255))
                                                        .then(CommandManager.argument("duration", IntegerArgumentType.integer(0, Integer.MAX_VALUE))
                                                            .then(CommandManager.argument("show_icon", BoolArgumentType.bool())
                                                                .then(CommandManager.argument("show_particle", BoolArgumentType.bool())
                                                                    .then(CommandManager.argument("ambient", BoolArgumentType.bool())
                                                                        .executes(ctx -> {
                                                                            Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                                            Identifier id = ctx.getArgument("effect", Identifier.class);
                                                                            int amp = IntegerArgumentType.getInteger(ctx, "amplifier");
                                                                            int dur = IntegerArgumentType.getInteger(ctx, "duration");
                                                                            boolean si = BoolArgumentType.getBool(ctx, "show_icon");
                                                                            boolean sp = BoolArgumentType.getBool(ctx, "show_particle");
                                                                            boolean amb = BoolArgumentType.getBool(ctx, "ambient");
                                                                            return ConsumableProcedure.executeApplyEffectsAdd(ctx.getSource(), target, id, amp, dur, si, sp, amb);
                                                                        }))))))))
                                            .then(CommandManager.literal("remove")
                                                .then(CommandManager.argument("effect", IdentifierArgumentType.identifier())
                                                    .suggests(StatusEffectSuggestionProvider.INSTANCE)
                                                    .executes(ctx -> {
                                                        Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                        Identifier id = ctx.getArgument("effect", Identifier.class);
                                                        return ConsumableProcedure.executeApplyEffectsRemove(ctx.getSource(), target, id);
                                                    }))))
                                        .then(CommandManager.literal("clear_all_effects")
                                            .then(CommandManager.argument("value", BoolArgumentType.bool())
                                                .executes(ctx -> {
                                                    Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                    boolean v = BoolArgumentType.getBool(ctx, "value");
                                                    return ConsumableProcedure.executeClearAllEffects(ctx.getSource(), target, v);
                                                })))
                                        .then(CommandManager.literal("remove_effects")
                                            .then(CommandManager.literal("add")
                                                .then(CommandManager.argument("effect", IdentifierArgumentType.identifier())
                                                    .suggests(StatusEffectSuggestionProvider.INSTANCE)
                                                    .executes(ctx -> {
                                                        Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                        Identifier id = ctx.getArgument("effect", Identifier.class);
                                                        return ConsumableProcedure.executeRemoveEffectsAdd(ctx.getSource(), target, id);
                                                    })))
                                            .then(CommandManager.literal("remove")
                                                .then(CommandManager.argument("effect", IdentifierArgumentType.identifier())
                                                    .suggests(StatusEffectSuggestionProvider.INSTANCE)
                                                    .executes(ctx -> {
                                                        Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                        Identifier id = ctx.getArgument("effect", Identifier.class);
                                                        return ConsumableProcedure.executeRemoveEffectsRemove(ctx.getSource(), target, id);
                                                    }))))
                                        .then(CommandManager.literal("teleport_randomly")
                                            .then(CommandManager.argument("diameter", FloatArgumentType.floatArg(0.0f, Float.MAX_VALUE))
                                                .executes(ctx -> {
                                                    Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                    float d = FloatArgumentType.getFloat(ctx, "diameter");
                                                    return ConsumableProcedure.executeTeleportRandomly(ctx.getSource(), target, d);
                                                })))))
                                // ===== use_remainder= =====
                                .then(CommandManager.literal("use_remainder=")
                                    .then(CommandManager.argument("item", ItemStackArgumentType.itemStack(registryAccess))
                                        .then(CommandManager.argument("count", IntegerArgumentType.integer(1, 99))
                                            .executes(ctx -> {
                                                Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                ItemStackArgument arg = ItemStackArgumentType.getItemStackArgument(ctx, "item");
                                                int count = IntegerArgumentType.getInteger(ctx, "count");
                                                ItemStack remainder = arg.createStack(count, false);
                                                return UseRemainderProcedure.execute(ctx.getSource(), target, remainder);
                                            }))))
                                // ===== attribute_modifiers= =====
                                .then(CommandManager.literal("attribute_modifiers=")
                                    .then(CommandManager.literal("add")
                                        .then(CommandManager.argument("id", StringArgumentType.word())
                                            .then(CommandManager.argument("attribute", IdentifierArgumentType.identifier())
                                                .suggests(AttributeSuggestionProvider.INSTANCE)
                                                .then(CommandManager.argument("amount", DoubleArgumentType.doubleArg())
                                                    .then(CommandManager.argument("operation", StringArgumentType.word())
                                                        .suggests(OperationSuggestionProvider.INSTANCE)
                                                        .then(CommandManager.argument("slot", StringArgumentType.word())
                                                            .suggests(SlotSuggestionProvider.INSTANCE)
                                                            .executes(ctx -> {
                                                                Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                                String id = StringArgumentType.getString(ctx, "id");
                                                                Identifier attr = ctx.getArgument("attribute", Identifier.class);
                                                                double amount = DoubleArgumentType.getDouble(ctx, "amount");
                                                                String op = StringArgumentType.getString(ctx, "operation");
                                                                String slot = StringArgumentType.getString(ctx, "slot");
                                                                return AttributeModifiersProcedure.executeAdd(
                                                                        ctx.getSource(), target, id, attr, amount, op, slot);
                                                            })))))))
                                    .then(CommandManager.literal("set")
                                        .then(CommandManager.argument("id", StringArgumentType.word())
                                            .then(CommandManager.argument("attribute", IdentifierArgumentType.identifier())
                                                .suggests(AttributeSuggestionProvider.INSTANCE)
                                                .then(CommandManager.argument("amount", DoubleArgumentType.doubleArg())
                                                    .then(CommandManager.argument("operation", StringArgumentType.word())
                                                        .suggests(OperationSuggestionProvider.INSTANCE)
                                                        .then(CommandManager.argument("slot", StringArgumentType.word())
                                                            .suggests(SlotSuggestionProvider.INSTANCE)
                                                            .executes(ctx -> {
                                                                Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                                String id = StringArgumentType.getString(ctx, "id");
                                                                Identifier attr = ctx.getArgument("attribute", Identifier.class);
                                                                double amount = DoubleArgumentType.getDouble(ctx, "amount");
                                                                String op = StringArgumentType.getString(ctx, "operation");
                                                                String slot = StringArgumentType.getString(ctx, "slot");
                                                                return AttributeModifiersProcedure.executeSet(
                                                                        ctx.getSource(), target, id, attr, amount, op, slot);
                                                            })))))))
                                    .then(CommandManager.literal("remove")
                                        .then(CommandManager.argument("id", StringArgumentType.word())
                                            .executes(ctx -> {
                                                Entity target = EntityArgumentType.getEntity(ctx, "target");
                                                String id = StringArgumentType.getString(ctx, "id");
                                                return AttributeModifiersProcedure.executeRemove(ctx.getSource(), target, id);
                                            }))))
                                // end components
                            ) // end literal("item")
                            // ===== entity =====
                            .then(CommandManager.literal("entity")
                                .then(enumVariant("axolotl/variant",
                                        "lucy", "wild", "gold", "cyan", "blue"))
                                .then(enumVariant("cat/collar", DYE_COLORS))
                                .then(idVariant("cat/variant"))
                                .then(idVariant("chicken/variant"))
                                .then(idVariant("cow/variant"))
                                .then(enumVariant("fox/variant", "red", "snow"))
                                .then(idVariant("frog/variant"))
                                .then(enumVariant("horse/variant",
                                        "white", "creamy", "chestnut", "brown", "black", "gray", "dark_brown"))
                                .then(enumVariant("llama/variant",
                                        "creamy", "white", "brown", "gray"))
                                .then(enumVariant("mooshroom/variant", "red", "brown"))
                                .then(idVariant("painting/variant"))
                                .then(enumVariant("parrot/variant",
                                        "red_blue", "blue", "green", "yellow_blue", "gray"))
                                .then(idVariant("pig/variant"))
                                .then(enumVariant("rabbit/variant",
                                        "brown", "white", "black", "white_splotched", "gold", "salt", "evil"))
                                .then(enumVariant("salmon/size",
                                        "small", "medium", "large"))
                                .then(enumVariant("sheep/color", DYE_COLORS))
                                .then(enumVariant("shulker/color", DYE_COLORS))
                                .then(enumVariant("tropical_fish/base_color", DYE_COLORS))
                                .then(enumVariant("tropical_fish/pattern",
                                        "kob", "sunstreak", "snooper", "dasher", "brinely", "spotty",
                                        "flopper", "stripey", "glitter", "blockfish", "betty", "clayfish"))
                                .then(enumVariant("tropical_fish/pattern_color", DYE_COLORS))
                                .then(enumVariant("villager/variant",
                                        "desert", "jungle", "plains", "savanna", "snow", "swamp", "taiga"))
                                .then(enumVariant("wolf/collar", DYE_COLORS))
                                .then(idVariant("wolf/variant"))
                                .then(idVariant("zombie_nautilus/variant")))
                            // end components
                        ) // end argument("target")
                    ) // end literal("modify")
                    // ===== remove =====
                    .then(CommandManager.literal("remove")
                        .then(CommandManager.argument("target", EntityArgumentType.entity())
                            .then(CommandManager.argument("component", StringArgumentType.string())
                                .suggests((ctx, b) -> {
                                    b.suggest("*");
                                    try {
                                        Registry<ComponentType<?>> reg = ctx.getSource().getServer().getRegistryManager()
                                                .getOptional(RegistryKeys.DATA_COMPONENT_TYPE).orElse(null);
                                        if (reg != null) {
                                            for (ComponentType<?> type : reg) {
                                                String id = Objects.requireNonNull(reg.getId(type)).toString();
                                                if (id.startsWith(b.getRemaining())) b.suggest(id);
                                            }
                                        }
                                    } catch (Exception ignored) {}
                                    return b.buildFuture();
                                })
                                .executes(ctx -> {
                                    Entity target = EntityArgumentType.getEntity(ctx, "target");
                                    String s = StringArgumentType.getString(ctx, "component").trim();
                                    if ("*".equals(s)) return RemoveProcedure.executeAll(ctx.getSource(), target);
                                    Identifier id = s.contains(":") ? Identifier.tryParse(s) : Identifier.tryParse("minecraft:" + s);
                                    if (id == null) { ctx.getSource().sendError(Text.literal("Invalid component ID: " + s)); return 0; }
                                    return RemoveProcedure.execute(ctx.getSource(), target, id);
                                }))))
                    // ===== get =====
                    .then(CommandManager.literal("get")
                        .then(CommandManager.argument("target", EntityArgumentType.entity())
                            .executes(ctx -> {
                                Entity target = EntityArgumentType.getEntity(ctx, "target");
                                return SnbtGetProcedure.execute(ctx.getSource(), target);
                            })
                            .then(CommandManager.argument("component", IdentifierArgumentType.identifier())
                                .suggests(ComponentSuggestionProvider.INSTANCE)
                                .executes(ctx -> {
                                    Entity target = EntityArgumentType.getEntity(ctx, "target");
                                    Identifier id = ctx.getArgument("component", Identifier.class);
                                    return SnbtGetProcedure.executeComponent(ctx.getSource(), target, id);
                                }))))
                    // ===== empty =====
                    .then(CommandManager.literal("empty")
                        .then(CommandManager.argument("target", EntityArgumentType.entity())
                            .then(CommandManager.argument("component", IdentifierArgumentType.identifier())
                                .suggests(ComponentSuggestionProvider.INSTANCE)
                                .then(CommandManager.literal("overwrite")
                                    .executes(ctx -> {
                                        Entity target = EntityArgumentType.getEntity(ctx, "target");
                                        Identifier id = ctx.getArgument("component", Identifier.class);
                                        return EmptyProcedure.executeOverwrite(ctx.getSource(), target, id);
                                    }))
                                .then(CommandManager.literal("strict")
                                    .executes(ctx -> {
                                        Entity target = EntityArgumentType.getEntity(ctx, "target");
                                        Identifier id = ctx.getArgument("component", Identifier.class);
                                        return EmptyProcedure.executeStrict(ctx.getSource(), target, id);
                                    })))))
            );
        });
    }

    private static AttackRangeProcedure.Property parseProperty(String name) {
        return switch (name.toLowerCase()) {
            case "min_reach" -> AttackRangeProcedure.Property.MIN_REACH;
            case "max_reach" -> AttackRangeProcedure.Property.MAX_REACH;
            case "min_creative_reach" -> AttackRangeProcedure.Property.MIN_CREATIVE_REACH;
            case "max_creative_reach" -> AttackRangeProcedure.Property.MAX_CREATIVE_REACH;
            case "hitbox_margin" -> AttackRangeProcedure.Property.HITBOX_MARGIN;
            case "mob_factor" -> AttackRangeProcedure.Property.MOB_FACTOR;
            default -> null;
        };
    }
}