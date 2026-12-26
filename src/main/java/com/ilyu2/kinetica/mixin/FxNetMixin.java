package com.ilyu2.kinetica.mixin;
import com.ilyu2.kinetica.CartFx;
import com.ilyu2.kinetica.KineticaFx;
import net.minecraft.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
// we hook in at HEAD so another mod can't cancel early and eat the event
// HEAD also runs once on another thread, so method_18854 checks we're on the client thread
@Mixin(class_634.class)
public abstract class FxNetMixin {
    @Inject(method = "method_11148", at = @At("HEAD"))
    private void kineticafx$pop(class_2663 packet, CallbackInfo ci) {
        class_310 mc = class_310.method_1551();
        if (!mc.method_18854() || packet.method_11470() != 35 || mc.field_1687 == null) return;
        class_1297 e = packet.method_11469(mc.field_1687);
        if (e != null) KineticaFx.totemPop(e);
    }
    @Inject(method = "method_11124", at = @At("HEAD"))
    private void kineticafx$wind(class_2664 packet, CallbackInfo ci) {
        if (!class_310.method_1551().method_18854()) return;
        KineticaFx.explosion(packet.comp_2883(), packet.comp_2886());
        CartFx.explosion(packet.comp_2883());
    }
    @Inject(method = "method_11146", at = @At("HEAD"))
    private void kineticafx$sound(class_2767 packet, CallbackInfo ci) {
        if (class_310.method_1551().method_18854()) KineticaFx.sound(packet);
    }
    @Inject(method = "method_49034", at = @At("HEAD"))
    private void kineticafx$damage(class_8143 packet, CallbackInfo ci) {
        if (class_310.method_1551().method_18854()) KineticaFx.damaged(packet.comp_1267());
    }
}
