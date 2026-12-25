package com.ilyu2.kinetica;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.class_2561;
import net.minecraft.class_332;
import net.minecraft.class_4185;
import net.minecraft.class_437;
import net.minecraft.class_7919;

@Environment(EnvType.CLIENT)
public final class SetupScreen extends class_437 {
   private final class_437 parent;
   private String selectedMode = "Both";

   public SetupScreen(class_437 parent) {
      super(class_2561.method_43470("Kinetica Quick Setup"));
      this.parent = parent;
   }

   protected void method_25426() {
      int buttonWidth = Math.min(220, this.field_22789 - 32);
      int x = (this.field_22789 - buttonWidth) / 2;
      this.method_37063(
         class_4185.method_46430(class_2561.method_43470("Crystal PvP"), button -> this.selectedMode = "Crystal PvP")
            .method_46436(class_7919.method_47407(class_2561.method_43470("Turn off Mace and Lunge feedback.")))
            .method_46434(x, this.field_22790 / 2 - 60, buttonWidth, 20)
            .method_46431()
      );
      this.method_37063(
         class_4185.method_46430(class_2561.method_43470("Mace PvP"), button -> this.selectedMode = "Mace PvP")
            .method_46436(class_7919.method_47407(class_2561.method_43470("Turn on Mace and Lunge feedback.")))
            .method_46434(x, this.field_22790 / 2 - 36, buttonWidth, 20)
            .method_46431()
      );
      this.method_37063(
         class_4185.method_46430(class_2561.method_43470("Both modes"), button -> this.selectedMode = "Both modes")
            .method_46436(class_7919.method_47407(class_2561.method_43470("Keep Crystal effects and turn on Mace feedback.")))
            .method_46434(x, this.field_22790 / 2 - 12, buttonWidth, 20)
            .method_46431()
      );
      this.method_37063(
         class_4185.method_46430(class_2561.method_43470("Subtle effects"), button -> this.finish(0.65F))
            .method_46436(class_7919.method_47407(class_2561.method_43470("Use softer camera, visual, and sound effects.")))
            .method_46434(x, this.field_22790 / 2 + 28, buttonWidth, 20)
            .method_46431()
      );
      this.method_37063(
         class_4185.method_46430(class_2561.method_43470("Balanced effects"), button -> this.finish(1.0F))
            .method_46436(class_7919.method_47407(class_2561.method_43470("Use the default effect strength.")))
            .method_46434(x, this.field_22790 / 2 + 52, buttonWidth, 20)
            .method_46431()
      );
      this.method_37063(
         class_4185.method_46430(class_2561.method_43470("Strong effects"), button -> this.finish(1.3F))
            .method_46436(class_7919.method_47407(class_2561.method_43470("Use stronger camera, visual, and sound effects.")))
            .method_46434(x, this.field_22790 / 2 + 76, buttonWidth, 20)
            .method_46431()
      );
      this.method_37063(
         class_4185.method_46430(class_2561.method_43470("Skip setup"), button -> this.finish(1.0F))
            .method_46434(x, this.field_22790 / 2 + 108, buttonWidth, 20)
            .method_46431()
      );
   }

   private void finish(float strength) {
      com.ilyu2.kinetica.CombatState.maceModeEnabled = !this.selectedMode.equals("Crystal PvP");
      com.ilyu2.kinetica.CombatState.settingsCamera = strength;
      com.ilyu2.kinetica.CombatState.settingsVisual = strength;
      com.ilyu2.kinetica.CombatState.settingsAudio = strength;
      com.ilyu2.kinetica.CombatState.settingsMaceCamera = strength;
      com.ilyu2.kinetica.CombatState.settingsMaceImpact = strength;
      com.ilyu2.kinetica.CombatState.settingsMaceFov = strength;
      com.ilyu2.kinetica.CombatState.settingsMaceFlash = strength;
      com.ilyu2.kinetica.CombatState.settingsMaceAudio = strength;
      com.ilyu2.kinetica.CombatState.setupComplete = true;
      com.ilyu2.kinetica.CombatState.save();
      this.field_22787.method_1507(this.parent);
   }

   public void method_25394(class_332 graphics, int mouseX, int mouseY, float partialTick) {
      graphics.method_25294(0, 0, this.field_22789, this.field_22790, -1072689136);
      graphics.method_27534(this.field_22793, this.field_22785, this.field_22789 / 2, this.field_22790 / 2 - 100, 16777215);
      graphics.method_27534(this.field_22793, class_2561.method_43470("Choose your main mode"), this.field_22789 / 2, this.field_22790 / 2 - 80, 13684944);
      graphics.method_27534(
         this.field_22793, class_2561.method_43470("Selected: " + this.selectedMode), this.field_22789 / 2, this.field_22790 / 2 + 10, 13684944
      );
      graphics.method_27534(this.field_22793, class_2561.method_43470("Choose effect strength"), this.field_22789 / 2, this.field_22790 / 2 + 18, 13684944);
      super.method_25394(graphics, mouseX, mouseY, partialTick);
   }

   public void method_25419() {
      this.finish(1.0F);
   }

   public boolean method_25421() {
      return false;
   }
}
