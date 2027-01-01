package com.snbt.nbt.cmd.integration;

import com.snbt.nbt.cmd.config.ModConfig;
import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ConfirmScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.tab.TabManager;
import net.minecraft.client.gui.tooltip.Tooltip;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.client.gui.widget.TabNavigationWidget;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

public class ModMenuIntegration implements ModMenuApi {

    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return ModConfigScreen::new;
    }

    public static class ModConfigScreen extends Screen {
        private static final Text TITLE = Text.translatable("snbtmodify.modmenu.title");

        private static final int CONTENT_TOP = 40;
        private static final int CONTENT_BOTTOM_MARGIN = 40;
        private static final int ROW_LEFT = 30;
        private static final int ROW_HEIGHT = 24;
        private static final int BUTTON_WIDTH = 90;
        private static final int SCROLLBAR_WIDTH = 4;
        private static final int SCROLLBAR_RIGHT_MARGIN = 10;

        private final Screen parent;
        private final ModConfig config = ModConfig.getInstance();

        private TabManager tabManager;
        private TabNavigationWidget tabNavigation;
        private final List<ClickableWidget> contentWidgets = new ArrayList<>();
        private int currentTab = 0;
        private int scrollOffset = 0;
        private final List<ConfigOption> options = new ArrayList<>();
        private boolean changed = false;

        public ModConfigScreen(Screen parent) {
            super(TITLE);
            this.parent = parent;
        }

        @Override
        protected void init() {
            super.init();
            changed = false;
            options.clear();
            contentWidgets.clear();

            this.tabManager = new TabManager(
                    this::addDrawableChild,
                    this::remove,
                    tab -> {
                        int idx = (tab instanceof GetTab) ? 1 : 0;
                        if (idx != currentTab) {
                            currentTab = idx;
                            scrollOffset = 0;
                            if (client != null) client.execute(this::rebuildContent);
                        }
                    },
                    tab -> {}
            );

            this.tabNavigation = TabNavigationWidget.builder(tabManager, this.width)
                    .tabs(new RestrictTab(this), new GetTab(this))
                    .build();
            this.tabNavigation.init();
            this.addDrawableChild(tabNavigation);
            this.tabNavigation.selectTab(currentTab, false);

            buildOptions();
            addContentWidgets();

            int buttonY = height - 25;
            addDrawableChild(ButtonWidget.builder(
                    Text.translatable("snbtmodify.modmenu.save"),
                    button -> { saveAll(); if (client != null) client.setScreen(parent); }
            ).dimensions(width / 2 - 102, buttonY, 100, 20).build());

            addDrawableChild(ButtonWidget.builder(
                    Text.translatable("snbtmodify.modmenu.exit"),
                    button -> tryExit()
            ).dimensions(width / 2 + 2, buttonY, 100, 20).build());
        }

        private void addContentWidgets() {
            int visibleTop = CONTENT_TOP;
            int visibleBottom = height - CONTENT_BOTTOM_MARGIN;
            int visibleHeight = visibleBottom - visibleTop;
            int totalHeight = options.size() * ROW_HEIGHT;
            int maxScroll = Math.max(0, totalHeight - visibleHeight);
            if (scrollOffset > maxScroll) scrollOffset = maxScroll;
            if (scrollOffset < 0) scrollOffset = 0;

            int rowY = visibleTop - scrollOffset + 6;
            for (ConfigOption opt : options) {
                opt.labelX = ROW_LEFT;
                opt.labelY = rowY + 6;

                int widgetX = width - ROW_LEFT - BUTTON_WIDTH;
                if (rowY + 20 > visibleTop && rowY < visibleBottom) {
                    ClickableWidget widget = opt.createWidget(widgetX, rowY, BUTTON_WIDTH);
                    contentWidgets.add(widget);
                    addDrawableChild(widget);
                }
                rowY += ROW_HEIGHT;
            }
        }

        private void rebuildContent() {
            for (ClickableWidget w : contentWidgets) {
                this.remove(w);
            }
            contentWidgets.clear();
            options.clear();
            buildOptions();
            addContentWidgets();
        }

        private void buildOptions() {
            if (currentTab == 0) {
                options.add(new BooleanOption(
                        Text.translatable("snbtmodify.modmenu.restrictBees"),
                        Text.translatable("snbtmodify.modmenu.tooltip.restrictBees"),
                        () -> config.restrictBees, v -> config.restrictBees = v));
                options.add(new BooleanOption(
                        Text.translatable("snbtmodify.modmenu.restrictBucketEntityData"),
                        Text.translatable("snbtmodify.modmenu.tooltip.restrictBucketEntityData"),
                        () -> config.restrictBucketEntityData, v -> config.restrictBucketEntityData = v));
                options.add(new BooleanOption(
                        Text.translatable("snbtmodify.modmenu.restrictBundleContents"),
                        Text.translatable("snbtmodify.modmenu.tooltip.restrictBundleContents"),
                        () -> config.restrictBundleContents, v -> config.restrictBundleContents = v));
                options.add(new BooleanOption(
                        Text.translatable("snbtmodify.modmenu.restrictChargedProjectiles"),
                        Text.translatable("snbtmodify.modmenu.tooltip.restrictChargedProjectiles"),
                        () -> config.restrictChargedProjectiles, v -> config.restrictChargedProjectiles = v));
                options.add(new BooleanOption(
                        Text.translatable("snbtmodify.modmenu.restrictSpawnEgg"),
                        Text.translatable("snbtmodify.modmenu.tooltip.restrictSpawnEgg"),
                        () -> config.restrictSpawnEgg, v -> config.restrictSpawnEgg = v));
                options.add(new BooleanOption(
                        Text.translatable("snbtmodify.modmenu.restrictFireworkStar"),
                        Text.translatable("snbtmodify.modmenu.tooltip.restrictFireworkStar"),
                        () -> config.restrictFireworkStar, v -> config.restrictFireworkStar = v));
                options.add(new BooleanOption(
                        Text.translatable("snbtmodify.modmenu.restrictFireworkRocket"),
                        Text.translatable("snbtmodify.modmenu.tooltip.restrictFireworkRocket"),
                        () -> config.restrictFireworkRocket, v -> config.restrictFireworkRocket = v));
                options.add(new BooleanOption(
                        Text.translatable("snbtmodify.modmenu.restrictGoatHorn"),
                        Text.translatable("snbtmodify.modmenu.tooltip.restrictGoatHorn"),
                        () -> config.restrictGoatHorn, v -> config.restrictGoatHorn = v));
                options.add(new BooleanOption(
                        Text.translatable("snbtmodify.modmenu.restrictCompass"),
                        Text.translatable("snbtmodify.modmenu.tooltip.restrictCompass"),
                        () -> config.restrictCompass, v -> config.restrictCompass = v));
                options.add(new BooleanOption(
                        Text.translatable("snbtmodify.modmenu.restrictPotionItem"),
                        Text.translatable("snbtmodify.modmenu.tooltip.restrictPotionItem"),
                        () -> config.restrictPotionItem, v -> config.restrictPotionItem = v));
                options.add(new BooleanOption(
                        Text.translatable("snbtmodify.modmenu.restrictKnowledgeBook"),
                        Text.translatable("snbtmodify.modmenu.tooltip.restrictKnowledgeBook"),
                        () -> config.restrictKnowledgeBook, v -> config.restrictKnowledgeBook = v));
                options.add(new BooleanOption(
                        Text.translatable("snbtmodify.modmenu.restrictEnchantedBook"),
                        Text.translatable("snbtmodify.modmenu.tooltip.restrictEnchantedBook"),
                        () -> config.restrictEnchantedBook, v -> config.restrictEnchantedBook = v));
                options.add(new BooleanOption(
                        Text.translatable("snbtmodify.modmenu.restrictSuspiciousStew"),
                        Text.translatable("snbtmodify.modmenu.tooltip.restrictSuspiciousStew"),
                        () -> config.restrictSuspiciousStew, v -> config.restrictSuspiciousStew = v));
                options.add(new BooleanOption(
                        Text.translatable("snbtmodify.modmenu.restrictWrittenBook"),
                        Text.translatable("snbtmodify.modmenu.tooltip.restrictWrittenBook"),
                        () -> config.restrictWrittenBook, v -> config.restrictWrittenBook = v));
                options.add(new BooleanOption(
                        Text.translatable("snbtmodify.modmenu.restrictWritableBook"),
                        Text.translatable("snbtmodify.modmenu.tooltip.restrictWritableBook"),
                        () -> config.restrictWritableBook, v -> config.restrictWritableBook = v));
                options.add(new BooleanOption(
                        Text.translatable("snbtmodify.modmenu.requirePlayerHeadForProfile"),
                        Text.translatable("snbtmodify.modmenu.tooltip.requirePlayerHeadForProfile"),
                        () -> config.requirePlayerHeadForProfile, v -> config.requirePlayerHeadForProfile = v));
                options.add(new BooleanOption(
                        Text.translatable("snbtmodify.modmenu.enforceValidItem"),
                        Text.translatable("snbtmodify.modmenu.tooltip.enforceValidItem"),
                        () -> config.enforceValidItem, v -> config.enforceValidItem = v));
            } else {
                options.add(new IntSliderOption(
                        Text.translatable("snbtmodify.modmenu.getMaxChars"),
                        Text.translatable("snbtmodify.modmenu.tooltip.getMaxChars"),
                        100, 400, 10,
                        () -> config.getMaxChars, v -> config.getMaxChars = v));
                options.add(new BooleanOption(
                        Text.translatable("snbtmodify.modmenu.getAutoWrapHtml"),
                        Text.translatable("snbtmodify.modmenu.tooltip.getAutoWrapHtml"),
                        () -> config.getAutoWrapHtml, v -> config.getAutoWrapHtml = v));
                options.add(new IntSliderOption(
                        Text.translatable("snbtmodify.modmenu.getIndentSpaces"),
                        Text.translatable("snbtmodify.modmenu.tooltip.getIndentSpaces"),
                        2, 8, 2,
                        () -> config.getIndentSpaces, v -> config.getIndentSpaces = v));
                options.add(new StringOption(
                        Text.translatable("snbtmodify.modmenu.getOutputFormat"),
                        Text.translatable("snbtmodify.modmenu.tooltip.getOutputFormat"),
                        List.of("json", "snbt"),
                        () -> config.getOutputFormat, v -> config.getOutputFormat = v));
            }
        }

        private void saveAll() { config.save(); changed = false; }

        private void tryExit() {
            if (!changed) { if (client != null) client.setScreen(parent); return; }
            if (client != null) {
                client.setScreen(new ConfirmScreen(
                        confirmed -> { if (client != null) client.setScreen(confirmed ? parent : this); },
                        Text.translatable("snbtmodify.modmenu.notSave.title"),
                        Text.translatable("snbtmodify.modmenu.notSave.message")));
            }
        }

        @Override
        public boolean mouseScrolled(double mouseX, double mouseY, double h, double v) {
            int visibleHeight = height - CONTENT_BOTTOM_MARGIN - CONTENT_TOP;
            int totalHeight = options.size() * ROW_HEIGHT;
            int maxScroll = Math.max(0, totalHeight - visibleHeight);
            int newOffset = (int) Math.max(0, Math.min(maxScroll, scrollOffset - v * 20));
            if (newOffset != scrollOffset) {
                scrollOffset = newOffset;
                rebuildContent();
            }
            return true;
        }

        @Override
        public void render(DrawContext context, int mouseX, int mouseY, float delta) {
            super.render(context, mouseX, mouseY, delta);

            int visibleTop = CONTENT_TOP;
            int visibleBottom = height - CONTENT_BOTTOM_MARGIN;
            for (ConfigOption opt : options) {
                if (opt.labelY + 9 < visibleTop || opt.labelY > visibleBottom) continue;
                context.drawText(textRenderer, opt.label, opt.labelX, opt.labelY, 0xFFFFFFFF, false);
            }

            int totalHeight = options.size() * ROW_HEIGHT;
            int visibleHeight = visibleBottom - visibleTop;
            if (totalHeight > visibleHeight) {
                int barX = width - SCROLLBAR_RIGHT_MARGIN - SCROLLBAR_WIDTH;
                int barTop = visibleTop + 6;
                int barHeight = visibleHeight - 12;
                context.fill(barX, barTop, barX + SCROLLBAR_WIDTH, barTop + barHeight, 0x40FFFFFF);
                int sliderHeight = Math.max(20, barHeight * visibleHeight / totalHeight);
                int maxScroll = totalHeight - visibleHeight;
                int sliderY = barTop + (maxScroll == 0 ? 0 : (barHeight - sliderHeight) * scrollOffset / maxScroll);
                context.fill(barX, sliderY, barX + SCROLLBAR_WIDTH, sliderY + sliderHeight, 0xFFAAAAAA);
            }
        }

        @Override
        public boolean keyPressed(KeyInput keyInput) {
            if (keyInput.key() == 256) { tryExit(); return true; }
            return super.keyPressed(keyInput);
        }

        // ---------- 配置项抽象 ----------

        private abstract static class ConfigOption {
            final Text label;
            final Text tooltip;
            int labelX, labelY;
            ConfigOption(Text label, Text tooltip) {
                this.label = label;
                this.tooltip = tooltip;
            }
            abstract ClickableWidget createWidget(int x, int y, int width);
        }

        private class BooleanOption extends ConfigOption {
            private final BooleanSupplier getter;
            private final Consumer<Boolean> setter;
            private boolean localValue;
            BooleanOption(Text label, Text tooltip, BooleanSupplier getter, Consumer<Boolean> setter) {
                super(label, tooltip);
                this.getter = getter;
                this.setter = setter;
            }
            @Override
            ClickableWidget createWidget(int x, int y, int width) {
                localValue = getter.getAsBoolean();
                return ButtonWidget.builder(buttonText(), b -> {
                            localValue = !localValue; b.setMessage(buttonText());
                            setter.accept(localValue); changed = true;
                        })
                        .tooltip(Tooltip.of(tooltip))
                        .dimensions(x, y, width, 20)
                        .build();
            }
            private Text buttonText() {
                return localValue ? Text.translatable("options.on") : Text.translatable("options.off");
            }
        }

        private class IntSliderOption extends ConfigOption {
            private final int min, max, step;
            private final IntSupplier getter;
            private final IntConsumer setter;
            private int localValue;
            IntSliderOption(Text label, Text tooltip, int min, int max, int step,
                            IntSupplier getter, IntConsumer setter) {
                super(label, tooltip);
                this.min = min; this.max = max; this.step = step;
                this.getter = getter; this.setter = setter;
            }
            @Override
            ClickableWidget createWidget(int x, int y, int width) {
                localValue = clamp(getter.getAsInt());
                SliderWidget slider = new SliderWidget(x, y, width, 20, sliderText(), sliderValue()) {
                    @Override protected void updateMessage() { localValue = denormalize(this.value); this.setMessage(sliderText()); }
                    @Override protected void applyValue() { localValue = denormalize(this.value); setter.accept(localValue); changed = true; }
                };
                slider.setTooltip(Tooltip.of(tooltip));
                return slider;
            }
            private Text sliderText() { return Text.literal(String.valueOf(localValue)); }
            private double sliderValue() { return normalize(localValue); }
            private int clamp(int v) { return Math.max(min, Math.min(max, v)); }
            private double normalize(int v) { return (double)(v - min) / (max - min); }
            private int denormalize(double d) {
                int raw = (int) Math.round(min + d * (max - min));
                return clamp(Math.round((float) raw / step) * step);
            }
        }

        private class StringOption extends ConfigOption {
            private final List<String> values;
            private final Supplier<String> getter;
            private final Consumer<String> setter;
            private String localValue;
            StringOption(Text label, Text tooltip, List<String> values,
                         Supplier<String> getter, Consumer<String> setter) {
                super(label, tooltip);
                this.values = values; this.getter = getter; this.setter = setter;
            }
            @Override
            ClickableWidget createWidget(int x, int y, int width) {
                localValue = getter.get();
                if (!values.contains(localValue)) localValue = values.get(0);
                return ButtonWidget.builder(Text.literal(localValue), b -> {
                            int idx = (values.indexOf(localValue) + 1) % values.size();
                            localValue = values.get(idx); b.setMessage(Text.literal(localValue));
                            setter.accept(localValue); changed = true;
                        })
                        .tooltip(Tooltip.of(tooltip))
                        .dimensions(x, y, width, 20)
                        .build();
            }
        }
    }
}