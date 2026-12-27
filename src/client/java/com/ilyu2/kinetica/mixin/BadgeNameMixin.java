package com.ilyu2.kinetica.mixin;
import com.ilyu2.kinetica.Badge;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
// the name floating over a player's head
@Mixin(EntityRenderer.class)
public abstract class BadgeNameMixin {
    @Inject(method = "getNameTag", at = @At("RETURN"), cancellable = true, require = 0)
    private void kineticafx$badge(Entity entity, CallbackInfoReturnable<Component> cir) {
        if (entity instanceof Player) cir.setReturnValue(Badge.decorate(entity.getUUID(), cir.getReturnValue()));
    }
}
