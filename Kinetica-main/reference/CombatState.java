package com.ilyu2.kinetica;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_1887;
import net.minecraft.class_1890;
import net.minecraft.class_1893;
import net.minecraft.class_2378;
import net.minecraft.class_243;
import net.minecraft.class_310;
import net.minecraft.class_3532;
import net.minecraft.class_5321;
import net.minecraft.class_7924;

@Environment(EnvType.CLIENT)
public final class CombatState {
   public static float intensity;
   public static float zoomPulse;
   public static float widenPulse;
   public static float blastPulse;
   public static float takenPulse;
   public static float dealtPulse;
   public static float totemPulse;
   public static float anchorPulse;
   public static float anchorZoomPulse;
   public static float anchorCameraKick;
   public static float anchorCameraYawKick;
   public static float pearlPulse;
   public static float cameraKick;
   public static float cameraYawKick;
   public static float roll;
   public static float damageDirection;
   public static float audioPulse;
   public static float crystalThreat;
   public static float crystalPulse;
   public static float blastProximity;
   public static float panicSway;
   private static long deathStartedAt;
   private static float lastBlastDirection;
   private static long lastBlastAt;
   private static long combatActiveUntil;
   public static float settingsCamera = 1.0F;
   public static float settingsVisual = 1.0F;
   public static float settingsImpact = 1.0F;
   public static float settingsBlast = 1.0F;
   public static float settingsAnchor = 1.0F;
   public static float settingsAnchorFov = 1.0F;
   public static float settingsAnchorImpact = 1.0F;
   public static float settingsAnchorShockwave = 1.0F;
   public static float settingsAnchorWaveSize = 1.0F;
   public static float settingsPearl = 1.0F;
   public static float settingsHealth = 1.0F;
   public static float settingsTotem = 1.0F;
   public static float settingsMovementFov = 1.0F;
   public static float settingsStrafeRoll = 1.0F;
   public static float settingsPanicTilt = 0.8F;
   public static float settingsPanicThreshold = 0.2F;
   public static float settingsShockwave = 1.0F;
   public static float settingsShockwaveGlow;
   public static float settingsFlash = 1.0F;
   public static float settingsAudio = 1.0F;
   public static float settingsHeartbeat = 1.0F;
   public static float settingsAmbientDuck = 1.0F;
   public static float settingsMusic = 1.0F;
   public static float settingsBlastLayers = 1.0F;
   public static float settingsTelegraph = 1.0F;
   public static float settingsHud = 1.0F;
   public static float settingsDamageArc = 1.0F;
   public static float settingsHitMarker = 1.0F;
   public static boolean maceModeEnabled = true;
   public static float settingsMaceCamera = 1.0F;
   public static float settingsMaceImpact = 1.0F;
   public static float settingsMaceFov = 1.0F;
   public static float settingsMaceFlash = 1.0F;
   public static float settingsMaceAudio = 1.0F;
   public static float settingsMaceAerial = 1.0F;
   public static float settingsMaceSpear = 0.8F;
   public static float settingsMaceStrongImpact = 1.0F;
   public static float settingsMaceGlobalSync = 1.0F;
   public static float settingsMaceUnenchantedCamera = 1.0F;
   public static float settingsMaceUnenchantedFov = 1.0F;
   public static float settingsMaceUnenchantedVisual = 1.0F;
   public static float settingsMaceUnenchantedAudio = 1.0F;
   public static boolean settingsMaceUnenchantedFlash = true;
   public static float settingsMaceDensityCamera = 1.2F;
   public static float settingsMaceDensityFov = 1.2F;
   public static float settingsMaceDensityVisual = 1.2F;
   public static float settingsMaceDensityAudio = 1.2F;
   public static boolean settingsMaceDensityFlash = true;
   public static float settingsMaceBreachCamera = 1.0F;
   public static float settingsMaceBreachFov = 1.1F;
   public static float settingsMaceBreachVisual = 1.0F;
   public static float settingsMaceBreachAudio = 1.0F;
   public static boolean settingsMaceBreachFlash = true;
   public static boolean settingsMaceCameraRoll = true;
   public static boolean settingsMaceFlashEnabled = true;
   public static boolean settingsMaceAerialEffects = true;
   public static boolean settingsMaceSpearEffects = true;
   public static boolean settingsMaceSyncProfiles = false;
   public static boolean settingsMaceWindBurstEnabled = true;
   public static boolean settingsLungeEffectEnabled = true;
   public static float settingsLungeEffect = 1.0F;
   public static boolean particleModeEnabled;
   public static String particleModeId = "minecraft:cloud";
   public static String particleModeColor = "#9BDDF5";
   public static int particleModeCount = 24;
   public static boolean particleModeGlow = false;
   public static boolean particleModeBurst = false;
   public static boolean particleModeExplodePlayers = false;
   public static boolean setupComplete;
   public static float macePulse;
   public static float maceFovPulse;
   public static float maceImpactKick;
   public static float maceRoll;
   public static float maceAudio;
   public static float maceDirection;
   public static com.ilyu2.kinetica.CombatState.MaceProfile activeMaceProfile = com.ilyu2.kinetica.CombatState.MaceProfile.UNENCHANTED;
   public static float maceVisualStrength;
   public static float maceFlashStrength;
   public static boolean maceWeaponActive;
   public static float windBurstPulse;
   public static float spearPulse;
   public static float lungePulse;
   public static float spearCharge;
   public static boolean panic;
   public static boolean showMeter;
   public static boolean autoScale = true;
   public static boolean autoMinimalHud = true;
   public static boolean hideScoreboardInCombat;
   public static boolean hideChatInCombat;
   public static boolean hideTitlesInCombat;
   public static boolean screenRipples = true;
   public static boolean worldShockwaveFadingTrail;
   public static boolean worldShockwaveMotionBlur;
   public static boolean enhancedExplosionSounds;
   public static boolean playtesterCrystalGlow;
   public static float playtesterExplosionSensitivity = 1.0F;
   public static float playtesterCrystalSize = 1.0F;
   public static float playtesterOrbitDistance = 1.0F;
   public static float playtesterOrbitSpeed = 1.0F;
   public static boolean playtesterFollowEnderPearl;
   public static boolean playtesterCrystalCritSound;
   public static boolean playtesterComboCounterEnabled = false;
   public static boolean playtesterComboRainbow = true;
   public static boolean playtesterIdleCrystalFighting = false;
   public static boolean playtesterCombatCrystalFighting = false;
   public static boolean playtesterCrystalFleeInCombat = false;
   public static String playtesterComboHexColor = "#FFFFFF";
   public static float playtesterDragonSize = 1.0F;
   public static float playtesterDragonOrbitDistance = 1.0F;
   public static float playtesterDragonFlightSpeed = 1.0F;
   private static long lastUpdate = System.nanoTime();

