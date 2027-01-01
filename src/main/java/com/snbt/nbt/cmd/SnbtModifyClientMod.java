package com.snbt.nbt.cmd;

import com.snbt.nbt.cmd.client.SnbtGetClientHandler;
import com.snbt.nbt.cmd.network.SnbtGetPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.Identifier;

public class SnbtModifyClientMod implements ClientModInitializer {

    private static final KeyBinding.Category CATEGORY =
            KeyBinding.Category.create(Identifier.of("snbt-nbt-manager", "main"));

    public static final KeyBinding RELOAD_SPLASH = KeyBindingHelper.registerKeyBinding(
            new KeyBinding(
                    "key.snbtmodify.reload_splash",
                    InputUtil.Type.KEYSYM,
                    InputUtil.UNKNOWN_KEY.getCode(),
                    CATEGORY
            )
    );

    public static final KeyBinding PIN_MOD_SPLASH = KeyBindingHelper.registerKeyBinding(
            new KeyBinding(
                    "key.snbtmodify.pin_mod_splash",
                    InputUtil.Type.KEYSYM,
                    InputUtil.UNKNOWN_KEY.getCode(),
                    CATEGORY
            )
    );

    /** true 时只显示 mod 的 splashes.txt 内容 */
    public static volatile boolean pinModSplash = false;

    @Override
    public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(SnbtGetPayload.ID, (payload, context) -> {
            context.client().execute(() -> SnbtGetClientHandler.handle(payload));
        });
    }
}