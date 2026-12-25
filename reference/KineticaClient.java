package com.ilyu2.kinetica;

import com.ilyu2.kinetica.mixin.GameRendererAccess;
import com.ilyu2.kinetica.mixin.ParticleAccess;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.Stream;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientEntityEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.fabricmc.fabric.api.event.client.player.ClientPreAttackCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.class_1109;
import net.minecraft.class_12249;
import net.minecraft.class_1269;
import net.minecraft.class_1297;
import net.minecraft.class_1309;
import net.minecraft.class_1511;
import net.minecraft.class_1657;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_1893;
import net.minecraft.class_2390;
import net.minecraft.class_2394;
import net.minecraft.class_2396;
import net.minecraft.class_2398;
import net.minecraft.class_2400;
import net.minecraft.class_243;
import net.minecraft.class_2960;
import net.minecraft.class_304;
import net.minecraft.class_310;
import net.minecraft.class_332;
import net.minecraft.class_3417;
import net.minecraft.class_3419;
import net.minecraft.class_3532;
import net.minecraft.class_3966;
import net.minecraft.class_418;
import net.minecraft.class_4587;
import net.minecraft.class_4588;
import net.minecraft.class_703;
import net.minecraft.class_742;
import net.minecraft.class_7923;
import net.minecraft.class_9779;
import net.minecraft.class_304.class_11900;
import net.minecraft.class_3675.class_307;
import net.minecraft.class_4587.class_4665;
import org.joml.Matrix4f;
import org.joml.Vector3fc;

@Environment(EnvType.CLIENT)
public final class KineticaClient implements ClientModInitializer {
   private static final Map<Integer, Float> HEALTH = new HashMap<>();
   private static final Map<UUID, Boolean> PLAYER_ALIVE = new HashMap<>();
   private static final Map<Integer, com.ilyu2.kinetica.KineticaClient.CrystalSnapshot> CRYSTALS = new HashMap<>();
   private static final List<com.ilyu2.kinetica.KineticaClient.CrystalSnapshot> CRYSTAL_GHOSTS = new ArrayList<>();
   private static final List<com.ilyu2.kinetica.KineticaClient.ExplosionWave> EXPLOSION_WAVES = new CopyOnWriteArrayList<>();
   private static final List<com.ilyu2.kinetica.KineticaClient.AnchorWave> ANCHOR_WAVES = new CopyOnWriteArrayList<>();
   private static final List<com.ilyu2.kinetica.KineticaClient.BurstParticle> BURST_PARTICLES = new ArrayList<>();
   private static final int PARTICLE_BURST_DURATION_TICKS = 10;
   private static final double PARTICLE_BURST_MIN_REACH = 0.7;
   private static final double PLAYER_DEATH_BURST_RADIUS = 4.0;
   private static List<com.ilyu2.kinetica.KineticaClient.CrystalSnapshot> NEAR_CRYSTALS = List.of();
   private static final Map<Integer, com.ilyu2.kinetica.KineticaClient.PendingAttack> PENDING_ATTACKS = new HashMap<>();
   private static final Set<Integer> SEEN_CRYSTALS = new HashSet<>();
   private static final class_2960 COMBAT_EFFECT = class_2960.method_60655("kinetica", "combat");
   private static final class_2960 COMBAT_CLOSE_EFFECT = class_2960.method_60655("kinetica", "combat_close");
   private static final class_2960 COMBAT_FAR_EFFECT = class_2960.method_60655("kinetica", "combat_far");
   private static final class_2960 COMBAT_SOFT_EFFECT = class_2960.method_60655("kinetica", "combat_soft");
   private static final class_2960 COMBAT_FAINT_EFFECT = class_2960.method_60655("kinetica", "combat_faint");
   private static final class_2960 ANCHOR_EFFECT = class_2960.method_60655("kinetica", "anchor");
   private static final class_2960 ANCHOR_SOFT_EFFECT = class_2960.method_60655("kinetica", "anchor_soft");
   private static final class_2960 ANCHOR_FAINT_EFFECT = class_2960.method_60655("kinetica", "anchor_faint");
   private static final class_2960 PEARL_EFFECT = class_2960.method_60655("kinetica", "pearl");
   private static final class_2960 PEARL_SOFT_EFFECT = class_2960.method_60655("kinetica", "pearl_soft");
   private static final class_2960 PEARL_FAINT_EFFECT = class_2960.method_60655("kinetica", "pearl_faint");
   private static final class_2960 HEALTH_EFFECT = class_2960.method_60655("kinetica", "health");
   private static final class_2960 HEALTH_LOW_EFFECT = class_2960.method_60655("kinetica", "health_low");
   private static final class_2960 HEALTH_CRITICAL_EFFECT = class_2960.method_60655("kinetica", "health_critical");
   private static final class_2960 TOTEM_EFFECT = class_2960.method_60655("kinetica", "totem");
   private static class_304 panicKey;
   private static class_304 settingsKey;
   private static class_304 swordModeKey;
   private static float previousHealth = -1.0F;
   private static long lastHeartbeat;
   private static long lastDamagePulseAt;
   private static boolean deathEffectActive;
   private static int deathEchoStage;
   private static class_243 previousPlayerVelocity = class_243.field_1353;
   private static long lastLungeEffectAt;
   private static int particleTick;
   private static long spearChargeStartedAt;
   private static boolean spearWasCharging;
   private static long lastLungeUseAt;

   public void onInitializeClient() {
      com.ilyu2.kinetica.KineticaSounds.register();
      com.ilyu2.kinetica.CombatState.load();
      class_11900 category = class_11900.method_74698(class_2960.method_60655("kinetica", "main"));
      panicKey = KeyBindingHelper.registerKeyBinding(new class_304("key.kinetica.panic", class_307.field_1668, 80, category));
      settingsKey = KeyBindingHelper.registerKeyBinding(new class_304("key.kinetica.settings", class_307.field_1668, 79, category));
      swordModeKey = KeyBindingHelper.registerKeyBinding(new class_304("key.kinetica.sword_mode", class_307.field_1668, 75, category));
      HudElementRegistry.addFirst(class_2960.method_60655("kinetica", "combat_overlay"), com.ilyu2.kinetica.KineticaClient::renderHud);
      WorldRenderEvents.BEFORE_DEBUG_RENDER.register(com.ilyu2.kinetica.KineticaClient::renderCrystalWorld);
      WorldRenderEvents.BEFORE_DEBUG_RENDER.register(com.ilyu2.kinetica.SwordPvpClient::renderWorld);
      WorldRenderEvents.BEFORE_DEBUG_RENDER.register(com.ilyu2.kinetica.PlaytesterCrystalCosmetic::render);
      WorldRenderEvents.BEFORE_DEBUG_RENDER.register(com.ilyu2.kinetica.PlaytesterDragonCosmetic::render);
      ClientEntityEvents.ENTITY_LOAD.register(com.ilyu2.kinetica.PlaytesterCrystalCosmetic::onEntityLoad);
      ClientEntityEvents.ENTITY_UNLOAD.register(com.ilyu2.kinetica.PlaytesterCrystalCosmetic::onEntityUnload);
      ClientPreAttackCallback.EVENT.register(com.ilyu2.kinetica.PlaytesterCrystalCosmetic::onClientPreAttack);
      ClientPreAttackCallback.EVENT.register(com.ilyu2.kinetica.KineticaClient::onClientPreAttack);
      AttackEntityCallback.EVENT.register((AttackEntityCallback)(player, world, hand, entity, hitResult) -> {
         if (player == class_310.method_1551().field_1724) {
            com.ilyu2.kinetica.SwordPvpClient.recordAttack(player, entity);
            PENDING_ATTACKS.put(entity.method_5628(), pendingAttack(player, entity));
         }

         return class_1269.field_5811;
      });
      ClientTickEvents.END_CLIENT_TICK.register(com.ilyu2.kinetica.KineticaClient::tick);
      com.ilyu2.kinetica.PlaytesterCrystalCosmetic.initialize();
      com.ilyu2.kinetica.PlaytesterDragonCosmetic.initialize();
   }

   public static boolean matchesCrystalBlast(class_243 center) {
      for (com.ilyu2.kinetica.KineticaClient.CrystalSnapshot crystal : CRYSTALS.values()) {
         if (crystal.position.method_1025(center) <= 36.0) {
            return true;
         }
      }

      for (com.ilyu2.kinetica.KineticaClient.CrystalSnapshot crystalx : CRYSTAL_GHOSTS) {
         if (crystalx.position.method_1025(center) <= 36.0) {
            return true;
         }
      }

      return false;
   }

   public static void beginDeathCinematic() {
      com.ilyu2.kinetica.CombatState.beginDeath();
      deathEffectActive = true;
      deathEchoStage = 0;
   }

   public static void crystalExplosion(class_243 center, float blastRadius) {
      float maximumRadius = class_3532.method_15363(3.5F + blastRadius * 2.4F, 4.0F, 12.0F);
      EXPLOSION_WAVES.add(new com.ilyu2.kinetica.KineticaClient.ExplosionWave(center, System.nanoTime() + 500000000L, maximumRadius));

      while (EXPLOSION_WAVES.size() > 8) {
         EXPLOSION_WAVES.remove(0);
      }
   }

   public static void crystalPetExplosion(class_243 center, boolean combat) {
      float maximumRadius = combat ? 2.8F : 2.0F;
      EXPLOSION_WAVES.add(new com.ilyu2.kinetica.KineticaClient.ExplosionWave(center, System.nanoTime() + 500000000L, maximumRadius));

      while (EXPLOSION_WAVES.size() > 8) {
         EXPLOSION_WAVES.remove(0);
      }
   }

   public static void anchorExplosion(class_243 center, float blastRadius) {
      float maximumRadius = class_3532.method_15363((8.0F + blastRadius * 4.0F) * com.ilyu2.kinetica.CombatState.settingsAnchorWaveSize, 2.0F, 36.0F);
      ANCHOR_WAVES.add(new com.ilyu2.kinetica.KineticaClient.AnchorWave(center, System.nanoTime() + 500000000L, maximumRadius));

      while (ANCHOR_WAVES.size() > 6) {
         ANCHOR_WAVES.remove(0);
      }
   }

