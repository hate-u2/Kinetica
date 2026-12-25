package com.ilyu2.kinetica;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.class_12249;
import net.minecraft.class_1297;
import net.minecraft.class_1309;
import net.minecraft.class_1657;
import net.minecraft.class_1665;
import net.minecraft.class_1743;
import net.minecraft.class_1764;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_1893;
import net.minecraft.class_243;
import net.minecraft.class_310;
import net.minecraft.class_332;
import net.minecraft.class_3532;
import net.minecraft.class_4587;
import net.minecraft.class_4588;
import net.minecraft.class_4587.class_4665;
import org.joml.Matrix4f;

@Environment(EnvType.CLIENT)
public final class SwordPvpClient {
   private static final Map<Integer, com.ilyu2.kinetica.SwordPvpClient.PendingMelee> PENDING_MELEE = new HashMap<>();
   private static final Map<Integer, com.ilyu2.kinetica.SwordPvpClient.ArrowTrail> ARROW_TRAILS = new HashMap<>();
   private static final List<com.ilyu2.kinetica.SwordPvpClient.WorldSlash> WORLD_SLASHES = new ArrayList<>(8);
   private static final List<com.ilyu2.kinetica.SwordPvpClient.WorldPulse> WORLD_PULSES = new ArrayList<>(16);
   private static long drawStartedAt;
   private static boolean wasUsingBow;
   private static boolean wasUsingCrossbow;
   private static boolean wasCrossbowCharged;
   private static class_1799 trackedCrossbow = class_1799.field_8037;
   private static com.ilyu2.kinetica.SwordPvpClient.PendingCrossbowShot pendingCrossbowShot;
   private static boolean fullDrawCuePlayed;
   private static long quickChargeSoundAt;
   private static int sonicArrowCount;
   private static boolean nextArrowSonic;

   private SwordPvpClient() {
   }

   public static void recordAttack(class_1657 player, class_1297 target) {
      class_310 client = class_310.method_1551();
      if (player == client.field_1724 && target != null && com.ilyu2.kinetica.SwordPvpState.isEnabled()) {
         class_1799 stack = player.method_6047();
         boolean axe = stack.method_7909() instanceof class_1743;
         if (axe || isSword(stack)) {
            if ((!axe || com.ilyu2.kinetica.SwordPvpState.enabled("axeEnabled")) && (axe || com.ilyu2.kinetica.SwordPvpState.enabled("swordEnabled"))) {
               float attackCharge = player.method_7261(0.0F);
               boolean critical = attackCharge >= com.ilyu2.kinetica.SwordPvpState.value("chargeThreshold")
                  && player.field_6017 > 0.0
                  && !player.method_24828()
                  && !player.method_5799()
                  && !player.method_5771()
                  && !player.method_5624()
                  && !player.method_5765()
                  && !player.method_6101()
                  && !player.method_6128();
               com.ilyu2.kinetica.SwordPvpClient.PendingMelee attack = new com.ilyu2.kinetica.SwordPvpClient.PendingMelee(
                  stack.method_7972(), axe, attackCharge, critical, player.method_5624(), System.currentTimeMillis() + 1200L
               );
               PENDING_MELEE.put(target.method_5628(), attack);
               if (PENDING_MELEE.size() > 16) {
                  PENDING_MELEE.entrySet().removeIf(entry -> entry.getValue().expiresAt() < System.currentTimeMillis());
               }
            }
         }
      }
   }

   public static void confirmHit(class_1309 target, float damage, float direction) {
      com.ilyu2.kinetica.SwordPvpClient.PendingMelee attack = PENDING_MELEE.remove(target.method_5628());
      if (attack != null && attack.expiresAt() >= System.currentTimeMillis()) {
         boolean killed = target.method_29504() || target.method_6032() <= 0.0F;
         com.ilyu2.kinetica.SwordPvpState.hit(
            attack.stack(), target, damage, direction, attack.charge(), attack.axe(), attack.critical(), attack.sprinting(), killed
         );
         if (com.ilyu2.kinetica.SwordPvpState.isEnabled() && com.ilyu2.kinetica.SwordPvpState.enabled("worldSlashEnabled")) {
            addWorldSlash(target, attack.critical(), attack.sprinting(), attack.axe());
         }
      }
   }

