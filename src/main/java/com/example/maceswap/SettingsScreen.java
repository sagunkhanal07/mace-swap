package com.example.maceswap;

import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.controls.KeyBindsScreen;
import net.minecraft.network.chat.Component;

import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.DoubleFunction;

/** Settings menu: tabs down the left, options on the right. */
public class SettingsScreen extends Screen {
    private static final String[] TABS = {"General", "Swaps", "Timing", "Spear"};

    private final Screen parent;
    private int tab = 0;
    private int row = 0;

    public SettingsScreen(Screen parent) {
        super(Component.literal("Mace Swap settings"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        Config config = MaceSwap.config;
        int left = width / 2 - 145;
        row = 0;

        for (int i = 0; i < TABS.length; i++) {
            int index = i;
            Button button = Button.builder(Component.literal(TABS[i]), b -> {
                tab = index;
                rebuildWidgets();
            }).bounds(left, 30 + i * 24, 80, 20).build();
            button.active = i != tab;
            addRenderableWidget(button);
        }

        if (tab == 0) {
            toggle("Mod enabled", () -> config.enabled, v -> config.enabled = v);
            toggle("Toggle sound", () -> config.toggleSound, v -> config.toggleSound = v);
            toggle("Shield slam (axe)", () -> config.shieldSlam, v -> config.shieldSlam = v);
            toggle("Visible swap", () -> config.visibleSwap, v -> config.visibleSwap = v);
            toggle("Swap message", () -> config.swapMessage, v -> config.swapMessage = v);
        } else if (tab == 1) {
            toggle("Sword to mace", () -> config.swordToMace, v -> config.swordToMace = v);
            toggle("Mace back to sword", () -> config.maceToSword, v -> config.maceToSword = v);
            toggle("Axe to mace", () -> config.axeToMace, v -> config.axeToMace = v);
            toggle("Mace back to axe", () -> config.maceToAxe, v -> config.maceToAxe = v);
            toggle("Chestplate to mace", () -> config.chestplateToMace, v -> config.chestplateToMace = v);
            toggle("Mace back to chestplate", () -> config.maceToChestplate, v -> config.maceToChestplate = v);
        } else if (tab == 2) {
            slider(config.swordDelay / 500.0, v -> "Sword return: " + delay(v) + " ms",
                    v -> config.swordDelay = delay(v));
            slider(config.axeDelay / 500.0, v -> "Axe return: " + delay(v) + " ms",
                    v -> config.axeDelay = delay(v));
            slider(config.chestplateDelay / 500.0, v -> "Chestplate return: " + delay(v) + " ms",
                    v -> config.chestplateDelay = delay(v));
            slider(config.fallBlocks / 5.0,
                    v -> blocks(v) == 0 ? "Fall needed: none" : "Fall needed: " + blocks(v) + " blocks",
                    v -> config.fallBlocks = blocks(v));
            toggle("Smart mace choice", () -> config.smartMace, v -> config.smartMace = v);
            slider(config.smashFallBlocks / 5.0, v -> "Other mace from: " + blocks(v) + " blocks",
                    v -> config.smashFallBlocks = blocks(v));
        } else {
            toggle("Lunge swap (wind charge)", () -> config.lungeSwap, v -> config.lungeSwap = v);
            slider(config.lungeReturnDelay / 500.0, v -> "Back to wind charge: " + delay(v) + " ms",
                    v -> config.lungeReturnDelay = delay(v));
        }

        int bottom = height - 28;
        addRenderableWidget(Button.builder(Component.literal("Reset"), b -> {
            MaceSwap.config = new Config();
            rebuildWidgets();
        }).bounds(left, bottom, 80, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Keys..."),
                b -> minecraft.gui.setScreen(new KeyBindsScreen(this, minecraft.options)))
                .bounds(left + 90, bottom, 95, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Done"), b -> onClose())
                .bounds(left + 195, bottom, 95, 20).build());
    }

    private static int delay(double value) {
        return (int) Math.round(value * 10) * 50;
    }

    private static double blocks(double value) {
        return Math.round(value * 10) / 2.0;
    }

    private void toggle(String name, BooleanSupplier get, Consumer<Boolean> set) {
        addRenderableWidget(Button.builder(label(name, get.getAsBoolean()), button -> {
            set.accept(!get.getAsBoolean());
            button.setMessage(label(name, get.getAsBoolean()));
        }).bounds(width / 2 - 55, 30 + row++ * 24, 200, 20).build());
    }

    private static Component label(String name, boolean on) {
        return Component.literal(name + ": " + (on ? "ON" : "OFF"));
    }

    private void slider(double start, DoubleFunction<String> text, Consumer<Double> set) {
        addRenderableWidget(new AbstractSliderButton(width / 2 - 55, 30 + row++ * 24, 200, 20,
                Component.literal(text.apply(start)), start) {
            @Override
            protected void updateMessage() {
                setMessage(Component.literal(text.apply(value)));
            }

            @Override
            protected void applyValue() {
                set.accept(value);
            }
        });
    }

    @Override
    public void onClose() {
        MaceSwap.config.save();
        minecraft.gui.setScreen(parent);
    }
}
