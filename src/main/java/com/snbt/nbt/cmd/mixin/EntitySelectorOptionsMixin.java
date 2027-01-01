package com.snbt.nbt.cmd.mixin;

import com.snbt.nbt.cmd.command.selector.HasItemSelectorHandler;
import net.minecraft.command.EntitySelectorOptions;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntitySelectorOptions.class)
public class EntitySelectorOptionsMixin {

    @Inject(method = "register", at = @At("TAIL"))
    private static void snbtmodify$registerHasItem(CallbackInfo ci) {
        EntitySelectorOptionsInvoker.invokePutOption(
                "hasitem",
                HasItemSelectorHandler::handle,
                reader -> true,
                Text.translatable("snbtmodify.selector.hasitem.description")
        );
    }
}