   public static void tick(class_310 client) {
      long now = System.currentTimeMillis();
      PENDING_MELEE.entrySet().removeIf(entry -> entry.getValue().expiresAt() < now);
      if (client.field_1724 != null && client.field_1687 != null) {
         if (!com.ilyu2.kinetica.SwordPvpState.isEnabled()) {
            WORLD_SLASHES.clear();
            WORLD_PULSES.clear();
            pendingCrossbowShot = null;
         }

         tickWorldSlashes(client);
         class_1799 using = client.field_1724.method_6115() ? client.field_1724.method_6030() : class_1799.field_8037;
         boolean usingBow = using.method_31574(class_1802.field_8102);
         boolean usingCrossbow = using.method_31574(class_1802.field_8399);
         if (usingBow && !wasUsingBow) {
            drawStartedAt = now;
            fullDrawCuePlayed = false;
         } else if (usingBow) {
            long drawDuration = now - drawStartedAt;
            com.ilyu2.kinetica.SwordPvpState.updateBowDraw(class_3532.method_15363((float)drawDuration / 1000.0F, 0.0F, 1.0F));
            if (drawDuration >= 350L
               && now - quickChargeSoundAt >= 420L
               && com.ilyu2.kinetica.SwordPvpState.isEnabled()
               && com.ilyu2.kinetica.SwordPvpState.enabled("bowEnabled")
               && com.ilyu2.kinetica.SwordPvpState.enabled("bowDraw")) {
               com.ilyu2.kinetica.SwordPvpState.playSound("Bow draw", 0.18F, 0.8F + class_3532.method_15363((float)drawDuration / 1400.0F, 0.0F, 0.8F));
               quickChargeSoundAt = now;
            }

            if (!fullDrawCuePlayed
               && drawDuration >= 1000L
               && com.ilyu2.kinetica.SwordPvpState.isEnabled()
               && com.ilyu2.kinetica.SwordPvpState.enabled("bowEnabled")
               && com.ilyu2.kinetica.SwordPvpState.enabled("bowDraw")) {
               com.ilyu2.kinetica.SwordPvpState.playSound("Bow full charge", 0.45F);
               fullDrawCuePlayed = true;
            }
         } else if (wasUsingBow && com.ilyu2.kinetica.SwordPvpState.isEnabled() && com.ilyu2.kinetica.SwordPvpState.enabled("bowEnabled")) {
            com.ilyu2.kinetica.SwordPvpState.updateBowDraw(0.0F);
            class_1799 bow = client.field_1724.method_6047().method_31574(class_1802.field_8102)
               ? client.field_1724.method_6047()
               : (client.field_1724.method_6079().method_31574(class_1802.field_8102) ? client.field_1724.method_6079() : class_1799.field_8037);
            com.ilyu2.kinetica.SwordPvpState.bowReleased(bow);
            if (fullDrawCuePlayed
               && com.ilyu2.kinetica.SwordPvpState.enabled("sonicPower")
               && com.ilyu2.kinetica.CombatState.hasEnchantment(bow, class_1893.field_9103)) {
               nextArrowSonic = true;
               sonicArrowCount = 1;
               com.ilyu2.kinetica.SwordPvpState.playSound("Sonic crack", 0.45F, 1.25F);
            }
         }

         if (usingCrossbow && !wasUsingCrossbow) {
            drawStartedAt = now;
         } else if (usingCrossbow
            && com.ilyu2.kinetica.SwordPvpState.isEnabled()
            && com.ilyu2.kinetica.SwordPvpState.enabled("crossbowEnabled")
            && com.ilyu2.kinetica.SwordPvpState.enabled("quickCharge")
            && com.ilyu2.kinetica.CombatState.hasEnchantment(using, class_1893.field_9098)
            && now - quickChargeSoundAt >= 260L) {
            com.ilyu2.kinetica.SwordPvpState.playSound("Quick Charge", 0.16F, 1.1F);
            quickChargeSoundAt = now;
         }

         class_1799 crossbow = heldCrossbow(client.field_1724);
         boolean crossbowCharged = !crossbow.method_7960() && class_1764.method_7781(crossbow);
         if (crossbow != trackedCrossbow) {
            trackedCrossbow = crossbow;
            wasCrossbowCharged = crossbowCharged;
         } else {
            if (com.ilyu2.kinetica.SwordPvpState.isEnabled()
               && com.ilyu2.kinetica.SwordPvpState.enabled("crossbowEnabled")
               && com.ilyu2.kinetica.SwordPvpState.enabled("crossbowLoad")
               && crossbowCharged
               && !wasCrossbowCharged
               && wasUsingCrossbow) {
               com.ilyu2.kinetica.SwordPvpState.playSound("Crossbow loaded", 0.45F);
            }

            if (com.ilyu2.kinetica.SwordPvpState.isEnabled()
               && com.ilyu2.kinetica.SwordPvpState.enabled("crossbowEnabled")
               && wasCrossbowCharged
               && !crossbowCharged) {
               boolean multiShot = com.ilyu2.kinetica.SwordPvpState.enabled("multiShot")
                  && com.ilyu2.kinetica.CombatState.hasEnchantment(trackedCrossbow, class_1893.field_9108);
               boolean piercing = com.ilyu2.kinetica.SwordPvpState.enabled("sonicEnabled")
                  && com.ilyu2.kinetica.CombatState.hasEnchantment(trackedCrossbow, class_1893.field_9132);
               pendingCrossbowShot = new com.ilyu2.kinetica.SwordPvpClient.PendingCrossbowShot(crossbow, multiShot, piercing, now + 500L);
            }

            wasCrossbowCharged = crossbowCharged;
         }

         if (pendingCrossbowShot != null && pendingCrossbowShot.sourceStack() != crossbow) {
            pendingCrossbowShot = null;
         }

         if (pendingCrossbowShot != null && pendingCrossbowShot.expiresAt() < now) {
            pendingCrossbowShot = null;
         }

         wasUsingBow = usingBow;
         wasUsingCrossbow = usingCrossbow;
         wasCrossbowCharged = crossbowCharged;
         updateArrowTrails(client);
      } else {
         resetTransientState();
      }
   }

