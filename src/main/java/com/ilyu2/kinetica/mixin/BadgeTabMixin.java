package com.ilyu2.kinetica.mixin;
import com.ilyu2.kinetica.Badge;
import net.minecraft.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
// the name shown on the tab list
@Mixin(class_355.class)
public abstract class BadgeTabMixin {
    @Inject(method = "method_1918", at = @At("RETURN"), cancellable = true, require = 0)
    private void kineticafx$badge(class_640 entry, CallbackInfoReturnable<class_2561> cir) {
        cir.setReturnValue(Badge.decorate(entry.method_2966().id(), cir.getReturnValue()));
    }
}
