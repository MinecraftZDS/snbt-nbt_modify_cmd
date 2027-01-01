package com.snbt.nbt.cmd.procedure.snbt.item;

import com.snbt.nbt.cmd.config.ModConfig;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.ProfileComponent;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.concurrent.TimeUnit;

public final class ProfileProcedure {
    private ProfileProcedure() {}

    private static final HttpClient HTTP = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(3))
            .build();

    private static final String DEVELOPER_NAME = "MinecraftZDS";
    private static final long EGG_DELAY_MS = 1500L;

    public static int execute(ServerCommandSource source, Entity target, String name) {
        if (!(target instanceof LivingEntity living)) {
            source.sendError(Text.translatable("snbtmodify.error.no_living_entity"));
            return 0;
        }
        ItemStack stack = living.getMainHandStack();
        if (stack.isEmpty()) {
            source.sendError(Text.translatable("snbtmodify.error.empty_hand"));
            return 0;
        }

        // ===== 前置检查：必须是玩家头颅 =====
        if (ModConfig.getInstance().requirePlayerHeadForProfile && !stack.isOf(Items.PLAYER_HEAD)) {
            source.sendError(Text.translatable("snbtmodify.error.require_player_head"));
            return 0;
        }

        // ===== 检查通过后才决定是否触发彩蛋 =====
        if (DEVELOPER_NAME.equalsIgnoreCase(name)) {
            playDeveloperEasterEgg(source, () -> apply(source, target, name, stack));
        } else {
            apply(source, target, name, stack);
        }
        return 1;
    }

    private static void apply(ServerCommandSource source, Entity target, String name, ItemStack stack) {
        ProfileComponent component = ProfileComponent.ofDynamic(name);
        stack.set(DataComponentTypes.PROFILE, component);

        source.sendFeedback(
                () -> Text.translatable("snbtmodify.profile.success",
                        target.getName().getString(), name),
                false
        );

        if (!isPremiumAccount(name)) {
            source.sendFeedback(
                    () -> Text.translatable("snbtmodify.profile.not_premium"),
                    false
            );
        }
    }

    private static void playDeveloperEasterEgg(ServerCommandSource source, Runnable then) {
        MinecraftServer server = source.getServer();
        Executor delayed = CompletableFuture.delayedExecutor(EGG_DELAY_MS, TimeUnit.MILLISECONDS, server);

        String[] keys = {
                "snbtmodify.profile.egg.developer_1",
                "snbtmodify.profile.egg.developer_2",
                "snbtmodify.profile.egg.developer_3",
                "snbtmodify.profile.egg.developer_4"
        };

        source.sendFeedback(() -> Text.translatable(keys[0]), false);

        CompletableFuture<Void> chain = CompletableFuture.completedFuture(null);
        for (int i = 1; i < keys.length; i++) {
            final String key = keys[i];
            chain = chain.thenRunAsync(
                    () -> source.sendFeedback(() -> Text.translatable(key), false),
                    delayed
            );
        }
        chain.thenRunAsync(then, delayed);
    }

    private static boolean isPremiumAccount(String name) {
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create("https://api.mojang.com/users/profiles/minecraft/" + name))
                    .timeout(Duration.ofSeconds(3))
                    .GET()
                    .build();
            HttpResponse<String> response = HTTP.send(request, HttpResponse.BodyHandlers.ofString());
            return response.statusCode() == 200;
        } catch (Exception e) {
            return false;
        }
    }
}