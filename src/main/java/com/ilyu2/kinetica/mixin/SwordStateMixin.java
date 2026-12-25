package com.ilyu2.kinetica.mixin;
import com.ilyu2.kinetica.SwordFx;
import com.ilyu2.kinetica.SwordPvpState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(SwordPvpState.class)
public abstract class SwordStateMixin {
    @Inject(method = "bowReleased", at = @At("TAIL"), remap = false)
    private static void kineticafx$bow(CallbackInfo ci) {
        SwordFx.bowShot();
    }
    @Inject(method = "crossbowFired", at = @At("TAIL"), remap = false)
    private static void kineticafx$crossbow(boolean multishot, CallbackInfo ci) {
        SwordFx.crossbowShot(multishot);
    }
}
