package com.snbt.nbt.cmd.mixin;

import com.snbt.nbt.cmd.SnbtModifyClientMod;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Screen.class)
public class TitleScreenMixin {

    @Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
    private void snbtmodify$reloadSplash(KeyInput input, CallbackInfoReturnable<Boolean> cir) {
        if (!((Object) this instanceof TitleScreen)) return;

        // 刷新键：随机换一次
        if (matches(input, SnbtModifyClientMod.RELOAD_SPLASH)) {
            MinecraftClient.getInstance().setScreen(new TitleScreen());
            cir.setReturnValue(true);
            return;
        }

        // 锁定键：切换只显示 mod 标语
        if (matches(input, SnbtModifyClientMod.PIN_MOD_SPLASH)) {
            SnbtModifyClientMod.pinModSplash = !SnbtModifyClientMod.pinModSplash;
            MinecraftClient.getInstance().setScreen(new TitleScreen());
            cir.setReturnValue(true);
        }
    }

    private static boolean matches(KeyInput input, KeyBinding kb) {
        if (kb == null || kb.isUnbound()) return false;
        int bound = InputUtil.fromTranslationKey(kb.getBoundKeyTranslationKey()).getCode();
        return bound != -1 && input.key() == bound;
    }
}