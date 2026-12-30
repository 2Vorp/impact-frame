package com.tobiasz.impactframe;

import com.tobiasz.impactframe.Settings.Option;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class SettingsScreen extends Screen {
    public SettingsScreen() {
        super(Component.literal("Impact Frame"));
    }

    private static final String[] TABS = {"Weapons", "Look", "Timing"};
    private static final Settings.Option[][] PAGES = {
        {Option.SWORD, Option.MACE, Option.AXE, Option.SPEAR, Option.OTHER},
        {Option.STYLE, Option.SILHOUETTE, Option.OUTLINE, Option.LINES, Option.THICKNESS, Option.GAP},
        {Option.DURATION, Option.INVERT, Option.FADE, Option.COOLDOWN}
    };
    private static int page = 0;

    @Override
    protected void init() {
        int top = height / 2 - 90;

        for (int i = 0; i < TABS.length; i++) {
            int tab = i;
            Button button = Button.builder(Component.literal(TABS[i]), b -> {
                page = tab;
                rebuildWidgets();
            }).bounds(width / 2 - 154 + i * 104, top, 100, 20).build();
            button.active = tab != page; // the open tab is greyed out
            addRenderableWidget(button);
        }

        Settings.Option[] options = PAGES[page];
        for (int i = 0; i < options.length; i++) {
            Settings.Option o = options[i];
            addRenderableWidget(Button.builder(text(o), b -> {
                o.next();
                b.setMessage(text(o));
            }).bounds(width / 2 - 100, top + 30 + i * 22, 200, 20).build());
        }

        int y = top + 30 + 6 * 22 + 8;
        addRenderableWidget(Button.builder(Component.literal("Test"), b -> {
            onClose();
            ImpactFrame.test();
        }).bounds(width / 2 - 154, y, 100, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Reset all"), b -> {
            for (Settings.Option o : Settings.Option.values()) o.reset();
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