   public static float deathBlackout() {
      return com.ilyu2.kinetica.CombatState.deathBlackout();
   }

   public static void playerDamageEvent() {
      applyPlayerDamagePulse(2.0F, 0.0F);
   }

   private static void applyPlayerDamagePulse(float amount, float direction) {
      long now = System.nanoTime();
      if (now - lastDamagePulseAt >= 150000000L) {
         lastDamagePulseAt = now;
         com.ilyu2.kinetica.CombatState.hitTaken(amount, direction);
         com.ilyu2.kinetica.SwordPvpClient.incomingDamage(amount, direction);
      }
   }

   private static void tick(class_310 client) {
      com.ilyu2.kinetica.CombatState.tick();
      com.ilyu2.kinetica.SwordPvpClient.tick(client);
      com.ilyu2.kinetica.PlaytesterCrystalCosmetic.tick(client);
      com.ilyu2.kinetica.PlaytesterDragonCosmetic.tick(client);
      long nowNanos = System.nanoTime();
      EXPLOSION_WAVES.removeIf(wave -> wave.expiresAt <= nowNanos);
      ANCHOR_WAVES.removeIf(wave -> wave.expiresAt <= nowNanos);
      if (client.field_1687 == null) {
         PLAYER_ALIVE.clear();
      } else {
         tickPlayerDeathEffects(client);
      }

      if (client.field_1724 != null && client.field_1687 != null) {
         if (!com.ilyu2.kinetica.CombatState.setupComplete && client.field_1755 == null) {
            client.method_1507(new com.ilyu2.kinetica.SetupScreen(null));
         }

         class_1799 heldMace = client.field_1724.method_6047().method_31574(class_1802.field_49814)
            ? client.field_1724.method_6047()
            : (client.field_1724.method_6079().method_31574(class_1802.field_49814) ? client.field_1724.method_6079() : class_1799.field_8037);
         class_1799 heldSpear = isSpear(client.field_1724.method_6047())
            ? client.field_1724.method_6047()
            : (isSpear(client.field_1724.method_6079()) ? client.field_1724.method_6079() : class_1799.field_8037);
         com.ilyu2.kinetica.CombatState.maceWeaponActive = !heldMace.method_7960()
            || !heldSpear.method_7960() && com.ilyu2.kinetica.CombatState.settingsMaceSpearEffects;
         com.ilyu2.kinetica.CombatState.setActiveMaceProfile(com.ilyu2.kinetica.CombatState.profileForStack(heldMace));
         detectSpearCharge(client);
         detectLungeLaunch(client);
         renderParticleWaves(client);

         while (panicKey.method_1436()) {
            com.ilyu2.kinetica.CombatState.panic = !com.ilyu2.kinetica.CombatState.panic;
         }

         while (settingsKey.method_1436()) {
            client.method_1507(new com.ilyu2.kinetica.EffectsScreen(client.field_1755));
         }

         while (swordModeKey.method_1436()) {
            com.ilyu2.kinetica.SwordPvpState.setEnabled("enabled", !com.ilyu2.kinetica.SwordPvpState.enabled("enabled"));
            com.ilyu2.kinetica.CombatState.save();
         }

         float health = client.field_1724.method_6032();
         if (health <= 0.0F && !deathEffectActive) {
            beginDeathCinematic();
         } else if (health > 0.0F) {
            deathEffectActive = false;
         }

         playDeathEcho(client);
         if (previousHealth >= 0.0F && health < previousHealth) {
            float amount = previousHealth - health;
            applyPlayerDamagePulse(amount, inferDamageSide(client));
         }

         previousHealth = health;
         long now = System.currentTimeMillis();
         float hpRatio = health / Math.max(1.0F, client.field_1724.method_6063());
         if (hpRatio < 0.3F
            && now - lastHeartbeat > 1050L
            && !com.ilyu2.kinetica.CombatState.panic
            && com.ilyu2.kinetica.CombatState.settingsAudio > 0.0F
            && com.ilyu2.kinetica.CombatState.settingsHeartbeat > 0.0F) {
            client.field_1687
               .method_8486(
                  client.field_1724.method_23317(),
                  client.field_1724.method_23318(),
                  client.field_1724.method_23321(),
                  class_3417.field_38068,
                  class_3419.field_15248,
                  (0.12F + (0.3F - hpRatio) * 0.5F) * com.ilyu2.kinetica.CombatState.settingsAudio * com.ilyu2.kinetica.CombatState.settingsHeartbeat,
                  0.82F + client.field_1724.method_59922().method_43057() * 0.18F,
                  false
               );
            lastHeartbeat = now;
         }

         detectEntityHits(client);
         detectCrystals(client);
         updatePostEffect(client);
      } else {
         BURST_PARTICLES.clear();
         com.ilyu2.kinetica.CombatState.maceWeaponActive = false;
         com.ilyu2.kinetica.CombatState.setActiveMaceProfile(com.ilyu2.kinetica.CombatState.MaceProfile.UNENCHANTED);
         previousPlayerVelocity = class_243.field_1353;
         lastLungeUseAt = 0L;
         lastLungeEffectAt = 0L;
         spearChargeStartedAt = 0L;
         spearWasCharging = false;
         com.ilyu2.kinetica.CombatState.updateSpearCharge(0.0F);
         playDeathEcho(client);
         HEALTH.clear();
         CRYSTALS.clear();
         CRYSTAL_GHOSTS.clear();
         NEAR_CRYSTALS = List.of();
         SEEN_CRYSTALS.clear();
         PENDING_ATTACKS.clear();
         previousHealth = -1.0F;
         updatePostEffect(client);
      }
   }

   private static void detectSpearCharge(class_310 client) {
      boolean usingSpear = client.field_1724.method_6115() && isSpear(client.field_1724.method_6030());
      long now = System.currentTimeMillis();
      if (usingSpear) {
         if (!spearWasCharging) {
            spearChargeStartedAt = now;
         }

         float progress = class_3532.method_15363((float)(now - spearChargeStartedAt) / 850.0F, 0.0F, 1.0F);
         com.ilyu2.kinetica.CombatState.updateSpearCharge(progress);
         if (client.field_1765 instanceof class_3966 hit) {
            boolean aerial = !client.field_1724.method_24828() && client.field_1724.method_18798().method_37267() > 0.15;
            PENDING_ATTACKS.put(
               hit.method_17782().method_5628(),
               new com.ilyu2.kinetica.KineticaClient.PendingAttack(
                  now + 250L, com.ilyu2.kinetica.KineticaClient.WeaponType.SPEAR, aerial, false, com.ilyu2.kinetica.CombatState.MaceProfile.UNENCHANTED, false
               )
            );
         }
      } else {
         if (spearWasCharging && now - spearChargeStartedAt >= 100L && client.field_1765 instanceof class_3966 hit) {
            boolean aerial = !client.field_1724.method_24828() && client.field_1724.method_18798().method_37267() > 0.15;
            PENDING_ATTACKS.put(
               hit.method_17782().method_5628(),
               new com.ilyu2.kinetica.KineticaClient.PendingAttack(
                  now + 1200L, com.ilyu2.kinetica.KineticaClient.WeaponType.SPEAR, aerial, false, com.ilyu2.kinetica.CombatState.MaceProfile.UNENCHANTED, false
               )
            );
         }

         spearChargeStartedAt = 0L;
         com.ilyu2.kinetica.CombatState.updateSpearCharge(0.0F);
      }

      spearWasCharging = usingSpear;
   }

   private static void detectLungeLaunch(class_310 client) {
      class_243 velocity = client.field_1724.method_18798();
      double forwardSpeed = velocity.method_1026(client.field_1724.method_5720());
      class_1799 usedStack = client.field_1724.method_6030();
      boolean usingLungeSpear = client.field_1724.method_6115()
         && isSpear(usedStack)
         && com.ilyu2.kinetica.CombatState.hasEnchantment(usedStack, class_1893.field_63420);
      long now = System.currentTimeMillis();
      double previousForwardSpeed = previousPlayerVelocity.method_1026(client.field_1724.method_5720());
      if (com.ilyu2.kinetica.CombatState.settingsLungeEffectEnabled
         && now - lastLungeEffectAt >= 850L
         && (usingLungeSpear || now - lastLungeUseAt < 900L)
         && forwardSpeed - previousForwardSpeed > 0.24) {
         com.ilyu2.kinetica.CombatState.triggerLungeEffect();
         client.field_1687
            .method_8486(
               client.field_1724.method_23317(),
               client.field_1724.method_23318(),
               client.field_1724.method_23321(),
               class_3417.field_47195,
               class_3419.field_15248,
               0.35F * com.ilyu2.kinetica.CombatState.settingsAudio,
               1.15F,
               false
            );
         lastLungeEffectAt = now;
      }

      if (usingLungeSpear) {
         lastLungeUseAt = now;
      }

      previousPlayerVelocity = velocity;
   }

   private static void tickPlayerDeathEffects(class_310 client) {
      Set<UUID> loadedPlayers = new HashSet<>();

      for (class_742 player : client.field_1687.method_18456()) {
         UUID playerId = player.method_5667();
         loadedPlayers.add(playerId);
         boolean alive = !player.method_29504() && player.method_6032() > 0.0F;
         Boolean wasAlive = PLAYER_ALIVE.put(playerId, alive);
         if (com.ilyu2.kinetica.CombatState.particleModeExplodePlayers && Boolean.TRUE.equals(wasAlive) && !alive) {
            class_243 center = player.method_73189().method_1031(0.0, player.method_17682() * 0.5, 0.0);
            spawnBurst(client, center, 4.0, selectedParticleOptions(), false);
         }
      }

      PLAYER_ALIVE.keySet().retainAll(loadedPlayers);
   }

