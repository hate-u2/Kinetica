package com.ilyu2.kinetica.mixin;
import com.ilyu2.kinetica.Badge;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
// the name shown on the tab list
@Mixin(PlayerTabOverlay.class)
public abstract class BadgeTabMixin {
    @Inject(method = "getNameForDisplay", at = @At("RETURN"), cancellable = true, require = 0)
    private void kineticafx$badge(PlayerInfo entry, CallbackInfoReturnable<Component> cir) {
        cir.setReturnValue(Badge.decorate(entry.getProfile().id(), cir.getReturnValue()));
    }
}