   private CombatState() {
   }

   public static void tick() {
      long now = System.nanoTime();
      float delta = Math.min((float)(now - lastUpdate) / 1.0E9F, 0.1F);
      lastUpdate = now;
      float healthThreat = 0.0F;
      class_310 client = class_310.method_1551();
      if (client.field_1724 != null) {
         float health = client.field_1724.method_6032() / Math.max(1.0F, client.field_1724.method_6063());
         healthThreat = class_3532.method_15363((0.3F - health) / 0.3F, 0.0F, 1.0F);
      }

      float panicTarget = !(settingsPanicThreshold <= 0.0F) && client.field_1724 != null
         ? class_3532.method_15363(
            (settingsPanicThreshold - client.field_1724.method_6032() / Math.max(1.0F, client.field_1724.method_6063())) / settingsPanicThreshold, 0.0F, 1.0F
         )
         : 0.0F;
      panicSway = class_3532.method_16439(class_3532.method_15363(delta * 4.5F, 0.0F, 1.0F), panicSway, panicTarget);
      intensity = class_3532.method_15363(decay(intensity, delta, 1.8F) + delta * (crystalThreat * 0.22F + healthThreat * 0.12F), 0.0F, 1.0F);
      zoomPulse = release(zoomPulse, delta, 6.8F);
      widenPulse = release(widenPulse, delta, 6.8F);
      blastPulse = release(blastPulse, delta, 6.8F);
      takenPulse = release(takenPulse, delta, 6.8F);
      dealtPulse = release(dealtPulse, delta, 6.8F);
      totemPulse = release(totemPulse, delta, 6.8F);
      anchorPulse = release(anchorPulse, delta, 6.8F);
      anchorZoomPulse = release(anchorZoomPulse, delta, 6.8F);
      pearlPulse = release(pearlPulse, delta, 6.8F);
      crystalPulse = release(crystalPulse, delta, 6.8F);
      macePulse = release(macePulse, delta, 5.8F);
      maceFovPulse = release(maceFovPulse, delta, 5.2F);
      windBurstPulse = release(windBurstPulse, delta, 3.8F);
      spearPulse = release(spearPulse, delta, 7.0F);
      lungePulse = release(lungePulse, delta, 4.5F);
      spearCharge = class_3532.method_16439(class_3532.method_15363(delta * 9.0F, 0.0F, 1.0F), spearCharge, 0.0F);
      com.ilyu2.kinetica.SwordPvpState.tick(delta);
      maceImpactKick = decay(maceImpactKick, delta, 0.13F);
      maceRoll = decay(maceRoll, delta, 0.11F);
      maceAudio = decay(maceAudio, delta, 1.25F);
      cameraKick = decay(cameraKick, delta, 0.09F);
      cameraYawKick = decay(cameraYawKick, delta, 0.09F);
      anchorCameraKick = decay(anchorCameraKick, delta, 0.09F);
      anchorCameraYawKick = decay(anchorCameraYawKick, delta, 0.09F);
      roll = decay(roll, delta, 0.09F);
      audioPulse = decay(audioPulse, delta, 1.0F);
   }

   public static boolean isCombatActive() {
      if (panic) {
         return false;
      } else {
         long now = System.nanoTime();
         if (intensity > 0.25F) {
            combatActiveUntil = now + 2500000000L;
            return true;
         } else {
            return now < combatActiveUntil;
         }
      }
   }

   public static void hitTaken(float amount, float direction) {
      if (Math.abs(direction) < 0.1F && System.nanoTime() - lastBlastAt < 500000000L) {
         direction = lastBlastDirection;
      }

      float strength = class_3532.method_15363(amount / 8.0F, 0.15F, 1.0F);
      intensity = Math.min(1.0F, intensity + 0.25F + strength * 0.25F);
      takenPulse = Math.min(1.0F, takenPulse + 0.75F + strength * 0.4F);
      widenPulse = Math.min(1.0F, widenPulse + 0.9F + strength * 0.3F);
      damageDirection = direction;
      roll = class_3532.method_15363(roll + direction * (0.018F + strength * 0.018F), -0.045F, 0.045F);
      audioPulse = Math.min(1.0F, audioPulse + strength * 0.7F);
   }

   public static void hitDealt(float amount) {
      float strength = class_3532.method_15363(amount / 8.0F, 0.15F, 1.0F);
      intensity = Math.min(1.0F, intensity + 0.2F + strength * 0.25F);
      dealtPulse = Math.min(1.0F, dealtPulse + 1.0F);
      zoomPulse = Math.min(1.0F, zoomPulse + 0.9F);
   }

   public static void triggerMaceImpact(float amount, float direction, boolean aerial, boolean spear, boolean strong) {
      triggerMaceImpact(amount, direction, aerial, spear, strong, activeMaceProfile);
   }