   public static void incomingDamage(float amount, float direction) {
      com.ilyu2.kinetica.SwordPvpState.incomingDamage(amount, direction);
      class_310 client = class_310.method_1551();
      if (client.field_1724 != null && com.ilyu2.kinetica.SwordPvpState.isEnabled() && com.ilyu2.kinetica.SwordPvpState.enabled("showTakenHits")) {
         addWorldPulse(client.field_1724, false, 15223627);
      }
   }

   public static void onShieldBlockSound() {
      com.ilyu2.kinetica.SwordPvpState.shieldBlockSound();
      if (com.ilyu2.kinetica.SwordPvpState.isEnabled()
         && com.ilyu2.kinetica.SwordPvpState.enabled("shieldEnabled")
         && com.ilyu2.kinetica.SwordPvpState.enabled("shieldBlock")) {
         addPlayerShieldPulse();
      }
   }

   private static boolean isSword(class_1799 stack) {
      return stack.method_31574(class_1802.field_8091)
         || stack.method_31574(class_1802.field_8528)
         || stack.method_31574(class_1802.field_61338)
         || stack.method_31574(class_1802.field_8371)
         || stack.method_31574(class_1802.field_8845)
         || stack.method_31574(class_1802.field_8802)
         || stack.method_31574(class_1802.field_22022);
   }

   private static void addWorldSlash(class_1309 target, boolean critical, boolean sprinting, boolean axe) {
      while (WORLD_SLASHES.size() >= 8) {
         WORLD_SLASHES.remove(0);
      }

      class_310 client = class_310.method_1551();
      class_243 targetPosition = target.method_73189();
      class_243 towardAttacker = client.field_1724.method_73189().method_1020(targetPosition);
      towardAttacker = new class_243(towardAttacker.field_1352, 0.0, towardAttacker.field_1350);
      if (towardAttacker.method_1027() < 1.0E-4) {
         towardAttacker = new class_243(client.field_1724.method_5720().field_1352, 0.0, client.field_1724.method_5720().field_1350);
      }

      if (towardAttacker.method_1027() < 1.0E-4) {
         towardAttacker = new class_243(0.0, 0.0, 1.0);
      }

      towardAttacker = towardAttacker.method_1029();
      int durationTicks = Math.max(8, class_3532.method_15386(com.ilyu2.kinetica.SwordPvpState.value("worldSlashDuration") * 20.0F));
      float angle = !critical && !axe ? (sprinting ? 0.0F : com.ilyu2.kinetica.SwordPvpState.slashAngle()) : 90.0F;
      WORLD_SLASHES.add(
         new com.ilyu2.kinetica.SwordPvpClient.WorldSlash(
            target.method_5628(), targetPosition, towardAttacker, com.ilyu2.kinetica.SwordPvpState.slashColor(), angle, durationTicks
         )
      );
   }

