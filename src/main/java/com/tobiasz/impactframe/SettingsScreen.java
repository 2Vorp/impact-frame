package com.tobiasz.impactframe;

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
        int top = height / 2 - 90;
        Settings.Option[] options = Settings.Option.values();
        for (int i = 0; i < options.length; i++) {
            Settings.Option o = options[i];
            addRenderableWidget(Button.builder(text(o), b -> {
                o.next();
                b.setMessage(text(o));
            }).bounds(width / 2 - 154 + (i % 2) * 158, top + (i / 2) * 22, 150, 20).build());
        }

        int y = top + 7 * 22 + 6;
        addRenderableWidget(Button.builder(Component.literal("Test"), b -> {
            onClose();
            ImpactFrame.test();
        }).bounds(width / 2 - 154, y, 100, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Reset"), b -> {
            for (Settings.Option o : options) o.reset();
            rebuildWidgets();
        }).bounds(width / 2 - 50, y, 100, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Done"), b -> onClose())
                .bounds(width / 2 + 54, y, 100, 20).build());
    }

    private static Component text(Settings.Option o) {
        return Component.literal(o.label + ": " + o.value());
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        super.extractRenderState(g, mouseX, mouseY, delta);
        String s = title.getString();
        g.text(font, s, (width - font.width(s)) / 2, height / 2 - 105, 0xFFFFFFFF, true);
    }

    @Override
    public void onClose() {
        Settings.save();
        minecraft.gui.setScreen(null);
    }
}