   public static void triggerMaceImpact(
      float amount, float direction, boolean aerial, boolean spear, boolean strong, com.ilyu2.kinetica.CombatState.MaceProfile profile
   ) {
      if (maceModeEnabled && (!spear || settingsMaceSpearEffects)) {
         if (profile == null) {
            profile = com.ilyu2.kinetica.CombatState.MaceProfile.UNENCHANTED;
         }

         setActiveMaceProfile(profile);
         float strength = class_3532.method_15363(amount / 10.0F, 0.2F, 1.2F);
         float aerialBoost = aerial && settingsMaceAerialEffects ? settingsMaceAerial : 0.0F;
         float weaponBias = spear && settingsMaceSpearEffects ? settingsMaceSpear : 1.0F;
         float strongBias = strong ? settingsMaceStrongImpact : 1.0F;

         float intensityScale = switch (profile) {
            case DENSITY -> settingsMaceDensityVisual;
            case BREACH -> settingsMaceBreachVisual;
            default -> settingsMaceUnenchantedVisual;
         };

         float cameraScale = switch (profile) {
            case DENSITY -> settingsMaceDensityCamera;
            case BREACH -> settingsMaceBreachCamera;
            default -> settingsMaceUnenchantedCamera;
         };

         float fovScale = switch (profile) {
            case DENSITY -> settingsMaceDensityFov;
            case BREACH -> settingsMaceBreachFov;
            default -> settingsMaceUnenchantedFov;
         };

         float audioScale = switch (profile) {
            case DENSITY -> settingsMaceDensityAudio;
            case BREACH -> settingsMaceBreachAudio;
            default -> settingsMaceUnenchantedAudio;
         };
         float var22;
         if (settingsMaceFlashEnabled) {
            switch (profile) {
               case DENSITY:
                  var22 = settingsMaceDensityFlash ? settingsMaceFlash : 0.0F;
                  break;
               case BREACH:
                  var22 = settingsMaceBreachFlash ? settingsMaceFlash : 0.0F;
                  break;
               default:
                  var22 = settingsMaceUnenchantedFlash ? settingsMaceFlash : 0.0F;
            }
         } else {
            var22 = 0.0F;
         }

         float flashScale = var22;
         maceVisualStrength = intensityScale * (settingsMaceSyncProfiles ? settingsMaceGlobalSync : 1.0F);
         maceFlashStrength = flashScale;
         float impactStrength = strength * strongBias * weaponBias * intensityScale * (settingsMaceSyncProfiles ? settingsMaceGlobalSync : 1.0F);
         float fovBoost = fovScale * (settingsMaceSyncProfiles ? settingsMaceGlobalSync : 1.0F);
         float audioBoost = audioScale * settingsMaceAudio * (settingsMaceSyncProfiles ? settingsMaceGlobalSync : 1.0F);
         float cameraBoost = cameraScale * (settingsMaceSyncProfiles ? settingsMaceGlobalSync : 1.0F);
         maceDirection = direction;
         macePulse = Math.min(
            1.0F,
            macePulse
               + (0.75F + impactStrength * 0.65F)
                  * (
                     profile == com.ilyu2.kinetica.CombatState.MaceProfile.DENSITY
                        ? 1.2F
                        : (profile == com.ilyu2.kinetica.CombatState.MaceProfile.BREACH ? 0.9F : 1.0F)
                  )
         );
         maceFovPulse = Math.min(1.0F, maceFovPulse + (0.7F + impactStrength * 0.5F + aerialBoost * 0.3F) * fovBoost);
         maceImpactKick = Math.min(
            0.09F,
            maceImpactKick + impactStrength * 0.065F * (profile == com.ilyu2.kinetica.CombatState.MaceProfile.DENSITY ? 1.25F : 1.0F) + aerialBoost * 0.025F
         );
         maceRoll = class_3532.method_15363(
            maceRoll + direction * (0.016F + impactStrength * 0.03F) * (profile == com.ilyu2.kinetica.CombatState.MaceProfile.BREACH ? 0.85F : 1.0F),
            -0.08F,
            0.08F
         );
         maceAudio = Math.min(
            1.0F,
            maceAudio
               + (
                     0.45F
                        + impactStrength
                           * (
                              profile == com.ilyu2.kinetica.CombatState.MaceProfile.DENSITY
                                 ? 0.6F
                                 : (profile == com.ilyu2.kinetica.CombatState.MaceProfile.BREACH ? 0.5F : 0.45F)
                           )
                  )
                  * audioBoost
         );
         cameraKick = Math.min(0.08F, cameraKick + impactStrength * 0.035F * cameraBoost + (aerial ? 0.012F : 0.0F));
         cameraYawKick = class_3532.method_15363(
            cameraYawKick + direction * (0.02F + impactStrength * 0.035F) * (profile == com.ilyu2.kinetica.CombatState.MaceProfile.BREACH ? 1.15F : 1.0F),
            -0.08F,
            0.08F
         );
         intensity = Math.min(1.0F, intensity + 0.16F + impactStrength * 0.35F + aerialBoost * 0.12F);
         zoomPulse = Math.min(1.0F, zoomPulse + (0.45F + impactStrength * 0.25F) * (1.0F + flashScale * 0.9F));
         dealtPulse = Math.min(1.0F, dealtPulse + 0.75F + impactStrength * 0.2F);
         audioPulse = Math.min(1.0F, audioPulse + (0.55F + impactStrength * 0.4F) * audioBoost);
         widenPulse = Math.min(1.0F, widenPulse + (0.18F + flashScale * 0.75F) * impactStrength);
      }
   }

   public static void triggerWindBurstImpact(float amount, boolean aerial) {
      if (maceModeEnabled) {
         float impact = class_3532.method_15363(amount / 12.0F, 0.2F, 1.0F);
         windBurstPulse = Math.min(1.0F, windBurstPulse + 0.55F + impact * 0.5F + (aerial ? 0.25F : 0.0F));
         maceFovPulse = Math.min(1.0F, maceFovPulse + 0.35F + impact * 0.35F);
         maceImpactKick = Math.min(0.09F, maceImpactKick + 0.018F + impact * 0.018F);
      }
   }

   public static void triggerSpearImpact(float amount, float direction, boolean aerial) {
      if (maceModeEnabled && settingsMaceSpearEffects) {
         float force = class_3532.method_15363(amount / 10.0F, 0.2F, 1.0F) * settingsMaceSpear;
         spearPulse = Math.min(1.0F, spearPulse + 0.7F + force * 0.3F);
         maceDirection = direction;
         maceImpactKick = Math.min(0.09F, maceImpactKick + force * 0.022F + (aerial ? 0.008F : 0.0F));
         maceRoll = class_3532.method_15363(maceRoll + direction * force * 0.012F, -0.08F, 0.08F);
         cameraKick = Math.min(0.08F, cameraKick + force * 0.012F);
         cameraYawKick = class_3532.method_15363(cameraYawKick + direction * force * 0.025F, -0.08F, 0.08F);
         maceAudio = Math.min(1.0F, maceAudio + force * 0.65F);
         maceFovPulse = Math.min(1.0F, maceFovPulse + force * 0.28F);
      }
   }

   public static void updateSpearCharge(float progress) {
      if (maceModeEnabled && settingsMaceSpearEffects) {
         spearCharge = Math.max(spearCharge, class_3532.method_15363(progress, 0.0F, 1.0F));
         maceFovPulse = Math.max(maceFovPulse, spearCharge * 0.12F);
      } else {
         spearCharge = 0.0F;
      }
   }

   public static void triggerLungeEffect() {
      if (maceModeEnabled && settingsLungeEffectEnabled) {
         float strength = settingsLungeEffect;
         lungePulse = Math.min(1.0F, lungePulse + 0.9F * strength);
         maceFovPulse = Math.min(1.0F, maceFovPulse + 0.6F * strength);
         maceImpactKick = Math.min(0.09F, maceImpactKick + 0.016F * strength);
         maceRoll = class_3532.method_15363(maceRoll - 0.012F * strength, -0.08F, 0.08F);
      }
   }

   public static void setActiveMaceProfile(com.ilyu2.kinetica.CombatState.MaceProfile profile) {
      if (profile == null) {
         profile = com.ilyu2.kinetica.CombatState.MaceProfile.UNENCHANTED;
      }

      if (activeMaceProfile != profile) {
         macePulse = 0.0F;
         maceFovPulse = 0.0F;
         maceImpactKick = 0.0F;
         maceRoll = 0.0F;
         maceAudio = 0.0F;
      }

      activeMaceProfile = profile;
   }