   private static void renderParticleWaves(class_310 client) {
      if (client.field_1687 == null) {
         BURST_PARTICLES.clear();
      } else {
         tickBurstParticles();
         if (com.ilyu2.kinetica.CombatState.particleModeEnabled) {
            class_2394 selected = selectedParticleOptions();
            long now = System.nanoTime();
            if (com.ilyu2.kinetica.CombatState.particleModeBurst) {
               int emittedCrystalWaves = 0;
               if (com.ilyu2.kinetica.CombatState.settingsShockwave > 0.0F || com.ilyu2.kinetica.CombatState.settingsShockwaveGlow > 0.0F) {
                  for (com.ilyu2.kinetica.KineticaClient.ExplosionWave wave : EXPLOSION_WAVES) {
                     if (emittedCrystalWaves++ >= 4) {
                        break;
                     }

                     if (!wave.burstEmitted) {
                        spawnCrystalBurst(client, wave, selected);
                        wave.burstEmitted = true;
                     }
                  }
               }

               int emittedAnchorWaves = 0;
               if (com.ilyu2.kinetica.CombatState.settingsAnchorShockwave > 0.0F || com.ilyu2.kinetica.CombatState.settingsShockwaveGlow > 0.0F) {
                  for (com.ilyu2.kinetica.KineticaClient.AnchorWave wave : ANCHOR_WAVES) {
                     if (emittedAnchorWaves++ >= 4) {
                        break;
                     }

                     if (!wave.burstEmitted) {
                        spawnAnchorBurst(client, wave, selected);
                        wave.burstEmitted = true;
                     }
                  }
               }
            } else if (++particleTick % 2 == 0) {
               int emittedCrystalWavesx = 0;
               if (com.ilyu2.kinetica.CombatState.settingsShockwave > 0.0F || com.ilyu2.kinetica.CombatState.settingsShockwaveGlow > 0.0F) {
                  for (com.ilyu2.kinetica.KineticaClient.ExplosionWave wave : EXPLOSION_WAVES) {
                     if (emittedCrystalWavesx >= 4) {
                        break;
                     }

                     emittedCrystalWavesx++;
                     float progress = class_3532.method_15363(1.0F - (float)(wave.expiresAt - now) / 5.0E8F, 0.0F, 1.0F);
                     float radius = 0.28F + progress * wave.maximumRadius;
                     spawnParticleSphere(client, wave.center, radius, selected);
                  }
               }

               int emittedAnchorWaves = 0;
               if (com.ilyu2.kinetica.CombatState.settingsAnchorShockwave > 0.0F || com.ilyu2.kinetica.CombatState.settingsShockwaveGlow > 0.0F) {
                  for (com.ilyu2.kinetica.KineticaClient.AnchorWave wave : ANCHOR_WAVES) {
                     if (emittedAnchorWaves >= 4) {
                        break;
                     }

                     emittedAnchorWaves++;
                     float progress = class_3532.method_15363(1.0F - (float)(wave.expiresAt - now) / 5.0E8F, 0.0F, 1.0F);
                     float radius = 0.35F + progress * wave.maximumRadius;
                     spawnParticleRing(client, wave.center, radius, selected);
                  }
               }
            }
         }
      }
   }

   private static void spawnParticleRing(class_310 client, class_243 center, float radius, class_2394 selected) {
      int count = class_3532.method_15340(com.ilyu2.kinetica.CombatState.particleModeCount, 8, 300);

      for (int point = 0; point < count; point++) {
         double angle = (Math.PI * 2) * point / count;
         double x = center.field_1352 + Math.cos(angle) * radius;
         double y = center.field_1351 + 0.12;
         double z = center.field_1350 + Math.sin(angle) * radius;
         spawnWaveParticle(client, selected, x, y, z, 0.0, 0.015, 0.0);
      }
   }

   private static void spawnParticleSphere(class_310 client, class_243 center, float radius, class_2394 selected) {
      int count = class_3532.method_15340(com.ilyu2.kinetica.CombatState.particleModeCount, 8, 300);
      double goldenAngle = Math.PI * (3.0 - Math.sqrt(5.0));

      for (int point = 0; point < count; point++) {
         double vertical = 1.0 - 2.0 * (point + 0.5) / count;
         double horizontalRadius = Math.sqrt(1.0 - vertical * vertical);
         double angle = goldenAngle * point;
         double directionX = Math.cos(angle) * horizontalRadius;
         double directionZ = Math.sin(angle) * horizontalRadius;
         double x = center.field_1352 + directionX * radius;
         double y = center.field_1351 + vertical * radius;
         double z = center.field_1350 + directionZ * radius;
         spawnWaveParticle(client, selected, x, y, z, directionX * 0.018, vertical * 0.018, directionZ * 0.018);
      }
   }

   private static void spawnCrystalBurst(class_310 client, com.ilyu2.kinetica.KineticaClient.ExplosionWave wave, class_2394 selected) {
      spawnBurst(client, wave.center, wave.maximumRadius, selected, false);
   }

   private static void spawnAnchorBurst(class_310 client, com.ilyu2.kinetica.KineticaClient.AnchorWave wave, class_2394 selected) {
      spawnBurst(client, wave.center, wave.maximumRadius, selected, true);
   }

   private static void spawnBurst(class_310 client, class_243 center, double maxRadius, class_2394 selected, boolean horizontal) {
      int count = class_3532.method_15340(com.ilyu2.kinetica.CombatState.particleModeCount, 8, 300);
      double goldenAngle = Math.PI * (3.0 - Math.sqrt(5.0));

      for (int index = 0; index < count; index++) {
         double angle = horizontal ? (Math.PI * 2) * index / count : goldenAngle * index;
         double y = horizontal ? 0.0 : 1.0 - 2.0 * (index + 0.5) / count;
         double horizontalRadius = horizontal ? 1.0 : Math.sqrt(1.0 - y * y);
         class_243 direction = new class_243(Math.cos(angle) * horizontalRadius, y, Math.sin(angle) * horizontalRadius);
         double reachVariation = 0.7 + 0.30000000000000004 * fractionalPart(index * 0.6180339887498949);
         double reach = maxRadius * reachVariation;
         createBurstParticle(client, selected, center, direction, reach);
         if (com.ilyu2.kinetica.CombatState.particleModeGlow) {
            createBurstParticle(client, class_2398.field_28479, center, direction, reach);
         }
      }
   }

   private static double fractionalPart(double value) {
      return value - Math.floor(value);
   }

   private static void createBurstParticle(class_310 client, class_2394 options, class_243 center, class_243 direction, double reach) {
      class_703 particle = client.field_1713.method_3056(options, center.field_1352, center.field_1351, center.field_1350, 0.0, 0.0, 0.0);
      if (particle != null) {
         ((ParticleAccess)particle).kinetica$setHasPhysics(false);
         particle.method_3077(Math.max(particle.method_3082(), 11));
         BURST_PARTICLES.add(new com.ilyu2.kinetica.KineticaClient.BurstParticle(particle, center, direction, reach, 10));
      }
   }

   private static void tickBurstParticles() {
      for (int index = BURST_PARTICLES.size() - 1; index >= 0; index--) {
         com.ilyu2.kinetica.KineticaClient.BurstParticle burst = BURST_PARTICLES.get(index);
         class_703 particle = burst.particle;
         if (!particle.method_3086()) {
            BURST_PARTICLES.remove(index);
         } else {
            burst.age++;
            double currentProgress = class_3532.method_15350((double)burst.age / burst.durationTicks, 0.0, 1.0);
            double previousProgress = class_3532.method_15350((burst.age - 1.0) / burst.durationTicks, 0.0, 1.0);
            double currentDistance = burst.reach * easeOutCubic(currentProgress);
            double previousDistance = burst.reach * easeOutCubic(previousProgress);
            class_243 currentPosition = burst.center.method_1019(burst.direction.method_1021(currentDistance));
            class_243 previousPosition = burst.center.method_1019(burst.direction.method_1021(previousDistance));
            class_243 step = currentPosition.method_1020(previousPosition);
            particle.method_34753(step.field_1352, step.field_1351, step.field_1350);
            particle.method_3063(currentPosition.field_1352, currentPosition.field_1351, currentPosition.field_1350);
            if (burst.age >= burst.durationTicks) {
               particle.method_34753(0.0, 0.0, 0.0);
               BURST_PARTICLES.remove(index);
            }
         }
      }
   }

   private static double easeOutCubic(double progress) {
      double inverse = 1.0 - progress;
      return 1.0 - inverse * inverse * inverse;
   }

   private static void spawnWaveParticle(
      class_310 client, class_2394 selected, double x, double y, double z, double velocityX, double velocityY, double velocityZ
   ) {
      client.field_1687.method_8406(selected, x, y, z, velocityX, velocityY, velocityZ);
      if (com.ilyu2.kinetica.CombatState.particleModeGlow) {
         client.field_1687.method_8406(class_2398.field_28479, x, y, z, velocityX, velocityY, velocityZ);
      }
   }

   public static void spawnSwordPvpParticle(class_243 position, class_243 velocity) {
      class_310 client = class_310.method_1551();
      if (com.ilyu2.kinetica.CombatState.particleModeEnabled && client.field_1687 != null) {
         class_2394 selected = selectedParticleOptions();
         client.field_1687
            .method_8406(selected, position.field_1352, position.field_1351, position.field_1350, velocity.field_1352, velocity.field_1351, velocity.field_1350);
         if (com.ilyu2.kinetica.CombatState.particleModeGlow) {
            client.field_1687
               .method_8406(
                  class_2398.field_28479,
                  position.field_1352,
                  position.field_1351,
                  position.field_1350,
                  velocity.field_1352,
                  velocity.field_1351,
                  velocity.field_1350
               );
         }
      }
   }

   private static class_2394 selectedParticleOptions() {
      class_2960 id = class_2960.method_12829(com.ilyu2.kinetica.CombatState.particleModeId);
      if (id == null) {
         return class_2398.field_11204;
      } else if (id.method_12836().equals("minecraft") && id.method_12832().equals("dust")) {
         return new class_2390(parseParticleColor(), 0.85F);
      } else {
         class_2396<?> type = class_7923.field_41180.method_10223(id).map(holder -> (class_2396<?>)holder.comp_349()).orElse(null);
         return type instanceof class_2400 simple ? simple : class_2398.field_11204;
      }
   }

