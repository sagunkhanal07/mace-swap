package com.example.maceswap;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.event.client.player.ClientPreAttackCallback;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.EntityHitResult;

public class MaceSwap implements ClientModInitializer {
    public static Config config;

    // Slot to go back to after the hit, or -1 if no swap is waiting
    private static int previousSlot = -1;
    private static int maceSlot = -1;
    private static int ticksLeft = 0;
    // Shield slam: the target of the second hit, or null
    private static LivingEntity slamTarget = null;
    private static boolean slamming = false;
    private static int slamWait = 0;

    @Override
    public void onInitializeClient() {
        config = Config.load();

        KeyMapping.Category category = KeyMapping.Category.register(
                Identifier.fromNamespaceAndPath("maceswap", "main"));
        KeyMapping toggle = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.maceswap.toggle", InputConstants.Type.KEYBOARD, InputConstants.KEY_P, category));
        KeyMapping menu = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.maceswap.menu", InputConstants.Type.KEYBOARD, InputConstants.KEY_J, category));

        // A spear jab does not go through the normal attack, so watch for the click itself
        ClientPreAttackCallback.EVENT.register((client, player, clickCount) -> {
            if (clickCount > 0) queueSpearFollowUp(client);
            return false; // let the jab (and Lunge) happen as normal
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            tick(client);

            while (toggle.consumeClick()) {
                config.enabled = !config.enabled;
                config.save();
                if (client.player != null) {
                    client.player.sendOverlayMessage(
                            Component.literal("Mace Swap: " + (config.enabled ? "ON" : "OFF")));
                }
                if (config.toggleSound) {
                    client.getSoundManager().play(SimpleSoundInstance.forUI(
                            SoundEvents.UI_BUTTON_CLICK, config.enabled ? 1.4F : 0.8F, 0.25F));
                }
            }
            while (menu.consumeClick()) {
                client.gui.setScreen(new SettingsScreen(null));
            }
        });
    }

    private static void tick(Minecraft client) {
        if (client.player == null) {
            previousSlot = -1;
            slamTarget = null;
            return;
        }
        if (previousSlot != -1 && --ticksLeft <= 0) {
            swapBack(client);
        }
        if (slamTarget != null && slamWait-- <= 0) {
            LivingEntity target = slamTarget;
            slamTarget = null;
            if (target.isAlive() && client.gameMode != null) {
                slamming = true;
                client.gameMode.attack(client.player, target);
                slamming = false;
            }
        }
    }

    // Spear: jab first so Lunge works, then hit the same mob with the mace
    private static void queueSpearFollowUp(Minecraft client) {
        if (!config.enabled || !config.spearToMace || previousSlot != -1 || slamTarget != null
                || client.player == null) return;

        Inventory inventory = client.player.getInventory();
        if (!inventory.getItem(inventory.getSelectedSlot()).is(ItemTags.SPEARS)) return;
        if (client.player.fallDistance <= config.spearFallBlocks) return;
        if (client.player.getAttackStrengthScale(0.0F) < 1.0F || findMace(inventory) == -1) return;

        if (client.hitResult instanceof EntityHitResult hit
                && hit.getEntity() instanceof LivingEntity target) {
            slamTarget = target;
            slamWait = 2; // give Lunge a moment to carry you closer
        }
    }

    private static void swapBack(Minecraft client) {
        Inventory inventory = client.player.getInventory();
        // If you changed slot yourself in the meantime, leave it alone
        if (inventory.getSelectedSlot() == maceSlot) {
            inventory.setSelectedSlot(previousSlot);
        }
        previousSlot = -1;
    }

    /** Runs just before the game handles an attack on an entity. */
    public static void beforeAttack() {
        Minecraft client = Minecraft.getInstance();
        if (!config.enabled || previousSlot != -1 || client.player == null) return;

        Inventory inventory = client.player.getInventory();
        ItemStack held = inventory.getItem(inventory.getSelectedSlot());

        boolean switchBack;
        int delay;
        if (held.is(ItemTags.SWORDS) && config.swordToMace) {
            switchBack = config.maceToSword;
            delay = config.swordDelay;
        } else if (held.is(ItemTags.AXES) && config.axeToMace) {
            switchBack = config.maceToAxe;
            delay = config.axeDelay;
        } else if (held.is(ItemTags.CHEST_ARMOR) && config.chestplateToMace) {
            switchBack = config.maceToChestplate;
            delay = config.chestplateDelay;
        } else if (slamming && held.is(ItemTags.SPEARS) && config.spearToMace) {
            switchBack = config.maceToSpear;
            delay = config.spearDelay;
        } else {
            return;
        }

        int found = findMace(inventory);
        if (found == -1) return;

        // Shield slam: let the axe hit the shield first, then hit again with the mace
        if (!slamming && config.shieldSlam && held.is(ItemTags.AXES)
                && client.hitResult instanceof EntityHitResult hit
                && hit.getEntity() instanceof LivingEntity target && target.isBlocking()) {
            slamTarget = target;
            slamWait = 0;
            return;
        }

        if (!slamming && client.player.fallDistance < config.fallBlocks) return;

        if (switchBack) {
            previousSlot = inventory.getSelectedSlot();
            maceSlot = found;
            // Visible swap off: go back right after the hit (see afterAttack)
            ticksLeft = config.visibleSwap ? Math.max(1, delay / 50) : 1;
        }
        inventory.setSelectedSlot(found);
    }

    /** Runs after the attack has been handled. */
    public static void afterAttack() {
        Minecraft client = Minecraft.getInstance();
        if (!config.visibleSwap && previousSlot != -1 && client.player != null) {
            swapBack(client);
        }
    }

    // Hotbar is slots 0 to 8; the leftmost mace wins
    private static int findMace(Inventory inventory) {
        for (int slot = 0; slot < 9; slot++) {
            if (inventory.getItem(slot).is(Items.MACE)) return slot;
        }
        return -1;
    }
}
