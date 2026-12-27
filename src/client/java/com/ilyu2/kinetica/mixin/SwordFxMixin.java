package com.ilyu2.kinetica.mixin;
import com.ilyu2.kinetica.SwordFx;
import com.ilyu2.kinetica.SwordPvpClient;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
// these hook into the mod's Sword PvP code, so your toggles already work here
@Mixin(SwordPvpClient.class)
public abstract class SwordFxMixin {
    @Inject(method = "addWorldSlash", at = @At("TAIL"), remap = false)
    private static void kineticafx$melee(LivingEntity target, boolean critical, boolean sprinting, boolean axe, CallbackInfo ci) {
        SwordFx.melee(target, critical, sprinting, axe);
    }
    @Inject(method = "addPlayerShieldPulse", at = @At("TAIL"), remap = false)
    private static void kineticafx$block(CallbackInfo ci) {
        SwordFx.block();
    }
}
