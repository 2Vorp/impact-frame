package com.tobiasz.impactframe;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

import net.fabricmc.loader.api.FabricLoader;

public class Settings {
    public enum Mode {
        OFF("Off"), ALL("All hits"), CRIT("Critical hits only");

        public final String label;

        Mode(String label) { this.label = label; }

        public Mode next() { return values()[(ordinal() + 1) % values().length]; }
    }

    public static Mode sword = Mode.ALL;
    public static Mode mace = Mode.ALL;
    public static Mode axe = Mode.OFF;
    public static int duration = 200; // milliseconds

    private static final Path FILE =
            FabricLoader.getInstance().getConfigDir().resolve("impactframe.properties");

    public static void load() {
        Properties p = new Properties();
        try (Reader in = Files.newBufferedReader(FILE)) {
            p.load(in);
            sword = Mode.valueOf(p.getProperty("sword", sword.name()));
            mace = Mode.valueOf(p.getProperty("mace", mace.name()));
            axe = Mode.valueOf(p.getProperty("axe", axe.name()));
            duration = Integer.parseInt(p.getProperty("duration", "200"));
        } catch (IOException | IllegalArgumentException e) {
            // first launch or a broken file: keep the defaults
        }
    }

    public static void save() {
        Properties p = new Properties();
        p.setProperty("sword", sword.name());
        p.setProperty("mace", mace.name());
        p.setProperty("axe", axe.name());
        p.setProperty("duration", Integer.toString(duration));
        try (Writer out = Files.newBufferedWriter(FILE)) {
            p.store(out, "Impact Frame");
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
