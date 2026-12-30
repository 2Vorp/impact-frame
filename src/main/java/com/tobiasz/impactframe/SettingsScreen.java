package com.tobiasz.impactframe;

import java.util.function.Supplier;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class SettingsScreen extends Screen {
    public SettingsScreen() {
        super(Component.literal("Impact Frame"));
    }

    @Override
    protected void init() {
        int x = width / 2 - 100;
        int y = height / 2 - 70;

        option(x, y, () -> "Sword: " + Settings.sword.label,
                () -> Settings.sword = Settings.sword.next());
        option(x, y + 24, () -> "Mace: " + Settings.mace.label,
                () -> Settings.mace = Settings.mace.next());
        option(x, y + 48, () -> "Axe: " + Settings.axe.label,
                () -> Settings.axe = Settings.axe.next());
        // click to step from 100 ms up to 1000 ms, then back to 100
        option(x, y + 72, () -> "Duration: " + Settings.duration + " ms",
                () -> Settings.duration = Settings.duration >= 1000 ? 100 : Settings.duration + 50);

        addRenderableWidget(Button.builder(Component.literal("Done"), b -> onClose())
                .bounds(x, y + 108, 200, 20).build());
    }

    private void option(int x, int y, Supplier<String> label, Runnable change) {
        addRenderableWidget(Button.builder(Component.literal(label.get()), b -> {
            change.run();
            b.setMessage(Component.literal(label.get()));
        }).bounds(x, y, 200, 20).build());
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        super.extractRenderState(g, mouseX, mouseY, delta);
        String text = title.getString();
        g.text(font, text, (width - font.width(text)) / 2, height / 2 - 90, 0xFFFFFFFF, true);
    }

    @Override
    public void onClose() {
        Settings.save();
        minecraft.gui.setScreen(null);
    }
}
