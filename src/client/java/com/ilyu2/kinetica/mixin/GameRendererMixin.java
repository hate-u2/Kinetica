package com.ilyu2.kinetica.mixin;

import com.ilyu2.kinetica.CombatState;
import com.ilyu2.kinetica.SwordPvpState;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Environment(value=EnvType.CLIENT)
@Mixin(value={GameRenderer.class})
public abstract class GameRendererMixin {
    @Inject(method={"getFov"}, at={@At(value="RETURN")}, cancellable=true)
    private void kinetica$applyCombatFov(CallbackInfoReturnable<Float> callbackInfo) {
        callbackInfo.setReturnValue(Float.valueOf(callbackInfo.getReturnValue().floatValue() + CombatState.fovOffset() + SwordPvpState.fovOffset()));
    }
}
