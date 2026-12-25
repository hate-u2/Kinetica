package com.ilyu2.kinetica.mixin;

import com.ilyu2.kinetica.MotionBlur;
import net.minecraft.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// runs after the world is drawn and before the HUD, so your HUD stays sharp
@Mixin(class_757.class)
public abstract class MotionBlurMixin {
    @Shadow @Final private class_9920 field_53066;

    @Inject(method = "method_3188", at = @At("TAIL"))
    private void kineticafx$motionBlur(class_9779 tick, CallbackInfo ci) {
        MotionBlur.render(this.field_53066);
    }
}
