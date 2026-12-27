package com.ilyu2.kinetica.mixin;
import com.ilyu2.kinetica.KineticaFx;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(GameRenderer.class)
public abstract class FxFovMixin {
    @Inject(method = "getFov", at = @At("RETURN"), cancellable = true)
    private void kineticafx$fov(Camera camera, float delta, boolean changing, CallbackInfoReturnable<Float> cir) {
        if (changing) cir.setReturnValue(Float.valueOf(cir.getReturnValue().floatValue() + KineticaFx.fovOffset()));
    }
}
