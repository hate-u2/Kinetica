package com.ilyu2.kinetica;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

public final class KineticaSounds {
    private static final Identifier ENHANCED_EXPLOSION_ID = Identifier.fromNamespaceAndPath("kinetica", "enhanced_explosion");
    public static final SoundEvent ENHANCED_EXPLOSION = SoundEvent.createVariableRangeEvent(ENHANCED_EXPLOSION_ID);

    private KineticaSounds() {
    }

    public static void register() {
        Registry.register(BuiltInRegistries.SOUND_EVENT, ENHANCED_EXPLOSION_ID, ENHANCED_EXPLOSION);
    }
}