   private static int parseParticleColor() {
      try {
         return Integer.parseInt(com.ilyu2.kinetica.CombatState.particleModeColor.replace("#", ""), 16);
      } catch (NumberFormatException var1) {
         return 10214901;
      }
   }

   public static List<String> particleChoices() {
      return Stream.concat(
            class_7923.field_41180.method_10220().filter(type -> type instanceof class_2400).map(type -> class_7923.field_41180.method_10221(type).toString()),
            Stream.of("minecraft:dust")
         )
         .distinct()
         .sorted()
         .toList();
   }

   private static float inferDamageSide(class_310 client) {
      if (client.field_1724.method_6065() == null) {
         return 0.0F;
      } else {
         class_243 direction = client.field_1724.method_73189().method_1020(client.field_1724.method_6065().method_73189());
         float side = (float)(
            direction.field_1352 * client.field_1724.method_5720().field_1350 - direction.field_1350 * client.field_1724.method_5720().field_1352
         );
         return class_3532.method_15363(side, -1.0F, 1.0F);
      }
   }

   private static com.ilyu2.kinetica.KineticaClient.PendingAttack pendingAttack(class_1297 attacker, class_1297 target) {
      if (attacker instanceof class_1657 player) {
         class_1799 heldStack = player.method_6047().method_31574(class_1802.field_8162) ? player.method_6079() : player.method_6047();
         class_1799 maceStack = player.method_6047().method_31574(class_1802.field_49814)
            ? player.method_6047()
            : (player.method_6079().method_31574(class_1802.field_49814) ? player.method_6079() : class_1799.field_8037);
         if (!maceStack.method_7960()) {
            com.ilyu2.kinetica.CombatState.setActiveMaceProfile(com.ilyu2.kinetica.CombatState.profileForStack(maceStack));
            com.ilyu2.kinetica.CombatState.maceWeaponActive = true;
         }

         com.ilyu2.kinetica.KineticaClient.WeaponType weaponType = null;
         if (player.method_6047().method_31574(class_1802.field_49814) || player.method_6079().method_31574(class_1802.field_49814)) {
            weaponType = com.ilyu2.kinetica.KineticaClient.WeaponType.MACE;
         } else if (isSpear(heldStack) || player.method_6047().method_31574(class_1802.field_8547) || player.method_6079().method_31574(class_1802.field_8547)) {
            weaponType = com.ilyu2.kinetica.KineticaClient.WeaponType.SPEAR;
         }

         boolean aerial = !player.method_24828() && player.method_18798().method_37267() > 0.15;
         boolean strong = !maceStack.method_7960();
         com.ilyu2.kinetica.CombatState.MaceProfile profile = weaponType == com.ilyu2.kinetica.KineticaClient.WeaponType.MACE
            ? com.ilyu2.kinetica.CombatState.profileForStack(maceStack)
            : com.ilyu2.kinetica.CombatState.MaceProfile.UNENCHANTED;
         boolean windBurst = weaponType == com.ilyu2.kinetica.KineticaClient.WeaponType.MACE
            && com.ilyu2.kinetica.CombatState.settingsMaceWindBurstEnabled
            && com.ilyu2.kinetica.CombatState.hasEnchantment(maceStack, class_1893.field_50159);
         return new com.ilyu2.kinetica.KineticaClient.PendingAttack(
            System.currentTimeMillis() + 1200L, weaponType, aerial, strong && aerial, profile, windBurst
         );
      } else {
         return new com.ilyu2.kinetica.KineticaClient.PendingAttack(
            System.currentTimeMillis() + 1200L, null, false, false, com.ilyu2.kinetica.CombatState.MaceProfile.UNENCHANTED, false
         );
      }
   }

   private static boolean isSpear(class_1799 stack) {
      return stack.method_31574(class_1802.field_63384)
         || stack.method_31574(class_1802.field_63385)
         || stack.method_31574(class_1802.field_63386)
         || stack.method_31574(class_1802.field_63387)
         || stack.method_31574(class_1802.field_63388)
         || stack.method_31574(class_1802.field_63389)
         || stack.method_31574(class_1802.field_63390);
   }

   private static boolean onClientPreAttack(class_310 client, class_1657 player, int clickCount) {
      if (player == client.field_1724 && client.field_1765 instanceof class_3966 hit) {
         com.ilyu2.kinetica.SwordPvpClient.recordAttack(player, hit.method_17782());
         PENDING_ATTACKS.put(hit.method_17782().method_5628(), pendingAttack(player, hit.method_17782()));
      }

      return false;
   }

   private static void detectEntityHits(class_310 client) {
      HashSet<Integer> active = new HashSet<>();

      for (class_1297 entity : client.field_1687.method_18112()) {
         if (entity instanceof class_1309 living && entity != client.field_1724) {
            int id = entity.method_5628();
            active.add(id);
            float current = living.method_6032();
            Float previous = HEALTH.put(id, current);
            com.ilyu2.kinetica.KineticaClient.PendingAttack pending = PENDING_ATTACKS.get(id);
            if (previous != null && current < previous && pending != null && pending.expiresAt >= System.currentTimeMillis()) {
               com.ilyu2.kinetica.SwordPvpClient.confirmHit(living, previous - current, inferAttackDirection(client, living));
               if (pending.weaponType() == null) {
                  com.ilyu2.kinetica.CombatState.hitDealt(previous - current);
               } else {
                  float damage = previous - current;
                  float direction = inferAttackDirection(client, living);
                  boolean strongImpact = pending.strong() && damage >= 8.0F;
                  if (pending.weaponType() == com.ilyu2.kinetica.KineticaClient.WeaponType.SPEAR) {
                     com.ilyu2.kinetica.CombatState.triggerSpearImpact(damage, direction, pending.aerial());
                  } else {
                     com.ilyu2.kinetica.CombatState.triggerMaceImpact(damage, direction, pending.aerial(), false, strongImpact, pending.profile());
                     if (pending.windBurst()) {
                        com.ilyu2.kinetica.CombatState.triggerWindBurstImpact(damage, pending.aerial());
                     }
                  }

                  playMaceImpactSound(
                     client, pending.profile(), pending.weaponType() == com.ilyu2.kinetica.KineticaClient.WeaponType.SPEAR, pending.windBurst()
                  );
               }

               PENDING_ATTACKS.remove(id);
            }

            if (living.method_29504()) {
               PENDING_ATTACKS.remove(id);
            }
         }
      }

      HEALTH.keySet().retainAll(active);
      PENDING_ATTACKS.entrySet().removeIf(entry -> entry.getValue().expiresAt < System.currentTimeMillis());
   }

   private static float inferAttackDirection(class_310 client, class_1309 target) {
      if (client.field_1724 == null) {
         return 0.0F;
      } else {
         class_243 delta = target.method_73189().method_1020(client.field_1724.method_73189());
         float side = (float)(delta.field_1352 * client.field_1724.method_5720().field_1350 - delta.field_1350 * client.field_1724.method_5720().field_1352);
         return class_3532.method_15363(side, -1.0F, 1.0F);
      }
   }

   private static void playMaceImpactSound(class_310 client, com.ilyu2.kinetica.CombatState.MaceProfile profile, boolean spear, boolean windBurst) {
      if (client.field_1724 != null
         && client.field_1687 != null
         && com.ilyu2.kinetica.CombatState.maceModeEnabled
         && !(com.ilyu2.kinetica.CombatState.settingsAudio <= 0.0F)
         && (!spear || com.ilyu2.kinetica.CombatState.settingsMaceSpearEffects)) {
         float volume = class_3532.method_15363(0.34F * com.ilyu2.kinetica.CombatState.settingsAudio * com.ilyu2.kinetica.CombatState.maceAudio, 0.0F, 0.85F);
         if (!(volume <= 0.01F)) {
            double x = client.field_1724.method_23317();
            double y = client.field_1724.method_23318();
            double z = client.field_1724.method_23321();
            if (spear || profile == com.ilyu2.kinetica.CombatState.MaceProfile.BREACH) {
               client.field_1687.method_8486(x, y, z, class_3417.field_15213, class_3419.field_15248, volume * 0.72F, 1.25F, false);
               client.field_1687.method_8486(x, y, z, class_3417.field_14840, class_3419.field_15248, volume * 0.45F, 1.12F, false);
            } else if (profile == com.ilyu2.kinetica.CombatState.MaceProfile.DENSITY) {
               client.field_1687.method_8486(x, y, z, class_3417.field_14833, class_3419.field_15248, volume * 0.65F, 0.72F, false);
               client.field_1687.method_8486(x, y, z, class_3417.field_14649, class_3419.field_15248, volume * 0.42F, 0.8F, false);
            } else {
               client.field_1687.method_8486(x, y, z, class_3417.field_14833, class_3419.field_15248, volume * 0.48F, 0.95F, false);
               client.field_1687.method_8486(x, y, z, class_3417.field_14840, class_3419.field_15248, volume * 0.62F, 0.92F, false);
            }

            if (windBurst) {
               client.field_1687.method_8486(x, y, z, class_3417.field_47723, class_3419.field_15248, volume * 0.5F, 0.9F, false);
            }
         }
      }
   }

   private static void playDeathEcho(class_310 client) {
      if (deathEffectActive
         && !(com.ilyu2.kinetica.CombatState.deathElapsedSeconds() < 0.0F)
         && !(com.ilyu2.kinetica.CombatState.deathElapsedSeconds() >= 1.2F)
         && !(com.ilyu2.kinetica.CombatState.settingsAudio <= 0.0F)) {
         float elapsed = com.ilyu2.kinetica.CombatState.deathElapsedSeconds();

         for (int[] delays = new int[]{90, 220, 410, 650}; deathEchoStage < delays.length && elapsed * 1000.0F >= delays[deathEchoStage]; deathEchoStage++) {
            float volume = 0.13F / (deathEchoStage + 1.0F) * com.ilyu2.kinetica.CombatState.settingsAudio;
            float pitch = 0.68F - deathEchoStage * 0.09F;
            client.method_1483().method_4873(class_1109.method_4757(class_3417.field_15115, volume, pitch));
         }
      }
   }

