package dev.blanc.mod;

import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;

/** Persists the user's choice: Blanc UI (default) or Java Edition UI. */
public final class BlancConfig {
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("blanc_ui.txt");
    private static Boolean cached;

    private BlancConfig() {}

    public static boolean blancUi() {
        if (cached == null) {
            try {
                cached = !Files.exists(FILE) || !Files.readString(FILE).trim().equalsIgnoreCase("vanilla");
            } catch (Exception e) {
                cached = true;
            }
        }
        return cached;
    }

    public static void setBlancUi(boolean on) {
        cached = on;
        try {
            Files.createDirectories(FILE.getParent());
            Files.writeString(FILE, on ? "blanc" : "vanilla");
        } catch (Exception ignored) {
        }
    }
}
