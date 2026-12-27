package com.ilyu2.kinetica.mixin;

import com.ilyu2.kinetica.CombatState;
import com.ilyu2.kinetica.SwordPvpState;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Camera;
import org.joml.Quaternionf;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Environment(value=EnvType.CLIENT)
@Mixin(value={Camera.class})
public abstract class CameraMixin {
    @Shadow
    @Final
    private Quaternionf rotation;

    @Inject(method={"alignWithEntity"}, at={@At(value="TAIL")})
    private void kinetica$applyRenderOnlyCameraEffects(CallbackInfo callbackInfo) {
        if (callbackInfo.isCancelled()) {
            return;
        }
        float roll = CombatState.cameraRoll();
        float kick = CombatState.cameraPitchKick() + CombatState.shakePitch() + SwordPvpState.cameraPitch();
        float yawKick = CombatState.cameraYawKick() + CombatState.shakeYaw() + SwordPvpState.cameraYaw();
        if (roll != 0.0f || kick != 0.0f || yawKick != 0.0f) {
            this.rotation.rotateZ(roll).rotateX(kick).rotateY(yawKick);
        }
    }
}