   private static void tickWorldSlashes(class_310 client) {
      for (int index = WORLD_SLASHES.size() - 1; index >= 0; index--) {
         com.ilyu2.kinetica.SwordPvpClient.WorldSlash slash = WORLD_SLASHES.get(index);
         slash.age++;
         if (slash.age >= slash.durationTicks) {
            WORLD_SLASHES.remove(index);
         } else if (com.ilyu2.kinetica.CombatState.particleModeEnabled && !(slash.age >= slash.durationTicks * 0.55F)) {
            class_1297 attached = client.field_1687.method_8469(slash.targetId);
            class_243 center = com.ilyu2.kinetica.SwordPvpState.enabled("followTarget") && attached instanceof class_1309
               ? attached.method_73189()
               : slash.center;
            float radius = com.ilyu2.kinetica.SwordPvpState.value("arcSize")
               * class_3532.method_15363(com.ilyu2.kinetica.SwordPvpState.slashScale(), 0.55F, 1.8F);
            int requestedParticles = class_3532.method_15340(com.ilyu2.kinetica.CombatState.particleModeCount, 8, 300);
            int visibleParticles = class_3532.method_15375(requestedParticles * slash.age / (slash.durationTicks * 0.55F));
            int firstParticle = slash.lastParticleIndex;
            slash.lastParticleIndex = Math.max(slash.lastParticleIndex, visibleParticles);

            for (int particle = firstParticle; particle < visibleParticles; particle++) {
               float fraction = (particle + 0.5F) / requestedParticles;
               class_243 position = worldSlashPoint(slash, center, fraction, radius);
               class_243 tangent = slashTangent(slash, fraction);
               com.ilyu2.kinetica.KineticaClient.spawnSwordPvpParticle(position, tangent.method_1021(0.025));
            }
         }
      }

      for (int indexx = WORLD_PULSES.size() - 1; indexx >= 0; indexx--) {
         com.ilyu2.kinetica.SwordPvpClient.WorldPulse pulse = WORLD_PULSES.get(indexx);
         pulse.age++;
         if (pulse.age >= pulse.durationTicks) {
            WORLD_PULSES.remove(indexx);
         } else if (com.ilyu2.kinetica.CombatState.particleModeEnabled && pulse.age == 1) {
            class_1297 attached = pulse.targetId < 0 ? null : client.field_1687.method_8469(pulse.targetId);
            class_243 center = attached == null ? pulse.center : attached.method_73189();
            int count = class_3532.method_15340(com.ilyu2.kinetica.CombatState.particleModeCount / 6, 1, 50);

            for (int particle = 0; particle < count; particle++) {
               double angle = (Math.PI * 2) * particle / count;
               class_243 position = center.method_1031(Math.cos(angle) * 0.45, pulse.ground ? 0.08 : 0.9, Math.sin(angle) * 0.45);
               com.ilyu2.kinetica.KineticaClient.spawnSwordPvpParticle(position, new class_243(Math.cos(angle) * 0.04, 0.02, Math.sin(angle) * 0.04));
            }
         }
      }
   }

   private static void addWorldPulse(class_1297 target, boolean ground, int color) {
      while (WORLD_PULSES.size() >= 16) {
         WORLD_PULSES.remove(0);
      }

      WORLD_PULSES.add(new com.ilyu2.kinetica.SwordPvpClient.WorldPulse(target.method_5628(), target.method_73189(), color, ground, 10));
   }

   private static void addPlayerShieldPulse() {
      class_310 client = class_310.method_1551();
      if (client.field_1724 != null) {
         while (WORLD_PULSES.size() >= 16) {
            WORLD_PULSES.remove(0);
         }

         WORLD_PULSES.add(
            new com.ilyu2.kinetica.SwordPvpClient.WorldPulse(client.field_1724.method_5628(), client.field_1724.method_73189(), 11135487, false, 8)
         );
      }
   }

   private static class_243 slashTangent(com.ilyu2.kinetica.SwordPvpClient.WorldSlash slash, float fraction) {
      double angle = (fraction - 0.5) * Math.toRadians(150.0) + Math.toRadians(slash.angle);
      class_243 right = new class_243(-slash.towardAttacker.field_1350, 0.0, slash.towardAttacker.field_1352);
      return right.method_1021(-Math.sin(angle)).method_1031(0.0, Math.cos(angle) * 0.62, 0.0).method_1029();
   }

   private static class_1799 heldCrossbow(class_1657 player) {
      class_1799 mainHand = player.method_6047();
      return mainHand.method_31574(class_1802.field_8399)
         ? mainHand
         : (player.method_6079().method_31574(class_1802.field_8399) ? player.method_6079() : class_1799.field_8037);
   }