   public static float maceFovOffset() {
      if (maceModeEnabled && !(settingsMaceFov <= 0.0F) && class_310.method_1551().field_1724 != null && maceWeaponActive) {
         class_310 client = class_310.method_1551();
         float speed = (float)client.field_1724.method_18798().method_37267();
         float aerialBonus = client.field_1724.method_24828() ? 0.0F : class_3532.method_15363(speed * 18.0F, 0.0F, 8.0F);

         float profileFov = switch (activeMaceProfile) {
            case DENSITY -> settingsMaceDensityFov;
            case BREACH -> settingsMaceBreachFov;
            default -> settingsMaceUnenchantedFov;
         };

         float profileCamera = switch (activeMaceProfile) {
            case DENSITY -> settingsMaceDensityCamera;
            case BREACH -> settingsMaceBreachCamera;
            default -> settingsMaceUnenchantedCamera;
         };
         float sync = settingsMaceSyncProfiles ? settingsMaceGlobalSync : 1.0F;
         float aerialScale = settingsMaceAerialEffects ? settingsMaceAerial : 0.0F;
         return (aerialBonus * aerialScale + maceFovPulse * 5.5F) * profileFov * profileCamera * sync;
      } else {
         return 0.0F;
      }
   }

   public static void blast(float distance, float amount, float direction) {
      float proximity;
      blastProximity = proximity = 1.0F - class_3532.method_15363(distance / 14.0F, 0.0F, 1.0F);
      lastBlastDirection = direction;
      lastBlastAt = System.nanoTime();
      float strength = class_3532.method_15363(amount / 12.0F, 0.0F, 1.0F);
      float pulse = class_3532.method_15363(0.25F + proximity * 0.55F + strength * 0.25F, 0.0F, 1.0F);
      intensity = Math.min(1.0F, intensity + pulse * 0.55F);
      blastPulse = Math.min(1.0F, blastPulse + pulse);
      cameraKick = Math.min(0.035F, cameraKick + proximity * 0.022F + strength * 0.008F);
      cameraYawKick = class_3532.method_15363(cameraYawKick + direction * (proximity * 0.025F + strength * 0.008F), -0.035F, 0.035F);
      zoomPulse = Math.min(1.0F, zoomPulse + proximity * 0.3F);
      audioPulse = Math.min(1.0F, audioPulse + pulse);
   }

   public static void totem() {
      intensity = Math.min(1.0F, intensity + 0.65F);
      totemPulse = 1.0F;
      zoomPulse = Math.min(1.0F, zoomPulse + 1.0F);
      audioPulse = 1.0F;
   }

   public static void anchorBlast(float distance, float amount, float direction) {
      float proximity = 1.0F - class_3532.method_15363(distance / 20.0F, 0.0F, 1.0F);
      float strength = class_3532.method_15363(amount / 8.0F, 0.0F, 1.0F);
      float pulse = class_3532.method_15363(0.4F + proximity * 0.8F + strength * 0.25F, 0.0F, 1.0F);
      lastBlastDirection = direction;
      lastBlastAt = System.nanoTime();
      anchorPulse = Math.min(1.0F, anchorPulse + pulse);
      anchorZoomPulse = Math.min(1.0F, anchorZoomPulse + 0.85F + proximity * 0.35F);
      anchorCameraKick = Math.min(0.05F, anchorCameraKick + proximity * 0.032F + strength * 0.014F);
      anchorCameraYawKick = class_3532.method_15363(anchorCameraYawKick + direction * (proximity * 0.04F + strength * 0.012F), -0.05F, 0.05F);
      audioPulse = Math.min(1.0F, audioPulse + pulse);
      intensity = Math.min(1.0F, intensity + pulse * 0.72F);
   }

   public static void pearlTeleport() {
      pearlPulse = 1.0F;
      zoomPulse = Math.min(1.0F, zoomPulse + 1.0F);
      cameraKick = Math.min(0.035F, cameraKick + 0.025F);
      audioPulse = Math.min(1.0F, audioPulse + 0.55F);
   }

   public static void beginDeath() {
      deathStartedAt = System.nanoTime();
   }

   public static float deathBlackout() {
      float elapsed = deathElapsedSeconds();
      if (elapsed < 0.0F) {
         return 0.0F;
      } else if (elapsed < 1.0F) {
         return 1.0F;
      } else if (elapsed >= 3.0F) {
         return 0.0F;
      } else {
         float progress = (elapsed - 1.0F) * 0.5F;
         float eased = progress * progress * (3.0F - 2.0F * progress);
         return 1.0F - eased;
      }
   }

   public static float deathElapsedSeconds() {
      return deathStartedAt == 0L ? -1.0F : (float)(System.nanoTime() - deathStartedAt) / 1.0E9F;
   }

   public static float deathAudioDuck() {
      return deathBlackout() * 0.62F;
   }

   public static void crystalPlaced(float distance) {
      float proximity = 1.0F - class_3532.method_15363(distance / 20.0F, 0.0F, 1.0F);
      crystalPulse = Math.min(1.0F, crystalPulse + proximity * 0.3F);
      intensity = Math.min(1.0F, intensity + proximity * 0.025F);
   }

   public static float fovOffset() {
      if (panic) {
         return 0.0F;
      } else {
         class_310 client = class_310.method_1551();
         float movement = 0.0F;
         if (client.field_1724 != null) {
            float speed = (float)client.field_1724.method_18798().method_37267();
            movement = (Math.min(speed, 0.24F) * 8.0F + (client.field_1724.method_5624() ? 0.65F : 0.0F)) * settingsMovementFov;
         }

         float eventFov = -zoomPulse * 5.0F
            + widenPulse * 4.5F
            - blastPulse * 1.2F
            - anchorZoomPulse * 7.0F * settingsAnchorFov
            + anchorPulse * 2.0F * settingsAnchorFov;
         return (eventFov + intensity * 0.4F + movement + maceFovOffset()) * settingsCamera * performanceScale();
      }
   }

   public static float cameraRoll() {
      if (panic) {
         return 0.0F;
      } else {
         class_310 client = class_310.method_1551();
         float movementRoll = 0.0F;
         if (client.field_1724 != null) {
            class_243 velocity = client.field_1724.method_18798();
            class_243 look = client.field_1724.method_5720();
            movementRoll = (float)(velocity.field_1352 * look.field_1350 - velocity.field_1350 * look.field_1352) * 0.08F * settingsStrafeRoll;
         }

         float panicTilt = (float)Math.sin(System.nanoTime() / 1.0E9 * 4.6) * panicSway * settingsPanicTilt * 0.12F;
         float maceRollValue = settingsMaceCameraRoll && maceModeEnabled ? maceRoll * settingsMaceCamera : 0.0F;
         return (roll * settingsImpact + movementRoll + panicTilt + maceRollValue) * settingsCamera * performanceScale();
      }
   }

