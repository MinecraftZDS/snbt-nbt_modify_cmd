package com.snbt.nbt.cmd.command.selector;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import net.minecraft.command.EntitySelectorOptions;
import net.minecraft.command.EntitySelectorReader;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtInt;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.NbtString;
import net.minecraft.nbt.StringNbtReader;
import net.minecraft.predicate.NumberRange;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

public final class HasItemSelectorHandler {
    private HasItemSelectorHandler() {}

    public static final List<String> STATIC_SLOTS = List.of(
            "weapon.mainhand",
            "weapon.offhand",
            "armor.head",
            "armor.chest",
            "armor.legs",
            "armor.feet",
            "player.cursor",
            "horse.saddle",
            "horse.armor",
            "horse.chest"
    );

    public static final List<String> PREFIX_SLOTS = List.of(
            "hotbar.",
            "inventory.",
            "container.",
            "enderchest.",
            "villager.",
            "player.crafting."
    );

    public static void handle(EntitySelectorReader reader) throws CommandSyntaxException {
        StringReader sr = reader.getReader();
        NbtCompound nbt = StringNbtReader.readCompoundAsArgument(sr);

        // ===== id（必填）=====
        String idStr = nbt.getString("id").orElseThrow(() ->
                EntitySelectorOptions.UNKNOWN_OPTION_EXCEPTION
                        .createWithContext(sr, "hasitem: missing 'id'"));
        Identifier itemId = Identifier.tryParse(idStr);
        if (itemId == null) {
            throw EntitySelectorOptions.UNKNOWN_OPTION_EXCEPTION
                    .createWithContext(sr, "hasitem: invalid id '" + idStr + "'");
        }

        // ===== components（可选）=====
        NbtCompound componentsNbt = null;
        if (nbt.contains("components")) {
            NbtElement e = nbt.get("components");
            if (e instanceof NbtCompound c) {
                componentsNbt = c;
            }
        }

        // ===== count（可选，接受整数或范围字符串）=====
        Optional<NumberRange.IntRange> countRange = Optional.empty();
        if (nbt.contains("count")) {
            NbtElement countElem = nbt.get("count");
            if (countElem instanceof NbtInt ni) {
                int v = ni.intValue();
                countRange = Optional.of(NumberRange.IntRange.between(v, v));
            } else if (countElem instanceof NbtString ns) {
                String cs = ns.asString().orElse("");
                if (!cs.isEmpty()) {
                    StringReader csr = new StringReader(cs);
                    countRange = Optional.of(NumberRange.IntRange.parse(csr));
                }
            }
        }

        // ===== slot（可选，缺省检查全部）=====
        String slot = nbt.getString("slot").orElse(null);
        if (slot != null && !slot.isEmpty() && !isValidSlot(slot)) {
            throw EntitySelectorOptions.UNKNOWN_OPTION_EXCEPTION
                    .createWithContext(sr, "hasitem: invalid slot '" + slot + "'");
        }

        final Identifier fItemId = itemId;
        final Optional<NumberRange.IntRange> fCount = countRange;
        final String fSlot = slot;   // null = 全部
        final NbtCompound fComponents = componentsNbt;

        reader.addPredicate(entity -> checkHasItem(entity, fItemId, fComponents, fCount, fSlot));
        reader.setSuggestionProvider((builder, consumer) -> suggest(builder, sr));
    }

    private static boolean isValidSlot(String slot) {
        if (STATIC_SLOTS.contains(slot)) return true;
        for (String prefix : PREFIX_SLOTS) {
            if (slot.startsWith(prefix)) {
                try {
                    int n = Integer.parseInt(slot.substring(prefix.length()));
                    return n >= 0;
                } catch (NumberFormatException e) {
                    return false;
                }
            }
        }
        return false;
    }

    private static boolean checkHasItem(Entity entity,
                                        Identifier id,
                                        NbtCompound expectedComponents,
                                        Optional<NumberRange.IntRange> count,
                                        String slot) {
        List<ItemStack> candidates = collectStacks(entity, slot);
        if (candidates.isEmpty()) return false;

        // 特判 air：匹配空槽位
        boolean wantAir = "minecraft".equals(id.getNamespace()) && "air".equals(id.getPath());
        var expectedItem = wantAir
                ? net.minecraft.item.Items.AIR
                : Registries.ITEM.get(id);

        for (ItemStack stack : candidates) {
            // ===== 空槽位 =====
            if (stack.isEmpty()) {
                if (!wantAir) continue;
                if (count.isPresent() && !count.get().test(0)) continue;
                return true;
            }

            // ===== 非空物品 =====
            if (wantAir) continue;
            if (stack.getItem() != expectedItem) continue;
            if (count.isPresent() && !count.get().test(stack.getCount())) continue;

            if (expectedComponents != null) {
                NbtElement full = ItemStack.CODEC
                        .encodeStart(NbtOps.INSTANCE, stack)
                        .result().orElse(null);
                if (!(full instanceof NbtCompound root)) continue;

                NbtElement actualComponents = root.get("components");
                if (actualComponents == null) continue;
                if (!nbtMatches(expectedComponents, actualComponents)) continue;
            }
            return true;
        }
        return false;
    }