   private static void detectCrystals(class_310 client) {
      HashMap<Integer, com.ilyu2.kinetica.KineticaClient.CrystalSnapshot> current = new HashMap<>();
      float threat = 0.0F;

      for (class_1297 entity : client.field_1687.method_18112()) {
         if (entity instanceof class_1511 crystal2) {
            int n = crystal2.method_5628();
            com.ilyu2.kinetica.KineticaClient.CrystalSnapshot snapshot = new com.ilyu2.kinetica.KineticaClient.CrystalSnapshot(
               crystal2.method_73189(), crystal2.field_6012, 0L
            );
            current.put(n, snapshot);
            double distance = crystal2.method_5739(client.field_1724);
            threat = Math.max(threat, 1.0F - class_3532.method_15363((float)distance / 14.0F, 0.0F, 1.0F));
            if (!SEEN_CRYSTALS.contains(n) && crystal2.method_5858(client.field_1724) <= 400.0) {
               com.ilyu2.kinetica.CombatState.crystalPlaced((float)distance);
            }

            SEEN_CRYSTALS.add(n);
         }
      }

      long now = System.nanoTime();

      for (Entry entry : CRYSTALS.entrySet()) {
         if (!current.containsKey(entry.getKey())
            && ((com.ilyu2.kinetica.KineticaClient.CrystalSnapshot)entry.getValue()).position.method_1025(client.field_1724.method_73189()) <= 400.0) {
            CRYSTAL_GHOSTS.add(
               new com.ilyu2.kinetica.KineticaClient.CrystalSnapshot(
                  ((com.ilyu2.kinetica.KineticaClient.CrystalSnapshot)entry.getValue()).position,
                  ((com.ilyu2.kinetica.KineticaClient.CrystalSnapshot)entry.getValue()).tick,
                  now + 500000000L
               )
            );
         }
      }

      CRYSTAL_GHOSTS.removeIf(crystal -> crystal.fadeUntil <= now);
      CRYSTALS.clear();
      CRYSTALS.putAll(current);
      class_243 playerPosition = client.field_1724.method_73189();
      NEAR_CRYSTALS = Stream.concat(current.values().stream(), CRYSTAL_GHOSTS.stream())
         .filter(crystal -> crystal.position.method_1025(playerPosition) <= 400.0)
         .sorted(Comparator.comparingDouble(crystal -> crystal.position.method_1025(playerPosition)))
         .limit(12L)
         .toList();
      SEEN_CRYSTALS.retainAll(current.keySet());
      com.ilyu2.kinetica.CombatState.crystalThreat = threat;
   }

   private static void updatePostEffect(class_310 client) {
      class_2960 requested = null;
      if (client.field_1724 != null && client.field_1687 != null && com.ilyu2.kinetica.CombatState.settingsVisual > 0.0F) {
         float health = client.field_1724.method_6032() / Math.max(1.0F, client.field_1724.method_6063());
         if (com.ilyu2.kinetica.CombatState.settingsTotem > 0.0F && com.ilyu2.kinetica.CombatState.totemPulse > 0.04F) {
            requested = TOTEM_EFFECT;
         } else if (com.ilyu2.kinetica.CombatState.settingsAnchor > 0.0F && com.ilyu2.kinetica.CombatState.anchorPulse > 0.04F) {
            requested = com.ilyu2.kinetica.CombatState.anchorPulse > 0.66F
               ? ANCHOR_EFFECT
               : (com.ilyu2.kinetica.CombatState.anchorPulse > 0.32F ? ANCHOR_SOFT_EFFECT : ANCHOR_FAINT_EFFECT);
         } else if (com.ilyu2.kinetica.CombatState.settingsPearl > 0.0F && com.ilyu2.kinetica.CombatState.pearlPulse > 0.04F) {
            requested = com.ilyu2.kinetica.CombatState.pearlPulse > 0.66F
               ? PEARL_EFFECT
               : (com.ilyu2.kinetica.CombatState.pearlPulse > 0.32F ? PEARL_SOFT_EFFECT : PEARL_FAINT_EFFECT);
         } else if (com.ilyu2.kinetica.CombatState.settingsBlast > 0.0F && com.ilyu2.kinetica.CombatState.blastPulse > 0.04F) {
            requested = com.ilyu2.kinetica.CombatState.blastPulse < 0.14F
               ? COMBAT_FAINT_EFFECT
               : (
                  com.ilyu2.kinetica.CombatState.blastPulse < 0.38F
                     ? COMBAT_SOFT_EFFECT
                     : (
                        com.ilyu2.kinetica.CombatState.blastProximity > 0.62F
                           ? COMBAT_CLOSE_EFFECT
                           : (com.ilyu2.kinetica.CombatState.blastProximity < 0.25F ? COMBAT_FAR_EFFECT : COMBAT_EFFECT)
                     )
               );
         } else if (com.ilyu2.kinetica.CombatState.settingsHealth > 0.0F && health <= 0.1F) {
            requested = HEALTH_CRITICAL_EFFECT;
         } else if (com.ilyu2.kinetica.CombatState.settingsHealth > 0.0F && health <= 0.2F) {
            requested = HEALTH_LOW_EFFECT;
         } else if (com.ilyu2.kinetica.CombatState.settingsHealth > 0.0F && health <= 0.3F) {
            requested = HEALTH_EFFECT;
         }
      }

      class_2960 active;
      boolean ownedEffect = (active = client.field_1773.method_62906()) != null && active.method_12836().equals("kinetica");
      if (active == null || ownedEffect) {
         if (!Objects.equals(active, requested) || requested != null && !((GameRendererAccess)client.field_1773).kinetica$isPostEffectActive()) {
            if (requested == null) {
               if (ownedEffect) {
                  client.field_1773.method_62905();
               }
            } else {
               ((GameRendererAccess)client.field_1773).kinetica$setPostEffect(requested);
            }
         }
      }
   }

