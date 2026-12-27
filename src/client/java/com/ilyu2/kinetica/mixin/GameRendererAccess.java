package com.ilyu2.kinetica.mixin;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Environment(value=EnvType.CLIENT)
@Mixin(value={GameRenderer.class})
public interface GameRendererAccess {
    @Invoker(value="setPostEffect")
    public void kinetica$setPostEffect(Identifier var1);

    @Accessor(value="effectActive")
    public boolean kinetica$isPostEffectActive();
}
