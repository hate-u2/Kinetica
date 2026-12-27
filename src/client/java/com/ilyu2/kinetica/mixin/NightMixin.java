package com.ilyu2.kinetica.mixin;

import com.ilyu2.kinetica.NightMode;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// your clock reads midnight, the server's time doesn't change
@Mixin(targets = "net.minecraft.client.ClientClockManager$ClientClockInstance")
public abstract class NightMixin {
    @Inject(method = "totalTicks", at = @At("RETURN"), cancellable = true)
    private void kineticafx$midnight(CallbackInfoReturnable<Long> cir) {
        if (!NightMode.enabled) return;
        long ticks = cir.getReturnValue();
        cir.setReturnValue(ticks - Math.floorMod(ticks, 24000L) + 18000L);
    }
}