    private static boolean nbtMatches(NbtCompound expected, NbtElement actual) {
        if (!(actual instanceof NbtCompound actualCompound)) return false;
        for (String key : expected.getKeys()) {
            NbtElement expVal = expected.get(key);
            if (expVal == null) return false;

            // 组件 key 兼容：先试原 key，再试 minecraft:key
            NbtElement actVal = actualCompound.get(key);
            if (actVal == null && !key.contains(":")) {
                actVal = actualCompound.get("minecraft:" + key);
            }
            if (actVal == null) return false;

            if (expVal instanceof NbtCompound expComp) {
                if (!nbtMatches(expComp, actVal)) return false;
            } else {
                if (!nbtValuesEqual(expVal, actVal)) return false;
            }
        }
        return true;
    }

    /** 标量值比较，处理 NbtString 的 Optional 包装 */
    private static boolean nbtValuesEqual(NbtElement a, NbtElement b) {
        if (a instanceof NbtString as && b instanceof NbtString bs) {
            return as.asString().orElse("").equals(bs.asString().orElse(""));
        }
        if (a instanceof NbtInt ai && b instanceof NbtInt bi) {
            return ai.intValue() == bi.intValue();
        }
        return a.equals(b);
    }

    // ==================== 槽位 → 物品栈 ====================

    private static List<ItemStack> collectStacks(Entity entity, String slot) {
        List<ItemStack> list = new ArrayList<>();

        if (entity instanceof PlayerEntity player) {
            if (slot == null) {
                collectAllPlayerSlots(player, list);
            } else {
                collectPlayer(player, slot, list);
            }
        } else if (entity instanceof LivingEntity living) {
            if (slot == null) {
                collectAllLivingSlots(living, list);
            } else {
                switch (slot) {
                    case "weapon.mainhand" -> list.add(living.getMainHandStack());
                    case "weapon.offhand" -> list.add(living.getOffHandStack());
                    case "armor.head" -> list.add(living.getEquippedStack(EquipmentSlot.HEAD));
                    case "armor.chest" -> list.add(living.getEquippedStack(EquipmentSlot.CHEST));
                    case "armor.legs" -> list.add(living.getEquippedStack(EquipmentSlot.LEGS));
                    case "armor.feet" -> list.add(living.getEquippedStack(EquipmentSlot.FEET));
                    case "horse.saddle" -> list.add(living.getEquippedStack(EquipmentSlot.SADDLE));
                }
            }
        }
        return list;
    }

    private static void collectAllPlayerSlots(PlayerEntity player, List<ItemStack> list) {
        PlayerInventory inv = player.getInventory();
        for (int i = 0; i < inv.size(); i++) {
            ItemStack s = inv.getStack(i);
            if (!s.isEmpty()) list.add(s);
        }
        // 光标
        ItemStack cursor = player.currentScreenHandler.getCursorStack();
        if (!cursor.isEmpty()) list.add(cursor);
        // 末影箱
        var ec = player.getEnderChestInventory();
        for (int i = 0; i < ec.size(); i++) {
            ItemStack s = ec.getStack(i);
            if (!s.isEmpty()) list.add(s);
        }
    }