   public static void renderHud(class_332 graphics, int width, int height) {
      if (com.ilyu2.kinetica.SwordPvpState.isEnabled()) {
         float progress = com.ilyu2.kinetica.SwordPvpState.slashProgress();
         if (progress > 0.01F) {
            float opacity = class_3532.method_15363(
               com.ilyu2.kinetica.SwordPvpState.value("slashOpacity") * com.ilyu2.kinetica.CombatState.settingsVisual, 0.0F, 1.0F
            );
            int alpha = class_3532.method_15340((int)(progress * opacity * 225.0F), 0, 225);
            int color = alpha << 24 | com.ilyu2.kinetica.SwordPvpState.slashColor() & 16777215;
            int slashWidth = Math.max(12, (int)(Math.min(width, height) * 0.26F * com.ilyu2.kinetica.SwordPvpState.slashScale() * progress));
            int thickness = Math.max(1, (int)(5.0F * com.ilyu2.kinetica.SwordPvpState.value("swordThickness") * progress));
            int centerX = width / 2;
            int centerY = height / 2;
            if (com.ilyu2.kinetica.SwordPvpState.enabled("slashEnabled") || com.ilyu2.kinetica.SwordPvpState.enabled("showTakenHits")) {
               if (Math.abs(com.ilyu2.kinetica.SwordPvpState.slashAngle()) > 60.0F) {
                  graphics.method_25294(centerX - thickness / 2, centerY - slashWidth / 2, centerX + thickness / 2 + 1, centerY + slashWidth / 2, color);
               } else if (com.ilyu2.kinetica.SwordPvpState.slashAngle() == 0.0F) {
                  graphics.method_25294(centerX - slashWidth / 2, centerY - thickness / 2, centerX + slashWidth / 2, centerY + thickness / 2 + 1, color);
               } else {
                  boolean leftToRight = com.ilyu2.kinetica.SwordPvpState.slashAngle() < 0.0F;
                  int pieces = 8;

                  for (int piece = 0; piece < pieces; piece++) {
                     int pieceWidth = slashWidth / pieces + 1;
                     int x = centerX - slashWidth / 2 + piece * slashWidth / pieces;
                     int y = centerY + (leftToRight ? -1 : 1) * (piece * 2 - pieces) * thickness;
                     graphics.method_25294(x, y, x + pieceWidth, y + thickness, color);
                     if (com.ilyu2.kinetica.SwordPvpState.enabled("glow")) {
                        int glow = alpha / 3 << 24 | com.ilyu2.kinetica.SwordPvpState.slashColor() & 16777215;
                        graphics.method_25294(x, y - thickness, x + pieceWidth, y + thickness * 2, glow);
                     }
                  }
               }

               if (com.ilyu2.kinetica.SwordPvpState.enabled("cutLine")) {
                  graphics.method_25294(width / 2 - 9, height / 2 + 13, width / 2 + 9, height / 2 + 14, alpha / 3 << 24 | 16777215);
               }
            }
         }

         if (com.ilyu2.kinetica.SwordPvpState.enabled("comboEnabled") && com.ilyu2.kinetica.SwordPvpState.comboCount() > 1) {
            graphics.method_25300(
               class_310.method_1551().field_1772, "COMBO " + com.ilyu2.kinetica.SwordPvpState.comboCount(), width / 2, height / 2 + 26, -6493
            );
         }

         float drawProgress = com.ilyu2.kinetica.SwordPvpState.bowDrawProgress();
         if (drawProgress > 0.02F) {
            int barWidth = 56;
            int x = width / 2 - barWidth / 2;
            int y = height / 2 + 19;
            graphics.method_25294(x, y, x + barWidth, y + 3, -2012604640);
            graphics.method_25294(x, y, x + Math.round(barWidth * drawProgress), y + 3, -858000129);
         }

         float shieldFlash = com.ilyu2.kinetica.SwordPvpState.shieldFlash();
         if (shieldFlash > 0.02F) {
            int alpha = class_3532.method_15340((int)(shieldFlash * 44.0F), 0, 60) << 24;
            graphics.method_25294(0, 0, width, 2, alpha | 15267071);
            graphics.method_25294(0, height - 2, width, height, alpha | 15267071);
         }
      }
   }

