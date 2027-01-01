package com.snbt.nbt.cmd.mixin;

import com.mojang.brigadier.ParseResults;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(CommandManager.class)
public class CommandManagerMixin {

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private void snbtmodify$blockExecuteSnbtGet(ParseResults<ServerCommandSource> parseResults,
                                                String command,
                                                CallbackInfo ci) {
        String trimmed = command.trim();
        if (trimmed.startsWith("execute")
                && (trimmed.contains(" snbt get ") || trimmed.endsWith(" snbt get"))) {
            parseResults.getContext().getSource().sendError(
                    Text.translatable("snbtmodify.error.get.no_execute"));
            ci.cancel();
        }
    }
}