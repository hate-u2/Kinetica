package com.ilyu2.kinetica.mixin;
import com.ilyu2.kinetica.KineticaFx;
import net.minecraft.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(class_757.class)
public abstract class FxFovMixin {
    @Inject(method = "method_3196", at = @At("RETURN"), cancellable = true)
    private void kineticafx$fov(class_4184 camera, float delta, boolean changing, CallbackInfoReturnable<Float> cir) {
        if (changing) cir.setReturnValue(Float.valueOf(cir.getReturnValue().floatValue() + KineticaFx.fovOffset()));
    }
}