   private static void updateArrowTrails(class_310 client) {
      boolean bowTrailEnabled = com.ilyu2.kinetica.SwordPvpState.enabled("bowEnabled") && com.ilyu2.kinetica.SwordPvpState.enabled("bowTrail");
      boolean sonicTrailEnabled = com.ilyu2.kinetica.SwordPvpState.enabled("crossbowEnabled") && com.ilyu2.kinetica.SwordPvpState.enabled("sonicEnabled");
      if (!com.ilyu2.kinetica.SwordPvpState.isEnabled() || client.field_1687 == null) {
         ARROW_TRAILS.clear();
         pendingCrossbowShot = null;
      } else if (!bowTrailEnabled && !sonicTrailEnabled && pendingCrossbowShot == null) {
         ARROW_TRAILS.clear();
      } else {
         ARROW_TRAILS.entrySet().removeIf(entry -> client.field_1687.method_8469(entry.getKey()) == null);
         int tracked = 0;

         for (class_1297 entity : client.field_1687.method_18112()) {
            if (entity instanceof class_1665 arrow && arrow.method_24921() == client.field_1724) {
               com.ilyu2.kinetica.SwordPvpClient.ArrowTrail trail = ARROW_TRAILS.get(arrow.method_5628());
               if (trail == null) {
                  com.ilyu2.kinetica.SwordPvpClient.PendingCrossbowShot shot = pendingCrossbowShot;
                  if (shot != null
                     && shot.expiresAt() >= System.currentTimeMillis()
                     && arrow.field_6012 <= 4
                     && arrow.method_73189().method_1025(client.field_1724.method_73189()) <= 64.0) {
                     com.ilyu2.kinetica.SwordPvpState.crossbowFired(shot.multiShot());
                     com.ilyu2.kinetica.SwordPvpState.playSound("Crossbow fire", 0.6F);
                     if (shot.piercing()) {
                        nextArrowSonic = true;
                        sonicArrowCount = shot.multiShot() ? 3 : 1;
                        com.ilyu2.kinetica.SwordPvpState.playSound("Sonic crack", 0.5F, 1.25F);
                     }

                     pendingCrossbowShot = null;
                  }

                  boolean sonic = nextArrowSonic && sonicArrowCount > 0;
                  if (!bowTrailEnabled && !sonic) {
                     continue;
                  }

                  trail = new com.ilyu2.kinetica.SwordPvpClient.ArrowTrail(sonic, arrow.method_73189());
                  ARROW_TRAILS.put(arrow.method_5628(), trail);
                  if (sonic) {
                     addWorldPulse(arrow, false, 11135487);
                  }

                  if (sonicArrowCount > 0) {
                     sonicArrowCount--;
                     if (sonicArrowCount == 0) {
                        nextArrowSonic = false;
                     }
                  }
               }

               if (trail.sonic || bowTrailEnabled) {
                  if (tracked++ >= 4) {
                     break;
                  }

                  class_243 position = arrow.method_73189();
                  trail.distance = trail.distance + position.method_1022(trail.lastPosition);
                  trail.lastPosition = position;
                  if (trail.sonic
                     && com.ilyu2.kinetica.SwordPvpState.canPlaySonicFlyby()
                     && !trail.flybyPlayed
                     && trail.distance >= com.ilyu2.kinetica.SwordPvpState.value("sonicDelay")
                     && position.method_1025(client.field_1724.method_73189())
                        <= com.ilyu2.kinetica.SwordPvpState.value("sonicRange") * com.ilyu2.kinetica.SwordPvpState.value("sonicRange")) {
                     com.ilyu2.kinetica.SwordPvpState.playSound("Sonic flyby", 0.5F, 0.8F);
                     trail.flybyPlayed = true;
                  }

                  if (trail.sonic && !trail.impactPlayed && arrow.method_24828()) {
                     com.ilyu2.kinetica.SwordPvpState.sonicImpact();
                     trail.impactPlayed = true;
                  }

                  if (com.ilyu2.kinetica.CombatState.particleModeEnabled && arrow.field_6012 % 3 == 0) {
                     class_243 velocity = arrow.method_18798();
                     int particles = class_3532.method_15340((com.ilyu2.kinetica.CombatState.particleModeCount + 23) / 24, 1, 13);

                     for (int particle = 0; particle < particles; particle++) {
                        float fraction = (particle + 1.0F) / (particles + 1.0F);
                        com.ilyu2.kinetica.KineticaClient.spawnSwordPvpParticle(
                           position.method_1020(velocity.method_1021(fraction * 0.45F)), velocity.method_1021(0.015)
                        );
                     }
                  }
               }
            }
         }
      }
   }

   public static void renderWorld(WorldRenderContext context) {
      class_310 client = class_310.method_1551();
      renderWorldSlashes(context, client);
      boolean bowTrailEnabled = com.ilyu2.kinetica.SwordPvpState.enabled("bowEnabled") && com.ilyu2.kinetica.SwordPvpState.enabled("bowTrail");
      boolean sonicTrailEnabled = com.ilyu2.kinetica.SwordPvpState.enabled("crossbowEnabled") && com.ilyu2.kinetica.SwordPvpState.enabled("sonicEnabled");
      if (com.ilyu2.kinetica.SwordPvpState.isEnabled()
         && (bowTrailEnabled || sonicTrailEnabled)
         && client.field_1724 != null
         && client.field_1687 != null
         && client.field_1773 != null
         && !ARROW_TRAILS.isEmpty()) {
         class_4587 matrices = context.matrices();
         if (matrices != null && context.consumers() != null) {
            class_243 camera = client.field_1773.method_19418().method_71156();
            class_4665 pose = matrices.method_23760();
            Matrix4f matrix = pose.method_23761();
            class_4588 vertices = context.consumers().method_73477(class_12249.method_76023());
            int rendered = 0;

            for (class_1297 entity : client.field_1687.method_18112()) {
               if (entity instanceof class_1665 arrow && arrow.method_24921() == client.field_1724 && rendered++ < 4) {
                  com.ilyu2.kinetica.SwordPvpClient.ArrowTrail trail = ARROW_TRAILS.get(arrow.method_5628());
                  if (trail != null && (trail.sonic || bowTrailEnabled)) {
                     class_243 end = arrow.method_73189().method_1020(camera);
                     class_243 direction = arrow.method_18798().method_1029();
                     class_243 start = end.method_1020(direction.method_1021(com.ilyu2.kinetica.SwordPvpState.value("bowTrailLength") * 3.0F));
                     int color = trail.sonic ? 11135487 : com.ilyu2.kinetica.SwordPvpState.slashColor();
                     int alpha = trail.sonic ? 185 : 135;
                     com.ilyu2.kinetica.KineticaClient.drawWorldLine(
                        vertices,
                        matrix,
                        pose,
                        (float)start.field_1352,
                        (float)start.field_1351,
                        (float)start.field_1350,
                        (float)end.field_1352,
                        (float)end.field_1351,
                        (float)end.field_1350,
                        color >> 16 & 0xFF,
                        color >> 8 & 0xFF,
                        color & 0xFF,
                        alpha,
                        trail.sonic ? 2.2F : 1.0F
                     );
                  }
               }
            }
         }
      }
   }

