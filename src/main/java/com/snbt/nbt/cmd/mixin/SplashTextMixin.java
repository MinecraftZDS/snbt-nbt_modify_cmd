package com.snbt.nbt.cmd.mixin;

import com.snbt.nbt.cmd.SnbtModifyClientMod;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.screen.SplashTextRenderer;
import net.minecraft.client.resource.SplashTextResourceSupplier;
import net.minecraft.resource.ResourceManager;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.util.profiler.Profiler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;

@Mixin(SplashTextResourceSupplier.class)
public class SplashTextMixin {

    private static final Style SPLASH_STYLE = Style.EMPTY.withColor(0xFFFFFF00);
    private static List<Text> modSplashesCache = null;

    @ModifyVariable(method = "apply", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private List<Text> snbtmodify$mergeModSplashes(List<Text> original) {
        List<Text> mine = loadModSplashes();
        if (mine.isEmpty()) return original;
        List<Text> merged = new ArrayList<>(original);
        for (Text t : mine) {
            if (!merged.contains(t)) merged.add(t);
        }
        return merged;
    }

    @Inject(method = "get", at = @At("HEAD"), cancellable = true)
    private void snbtmodify$pinModSplash(CallbackInfoReturnable<SplashTextRenderer> cir) {
        if (!SnbtModifyClientMod.pinModSplash) return;
        List<Text> mine = modSplashesCache;
        if (mine == null || mine.isEmpty()) return;
        int idx = ThreadLocalRandom.current().nextInt(mine.size());
        cir.setReturnValue(new SplashTextRenderer(mine.get(idx)));
    }

    private static List<Text> loadModSplashes() {
        if (modSplashesCache != null) return modSplashesCache;

        List<Text> list = new ArrayList<>();
        try {
            Optional<net.fabricmc.loader.api.ModContainer> opt =
                    FabricLoader.getInstance().getModContainer("snbt-nbt-manager");
            if (opt.isEmpty()) {
                System.out.println("[SNBT] mod container not found");
                modSplashesCache = list;
                return list;
            }
            Optional<Path> path = opt.get().findPath("assets/snbt-nbt-manager/texts/splashes.txt");
            if (path.isEmpty()) {
                System.out.println("[SNBT] splashes.txt not found in jar");
                modSplashesCache = list;
                return list;
            }
            try (var reader = Files.newBufferedReader(path.get(), StandardCharsets.UTF_8)) {
                String line;
                while ((line = reader.readLine()) != null) {
                    String trimmed = line.trim();
                    if (trimmed.isEmpty()) continue;
                    list.add(Text.literal(trimmed).setStyle(SPLASH_STYLE));
                }
            }
            System.out.println("[SNBT] loaded " + list.size() + " mod splashes");
        } catch (Exception e) {
            System.out.println("[SNBT] failed to load splashes: " + e);
        }
        modSplashesCache = list;
        return list;
    }
}