package com.snbt.nbt.cmd.integration;

import net.minecraft.client.gui.ScreenRect;
import net.minecraft.client.gui.tab.Tab;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.text.Text;

import java.util.function.Consumer;

public class RestrictTab implements Tab {
    public RestrictTab(ModMenuIntegration.ModConfigScreen parent) {}

    @Override public Text getTitle() { return Text.translatable("snbtmodify.modmenu.tab.restrict"); }
    @Override public Text getNarratedHint() { return Text.empty(); }
    @Override public void forEachChild(Consumer<ClickableWidget> consumer) {}
    @Override public void refreshGrid(ScreenRect tabArea) {}
}