   private static void renderWorldSlashes(WorldRenderContext context, class_310 client) {
      if (com.ilyu2.kinetica.SwordPvpState.isEnabled() && client.field_1724 != null && client.field_1687 != null && client.field_1773 != null) {
         class_4587 matrices = context.matrices();
         if (matrices != null && context.consumers() != null) {
            boolean particleMode = com.ilyu2.kinetica.CombatState.particleModeEnabled;
            String particleStyle = com.ilyu2.kinetica.SwordPvpState.particleSlashStyle();
            class_243 camera = client.field_1773.method_19418().method_71156();
            class_4665 pose = matrices.method_23760();
            Matrix4f matrix = pose.method_23761();
            class_4588 vertices = context.consumers().method_73477(class_12249.method_76023());
            renderWorldPulses(client, camera, vertices, matrix, pose);
            if (!WORLD_SLASHES.isEmpty() && (!particleMode || !particleStyle.equals("Replace ribbon"))) {
               for (com.ilyu2.kinetica.SwordPvpClient.WorldSlash slash : WORLD_SLASHES) {
                  class_1297 attached = client.field_1687.method_8469(slash.targetId);
                  class_243 center = com.ilyu2.kinetica.SwordPvpState.enabled("followTarget") && attached instanceof class_1309
                     ? attached.method_73189()
                     : slash.center;
                  double distance = center.method_1022(camera);
                  float radius = com.ilyu2.kinetica.SwordPvpState.value("arcSize")
                     * class_3532.method_15363(com.ilyu2.kinetica.SwordPvpState.slashScale(), 0.55F, 1.8F)
                     * (1.0F + class_3532.method_15363((float)distance / 48.0F, 0.0F, 1.0F) * com.ilyu2.kinetica.SwordPvpState.value("distanceBoost"));
                  float reveal = class_3532.method_15363(slash.age / (slash.durationTicks * 0.55F), 0.0F, 1.0F);
                  float fade = 1.0F - class_3532.method_15363(((float)slash.age / slash.durationTicks - 0.45F) / 0.55F, 0.0F, 1.0F);
                  int segments = Math.max(1, class_3532.method_15386(24.0F * reveal));

                  for (int segment = 0; segment < segments; segment++) {
                     float from = segment / 24.0F;
                     float to = Math.min((segment + 1) / 24.0F, reveal);
                     float taper = class_3532.method_15363(Math.min(from, 1.0F - to) * 8.0F, 0.25F, 1.0F);
                     float tailFade = class_3532.method_15363((reveal - from) * 8.0F, 0.12F, 1.0F);
                     int alpha = class_3532.method_15340(
                        (int)(
                           255.0F
                              * (
                                 com.ilyu2.kinetica.SwordPvpState.value("minimumAlpha")
                                    + (1.0F - com.ilyu2.kinetica.SwordPvpState.value("minimumAlpha")) * fade
                              )
                              * taper
                              * tailFade
                              * com.ilyu2.kinetica.SwordPvpState.value("slashOpacity")
                              * com.ilyu2.kinetica.CombatState.settingsVisual
                        ),
                        0,
                        255
                     );
                     class_243 first = worldSlashPoint(slash, center, from, radius).method_1020(camera);
                     class_243 second = worldSlashPoint(slash, center, to, radius).method_1020(camera);
                     if (!particleMode || particleStyle.equals("Ribbon + particles") || particleStyle.equals("Particles only on core")) {
                        float thickness = class_3532.method_15363(com.ilyu2.kinetica.SwordPvpState.value("coreThickness") / 16.0F, 0.8F, 5.0F);
                        com.ilyu2.kinetica.KineticaClient.drawWorldLine(
                           vertices,
                           matrix,
                           pose,
                           (float)first.field_1352,
                           (float)first.field_1351,
                           (float)first.field_1350,
                           (float)second.field_1352,
                           (float)second.field_1351,
                           (float)second.field_1350,
                           255,
                           255,
                           255,
                           alpha,
                           thickness * taper
                        );
                     }
                  }
               }
            }
         }
      }
   }