    private static void collectAllLivingSlots(LivingEntity living, List<ItemStack> list) {
        ItemStack main = living.getMainHandStack();
        if (!main.isEmpty()) list.add(main);
        ItemStack off = living.getOffHandStack();
        if (!off.isEmpty()) list.add(off);
        for (EquipmentSlot s : List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST,
                EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.BODY)) {
            ItemStack eq = living.getEquippedStack(s);
            if (!eq.isEmpty()) list.add(eq);
        }
    }

    private static void collectPlayer(PlayerEntity player, String slot, List<ItemStack> list) {
        PlayerInventory inv = player.getInventory();

        if (slot.startsWith("hotbar.")) {
            int n = parseIndex(slot, "hotbar.");
            if (n >= 0 && n < 9) list.add(inv.getStack(n));
            return;
        }
        if (slot.startsWith("inventory.")) {
            int n = parseIndex(slot, "inventory.");
            if (n >= 0 && n < inv.size()) list.add(inv.getStack(n));
            return;
        }
        if (slot.startsWith("container.")) {
            int n = parseIndex(slot, "container.");
            if (n >= 0 && n < inv.size()) list.add(inv.getStack(n));
            return;
        }
        if (slot.startsWith("enderchest.")) {
            int n = parseIndex(slot, "enderchest.");
            var ec = player.getEnderChestInventory();
            if (n >= 0 && n < ec.size()) list.add(ec.getStack(n));
            return;
        }
        if (slot.startsWith("player.crafting.")) {
            int n = parseIndex(slot, "player.crafting.");
            if (n >= 0 && n < 9) {
                try {
                    list.add(player.playerScreenHandler.getCraftingInput().getStack(n));
                } catch (Throwable ignored) {}
            }
            return;
        }

        switch (slot) {
            case "weapon.mainhand" -> list.add(player.getMainHandStack());
            case "weapon.offhand" -> list.add(player.getOffHandStack());
            case "armor.head" -> list.add(player.getEquippedStack(EquipmentSlot.HEAD));
            case "armor.chest" -> list.add(player.getEquippedStack(EquipmentSlot.CHEST));
            case "armor.legs" -> list.add(player.getEquippedStack(EquipmentSlot.LEGS));
            case "armor.feet" -> list.add(player.getEquippedStack(EquipmentSlot.FEET));
            case "player.cursor" -> list.add(player.currentScreenHandler.getCursorStack());
        }
    }

    private static int parseIndex(String slot, String prefix) {
        try {
            return Integer.parseInt(slot.substring(prefix.length()));
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    // ==================== Tab 补全 ====================

    private static CompletableFuture<Suggestions> suggest(SuggestionsBuilder builder, StringReader sr) {
        try {
            int cursor = sr.getCursor();
            String full = sr.getString();
            String before = full.substring(0, cursor);

            int open = before.lastIndexOf('{');
            if (open == -1) return builder.buildFuture();

            String inner = before.substring(open + 1);

            if (inner.matches("(?s).*\\bid\\s*:\\s*\"?[^\",}]*$")) {
                String prefix = extractQuotedPrefix(inner, "id");
                for (Identifier iid : Registries.ITEM.getIds()) {
                    if (iid.toString().startsWith(prefix)) builder.suggest(iid.toString());
                }
                return builder.buildFuture();
            }
            if (inner.matches("(?s).*\\bslot\\s*:\\s*\"?[^\",}]*$")) {
                String prefix = extractQuotedPrefix(inner, "slot");
                for (String s : STATIC_SLOTS) {
                    if (s.startsWith(prefix)) builder.suggest(s);
                }
                if ("hotbar.".startsWith(prefix) || prefix.startsWith("hotbar.")) {
                    for (int i = 0; i < 9; i++) builder.suggest("hotbar." + i);
                }
                if ("inventory.".startsWith(prefix) || prefix.startsWith("inventory.")) {
                    for (int i = 0; i < 27; i++) builder.suggest("inventory." + i);
                }
                if ("container.".startsWith(prefix) || prefix.startsWith("container.")) {
                    for (int i = 0; i < 41; i++) builder.suggest("container." + i);
                }
                if ("enderchest.".startsWith(prefix) || prefix.startsWith("enderchest.")) {
                    for (int i = 0; i < 27; i++) builder.suggest("enderchest." + i);
                }
                if ("player.crafting.".startsWith(prefix) || prefix.startsWith("player.crafting.")) {
                    for (int i = 0; i < 9; i++) builder.suggest("player.crafting." + i);
                }
                return builder.buildFuture();
            }
            if (inner.matches("(?s).*\\bcount\\s*:\\s*[^,}]*$")) {
                builder.suggest("1");
                builder.suggest("5");
                builder.suggest("64");
                builder.suggest("\"1..5\"");
                builder.suggest("\"1..\"");
                builder.suggest("\"..5\"");
                return builder.buildFuture();
            }
            if (inner.matches("(?s).*\\bcomponents\\s*:\\s*\\{[^}]*$")) {
                return builder.buildFuture();
            }

            if (!inner.matches("(?s).*\\bid\\s*:")) builder.suggest("id");
            if (!inner.matches("(?s).*\\bcomponents\\s*:")) builder.suggest("components");
            if (!inner.matches("(?s).*\\bcount\\s*:")) builder.suggest("count");
            if (!inner.matches("(?s).*\\bslot\\s*:")) builder.suggest("slot");

            return builder.buildFuture();
        } catch (Exception e) {
            return builder.buildFuture();
        }
    }

    private static String extractQuotedPrefix(String inner, String key) {
        int k = inner.lastIndexOf(key);
        if (k == -1) return "";
        int colon = inner.indexOf(':', k + key.length());
        if (colon == -1) return "";
        String after = inner.substring(colon + 1).trim();
        if (after.startsWith("\"")) after = after.substring(1);
        return after;
    }
}