   public static float cameraPitchKick() {
      if (!panic && class_310.method_1551().field_1724 != null) {
         float profileCamera = switch (activeMaceProfile) {
            case DENSITY -> settingsMaceDensityCamera;
            case BREACH -> settingsMaceBreachCamera;
            default -> settingsMaceUnenchantedCamera;
         };
         float sync = settingsMaceSyncProfiles ? settingsMaceGlobalSync : 1.0F;
         float maceKick = maceModeEnabled ? maceImpactKick * settingsMaceImpact * profileCamera * sync : 0.0F;
         return (cameraKick * settingsImpact + anchorCameraKick * settingsAnchorImpact + maceKick) * settingsCamera * performanceScale();
      } else {
         return 0.0F;
      }
   }

   public static float cameraYawKick() {
      if (!panic && class_310.method_1551().field_1724 != null) {
         float profileCamera = switch (activeMaceProfile) {
            case DENSITY -> settingsMaceDensityCamera;
            case BREACH -> settingsMaceBreachCamera;
            default -> settingsMaceUnenchantedCamera;
         };
         float sync = settingsMaceSyncProfiles ? settingsMaceGlobalSync : 1.0F;
         float maceKick = maceModeEnabled ? maceImpactKick * settingsMaceImpact * profileCamera * sync : 0.0F;
         return (cameraYawKick * settingsImpact + anchorCameraYawKick * settingsAnchorImpact + maceKick * maceDirection) * settingsCamera * performanceScale();
      } else {
         return 0.0F;
      }
   }

   public static float shakePitch() {
      if (panic) {
         return 0.0F;
      } else {
         double time = System.nanoTime() / 1.0E9 * 28.0;
         float maceShake = maceModeEnabled ? (noise(time, 12) + noise(time * 0.7, 51) * 0.5F) * macePulse * 0.015F * settingsMaceImpact : 0.0F;
         return (
               (noise(time, 17) + noise(time * 0.63, 43) * 0.5F) * blastPulse * 0.008F * settingsImpact
                  + (noise(time, 29) + noise(time * 0.57, 53) * 0.5F) * anchorPulse * 0.013F * settingsAnchorImpact
                  + maceShake
            )
            * settingsCamera
            * performanceScale();
      }
   }

   public static float shakeYaw() {
      if (panic) {
         return 0.0F;
      } else {
         double time = System.nanoTime() / 1.0E9 * 28.0;
         float maceShake = maceModeEnabled ? (noise(time, 41) + noise(time * 0.8, 91) * 0.5F) * macePulse * 0.015F * settingsMaceImpact : 0.0F;
         return (
               (noise(time, 71) + noise(time * 0.71, 11) * 0.5F) * blastPulse * 0.008F * settingsImpact
                  + (noise(time, 37) + noise(time * 0.61, 19) * 0.5F) * anchorPulse * 0.013F * settingsAnchorImpact
                  + maceShake
            )
            * settingsCamera
            * performanceScale();
      }
   }

   public static float visualStrength() {
      return panic ? 0.0F : settingsVisual * performanceScale();
   }

   public static float performanceScale() {
      if (panic) {
         return 0.0F;
      } else {
         class_310 client = class_310.method_1551();
         return autoScale && client.method_47599() > 0 && client.method_47599() < 50
            ? class_3532.method_15363(client.method_47599() / 50.0F, 0.35F, 1.0F)
            : 1.0F;
      }
   }

   public static com.ilyu2.kinetica.CombatState.MaceProfile profileForStack(class_1799 stack) {
      if (stack == null || stack.method_7960()) {
         return com.ilyu2.kinetica.CombatState.MaceProfile.UNENCHANTED;
      } else if (!stack.method_31574(class_1802.field_49814)) {
         return com.ilyu2.kinetica.CombatState.MaceProfile.UNENCHANTED;
      } else {
         class_310 client = class_310.method_1551();
         if (client.field_1687 == null) {
            return com.ilyu2.kinetica.CombatState.MaceProfile.UNENCHANTED;
         } else {
            class_2378<class_1887> enchantments = client.field_1687.method_30349().method_30530(class_7924.field_41265);
            if (class_1890.method_8225(enchantments.method_46747(class_1893.field_50157), stack) > 0) {
               return com.ilyu2.kinetica.CombatState.MaceProfile.DENSITY;
            } else {
               return class_1890.method_8225(enchantments.method_46747(class_1893.field_50158), stack) > 0
                  ? com.ilyu2.kinetica.CombatState.MaceProfile.BREACH
                  : com.ilyu2.kinetica.CombatState.MaceProfile.UNENCHANTED;
            }
         }
      }
   }

   public static boolean hasEnchantment(class_1799 stack, class_5321<class_1887> enchantment) {
      class_310 client = class_310.method_1551();
      if (stack != null && !stack.method_7960() && client.field_1687 != null) {
         class_2378<class_1887> enchantments = client.field_1687.method_30349().method_30530(class_7924.field_41265);
         return class_1890.method_8225(enchantments.method_46747(enchantment), stack) > 0;
      } else {
         return false;
      }
   }

