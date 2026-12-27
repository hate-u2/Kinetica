package com.ilyu2.kinetica.mixin;

import com.ilyu2.kinetica.MotionBlur;
import com.mojang.blaze3d.resource.CrossFrameResourcePool;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// runs after the world is drawn and before the HUD, so your HUD stays sharp
@Mixin(GameRenderer.class)
public abstract class MotionBlurMixin {
    @Shadow @Final private CrossFrameResourcePool resourcePool;

    @Inject(method = "renderLevel", at = @At("TAIL"))
    private void kineticafx$motionBlur(DeltaTracker tick, CallbackInfo ci) {
        MotionBlur.render(this.resourcePool);
    }
}
