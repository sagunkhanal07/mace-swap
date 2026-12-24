package com.example.maceswap;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class MaceSwap implements ClientModInitializer {
    private static boolean enabled = true;
    // Slot to go back to after the hit, or -1 if no swap is waiting
    private static int previousSlot = -1;

    @Override
    public void onInitializeClient() {
        KeyMapping.Category category = KeyMapping.Category.register(
                Identifier.fromNamespaceAndPath("maceswap", "main"));
        KeyMapping toggle = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.maceswap.toggle", InputConstants.Type.KEYBOARD, InputConstants.KEY_P, category));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (previousSlot != -1) {
                if (client.player != null) {
                    client.player.getInventory().setSelectedSlot(previousSlot);
                }
                previousSlot = -1;
            }
            while (toggle.consumeClick()) {
                enabled = !enabled;
                if (client.player != null) {
                    client.player.sendOverlayMessage(
                            Component.literal("Mace Swap: " + (enabled ? "ON" : "OFF")));
                }
            }
        });
    }

    /** Runs just before the game handles an attack on an entity. */
    public static void beforeAttack() {
        Minecraft client = Minecraft.getInstance();
        if (!enabled || previousSlot != -1 || client.player == null) return;

        Inventory inventory = client.player.getInventory();
        ItemStack held = inventory.getItem(inventory.getSelectedSlot());
        if (!held.is(ItemTags.SWORDS) && !held.is(ItemTags.AXES)) return;

        // Hotbar is slots 0 to 8; the leftmost mace wins
        for (int slot = 0; slot < 9; slot++) {
            if (inventory.getItem(slot).is(Items.MACE)) {
                previousSlot = inventory.getSelectedSlot();
                inventory.setSelectedSlot(slot);
                return;
            }
        }
    }
}
