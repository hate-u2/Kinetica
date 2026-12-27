package com.ilyu2.kinetica.mixin;

import com.ilyu2.kinetica.Hitboxes;
import com.ilyu2.kinetica.KineticaClient;
import com.ilyu2.kinetica.MusicFx;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import com.mojang.blaze3d.vertex.PoseStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;

// Crystal PvP music
// every world line goes through drawWorldLine, so the music reaches your crystal effects here
@Mixin(KineticaClient.class)
public abstract class CrystalMusicMixin {
    // thicker lines on the beat
    @ModifyVariable(method = "drawWorldLine", at = @At("HEAD"), argsOnly = true, ordinal = 6, remap = false, require = 0)
    private static float kineticafx$width(float width) {
        return Hitboxes.drawing ? width : width * MusicFx.lineBoost();
    }

    // rainbow colours when you turn them on
    @ModifyVariable(method = "drawWorldLine", at = @At("HEAD"), argsOnly = true, ordinal = 0, remap = false, require = 0)
    private static int kineticafx$red(int value) {
        return Hitboxes.drawing ? value : MusicFx.tint(value << 16) >> 16 & 255;
    }
    @ModifyVariable(method = "drawWorldLine", at = @At("HEAD"), argsOnly = true, ordinal = 1, remap = false, require = 0)
    private static int kineticafx$green(int value) {
        return Hitboxes.drawing ? value : MusicFx.tint(value << 8) >> 8 & 255;
    }
    @ModifyVariable(method = "drawWorldLine", at = @At("HEAD"), argsOnly = true, ordinal = 2, remap = false, require = 0)
    private static int kineticafx$blue(int value) {
        return Hitboxes.drawing ? value : MusicFx.tint(value << 0) >> 0 & 255;
    }

    // use a blank matrix stack when Fabric gives none, so the crystal waves still show
    @Redirect(method = "renderCrystalWorld", require = 0, remap = false, at = @At(value = "INVOKE", remap = false,
            target = "Lnet/fabricmc/fabric/api/client/rendering/v1/world/WorldRenderContext;matrices()Lcom/mojang/blaze3d/vertex/PoseStack;"))
    private static PoseStack kineticafx$matrices(WorldRenderContext context) {
        PoseStack matrices = context.matrices();
        return matrices != null ? matrices : new PoseStack();
    }
}
