package com.ilyu2.kinetica.mixin;

import com.ilyu2.kinetica.NightMode;
import net.minecraft.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;

// swaps the server's time for midnight before your game saves it
@Mixin(class_638.class)
public abstract class NightMixin {
    @ModifyVariable(method = "method_29089", at = @At("HEAD"), argsOnly = true, ordinal = 1)
    private long kineticafx$midnight(long timeOfDay) {
        return NightMode.enabled ? 18000 : timeOfDay;
    }

    // stops the clock so it doesn't drift between updates
    @ModifyVariable(method = "method_29089", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private boolean kineticafx$freeze(boolean ticking) {
        return !NightMode.enabled && ticking;
    }
}