   private static void renderCrystalWorld(WorldRenderContext context) {
      class_310 client = class_310.method_1551();
      boolean renderTelegraphs = !NEAR_CRYSTALS.isEmpty() && com.ilyu2.kinetica.CombatState.settingsTelegraph > 0.0F;
      boolean renderWaves = !com.ilyu2.kinetica.CombatState.particleModeEnabled
         && !EXPLOSION_WAVES.isEmpty()
         && (com.ilyu2.kinetica.CombatState.settingsShockwave > 0.0F || com.ilyu2.kinetica.CombatState.settingsShockwaveGlow > 0.0F);
      boolean renderAnchorWaves = !com.ilyu2.kinetica.CombatState.particleModeEnabled
         && !ANCHOR_WAVES.isEmpty()
         && (com.ilyu2.kinetica.CombatState.settingsAnchorShockwave > 0.0F || com.ilyu2.kinetica.CombatState.settingsShockwaveGlow > 0.0F);
      if (client.field_1724 != null
         && client.field_1687 != null
         && client.field_1773 != null
         && (renderTelegraphs || renderWaves || renderAnchorWaves)
         && !com.ilyu2.kinetica.CombatState.panic) {
         class_4587 matrices = context.matrices();
         if (matrices != null && context.consumers() != null) {
            class_243 camera = client.field_1773.method_19418().method_71156();
            class_4665 pose = matrices.method_23760();
            Matrix4f matrix = pose.method_23761();
            class_4588 vertices = context.consumers().method_73477(class_12249.method_76023());
            if (renderTelegraphs) {
               for (com.ilyu2.kinetica.KineticaClient.CrystalSnapshot crystal : NEAR_CRYSTALS) {
                  class_243 relative = crystal.position.method_1020(camera);
                  float wave = 0.5F + 0.5F * class_3532.method_15374(crystal.tick * 0.12F);
                  int alpha = class_3532.method_15340(
                     (int)((35.0F + wave * 85.0F) * com.ilyu2.kinetica.CombatState.settingsTelegraph * com.ilyu2.kinetica.CombatState.performanceScale()),
                     0,
                     150
                  );
                  if ((alpha = (int)(alpha * crystalFade(crystal))) > 0) {
                     float radius = 0.72F + wave * 0.1F;
                     float bottom = (float)relative.field_1351 + 0.08F;
                     float top = bottom + 1.75F;
                     drawCrystalRing(vertices, matrix, pose, (float)relative.field_1352, bottom, (float)relative.field_1350, radius, alpha);
                     drawCrystalRing(vertices, matrix, pose, (float)relative.field_1352, top, (float)relative.field_1350, radius, alpha);

                     for (int index = 0; index < 4; index++) {
                        double angle = (Math.PI / 2) * index;
                        float x = (float)relative.field_1352 + (float)Math.cos(angle) * radius;
                        float z = (float)relative.field_1350 + (float)Math.sin(angle) * radius;
                        drawCrystalLine(vertices, matrix, pose, x, bottom, z, x, top, z, alpha);
                     }
                  }
               }
            }

            if (renderWaves) {
               long now = System.nanoTime();
               Vector3fc cameraLeft = client.field_1773.method_19418().method_35689();
               Vector3fc cameraUp = client.field_1773.method_19418().method_19336();

               for (com.ilyu2.kinetica.KineticaClient.ExplosionWave wave : EXPLOSION_WAVES) {
                  float progress = class_3532.method_15363(1.0F - (float)(wave.expiresAt - now) / 5.0E8F, 0.0F, 1.0F);
                  float eased = progress * progress * (3.0F - 2.0F * progress);
                  float radius = 0.28F + eased * wave.maximumRadius;
                  float waveEnvelope = (1.0F - progress) * com.ilyu2.kinetica.CombatState.performanceScale();
                  int alpha = class_3532.method_15340((int)(waveEnvelope * 245.0F * com.ilyu2.kinetica.CombatState.settingsShockwave), 0, 245);
                  int glowAlpha = class_3532.method_15340((int)(waveEnvelope * 110.0F * com.ilyu2.kinetica.CombatState.settingsShockwaveGlow), 0, 220);
                  class_243 relative = wave.center.method_1020(camera);
                  if (com.ilyu2.kinetica.CombatState.worldShockwaveMotionBlur) {
                     for (int blur = 1; blur <= 5; blur++) {
                        float blurRadius = Math.max(0.2F, radius - wave.maximumRadius * blur * 0.04F);
                        int blurAlpha = alpha * (6 - blur) / 10;
                        drawWaveRing(vertices, matrix, pose, relative, cameraLeft, cameraUp, blurRadius, 255, 236, 210, blurAlpha, 4.5F);
                     }
                  }

                  if (com.ilyu2.kinetica.CombatState.worldShockwaveFadingTrail) {
                     for (int trail = 1; trail <= 4; trail++) {
                        float trailRadius = Math.max(0.2F, radius - wave.maximumRadius * trail * 0.11F);
                        int trailAlpha = alpha * (6 - trail) / 10;
                        drawWaveRing(vertices, matrix, pose, relative, cameraLeft, cameraUp, trailRadius, 255, 236, 210, trailAlpha, 4.0F);
                     }
                  }

                  if (glowAlpha > 0) {
                     float glowScale = com.ilyu2.kinetica.CombatState.settingsShockwaveGlow;
                     drawWaveRing(vertices, matrix, pose, relative, cameraLeft, cameraUp, radius + 0.07F, 255, 236, 210, glowAlpha, 4.0F + glowScale * 2.0F);
                     drawWaveRing(vertices, matrix, pose, relative, cameraLeft, cameraUp, radius * 0.72F, 68, 224, 244, glowAlpha / 2, 2.0F + glowScale * 1.5F);
                  }

                  drawWaveRing(vertices, matrix, pose, relative, cameraLeft, cameraUp, radius, 255, 236, 210, alpha, 3.0F);
                  drawWaveRing(vertices, matrix, pose, relative, cameraLeft, cameraUp, radius * 0.72F, 68, 224, 244, alpha / 2, 1.5F);
               }
            }

            if (renderAnchorWaves) {
               long now = System.nanoTime();

               for (com.ilyu2.kinetica.KineticaClient.AnchorWave wave : ANCHOR_WAVES) {
                  float progressx = class_3532.method_15363(1.0F - (float)(wave.expiresAt - now) / 5.0E8F, 0.0F, 1.0F);
                  float easedx = progressx * progressx * (3.0F - 2.0F * progressx);
                  float radiusx = 0.35F + easedx * wave.maximumRadius;
                  float waveEnvelopex = (1.0F - progressx) * com.ilyu2.kinetica.CombatState.performanceScale();
                  int alphax = class_3532.method_15340((int)(waveEnvelopex * 255.0F * com.ilyu2.kinetica.CombatState.settingsAnchorShockwave), 0, 255);
                  int glowAlphax = class_3532.method_15340((int)(waveEnvelopex * 110.0F * com.ilyu2.kinetica.CombatState.settingsShockwaveGlow), 0, 220);
                  class_243 relativex = wave.center.method_1020(camera);
                  float groundY = (float)relativex.field_1351 - 0.42F + progressx * 0.08F;
                  if (com.ilyu2.kinetica.CombatState.worldShockwaveMotionBlur) {
                     for (int blur = 1; blur <= 5; blur++) {
                        float blurRadius = Math.max(0.2F, radiusx - wave.maximumRadius * blur * 0.04F);
                        int blurAlpha = alphax * (6 - blur) / 10;
                        drawAnchorRing(
                           vertices, matrix, pose, (float)relativex.field_1352, groundY, (float)relativex.field_1350, blurRadius, 255, 142, 54, blurAlpha, 5.5F
                        );
                     }
                  }

                  if (com.ilyu2.kinetica.CombatState.worldShockwaveFadingTrail) {
                     for (int trail = 1; trail <= 4; trail++) {
                        float trailRadius = Math.max(0.2F, radiusx - wave.maximumRadius * trail * 0.11F);
                        int trailAlpha = alphax * (6 - trail) / 10;
                        drawAnchorRing(
                           vertices,
                           matrix,
                           pose,
                           (float)relativex.field_1352,
                           groundY,
                           (float)relativex.field_1350,
                           trailRadius,
                           255,
                           142,
                           54,
                           trailAlpha,
                           5.0F
                        );
                     }
                  }

                  if (glowAlphax > 0) {
                     float glowScale = com.ilyu2.kinetica.CombatState.settingsShockwaveGlow;
                     drawAnchorRing(
                        vertices,
                        matrix,
                        pose,
                        (float)relativex.field_1352,
                        groundY,
                        (float)relativex.field_1350,
                        radiusx + 0.07F,
                        255,
                        142,
                        54,
                        glowAlphax,
                        4.0F + glowScale * 2.0F
                     );
                     drawAnchorRing(
                        vertices,
                        matrix,
                        pose,
                        (float)relativex.field_1352,
                        groundY + 0.035F,
                        (float)relativex.field_1350,
                        radiusx * 0.72F,
                        255,
                        218,
                        131,
                        glowAlphax / 2,
                        2.0F + glowScale * 1.5F
                     );
                  }

                  drawAnchorRing(vertices, matrix, pose, (float)relativex.field_1352, groundY, (float)relativex.field_1350, radiusx, 255, 142, 54, alphax, 4.0F);
                  drawAnchorRing(
                     vertices,
                     matrix,
                     pose,
                     (float)relativex.field_1352,
                     groundY + 0.035F,
                     (float)relativex.field_1350,
                     radiusx * 0.72F,
                     255,
                     218,
                     131,
                     alphax / 2,
                     2.0F
                  );

                  for (int spoke = 0; spoke < 8; spoke++) {
                     double angle = (Math.PI * 2) * spoke / 8.0;
                     float innerRadius = radiusx * 0.78F;
                     float outerRadius = radiusx * 0.96F;
                     drawWorldLine(
                        vertices,
                        matrix,
                        pose,
                        (float)relativex.field_1352 + (float)Math.cos(angle) * innerRadius,
                        groundY,
                        (float)relativex.field_1350 + (float)Math.sin(angle) * innerRadius,
                        (float)relativex.field_1352 + (float)Math.cos(angle) * outerRadius,
                        groundY,
                        (float)relativex.field_1350 + (float)Math.sin(angle) * outerRadius,
                        255,
                        194,
                        102,
                        alphax,
                        2.5F
                     );
                  }
               }
            }
         }
      }
   }

   private static void drawAnchorRing(
      class_4588 vertices, Matrix4f matrix, class_4665 pose, float x, float y, float z, float radius, int red, int green, int blue, int alpha, float lineWidth
   ) {
      for (int index = 0; index < 64; index++) {
         double firstAngle = (Math.PI * 2) * index / 64.0;
         double secondAngle = (Math.PI * 2) * (index + 1) / 64.0;
         drawWorldLine(
            vertices,
            matrix,
            pose,
            x + (float)Math.cos(firstAngle) * radius,
            y,
            z + (float)Math.sin(firstAngle) * radius,
            x + (float)Math.cos(secondAngle) * radius,
            y,
            z + (float)Math.sin(secondAngle) * radius,
            red,
            green,
            blue,
            alpha,
            lineWidth
         );
      }
   }

   private static void drawWaveRing(
      class_4588 vertices,
      Matrix4f matrix,
      class_4665 pose,
      class_243 center,
      Vector3fc left,
      Vector3fc up,
      float radius,
      int red,
      int green,
      int blue,
      int alpha,
      float lineWidth
   ) {
      for (int index = 0; index < 64; index++) {
         double firstAngle = (Math.PI * 2) * index / 64.0;
         double secondAngle = (Math.PI * 2) * (index + 1) / 64.0;
         float firstX = (float)center.field_1352 + (float)(Math.cos(firstAngle) * radius) * left.x() + (float)(Math.sin(firstAngle) * radius) * up.x();
         float firstY = (float)center.field_1351 + (float)(Math.cos(firstAngle) * radius) * left.y() + (float)(Math.sin(firstAngle) * radius) * up.y();
         float firstZ = (float)center.field_1350 + (float)(Math.cos(firstAngle) * radius) * left.z() + (float)(Math.sin(firstAngle) * radius) * up.z();
         float secondX = (float)center.field_1352 + (float)(Math.cos(secondAngle) * radius) * left.x() + (float)(Math.sin(secondAngle) * radius) * up.x();
         float secondY = (float)center.field_1351 + (float)(Math.cos(secondAngle) * radius) * left.y() + (float)(Math.sin(secondAngle) * radius) * up.y();
         float secondZ = (float)center.field_1350 + (float)(Math.cos(secondAngle) * radius) * left.z() + (float)(Math.sin(secondAngle) * radius) * up.z();
         drawWorldLine(vertices, matrix, pose, firstX, firstY, firstZ, secondX, secondY, secondZ, red, green, blue, alpha, lineWidth);
      }
   }

   public static void drawWorldLine(
      class_4588 vertices,
      Matrix4f matrix,
      class_4665 pose,
      float x1,
      float y1,
      float z1,
      float x2,
      float y2,
      float z2,
      int red,
      int green,
      int blue,
      int alpha,
      float lineWidth
   ) {
      float directionX = x2 - x1;
      float directionY = y2 - y1;
      float directionZ = z2 - z1;
      float midpointX = (x1 + x2) * 0.5F;
      float midpointY = (y1 + y2) * 0.5F;
      float midpointZ = (z1 + z2) * 0.5F;
      float sideX = directionY * midpointZ - directionZ * midpointY;
      float sideY = directionZ * midpointX - directionX * midpointZ;
      float sideZ = directionX * midpointY - directionY * midpointX;
      float sideLength = (float)Math.sqrt(sideX * sideX + sideY * sideY + sideZ * sideZ);
      if (sideLength < 1.0E-5F) {
         sideX = -directionY;
         sideY = directionX;
         sideZ = 0.0F;
         sideLength = (float)Math.sqrt(sideX * sideX + directionX * directionX);
      }

      if (sideLength < 1.0E-5F) {
         sideX = 1.0F;
         sideY = 0.0F;
         sideZ = 0.0F;
         sideLength = 1.0F;
      }

      float halfWidth = Math.max(0.003F, lineWidth * (float)Math.sqrt(midpointX * midpointX + midpointY * midpointY + midpointZ * midpointZ) * 9.0E-4F)
         / sideLength;
      sideX *= halfWidth;
      sideY *= halfWidth;
      sideZ *= halfWidth;
      vertices.method_22918(matrix, x1 - sideX, y1 - sideY, z1 - sideZ).method_1336(red, green, blue, alpha);
      vertices.method_22918(matrix, x1 + sideX, y1 + sideY, z1 + sideZ).method_1336(red, green, blue, alpha);
      vertices.method_22918(matrix, x2 + sideX, y2 + sideY, z2 + sideZ).method_1336(red, green, blue, alpha);
      vertices.method_22918(matrix, x2 - sideX, y2 - sideY, z2 - sideZ).method_1336(red, green, blue, alpha);
   }

