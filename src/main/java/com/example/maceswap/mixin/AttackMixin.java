package com.example.maceswap.mixin;

import com.example.maceswap.MaceSwap;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MultiPlayerGameMode.class)
public class AttackMixin {
    // At the start of attack(), so the game syncs the new slot before the hit is sent
    @Inject(method = "attack", at = @At("HEAD"))
    private void maceswap$beforeAttack(CallbackInfo ci) {
        MaceSwap.beforeAttack();
    }

    @Inject(method = "attack", at = @At("TAIL"))
    private void maceswap$afterAttack(CallbackInfo ci) {
        MaceSwap.afterAttack();
    }
}