   public static void load() {
      Path path = class_310.method_1551().field_1697.toPath().resolve("config/kinetica.properties");
      if (Files.exists(path)) {
         Properties properties = new Properties();

         try (InputStream input = Files.newInputStream(path)) {
            properties.load(input);
            com.ilyu2.kinetica.SwordPvpState.load(properties);
            settingsCamera = read(properties, "camera", settingsCamera);
            settingsVisual = read(properties, "visual", settingsVisual);
            settingsImpact = read(properties, "impact", settingsImpact);
            settingsBlast = read(properties, "blast", settingsBlast);
            settingsAnchor = read(properties, "anchor", settingsAnchor);
            settingsAnchorFov = read(properties, "anchorFov", settingsAnchorFov);
            settingsAnchorImpact = read(properties, "anchorImpact", settingsAnchorImpact);
            settingsAnchorShockwave = read(properties, "anchorShockwave", settingsAnchorShockwave);
            settingsAnchorWaveSize = read(properties, "anchorWaveSize", settingsAnchorWaveSize);
            settingsPearl = read(properties, "pearl", settingsPearl);
            settingsHealth = read(properties, "health", settingsHealth);
            settingsTotem = read(properties, "totem", settingsTotem);
            settingsMovementFov = read(properties, "movementFov", settingsMovementFov);
            settingsStrafeRoll = read(properties, "strafeRoll", settingsStrafeRoll);
            settingsPanicTilt = read(properties, "panicTilt", settingsPanicTilt);
            settingsPanicThreshold = read(properties, "panicThreshold", settingsPanicThreshold);
            settingsShockwave = read(properties, "shockwave", settingsShockwave);
            float legacyShockwaveGlow = Boolean.parseBoolean(properties.getProperty("glowingShockwaves", "false")) ? 0.85F : settingsShockwaveGlow;
            settingsShockwaveGlow = read(properties, "shockwaveGlow", legacyShockwaveGlow, 2.0F);
            settingsFlash = read(properties, "flash", settingsFlash);
            settingsAudio = read(properties, "audio", settingsAudio);
            settingsHeartbeat = read(properties, "heartbeat", settingsHeartbeat);
            settingsAmbientDuck = read(properties, "ambientDuck", settingsAmbientDuck);
            settingsMusic = read(properties, "music", settingsMusic);
            settingsBlastLayers = read(properties, "blastLayers", settingsBlastLayers);
            settingsTelegraph = read(properties, "telegraph", settingsTelegraph);
            settingsHud = read(properties, "hud", settingsHud);
            settingsDamageArc = read(properties, "damageArc", settingsDamageArc);
            settingsHitMarker = read(properties, "hitMarker", settingsHitMarker);
            maceModeEnabled = Boolean.parseBoolean(properties.getProperty("maceModeEnabled", "true"));
            settingsMaceCamera = read(properties, "maceCamera", settingsMaceCamera);
            settingsMaceImpact = read(properties, "maceImpact", settingsMaceImpact);
            settingsMaceFov = read(properties, "maceFov", settingsMaceFov);
            settingsMaceFlash = read(properties, "maceFlash", settingsMaceFlash);
            settingsMaceAudio = read(properties, "maceAudio", settingsMaceAudio);
            settingsMaceAerial = read(properties, "maceAerial", settingsMaceAerial);
            settingsMaceSpear = read(properties, "maceSpear", settingsMaceSpear);
            settingsMaceStrongImpact = read(properties, "maceStrongImpact", settingsMaceStrongImpact);
            settingsMaceGlobalSync = read(properties, "maceGlobalSync", settingsMaceGlobalSync);
            settingsMaceUnenchantedCamera = read(properties, "maceUnenchantedCamera", settingsMaceUnenchantedCamera);
            settingsMaceUnenchantedFov = read(properties, "maceUnenchantedFov", settingsMaceUnenchantedFov);
            settingsMaceUnenchantedVisual = read(properties, "maceUnenchantedVisual", settingsMaceUnenchantedVisual);
            settingsMaceUnenchantedAudio = read(properties, "maceUnenchantedAudio", settingsMaceUnenchantedAudio);
            settingsMaceUnenchantedFlash = Boolean.parseBoolean(properties.getProperty("maceUnenchantedFlash", Boolean.toString(settingsMaceUnenchantedFlash)));
            settingsMaceDensityCamera = read(properties, "maceDensityCamera", settingsMaceDensityCamera);
            settingsMaceDensityFov = read(properties, "maceDensityFov", settingsMaceDensityFov);
            settingsMaceDensityVisual = read(properties, "maceDensityVisual", settingsMaceDensityVisual);
            settingsMaceDensityAudio = read(properties, "maceDensityAudio", settingsMaceDensityAudio);
            settingsMaceDensityFlash = Boolean.parseBoolean(properties.getProperty("maceDensityFlash", Boolean.toString(settingsMaceDensityFlash)));
            settingsMaceBreachCamera = read(properties, "maceBreachCamera", settingsMaceBreachCamera);
            settingsMaceBreachFov = read(properties, "maceBreachFov", settingsMaceBreachFov);
            settingsMaceBreachVisual = read(properties, "maceBreachVisual", settingsMaceBreachVisual);
            settingsMaceBreachAudio = read(properties, "maceBreachAudio", settingsMaceBreachAudio);
            settingsMaceBreachFlash = Boolean.parseBoolean(properties.getProperty("maceBreachFlash", Boolean.toString(settingsMaceBreachFlash)));
            settingsMaceCameraRoll = Boolean.parseBoolean(properties.getProperty("maceCameraRoll", "true"));
            settingsMaceFlashEnabled = Boolean.parseBoolean(properties.getProperty("maceFlashEnabled", "true"));
            settingsMaceAerialEffects = Boolean.parseBoolean(properties.getProperty("maceAerialEffects", "true"));
            settingsMaceSpearEffects = Boolean.parseBoolean(properties.getProperty("maceSpearEffects", "true"));
            settingsMaceSyncProfiles = Boolean.parseBoolean(properties.getProperty("maceSyncProfiles", "false"));
            settingsMaceWindBurstEnabled = Boolean.parseBoolean(properties.getProperty("maceWindBurstEnabled", "true"));
            settingsLungeEffectEnabled = Boolean.parseBoolean(properties.getProperty("lungeEffectEnabled", "true"));
            settingsLungeEffect = read(properties, "lungeEffect", settingsLungeEffect);
            particleModeEnabled = Boolean.parseBoolean(properties.getProperty("particleModeEnabled", "false"));
            particleModeId = properties.getProperty("particleModeId", particleModeId);
            particleModeColor = readHexColor(properties.getProperty("particleModeColor", particleModeColor), "#9BDDF5");
            particleModeCount = readInt(properties, "particleModeCount", particleModeCount, 8, 300);
            particleModeGlow = Boolean.parseBoolean(properties.getProperty("particleModeGlow", "false"));
            particleModeBurst = Boolean.parseBoolean(properties.getProperty("particleModeBurst", "false"));
            particleModeExplodePlayers = Boolean.parseBoolean(properties.getProperty("particleModeExplodePlayers", "false"));
            setupComplete = Boolean.parseBoolean(properties.getProperty("setupComplete", "false"));
            showMeter = Boolean.parseBoolean(properties.getProperty("showMeter", "false"));
            autoScale = Boolean.parseBoolean(properties.getProperty("autoScale", "true"));
            autoMinimalHud = Boolean.parseBoolean(properties.getProperty("autoMinimalHud", "true"));
            hideScoreboardInCombat = Boolean.parseBoolean(properties.getProperty("hideScoreboardInCombat", "false"));
            hideChatInCombat = Boolean.parseBoolean(properties.getProperty("hideChatInCombat", "false"));
            hideTitlesInCombat = Boolean.parseBoolean(properties.getProperty("hideTitlesInCombat", "false"));
            screenRipples = Boolean.parseBoolean(properties.getProperty("screenRipples", "true"));
            worldShockwaveFadingTrail = Boolean.parseBoolean(properties.getProperty("worldShockwaveFadingTrail", "false"));
            worldShockwaveMotionBlur = Boolean.parseBoolean(properties.getProperty("worldShockwaveMotionBlur", "false"));
            enhancedExplosionSounds = Boolean.parseBoolean(properties.getProperty("enhancedExplosionSounds", "false"));
            playtesterCrystalGlow = Boolean.parseBoolean(properties.getProperty("playtesterCrystalGlow", "false"));
            playtesterExplosionSensitivity = read(properties, "playtesterExplosionSensitivity", playtesterExplosionSensitivity, 0.0F, 8.0F);
            playtesterCrystalSize = read(properties, "playtesterCrystalSize", playtesterCrystalSize, 1.0F, 4.0F);
            playtesterOrbitDistance = read(properties, "playtesterOrbitDistance", playtesterOrbitDistance, 0.5F, 2.0F);
            playtesterOrbitSpeed = read(properties, "playtesterOrbitSpeed", playtesterOrbitSpeed, 0.5F, 2.0F);
            playtesterFollowEnderPearl = Boolean.parseBoolean(properties.getProperty("playtesterFollowEnderPearl", "false"));
            playtesterCrystalCritSound = Boolean.parseBoolean(properties.getProperty("playtesterCrystalCritSound", "true"));
            playtesterComboCounterEnabled = Boolean.parseBoolean(properties.getProperty("playtesterComboCounterEnabled", "false"));
            playtesterComboRainbow = Boolean.parseBoolean(properties.getProperty("playtesterComboRainbow", "true"));
            playtesterIdleCrystalFighting = Boolean.parseBoolean(properties.getProperty("playtesterIdleCrystalFighting", "false"));
            playtesterCombatCrystalFighting = Boolean.parseBoolean(properties.getProperty("playtesterCombatCrystalFighting", "false"));
            playtesterCrystalFleeInCombat = Boolean.parseBoolean(properties.getProperty("playtesterCrystalFleeInCombat", "false"));
            playtesterDragonSize = read(properties, "playtesterDragonSize", playtesterDragonSize, 0.5F, 2.0F);
            playtesterDragonOrbitDistance = read(properties, "playtesterDragonOrbitDistance", playtesterDragonOrbitDistance, 0.5F, 2.5F);
            playtesterDragonFlightSpeed = read(properties, "playtesterDragonFlightSpeed", playtesterDragonFlightSpeed, 0.5F, 2.0F);
            playtesterComboHexColor = readHexColor(properties.getProperty("playtesterComboHexColor", "#FFFFFF"), "#FFFFFF");
         } catch (IOException var7) {
         }
      }
   }