   private static void drawCrystalRing(class_4588 vertices, Matrix4f matrix, class_4665 pose, float x, float y, float z, float radius, int alpha) {
      for (int index = 0; index < 20; index++) {
         double firstAngle = (Math.PI * 2) * index / 20.0;
         double secondAngle = (Math.PI * 2) * (index + 1) / 20.0;
         drawCrystalLine(
            vertices,
            matrix,
            pose,
            x + (float)Math.cos(firstAngle) * radius,
            y,
            z + (float)Math.sin(firstAngle) * radius,
            x + (float)Math.cos(secondAngle) * radius,
            y,
            z + (float)Math.sin(secondAngle) * radius,
            alpha
         );
      }
   }

   private static void drawCrystalLine(
      class_4588 vertices, Matrix4f matrix, class_4665 pose, float x1, float y1, float z1, float x2, float y2, float z2, int alpha
   ) {
      drawWorldLine(vertices, matrix, pose, x1, y1, z1, x2, y2, z2, 255, 166, 76, alpha, 1.0F);
   }

   private static void renderHud(class_332 graphics, class_9779 tickCounter) {
      class_310 client = class_310.method_1551();
      if (client.field_1724 != null) {
         int width = client.method_22683().method_4486();
         int height = client.method_22683().method_4502();
         float blackout = com.ilyu2.kinetica.CombatState.deathBlackout();
         if (blackout > 0.0F && !(client.field_1755 instanceof class_418)) {
            graphics.method_25294(0, 0, width, height, class_3532.method_15340((int)(blackout * 255.0F), 0, 255) << 24);
         }

         if (!com.ilyu2.kinetica.CombatState.panic) {
            float strength = com.ilyu2.kinetica.CombatState.visualStrength() * com.ilyu2.kinetica.CombatState.settingsHud;
            float lowHealth = 1.0F - class_3532.method_15363(client.field_1724.method_6032() / Math.max(1.0F, client.field_1724.method_6063()), 0.0F, 1.0F);
            float danger = class_3532.method_15363(
                  com.ilyu2.kinetica.CombatState.blastPulse * com.ilyu2.kinetica.CombatState.settingsBlast * 0.7F
                     + com.ilyu2.kinetica.CombatState.anchorPulse * com.ilyu2.kinetica.CombatState.settingsAnchor * 0.5F
                     + com.ilyu2.kinetica.CombatState.takenPulse * 0.35F
                     + lowHealth * com.ilyu2.kinetica.CombatState.settingsHealth * 0.25F,
                  0.0F,
                  0.85F
               )
               * strength
               * com.ilyu2.kinetica.CombatState.settingsFlash;
            if (danger > 0.01F) {
               int red = class_3532.method_15340((int)(danger * 80.0F), 0, 120) << 24 | 14168616;
               graphics.method_25294(0, 0, width, Math.max(2, height / 18), red);
               graphics.method_25294(0, height - Math.max(2, height / 18), width, height, red);
               graphics.method_25294(0, 0, Math.max(2, width / 40), height, red);
               graphics.method_25294(width - Math.max(2, width / 40), 0, width, height, red);
            }

            float blastFlash = com.ilyu2.kinetica.CombatState.blastPulse * com.ilyu2.kinetica.CombatState.settingsBlast * 0.12F;
            float totemFlash = com.ilyu2.kinetica.CombatState.totemPulse * com.ilyu2.kinetica.CombatState.settingsTotem * 0.32F;
            float anchorFlash = com.ilyu2.kinetica.CombatState.anchorPulse * com.ilyu2.kinetica.CombatState.settingsAnchor * 0.58F;
            float pearlFlash = com.ilyu2.kinetica.CombatState.pearlPulse * com.ilyu2.kinetica.CombatState.settingsPearl * 0.42F;
            float flash = Math.max(Math.max(blastFlash, totemFlash), Math.max(anchorFlash, pearlFlash))
               * strength
               * com.ilyu2.kinetica.CombatState.settingsFlash;
            if (flash > 0.01F) {
               int tint = totemFlash >= Math.max(anchorFlash, pearlFlash) && totemFlash > blastFlash
                  ? 16766034
                  : (anchorFlash >= pearlFlash && anchorFlash > blastFlash ? 16739138 : (pearlFlash > blastFlash ? 5692651 : 16777215));
               int color = class_3532.method_15340((int)(flash * 255.0F), 0, 150) << 24 | tint;
               graphics.method_25294(0, 0, width, height, color);
            }

            if (com.ilyu2.kinetica.CombatState.screenRipples) {
               renderShockwave(
                  graphics,
                  width,
                  height,
                  strength * com.ilyu2.kinetica.CombatState.settingsBlast * com.ilyu2.kinetica.CombatState.settingsShockwave,
                  tickCounter.method_60637(false)
               );
               renderPulseRing(
                  graphics, width, height, com.ilyu2.kinetica.CombatState.anchorPulse * com.ilyu2.kinetica.CombatState.settingsAnchor * strength, -36538, 1.0F
               );
               renderPulseRing(
                  graphics,
                  width,
                  height,
                  com.ilyu2.kinetica.CombatState.pearlPulse * com.ilyu2.kinetica.CombatState.settingsPearl * strength,
                  -10690318,
                  0.72F
               );
            }

            renderSpearCharge(graphics, width, height);
            renderMaceImpact(graphics, width, height);
            com.ilyu2.kinetica.SwordPvpClient.renderHud(graphics, width, height);
            renderHitMarker(graphics, width, height, strength * com.ilyu2.kinetica.CombatState.settingsHitMarker);
            renderDamageDirection(graphics, width, height, strength * com.ilyu2.kinetica.CombatState.settingsDamageArc);
            renderCrystalIndicators(graphics, client, width, height);
            if (com.ilyu2.kinetica.CombatState.showMeter) {
               renderMeter(graphics, width, height);
            }
         }
      }
   }

   private static void renderSpearCharge(class_332 graphics, int width, int height) {
      float progress = com.ilyu2.kinetica.CombatState.spearCharge * com.ilyu2.kinetica.CombatState.settingsMaceSpear;
      if (com.ilyu2.kinetica.CombatState.maceModeEnabled && com.ilyu2.kinetica.CombatState.settingsMaceSpearEffects && !(progress < 0.025F)) {
         int barWidth = 48;
         int left = width / 2 - barWidth / 2;
         int top = height / 2 + 17;
         graphics.method_25294(left, top, left + barWidth, top + 3, -1727326176);
         graphics.method_25294(left, top, left + Math.round(barWidth * class_3532.method_15363(progress, 0.0F, 1.0F)), top + 3, -294262529);
      }
   }

