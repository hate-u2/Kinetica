package com.ilyu2.kinetica;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.class_2378;
import net.minecraft.class_2960;
import net.minecraft.class_3414;
import net.minecraft.class_7923;

@Environment(EnvType.CLIENT)
public final class KineticaSounds {
   private static final class_2960 ENHANCED_EXPLOSION_ID = class_2960.method_60655("kinetica", "enhanced_explosion");
   public static final class_3414 ENHANCED_EXPLOSION = class_3414.method_47908(ENHANCED_EXPLOSION_ID);

   private KineticaSounds() {
   }

   public static void register() {
      class_2378.method_10230(class_7923.field_41172, ENHANCED_EXPLOSION_ID, ENHANCED_EXPLOSION);
   }
}
