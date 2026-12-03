package com.zefirka.swap;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;

public class ZefirkaConfig {
    public enum Mode { FAST, NORMAL }
    public enum Weapon { CROSSBOW, BOW }

    public boolean enabled = true;
    public Mode mode = Mode.NORMAL;
    public Weapon weapon = Weapon.CROSSBOW;
    public int delayTicks = 1;      // 1..20
    public boolean slabSwap = true; // only swaps to the slab, never places it
    public boolean showCounter = true; // TNT minecart counter on screen

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static ZefirkaConfig instance;

    private static Path path() {
        return FabricLoader.getInstance().getConfigDir().resolve("zefirkaswap.json");
    }

    public static ZefirkaConfig get() {
        if (instance == null) {
            try {
                Path p = path();
                if (Files.exists(p)) {
                    instance = GSON.fromJson(Files.readString(p), ZefirkaConfig.class);
                }
            } catch (Exception ignored) {
            }
            if (instance == null) instance = new ZefirkaConfig();
            if (instance.mode == null) instance.mode = Mode.NORMAL;
            if (instance.weapon == null) instance.weapon = Weapon.CROSSBOW;
            instance.delayTicks = Math.max(1, Math.min(20, instance.delayTicks));
        }
        return instance;
    }

    public static void save() {
        try {
            Files.writeString(path(), GSON.toJson(get()));
        } catch (Exception ignored) {
        }
    }
}