   private static void renderWorldPulses(class_310 client, class_243 camera, class_4588 vertices, Matrix4f matrix, class_4665 pose) {
      for (com.ilyu2.kinetica.SwordPvpClient.WorldPulse pulse : WORLD_PULSES) {
         class_1297 attached = pulse.targetId < 0 ? null : client.field_1687.method_8469(pulse.targetId);
         class_243 center = attached != null ? attached.method_73189() : pulse.center;
         float progress = (float)pulse.age / pulse.durationTicks;
         float radius = 0.25F + progress * (pulse.ground ? 1.0F : 0.7F);
         float y = pulse.ground ? 0.08F : 0.9F;
         int alpha = class_3532.method_15340((int)(220.0F * (1.0F - progress) * com.ilyu2.kinetica.CombatState.settingsVisual), 0, 220);

         for (int segment = 0; segment < 24; segment++) {
            double firstAngle = (Math.PI * 2) * segment / 24.0;
            double secondAngle = (Math.PI * 2) * (segment + 1) / 24.0;
            class_243 first = center.method_1031(Math.cos(firstAngle) * radius, y, Math.sin(firstAngle) * radius).method_1020(camera);
            class_243 second = center.method_1031(Math.cos(secondAngle) * radius, y, Math.sin(secondAngle) * radius).method_1020(camera);
            com.ilyu2.kinetica.KineticaClient.drawWorldLine(
               vertices,
               matrix,
               pose,
               (float)first.field_1352,
               (float)first.field_1351,
               (float)first.field_1350,
               (float)second.field_1352,
               (float)second.field_1351,
               (float)second.field_1350,
               pulse.color >> 16 & 0xFF,
               pulse.color >> 8 & 0xFF,
               pulse.color & 0xFF,
               alpha,
               36.0F
            );
         }
      }
   }

   private static class_243 worldSlashPoint(com.ilyu2.kinetica.SwordPvpClient.WorldSlash slash, class_243 center, float fraction, float radius) {
      class_243 right = new class_243(-slash.towardAttacker.field_1350, 0.0, slash.towardAttacker.field_1352);
      double angle = Math.toRadians(slash.angle);
      class_243 direction = right.method_1021(Math.cos(angle)).method_1031(0.0, Math.sin(angle), 0.0);
      return center.method_1019(slash.towardAttacker.method_1021(0.24))
         .method_1031(0.0, 1.0, 0.0)
         .method_1019(direction.method_1021((fraction - 0.5) * radius * 1.6));
   }

   private static void resetTransientState() {
      PENDING_MELEE.clear();
      ARROW_TRAILS.clear();
      WORLD_SLASHES.clear();
      WORLD_PULSES.clear();
      com.ilyu2.kinetica.SwordPvpState.resetTransient();
      drawStartedAt = 0L;
      wasUsingBow = false;
      wasUsingCrossbow = false;
      wasCrossbowCharged = false;
      trackedCrossbow = class_1799.field_8037;
      pendingCrossbowShot = null;
      fullDrawCuePlayed = false;
      sonicArrowCount = 0;
      nextArrowSonic = false;
   }

   @Environment(EnvType.CLIENT)
   private static final class ArrowTrail {
      private final boolean sonic;
      private class_243 lastPosition;
      private double distance;
      private boolean flybyPlayed;
      private boolean impactPlayed;

      private ArrowTrail(boolean sonic, class_243 position) {
         this.sonic = sonic;
         this.lastPosition = position;
      }
   }

   @Environment(EnvType.CLIENT)
   private record PendingCrossbowShot(class_1799 sourceStack, boolean multiShot, boolean piercing, long expiresAt) {
   }

   @Environment(EnvType.CLIENT)
   private record PendingMelee(class_1799 stack, boolean axe, float charge, boolean critical, boolean sprinting, long expiresAt) {
   }

   @Environment(EnvType.CLIENT)
   private static final class WorldPulse {
      private final int targetId;
      private final class_243 center;
      private final int color;
      private final boolean ground;
      private final int durationTicks;
      private int age;

      private WorldPulse(int targetId, class_243 center, int color, boolean ground, int durationTicks) {
         this.targetId = targetId;
         this.center = center;
         this.color = color;
         this.ground = ground;
         this.durationTicks = durationTicks;
      }
   }

   @Environment(EnvType.CLIENT)
   private static final class WorldSlash {
      private final int targetId;
      private final class_243 center;
      private final class_243 towardAttacker;
      private final int color;
      private final float angle;
      private final int durationTicks;
      private int age;
      private int lastParticleIndex;

      private WorldSlash(int targetId, class_243 center, class_243 towardAttacker, int color, float angle, int durationTicks) {
         this.targetId = targetId;
         this.center = center;
         this.towardAttacker = towardAttacker;
         this.color = color;
         this.angle = angle;
         this.durationTicks = durationTicks;
      }
   }
}
