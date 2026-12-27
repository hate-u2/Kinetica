package com.ilyu2.kinetica.mixin;

import net.minecraft.client.particle.Particle;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Particle.class)
public interface ParticleAccess {
    @Accessor("hasPhysics")
    void kinetica$setHasPhysics(boolean hasPhysics);
}