   public static void save() {
      Path path = class_310.method_1551().field_1697.toPath().resolve("config/kinetica.properties");
      Properties properties = new Properties();
      properties.setProperty("camera", Float.toString(settingsCamera));
      properties.setProperty("visual", Float.toString(settingsVisual));
      properties.setProperty("impact", Float.toString(settingsImpact));
      properties.setProperty("blast", Float.toString(settingsBlast));
      properties.setProperty("anchor", Float.toString(settingsAnchor));
      properties.setProperty("anchorFov", Float.toString(settingsAnchorFov));
      properties.setProperty("anchorImpact", Float.toString(settingsAnchorImpact));
      properties.setProperty("anchorShockwave", Float.toString(settingsAnchorShockwave));
      properties.setProperty("anchorWaveSize", Float.toString(settingsAnchorWaveSize));
      properties.setProperty("pearl", Float.toString(settingsPearl));
      properties.setProperty("health", Float.toString(settingsHealth));
      properties.setProperty("totem", Float.toString(settingsTotem));
      properties.setProperty("movementFov", Float.toString(settingsMovementFov));
      properties.setProperty("strafeRoll", Float.toString(settingsStrafeRoll));
      properties.setProperty("panicTilt", Float.toString(settingsPanicTilt));
      properties.setProperty("panicThreshold", Float.toString(settingsPanicThreshold));
      properties.setProperty("shockwave", Float.toString(settingsShockwave));
      properties.setProperty("shockwaveGlow", Float.toString(settingsShockwaveGlow));
      properties.setProperty("flash", Float.toString(settingsFlash));
      properties.setProperty("audio", Float.toString(settingsAudio));
      properties.setProperty("heartbeat", Float.toString(settingsHeartbeat));
      properties.setProperty("ambientDuck", Float.toString(settingsAmbientDuck));
      properties.setProperty("music", Float.toString(settingsMusic));
      properties.setProperty("blastLayers", Float.toString(settingsBlastLayers));
      properties.setProperty("telegraph", Float.toString(settingsTelegraph));
      properties.setProperty("hud", Float.toString(settingsHud));
      properties.setProperty("damageArc", Float.toString(settingsDamageArc));
      properties.setProperty("hitMarker", Float.toString(settingsHitMarker));
      properties.setProperty("maceModeEnabled", Boolean.toString(maceModeEnabled));
      properties.setProperty("maceCamera", Float.toString(settingsMaceCamera));
      properties.setProperty("maceImpact", Float.toString(settingsMaceImpact));
      properties.setProperty("maceFov", Float.toString(settingsMaceFov));
      properties.setProperty("maceFlash", Float.toString(settingsMaceFlash));
      properties.setProperty("maceAudio", Float.toString(settingsMaceAudio));
      properties.setProperty("maceAerial", Float.toString(settingsMaceAerial));
      properties.setProperty("maceSpear", Float.toString(settingsMaceSpear));
      properties.setProperty("maceStrongImpact", Float.toString(settingsMaceStrongImpact));
      properties.setProperty("maceGlobalSync", Float.toString(settingsMaceGlobalSync));
      properties.setProperty("maceUnenchantedCamera", Float.toString(settingsMaceUnenchantedCamera));
      properties.setProperty("maceUnenchantedFov", Float.toString(settingsMaceUnenchantedFov));
      properties.setProperty("maceUnenchantedVisual", Float.toString(settingsMaceUnenchantedVisual));
      properties.setProperty("maceUnenchantedAudio", Float.toString(settingsMaceUnenchantedAudio));
      properties.setProperty("maceUnenchantedFlash", Boolean.toString(settingsMaceUnenchantedFlash));
      properties.setProperty("maceDensityCamera", Float.toString(settingsMaceDensityCamera));
      properties.setProperty("maceDensityFov", Float.toString(settingsMaceDensityFov));
      properties.setProperty("maceDensityVisual", Float.toString(settingsMaceDensityVisual));
      properties.setProperty("maceDensityAudio", Float.toString(settingsMaceDensityAudio));
      properties.setProperty("maceDensityFlash", Boolean.toString(settingsMaceDensityFlash));
      properties.setProperty("maceBreachCamera", Float.toString(settingsMaceBreachCamera));
      properties.setProperty("maceBreachFov", Float.toString(settingsMaceBreachFov));
      properties.setProperty("maceBreachVisual", Float.toString(settingsMaceBreachVisual));
      properties.setProperty("maceBreachAudio", Float.toString(settingsMaceBreachAudio));
      properties.setProperty("maceBreachFlash", Boolean.toString(settingsMaceBreachFlash));
      properties.setProperty("maceCameraRoll", Boolean.toString(settingsMaceCameraRoll));
      properties.setProperty("maceFlashEnabled", Boolean.toString(settingsMaceFlashEnabled));
      properties.setProperty("maceAerialEffects", Boolean.toString(settingsMaceAerialEffects));
      properties.setProperty("maceSpearEffects", Boolean.toString(settingsMaceSpearEffects));
      properties.setProperty("maceSyncProfiles", Boolean.toString(settingsMaceSyncProfiles));
      properties.setProperty("maceWindBurstEnabled", Boolean.toString(settingsMaceWindBurstEnabled));
      properties.setProperty("lungeEffectEnabled", Boolean.toString(settingsLungeEffectEnabled));
      properties.setProperty("lungeEffect", Float.toString(settingsLungeEffect));
      properties.setProperty("particleModeEnabled", Boolean.toString(particleModeEnabled));
      properties.setProperty("particleModeId", particleModeId);
      properties.setProperty("particleModeColor", particleModeColor);
      properties.setProperty("particleModeCount", Integer.toString(particleModeCount));
      properties.setProperty("particleModeGlow", Boolean.toString(particleModeGlow));
      properties.setProperty("particleModeBurst", Boolean.toString(particleModeBurst));
      properties.setProperty("particleModeExplodePlayers", Boolean.toString(particleModeExplodePlayers));
      properties.setProperty("setupComplete", Boolean.toString(setupComplete));
      properties.setProperty("showMeter", Boolean.toString(showMeter));
      properties.setProperty("autoScale", Boolean.toString(autoScale));
      properties.setProperty("autoMinimalHud", Boolean.toString(autoMinimalHud));
      properties.setProperty("hideScoreboardInCombat", Boolean.toString(hideScoreboardInCombat));
      properties.setProperty("hideChatInCombat", Boolean.toString(hideChatInCombat));
      properties.setProperty("hideTitlesInCombat", Boolean.toString(hideTitlesInCombat));
      properties.setProperty("screenRipples", Boolean.toString(screenRipples));
      properties.setProperty("worldShockwaveFadingTrail", Boolean.toString(worldShockwaveFadingTrail));
      properties.setProperty("worldShockwaveMotionBlur", Boolean.toString(worldShockwaveMotionBlur));
      properties.setProperty("enhancedExplosionSounds", Boolean.toString(enhancedExplosionSounds));
      properties.setProperty("playtesterCrystalGlow", Boolean.toString(playtesterCrystalGlow));
      properties.setProperty("playtesterExplosionSensitivity", Float.toString(playtesterExplosionSensitivity));
      properties.setProperty("playtesterCrystalSize", Float.toString(playtesterCrystalSize));
      properties.setProperty("playtesterOrbitDistance", Float.toString(playtesterOrbitDistance));
      properties.setProperty("playtesterOrbitSpeed", Float.toString(playtesterOrbitSpeed));
      properties.setProperty("playtesterFollowEnderPearl", Boolean.toString(playtesterFollowEnderPearl));
      properties.setProperty("playtesterCrystalCritSound", Boolean.toString(playtesterCrystalCritSound));
      properties.setProperty("playtesterComboCounterEnabled", Boolean.toString(playtesterComboCounterEnabled));
      properties.setProperty("playtesterComboRainbow", Boolean.toString(playtesterComboRainbow));
      properties.setProperty("playtesterIdleCrystalFighting", Boolean.toString(playtesterIdleCrystalFighting));
      properties.setProperty("playtesterCombatCrystalFighting", Boolean.toString(playtesterCombatCrystalFighting));
      properties.setProperty("playtesterCrystalFleeInCombat", Boolean.toString(playtesterCrystalFleeInCombat));
      properties.setProperty("playtesterDragonSize", Float.toString(playtesterDragonSize));
      properties.setProperty("playtesterDragonOrbitDistance", Float.toString(playtesterDragonOrbitDistance));
      properties.setProperty("playtesterDragonFlightSpeed", Float.toString(playtesterDragonFlightSpeed));
      properties.setProperty("playtesterComboHexColor", playtesterComboHexColor);
      com.ilyu2.kinetica.SwordPvpState.save(properties);

      try {
         Files.createDirectories(path.getParent());

         try (OutputStream output = Files.newOutputStream(path)) {
            properties.store(output, "Kinetica settings");
         }
      } catch (IOException var7) {
      }
   }

