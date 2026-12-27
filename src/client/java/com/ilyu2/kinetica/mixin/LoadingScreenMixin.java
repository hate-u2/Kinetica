package com.ilyu2.kinetica.mixin;

import com.ilyu2.kinetica.KineticaClient;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Environment(value=EnvType.CLIENT)
@Mixin(value={LevelLoadingScreen.class})
public abstract class LoadingScreenMixin {
    @Inject(method={"extractRenderState"}, at={@At(value="TAIL")})
    private void kinetica$hideLevelLoadingDuringDeath(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick, CallbackInfo callbackInfo) {
        float blackout = KineticaClient.deathBlackout();
        if (blackout <= 0.0f) {
            return;
        }
        int alpha = Math.max(0, Math.min(255, Math.round(blackout * 255.0f)));
        graphics.fill(0, 0, graphics.guiWidth(), graphics.guiHeight(), alpha << 24);
    }
}

