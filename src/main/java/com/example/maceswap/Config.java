package com.example.maceswap;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** Settings, saved in config/maceswap.json. */
public class Config {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("maceswap.json");

    public boolean enabled = true;
    public boolean toggleSound = true;
    public boolean shieldSlam = true;
    public boolean visibleSwap = true;

    public boolean swordToMace = true;
    public boolean maceToSword = true;
    public boolean axeToMace = true;
    public boolean maceToAxe = true;
    public boolean chestplateToMace = true;
    public boolean maceToChestplate = true;

    // Left click with a wind charge: swap to the spear in the same tick (Lunge)
    public boolean lungeSwap = true;
    public int lungeReturnDelay = 50;

    // Pick the Breach mace for short falls and another mace for long ones
    public boolean swapMessage = true;
    public boolean smartMace = true;
    public double smashFallBlocks = 1.5;

    // Milliseconds before swapping back, in steps of 50 (one game tick)
    public int swordDelay = 50;
    public int axeDelay = 50;
    public int chestplateDelay = 50;

    // Blocks you must have fallen before a swap happens. 0 = always swap
    public double fallBlocks = 0;

    public static Config load() {
        try {
            if (Files.exists(FILE)) {
                Config loaded = GSON.fromJson(Files.readString(FILE), Config.class);
                if (loaded != null) return loaded;
            }
        } catch (IOException | RuntimeException e) {
            System.err.println("[Mace Swap] Could not read settings, using defaults: " + e);
        }
        return new Config();
    }

    public void save() {
        try {
            Files.writeString(FILE, GSON.toJson(this));
        } catch (IOException e) {
            System.err.println("[Mace Swap] Could not save settings: " + e);
        }
    }
}