   private static float read(Properties properties, String key, float fallback) {
      return read(properties, key, fallback, 1.5F);
   }

   private static float read(Properties properties, String key, float fallback, float maximum) {
      return read(properties, key, fallback, 0.0F, maximum);
   }

   private static float read(Properties properties, String key, float fallback, float minimum, float maximum) {
      try {
         return class_3532.method_15363(Float.parseFloat(properties.getProperty(key, Float.toString(fallback))), minimum, maximum);
      } catch (NumberFormatException var6) {
         return fallback;
      }
   }

   private static int readInt(Properties properties, String key, int fallback, int minimum, int maximum) {
      try {
         return class_3532.method_15340(Integer.parseInt(properties.getProperty(key, Integer.toString(fallback))), minimum, maximum);
      } catch (NumberFormatException var6) {
         return fallback;
      }
   }

   private static String readHexColor(String value, String fallback) {
      return value != null && value.matches("#?[0-9a-fA-F]{6}") ? value : fallback;
   }

   private static float decay(float value, float delta, float rate) {
      return Math.max(0.0F, value - delta * rate);
   }

   private static float release(float value, float delta, float rate) {
      return value * (float)Math.exp(-rate * delta);
   }

   private static float noise(double position, int seed) {
      long lower = (long)Math.floor(position);
      float fraction = (float)(position - lower);
      float smooth = fraction * fraction * fraction * (fraction * (fraction * 6.0F - 15.0F) + 10.0F);
      float first = gradient(lower, seed) * fraction;
      float second = gradient(lower + 1L, seed) * (fraction - 1.0F);
      return (first + (second - first) * smooth) * 2.0F;
   }

   private static float gradient(long position, int seed) {
      return hash(position, seed) < 0.0F ? -1.0F : 1.0F;
   }

   private static float hash(long position, int seed) {
      long value = position * -7046029254386353131L + seed * 7146057691288625177L;
      value = (value ^ value >>> 30) * -4658895280553007687L;
      value = (value ^ value >>> 27) * -7723592293110705685L;
      value ^= value >>> 31;
      return (float)((value >>> 40) / 1.6777215E7) * 2.0F - 1.0F;
   }

   @Environment(EnvType.CLIENT)
   public static enum MaceProfile {
      UNENCHANTED,
      DENSITY,
      BREACH;
   }
}
