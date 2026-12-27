package com.ilyu2.kinetica.mixin;

import com.ilyu2.kinetica.CombatState;
import com.ilyu2.kinetica.KineticaFx;
import com.ilyu2.kinetica.SwordPvpState;
import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Camera.class)
public abstract class FxFovMixin {
    @Inject(method = "calculateFov", at = @At("RETURN"), cancellable = true)
    private void kineticafx$fov(float partialTick, CallbackInfoReturnable<Float> cir) {
        cir.setReturnValue(cir.getReturnValue() + CombatState.fovOffset() + SwordPvpState.fovOffset() + KineticaFx.fovOffset());
    }
}
