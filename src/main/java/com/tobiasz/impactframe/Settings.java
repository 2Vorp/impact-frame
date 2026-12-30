package com.tobiasz.impactframe;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

import net.fabricmc.loader.api.FabricLoader;

public class Settings {
    public static final String[] TRIGGER = {"Off", "All hits", "Crits only", "Kills only"};
    public static final String[] SPEAR_TRIGGER = {"Off", "All hits", "Kills only"};
    public static final String[] ON_OFF = {"Off", "On"};

    // Every option: saved key, menu label, choices to click through, default
    public enum Option {
        SWORD("Sword", TRIGGER, 1),
        MACE("Mace", TRIGGER, 1),
        AXE("Axe", TRIGGER, 0),
        SPEAR("Spear", SPEAR_TRIGGER, 1),
        OTHER("Other / fist", TRIGGER, 0),
        DURATION("Duration (ms)", new String[] {"80", "120", "160", "200", "250", "300", "400", "500", "700", "1000"}, 3),
        COOLDOWN("Cooldown (ms)", new String[] {"400", "600", "1000", "2000", "5000"}, 0),
        STYLE("Colours", new String[] {"Black/white", "Red", "Blue", "Purple"}, 0),
        SILHOUETTE("Silhouette", ON_OFF, 1),
        OUTLINE("Outline", new String[] {"Off", "Thin", "Thick"}, 1),
        INVERT("Invert halfway", ON_OFF, 1),
        LINES("Speed lines", new String[] {"0", "40", "70", "110", "160", "220"}, 3),
        THICKNESS("Line thickness", new String[] {"Thin", "Medium", "Thick", "Huge"}, 1),
        GAP("Clear centre", new String[] {"Small", "Medium", "Large"}, 2),
        FADE("Line fade (ms)", new String[] {"0", "80", "150", "300", "500"}, 2);

        public final String label;
        public final String[] choices;
        private final int fallback;
        private int index;

        Option(String label, String[] choices, int fallback) {
            this.label = label;
            this.choices = choices;
            this.fallback = fallback;
            this.index = fallback;
        }

        public int index() { return index; }
        public String value() { return choices[index]; }
        public int number() { return Integer.parseInt(value()); }
        public void next() { index = (index + 1) % choices.length; }
        public void reset() { index = fallback; }
    }

    private static final Path FILE =
            FabricLoader.getInstance().getConfigDir().resolve("impactframe-v3.properties");

    public static void load() {
        Properties p = new Properties();
        try (Reader in = Files.newBufferedReader(FILE)) {
            p.load(in);
            for (Option o : Option.values()) {
                int i = Integer.parseInt(p.getProperty(o.name(), "" + o.fallback));
                if (i >= 0 && i < o.choices.length) o.index = i;
            }
        } catch (IOException | IllegalArgumentException e) {
            // first launch or a broken file: keep the defaults
        }
    }

    public static void save() {
        Properties p = new Properties();
        for (Option o : Option.values()) p.setProperty(o.name(), "" + o.index);
        try (Writer out = Files.newBufferedWriter(FILE)) {
            p.store(out, "Impact Frame");
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