   private static void renderMaceImpact(class_332 graphics, int width, int height) {
      float pulse = Math.max(
         Math.max(com.ilyu2.kinetica.CombatState.macePulse * com.ilyu2.kinetica.CombatState.maceVisualStrength, com.ilyu2.kinetica.CombatState.spearPulse),
         com.ilyu2.kinetica.CombatState.lungePulse
      );
      if (com.ilyu2.kinetica.CombatState.maceModeEnabled && !(pulse <= 0.025F)) {
         float progress = 1.0F - com.ilyu2.kinetica.CombatState.macePulse;
         int centerX = width / 2;
         int centerY = height / 2;
         int alpha = class_3532.method_15340((int)(pulse * com.ilyu2.kinetica.CombatState.maceFlashStrength * 90.0F), 0, 90);
         int red;
         int green;
         int blue;
         if (com.ilyu2.kinetica.CombatState.lungePulse > 0.025F) {
            red = 110;
            green = 220;
            blue = 255;
         } else if (com.ilyu2.kinetica.CombatState.spearPulse > 0.025F) {
            red = 115;
            green = 225;
            blue = 255;
         } else if (com.ilyu2.kinetica.CombatState.windBurstPulse > 0.025F) {
            red = 180;
            green = 240;
            blue = 255;
         } else {
            switch (com.ilyu2.kinetica.CombatState.activeMaceProfile) {
               case DENSITY:
                  red = 255;
                  green = 174;
                  blue = 82;
                  break;
               case BREACH:
                  red = 130;
                  green = 226;
                  blue = 255;
                  break;
               default:
                  red = 246;
                  green = 238;
                  blue = 224;
            }
         }

         if (alpha > 0) {
            int tint = alpha << 24 | red << 16 | green << 8 | blue;
            graphics.method_25294(0, 0, width, height, tint);
         }

         int radius = 5
            + (int)(
               progress
                  * Math.min(width, height)
                  * (
                     com.ilyu2.kinetica.CombatState.activeMaceProfile == com.ilyu2.kinetica.CombatState.MaceProfile.DENSITY
                        ? 0.24F
                        : (com.ilyu2.kinetica.CombatState.spearPulse > 0.025F ? 0.07F : 0.13F)
                  )
            );
         int ringAlpha = class_3532.method_15340((int)(pulse * 210.0F), 0, 210);
         int ringColor = ringAlpha << 24 | red << 16 | green << 8 | blue;
         int points = com.ilyu2.kinetica.CombatState.activeMaceProfile == com.ilyu2.kinetica.CombatState.MaceProfile.BREACH ? 24 : 40;

         for (int point = 0; point < points; point++) {
            double angle = (Math.PI * 2) * point / points;
            int x = centerX + (int)(Math.cos(angle) * radius);
            int y = centerY + (int)(Math.sin(angle) * radius * 0.62F);
            graphics.method_25294(x - 1, y - 1, x + 2, y + 2, ringColor);
         }

         if (com.ilyu2.kinetica.CombatState.lungePulse > 0.025F) {
            int streak = Math.max(4, (int)(com.ilyu2.kinetica.CombatState.lungePulse * Math.min(width, height) * 0.18F));
            graphics.method_25294(centerX - streak, centerY - 2, centerX + streak, centerY + 2, ringColor);
            graphics.method_25294(centerX - 2, centerY - streak, centerX + 2, centerY + streak, ringColor);
         } else if (com.ilyu2.kinetica.CombatState.spearPulse > 0.025F) {
            int streak = Math.max(4, (int)(pulse * Math.min(width, height) * 0.13F));
            int direction = com.ilyu2.kinetica.CombatState.maceDirection < 0.0F ? -1 : 1;
            graphics.method_25294(centerX - streak, centerY + direction * 2, centerX + streak, centerY + direction * 4, ringColor);
         } else if (com.ilyu2.kinetica.CombatState.windBurstPulse > 0.025F) {
            int burst = Math.max(3, (int)(com.ilyu2.kinetica.CombatState.windBurstPulse * Math.min(width, height) * 0.16F));
            graphics.method_25294(centerX - burst, centerY - burst / 3, centerX + burst, centerY - burst / 3 + 2, ringColor);
         } else if (com.ilyu2.kinetica.CombatState.activeMaceProfile == com.ilyu2.kinetica.CombatState.MaceProfile.BREACH) {
            int streak = Math.max(3, (int)(pulse * Math.min(width, height) * 0.11F));
            graphics.method_25294(centerX - streak, centerY - 1, centerX + streak, centerY + 1, ringColor);
            graphics.method_25294(centerX - 1, centerY - streak, centerX + 1, centerY + streak, ringColor);
         } else if (com.ilyu2.kinetica.CombatState.activeMaceProfile == com.ilyu2.kinetica.CombatState.MaceProfile.DENSITY) {
            int compressionWidth = Math.max(4, (int)(pulse * Math.min(width, height) * 0.08F));
            graphics.method_25294(centerX - compressionWidth, centerY + 3, centerX + compressionWidth, centerY + 6, ringColor);
         }
      }
   }

   private static void renderShockwave(class_332 graphics, int width, int height, float strength, float partialTick) {
      float pulse = com.ilyu2.kinetica.CombatState.blastPulse * strength;
      if (!(pulse <= 0.03F)) {
         float interpolated = class_3532.method_15363(com.ilyu2.kinetica.CombatState.blastPulse + partialTick * 0.035F, 0.0F, 1.0F);
         renderPulseRing(graphics, width, height, pulse, -10297870, 1.0F - interpolated * 0.12F);
         renderPulseRing(graphics, width, height, pulse * 0.72F, -40079, 0.63F - interpolated * 0.08F);
      }
   }

   private static void renderPulseRing(class_332 graphics, int width, int height, float pulse, int rgb, float radiusScale) {
      if (!(pulse <= 0.035F)) {
         float eased = 1.0F - pulse;
         int radiusX = 10 + (int)(eased * Math.min(width, height) * 0.3F * radiusScale);
         int radiusY = Math.max(8, (int)(radiusX * 0.62F));
         int alpha = class_3532.method_15340((int)(pulse * 205.0F), 0, 205);
         int color = alpha << 24 | rgb & 16777215;
         int centerX = width / 2;
         int centerY = height / 2;

         for (int point = 0; point < 48; point++) {
            double angle = (Math.PI * 2) * point / 48.0;
            int x = centerX + (int)(Math.cos(angle) * radiusX);
            int y = centerY + (int)(Math.sin(angle) * radiusY);
            graphics.method_25294(x - 1, y - 1, x + 2, y + 2, color);
         }
      }
   }

   private static void renderHitMarker(class_332 graphics, int width, int height, float strength) {
      int alpha = class_3532.method_15340(
         (int)(Math.max(com.ilyu2.kinetica.CombatState.dealtPulse, com.ilyu2.kinetica.CombatState.takenPulse) * 230.0F * strength), 0, 230
      );
      if (alpha > 2) {
         int color = alpha << 24 | (com.ilyu2.kinetica.CombatState.dealtPulse > com.ilyu2.kinetica.CombatState.takenPulse ? 16250077 : 16737623);
         int centerX = width / 2;
         int centerY = height / 2;
         graphics.method_25294(centerX - 7, centerY - 1, centerX - 3, centerY + 1, color);
         graphics.method_25294(centerX + 3, centerY - 1, centerX + 7, centerY + 1, color);
         graphics.method_25294(centerX - 1, centerY - 7, centerX + 1, centerY - 3, color);
         graphics.method_25294(centerX - 1, centerY + 3, centerX + 1, centerY + 7, color);
      }
   }

   private static void renderDamageDirection(class_332 graphics, int width, int height, float strength) {
      int alpha = class_3532.method_15340((int)(com.ilyu2.kinetica.CombatState.takenPulse * 190.0F * strength), 0, 190);
      if (alpha > 2) {
         int side = com.ilyu2.kinetica.CombatState.damageDirection < 0.0F ? -1 : 1;
         int centerX = width / 2;
         int centerY = height / 2;
         int color = alpha << 24 | 16737623;

         for (int segment = 0; segment <= 10; segment++) {
            double angle = (-Math.PI / 2) + Math.PI * segment / 10.0;
            int x = centerX + side * (16 + (int)(Math.cos(angle) * 6.0));
            int y = centerY + (int)(Math.sin(angle) * 22.0);
            graphics.method_25294(x - 1, y - 1, x + 2, y + 2, color);
         }
      }
   }

   private static void renderCrystalIndicators(class_332 graphics, class_310 client, int width, int height) {
      if (!(com.ilyu2.kinetica.CombatState.settingsTelegraph <= 0.0F)) {
         for (com.ilyu2.kinetica.KineticaClient.CrystalSnapshot crystal : NEAR_CRYSTALS) {
            class_243 relative = crystal.position.method_1020(client.field_1724.method_73189());
            double distance = relative.method_1033();
            if (!(distance > 20.0)) {
               double targetYaw = Math.toDegrees(Math.atan2(relative.field_1350, relative.field_1352)) - 90.0;
               double delta = class_3532.method_15393((float)targetYaw - client.field_1724.method_36454());
               int x = width / 2 + (int)(class_3532.method_15363((float)delta / 90.0F, -1.0F, 1.0F) * Math.min(width * 0.42F, 180.0F));
               int y = height / 2 - Math.max(18, height / 5);
               int alpha = class_3532.method_15340(
                  (int)((1.0F - (float)distance / 24.0F) * 180.0F * com.ilyu2.kinetica.CombatState.settingsTelegraph * crystalFade(crystal)), 0, 180
               );
               if (alpha > 0) {
                  int color = alpha << 24 | 16757575;
                  graphics.method_25294(x - 5, y - 5, x + 6, y + 6, color);
                  graphics.method_25294(x - 2, y - 8, x + 3, y + 9, color);
               }
            }
         }
      }
   }

   private static void renderMeter(class_332 graphics, int width, int height) {
      int barWidth = 62;
      int x = width / 2 - barWidth / 2;
      int y = height / 2 + 18;
      graphics.method_25294(x, y, x + barWidth, y + 3, 1996488704);
      graphics.method_25294(x, y, x + (int)(barWidth * com.ilyu2.kinetica.CombatState.intensity), y + 3, -655186342);
   }

   private static float crystalFade(com.ilyu2.kinetica.KineticaClient.CrystalSnapshot crystal) {
      return crystal.fadeUntil == 0L ? 1.0F : class_3532.method_15363((float)(crystal.fadeUntil - System.nanoTime()) / 5.0E8F, 0.0F, 1.0F);
   }

   @Environment(EnvType.CLIENT)
   private static final class AnchorWave {
      private final class_243 center;
      private final long expiresAt;
      private final float maximumRadius;
      private boolean burstEmitted;

      private AnchorWave(class_243 center, long expiresAt, float maximumRadius) {
         this.center = center;
         this.expiresAt = expiresAt;
         this.maximumRadius = maximumRadius;
      }
   }

   @Environment(EnvType.CLIENT)
   private static final class BurstParticle {
      private final class_703 particle;
      private final class_243 center;
      private final class_243 direction;
      private final double reach;
      private final int durationTicks;
      private int age;

      private BurstParticle(class_703 particle, class_243 center, class_243 direction, double reach, int durationTicks) {
         this.particle = particle;
         this.center = center;
         this.direction = direction;
         this.reach = reach;
         this.durationTicks = durationTicks;
      }
   }

   @Environment(EnvType.CLIENT)
   private record CrystalSnapshot(class_243 position, int tick, long fadeUntil) {
   }

   @Environment(EnvType.CLIENT)
   private static final class ExplosionWave {
      private final class_243 center;
      private final long expiresAt;
      private final float maximumRadius;
      private boolean burstEmitted;

      private ExplosionWave(class_243 center, long expiresAt, float maximumRadius) {
         this.center = center;
         this.expiresAt = expiresAt;
         this.maximumRadius = maximumRadius;
      }
   }

   @Environment(EnvType.CLIENT)
   private record PendingAttack(
      long expiresAt,
      com.ilyu2.kinetica.KineticaClient.WeaponType weaponType,
      boolean aerial,
      boolean strong,
      com.ilyu2.kinetica.CombatState.MaceProfile profile,
      boolean windBurst
   ) {
   }

   @Environment(EnvType.CLIENT)
   private static enum WeaponType {
      MACE,
      SPEAR;
   }
}
