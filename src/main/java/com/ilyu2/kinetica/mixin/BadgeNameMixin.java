package com.ilyu2.kinetica.mixin;
import com.ilyu2.kinetica.Badge;
import net.minecraft.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
// the name floating over a player's head
@Mixin(class_897.class)
public abstract class BadgeNameMixin {
    @Inject(method = "method_62426", at = @At("RETURN"), cancellable = true, require = 0)
    private void kineticafx$badge(class_1297 entity, CallbackInfoReturnable<class_2561> cir) {
        if (entity instanceof class_1657) cir.setReturnValue(Badge.decorate(entity.method_5667(), cir.getReturnValue()));
    }
}
