package com.ilyu2.kinetica.mixin;

import com.ilyu2.kinetica.KineticaClient;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

// adds Kinetica's screen effect to the game's list
@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
    @Shadow @Final private List<Identifier> requestedPostEffects;

    @Inject(method = "update", at = @At("TAIL"))
    private void kinetica$screenEffect(CallbackInfo ci) {
        Identifier effect = KineticaClient.screenEffect();
        if (effect != null) requestedPostEffects.add(effect);
    }
}
