package com.ilyu2.kinetica;

import java.awt.Color;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.class_10017;
import net.minecraft.class_11658;
import net.minecraft.class_12075;
import net.minecraft.class_1297;
import net.minecraft.class_1511;
import net.minecraft.class_1657;
import net.minecraft.class_1684;
import net.minecraft.class_238;
import net.minecraft.class_243;
import net.minecraft.class_2561;
import net.minecraft.class_2583;
import net.minecraft.class_310;
import net.minecraft.class_3417;
import net.minecraft.class_3419;
import net.minecraft.class_4587;
import net.minecraft.class_638;
import net.minecraft.class_898;
import net.minecraft.class_239.class_240;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Environment(EnvType.CLIENT)
public final class PlaytesterCrystalCosmetic {
   private static final Logger LOGGER = LoggerFactory.getLogger("Kinetica/PlaytesterCrystal");
   private static final URI PLAYTESTERS_URI = URI.create("https://raw.githubusercontent.com/fur-cord/Kinetica-ByJam/main/playtesters.json");
   private static final Pattern USER_ENTRY = Pattern.compile("^\\s*[^=\\r\\n]+\\s*=\\s*([0-9a-fA-F-]{36})\\s*$");
   private static final HttpClient HTTP_CLIENT = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10L)).build();
   private static final AtomicBoolean FETCH_IN_PROGRESS = new AtomicBoolean();
   private static final Map<UUID, com.ilyu2.kinetica.PlaytesterCrystalCosmetic.PetState> PETS = new HashMap<>();
   private static final Map<UUID, class_1684> LATEST_PEARLS = new HashMap<>();
   private static final ArrayList<com.ilyu2.kinetica.PlaytesterCrystalCosmetic.ComboLabel> COMBO_LABELS = new ArrayList<>();
   private static volatile Set<UUID> authorizedUsers = Set.of();
   private static volatile long nextRefreshAt;
   private static class_638 currentLevel;
   private static long lastPhysicsNanos;
   private static double physicsAccumulator;
   private static double simulationSeconds;
   private static final double PHYSICS_STEP = 0.008333333333333333;
   private static long lastPunchAt;
   private static boolean nextPunchSide;

   private PlaytesterCrystalCosmetic() {
   }

   public static void initialize() {
      refreshAuthorizedUsers();
   }

   public static void tick(class_310 client) {
      long now = System.nanoTime();
      if (now >= nextRefreshAt) {
         refreshAuthorizedUsers();
      }

      if (client.field_1687 != currentLevel) {
         PETS.clear();
         LATEST_PEARLS.clear();
         currentLevel = client.field_1687;
         lastPhysicsNanos = now;
         physicsAccumulator = 0.0;
      }

      if (client.field_1687 != null) {
         Set<UUID> activePlayers = new HashSet<>();

         for (class_1657 player : client.field_1687.method_18456()) {
            UUID playerId = player.method_5667();
            if (authorizedUsers.contains(playerId)) {
               activePlayers.add(playerId);
               com.ilyu2.kinetica.PlaytesterCrystalCosmetic.PetState pet = PETS.computeIfAbsent(
                  playerId,
                  ignored -> new com.ilyu2.kinetica.PlaytesterCrystalCosmetic.PetState(
                     player, player.method_73189().method_1031(0.0, player.method_17682() + 0.25, 0.0), phaseFor(playerId)
                  )
               );
               pet.owner = player;
               if (player.field_6235 > 0) {
                  pet.combatActiveUntil = now + 2500000000L;
               }

               pet.inCombat = now < pet.combatActiveUntil || player == client.field_1724 && com.ilyu2.kinetica.CombatState.isCombatActive();
               boolean wasFleeing = pet.fleeing;
               pet.fleeing = player == client.field_1724 && com.ilyu2.kinetica.CombatState.playtesterCrystalFleeInCombat && pet.inCombat;
               if (!wasFleeing && pet.fleeing) {
                  class_243 look = player.method_5828(1.0F);
                  class_243 away = new class_243(-look.field_1352, 0.0, -look.field_1350);
                  if (away.method_1027() < 1.0E-6) {
                     away = new class_243(0.0, 0.0, 1.0);
                  } else {
                     away = away.method_1029();
                  }

                  pet.velocity = pet.velocity.method_1019(away.method_1021(5.0)).method_1031(0.0, 1.5, 0.0);
               }

               class_1684 pearl = LATEST_PEARLS.get(playerId);
               pet.pearlTarget = com.ilyu2.kinetica.CombatState.playtesterFollowEnderPearl
                     && pearl != null
                     && !pearl.method_31481()
                     && pearl.method_73183() == client.field_1687
                  ? pearl
                  : null;
               pet.ownerPosition = player.method_73189();
               pet.ownerHeight = player.method_17682();
               pet.pearlPosition = pet.pearlTarget == null ? null : pet.pearlTarget.method_73189().method_1031(0.0, 0.2, 0.0);
            }
         }

         PETS.keySet().retainAll(activePlayers);
         updateSparringPairs(now);
         playSparringClashes(client, now);
      }
   }

   private static void updateSparringPairs(long now) {
      Map<UUID, com.ilyu2.kinetica.PlaytesterCrystalCosmetic.PetState> previousOpponents = new HashMap<>();

      for (com.ilyu2.kinetica.PlaytesterCrystalCosmetic.PetState pet : PETS.values()) {
         if (pet.battleOpponent != null) {
            previousOpponents.put(pet.owner.method_5667(), pet.battleOpponent);
         }
      }

      List<com.ilyu2.kinetica.PlaytesterCrystalCosmetic.PetState> pets = PETS.values()
         .stream()
         .sorted(Comparator.comparing(petx -> petx.owner.method_5667()))
         .toList();

      for (com.ilyu2.kinetica.PlaytesterCrystalCosmetic.PetState petx : pets) {
         petx.battleTarget = null;
         petx.battleOpponent = null;
      }

      Set<UUID> paired = new HashSet<>();

      for (int firstIndex = 0; firstIndex < pets.size(); firstIndex++) {
         com.ilyu2.kinetica.PlaytesterCrystalCosmetic.PetState first = pets.get(firstIndex);
         if (!paired.contains(first.owner.method_5667()) && !first.fleeing && first.pearlTarget == null) {
            for (int secondIndex = firstIndex + 1; secondIndex < pets.size(); secondIndex++) {
               com.ilyu2.kinetica.PlaytesterCrystalCosmetic.PetState second = pets.get(secondIndex);
               if (!paired.contains(second.owner.method_5667()) && !second.fleeing && second.pearlTarget == null) {
                  double distanceSquared = first.ownerPosition.method_1025(second.ownerPosition);
                  if (!(distanceSquared > 144.0)) {
                     boolean playersInCombat = first.inCombat || second.inCombat;
                     boolean sparringEnabled = playersInCombat
                        ? com.ilyu2.kinetica.CombatState.playtesterCombatCrystalFighting
                        : com.ilyu2.kinetica.CombatState.playtesterIdleCrystalFighting;
                     if (sparringEnabled) {
                        class_243 towardSecond = second.ownerPosition.method_1020(first.ownerPosition);
                        class_243 axis = new class_243(towardSecond.field_1352, 0.0, towardSecond.field_1350);
                        if (axis.method_1027() < 1.0E-6) {
                           axis = new class_243(1.0, 0.0, 0.0);
                        } else {
                           axis = axis.method_1029();
                        }

                        class_243 side = new class_243(-axis.field_1350, 0.0, axis.field_1352);
                        class_243 midpoint = first.ownerPosition
                           .method_35590(second.ownerPosition, 0.5)
                           .method_1019(side.method_1021(5.0))
                           .method_1031(0.0, (first.ownerHeight + second.ownerHeight) * 0.5 + 0.25, 0.0);
                        com.ilyu2.kinetica.PlaytesterCrystalCosmetic.BattleState battle = first.battleState;
                        if (previousOpponents.get(first.owner.method_5667()) != second
                           || previousOpponents.get(second.owner.method_5667()) != first
                           || battle == null
                           || battle != second.battleState) {
                           battle = new com.ilyu2.kinetica.PlaytesterCrystalCosmetic.BattleState(now);
                        }

                        double seconds = (now - battle.startedAt) / 1.0E9;
                        double angle = seconds * 3.2;
                        double orbitSide = Math.sin(angle) * 0.7;
                        double orbitHeight = Math.sin(angle * 1.5) * 0.35;
                        first.battleTarget = midpoint.method_1020(axis.method_1021(1.15))
                           .method_1019(side.method_1021(orbitSide))
                           .method_1031(0.0, orbitHeight, 0.0);
                        second.battleTarget = midpoint.method_1019(axis.method_1021(1.15))
                           .method_1019(side.method_1021(-orbitSide))
                           .method_1031(0.0, -orbitHeight, 0.0);
                        first.battleOpponent = second;
                        second.battleOpponent = first;
                        first.battleState = battle;
                        second.battleState = battle;
                        battle.inCombat = playersInCombat;
                        paired.add(first.owner.method_5667());
                        paired.add(second.owner.method_5667());
                        break;
                     }
                  }
               }
            }
         }
      }
   }

   private static void playSparringClashes(class_310 client, long now) {
      if (client.field_1687 != null) {
         for (com.ilyu2.kinetica.PlaytesterCrystalCosmetic.PetState first : PETS.values()) {
            com.ilyu2.kinetica.PlaytesterCrystalCosmetic.PetState second = first.battleOpponent;
            com.ilyu2.kinetica.PlaytesterCrystalCosmetic.BattleState battle = first.battleState;
            if (second != null
               && battle != null
               && first.owner.method_5667().compareTo(second.owner.method_5667()) < 0
               && now >= battle.nextClashAt
               && (battle.burstHitsRemaining != 0 || !(first.position.method_1025(second.position) > 20.25))) {
               if (battle.burstHitsRemaining == 0) {
                  battle.burstAttackerFirst = battle.firstAttacksNext;
                  battle.burstHitsRemaining = 3;
               }

               com.ilyu2.kinetica.PlaytesterCrystalCosmetic.PetState attacker = battle.burstAttackerFirst ? first : second;
               com.ilyu2.kinetica.PlaytesterCrystalCosmetic.PetState defender = attacker == first ? second : first;
               class_243 towardDefender = defender.position.method_1020(attacker.position);
               class_243 horizontalDirection = new class_243(towardDefender.field_1352, 0.0, towardDefender.field_1350);
               if (horizontalDirection.method_1027() < 1.0E-6) {
                  horizontalDirection = attacker.battleTarget.method_1020(defender.battleTarget);
                  horizontalDirection = new class_243(horizontalDirection.field_1352, 0.0, horizontalDirection.field_1350);
               }

               if (horizontalDirection.method_1027() < 1.0E-6) {
                  horizontalDirection = new class_243(1.0, 0.0, 0.0);
               } else {
                  horizontalDirection = horizontalDirection.method_1029();
               }

               if (now - battle.lastHitAt > 2500000000L) {
                  battle.combo = 0;
               }

               battle.combo++;
               battle.lastHitAt = now;
               double comboScale = Math.min(1.65, 1.0 + (battle.combo - 1) * 0.12);
               double knockback = (battle.inCombat ? 24.0 : 15.0) * comboScale;
               double lift = (battle.inCombat ? 3.5 : 2.2) * comboScale;
               attacker.velocity = attacker.velocity.method_1019(horizontalDirection.method_1021(5.0)).method_1031(0.0, 0.9, 0.0);
               defender.velocity = defender.velocity.method_1019(horizontalDirection.method_1021(-knockback)).method_1031(0.0, lift, 0.0);
               class_243 impact = defender.position;
               com.ilyu2.kinetica.KineticaClient.crystalPetExplosion(impact, battle.inCombat);
               if (com.ilyu2.kinetica.CombatState.playtesterComboCounterEnabled) {
                  COMBO_LABELS.add(
                     new com.ilyu2.kinetica.PlaytesterCrystalCosmetic.ComboLabel(impact.method_1031(0.0, 0.45, 0.0), battle.combo, now + 1200000000L, now)
                  );
               }

               battle.burstHitsRemaining--;
               if (battle.burstHitsRemaining > 0) {
                  battle.nextClashAt = now + 180000000L;
               } else {
                  battle.firstAttacksNext = !battle.firstAttacksNext;
                  battle.nextClashAt = now + 1450000000L;
               }
            }
         }
      }
   }

   public static void onEntityLoad(class_1297 entity, class_638 level) {
      if (entity instanceof class_1684 pearl && pearl.method_24921() instanceof class_1657 owner) {
         LATEST_PEARLS.put(owner.method_5667(), pearl);
      }
   }

   public static void onEntityUnload(class_1297 entity, class_638 level) {
      if (entity instanceof class_1684 pearl && pearl.method_24921() instanceof class_1657 owner) {
         LATEST_PEARLS.remove(owner.method_5667(), pearl);
      }
   }

   public static boolean onClientPreAttack(class_310 client, class_1657 player, int clickCount) {
      if (client.field_1687 != null && player == client.field_1724 && !PETS.isEmpty()) {
         float partialTick = client.method_61966().method_60637(false);
         class_243 start = player.method_5836(partialTick);
         double reach = 4.5;
         class_243 end = start.method_1019(player.method_5828(partialTick).method_1021(reach));
         com.ilyu2.kinetica.PlaytesterCrystalCosmetic.PetState closestPet = null;
         double closestDistance = Double.POSITIVE_INFINITY;
         float interpolation = (float)Math.max(0.0, Math.min(1.0, physicsAccumulator / 0.008333333333333333));

         for (com.ilyu2.kinetica.PlaytesterCrystalCosmetic.PetState pet : PETS.values()) {
            class_243 position = pet.previousPosition.method_35590(pet.position, interpolation);
            double size = 0.125 * com.ilyu2.kinetica.CombatState.playtesterCrystalSize;
            class_238 bounds = new class_238(position, position).method_1014(size * 1.15);
            Optional<class_243> hit = bounds.method_992(start, end);
            if (!hit.isEmpty()) {
               double hitDistance = start.method_1025(hit.get());
               if (hitDistance < closestDistance) {
                  closestDistance = hitDistance;
                  closestPet = pet;
               }
            }
         }

         if (closestPet == null) {
            return false;
         } else {
            if (client.field_1765 != null && client.field_1765.method_17783() == class_240.field_1332) {
               double blockDistance = start.method_1025(client.field_1765.method_17784());
               if (blockDistance < closestDistance) {
                  return false;
               }
            }

            long now = System.nanoTime();
            if (now - lastPunchAt < 180000000L) {
               return false;
            } else {
               lastPunchAt = now;
               double sensitivity = com.ilyu2.kinetica.CombatState.playtesterExplosionSensitivity;
               if (sensitivity > 0.0) {
                  class_243 look = player.method_5828(partialTick);
                  class_243 horizontal = new class_243(look.field_1352, 0.0, look.field_1350);
                  if (horizontal.method_1027() < 1.0E-6) {
                     horizontal = new class_243(0.0, 0.0, 1.0);
                  } else {
                     horizontal = horizontal.method_1029();
                  }

                  class_243 sideways = new class_243(-horizontal.field_1350, 0.0, horizontal.field_1352).method_1021(nextPunchSide ? 1.0 : -1.0);
                  nextPunchSide = !nextPunchSide;
                  class_243 punchImpulse = look.method_1029()
                     .method_1021(8.0 * sensitivity)
                     .method_1019(sideways.method_1021(2.2 * sensitivity))
                     .method_1031(0.0, 0.25 * sensitivity, 0.0);
                  closestPet.velocity = closestPet.velocity.method_1019(punchImpulse);
               }

               class_243 hitPosition = closestPet.previousPosition.method_35590(closestPet.position, interpolation);
               if (com.ilyu2.kinetica.CombatState.playtesterComboCounterEnabled) {
                  if (now - closestPet.lastPunchAt > 1200000000L) {
                     closestPet.punchCombo = 1;
                  } else {
                     closestPet.punchCombo++;
                  }

                  closestPet.lastPunchAt = now;
                  COMBO_LABELS.add(
                     new com.ilyu2.kinetica.PlaytesterCrystalCosmetic.ComboLabel(
                        hitPosition.method_1031(0.0, 0.45, 0.0), closestPet.punchCombo, now + 1200000000L, now
                     )
                  );
               }

               if (com.ilyu2.kinetica.CombatState.playtesterCrystalCritSound && client.field_1687 != null) {
                  client.field_1687
                     .method_8486(
                        hitPosition.field_1352,
                        hitPosition.field_1351,
                        hitPosition.field_1350,
                        class_3417.field_15016,
                        class_3419.field_15248,
                        0.8F,
                        1.0F,
                        false
                     );
               }

               return false;
            }
         }
      } else {
         return false;
      }
   }

   public static void onExplosion(class_243 center, float blastRadius) {
      float sensitivity = com.ilyu2.kinetica.CombatState.playtesterExplosionSensitivity;
      if (!(sensitivity <= 0.0F)) {
         double radius = Math.max(3.0, blastRadius * 2.5 + 1.0);
         double radiusSquared = radius * radius;
         double strengthScale = Math.max(0.5, Math.min(2.0, blastRadius / 2.0));

         for (com.ilyu2.kinetica.PlaytesterCrystalCosmetic.PetState pet : PETS.values()) {
            class_243 away = pet.position.method_1020(center);
            double distanceSquared = away.method_1027();
            if (!(distanceSquared >= radiusSquared)) {
               double distance = Math.sqrt(distanceSquared);
               if (distance < 1.0E-6) {
                  away = new class_243(0.0, 1.0, 0.0);
               } else {
                  away = away.method_1021(1.0 / distance);
               }

               double falloff = 1.0 - distance / radius;
               pet.velocity = pet.velocity
                  .method_1019(away.method_1021((4.0 + falloff * 7.0) * strengthScale * sensitivity))
                  .method_1031(0.0, (2.0 + falloff * 4.0) * strengthScale * sensitivity, 0.0);
            }
         }
      }
   }

   public static void render(WorldRenderContext context) {
      class_310 client = class_310.method_1551();
      if (client.field_1687 != null && !PETS.isEmpty()) {
         long now = System.nanoTime();
         if (lastPhysicsNanos == 0L) {
            lastPhysicsNanos = now;
         }

         float partialTick = client.method_61966().method_60637(false);

         for (com.ilyu2.kinetica.PlaytesterCrystalCosmetic.PetState pet : PETS.values()) {
            if (pet.owner != null) {
               pet.ownerPosition = pet.owner.method_30950(partialTick);
               pet.ownerHeight = pet.owner.method_17682();
            }

            if (pet.pearlTarget != null && !pet.pearlTarget.method_31481()) {
               pet.pearlPosition = pet.pearlTarget.method_30950(partialTick).method_1031(0.0, 0.2, 0.0);
            } else {
               pet.pearlTarget = null;
               pet.pearlPosition = null;
            }
         }

         launchSparringCrystals(now);
         physicsAccumulator = physicsAccumulator + Math.min((now - lastPhysicsNanos) / 1.0E9, 0.1);
         lastPhysicsNanos = now;

         int steps;
         for (steps = 0; physicsAccumulator >= 0.008333333333333333 && steps < 12; steps++) {
            simulationSeconds += 0.008333333333333333;

            for (com.ilyu2.kinetica.PlaytesterCrystalCosmetic.PetState pet : PETS.values()) {
               pet.update(0.008333333333333333, simulationSeconds);
            }

            physicsAccumulator -= 0.008333333333333333;
         }

         if (steps == 12 && physicsAccumulator >= 0.008333333333333333) {
            physicsAccumulator %= 0.008333333333333333;
         }

         float interpolation = (float)(physicsAccumulator / 0.008333333333333333);
         class_11658 worldState = context.worldState();
         if (worldState != null) {
            class_12075 cameraState = worldState.field_63082;
            if (cameraState != null && cameraState.field_63079 && cameraState.field_63078 != null) {
               COMBO_LABELS.removeIf(labelx -> labelx.expiresAt <= now);
               class_243 cameraPosition = cameraState.field_63078;
               class_4587 matrices = context.matrices();
               class_898 dispatcher = client.method_1561();

               for (com.ilyu2.kinetica.PlaytesterCrystalCosmetic.PetState pet : PETS.values()) {
                  class_243 position = pet.previousPosition.method_35590(pet.position, interpolation);
                  pet.crystal.method_33574(position);
                  pet.crystal.method_22862();
                  pet.crystal.method_5834(com.ilyu2.kinetica.CombatState.playtesterCrystalGlow);
                  pet.crystal.field_6012 = (int)client.field_1687.method_75260();
                  pet.crystal.field_7034 = pet.crystal.field_6012;
                  class_10017 renderState = dispatcher.method_72977(pet.crystal, partialTick);
                  matrices.method_22903();
                  float size = 0.125F * com.ilyu2.kinetica.CombatState.playtesterCrystalSize;
                  matrices.method_22905(size, size, size);
                  dispatcher.method_72976(
                     renderState,
                     cameraState,
                     (position.field_1352 - cameraPosition.field_1352) / size,
                     (position.field_1351 - cameraPosition.field_1351) / size,
                     (position.field_1350 - cameraPosition.field_1350) / size,
                     matrices,
                     context.commandQueue()
                  );
                  matrices.method_22909();
               }

               for (com.ilyu2.kinetica.PlaytesterCrystalCosmetic.ComboLabel label : COMBO_LABELS) {
                  matrices.method_22903();
                  matrices.method_22904(
                     label.position.field_1352 - cameraPosition.field_1352,
                     label.position.field_1351 - cameraPosition.field_1351,
                     label.position.field_1350 - cameraPosition.field_1350
                  );
                  int color = comboColor(label, now);
                  class_2561 text = class_2561.method_43470("x" + label.combo).method_10862(class_2583.field_24360.method_36139(color).method_10982(true));
                  context.commandQueue().method_73482(matrices, class_243.field_1353, 0, text, false, 0, 0.0, cameraState);
                  matrices.method_22909();
               }
            }
         }
      }
   }

   private static void launchSparringCrystals(long now) {
      for (com.ilyu2.kinetica.PlaytesterCrystalCosmetic.PetState pet : PETS.values()) {
         com.ilyu2.kinetica.PlaytesterCrystalCosmetic.PetState opponent = pet.battleOpponent;
         if (opponent != null
            && pet.owner.method_5667().compareTo(opponent.owner.method_5667()) < 0
            && !(pet.position.method_1025(opponent.position) > 9.610000000000001)
            && now - Math.max(pet.lastBattleStrikeAt, opponent.lastBattleStrikeAt) >= 850000000L) {
            class_243 away = pet.position.method_1020(opponent.position);
            if (away.method_1027() < 1.0E-6) {
               away = pet.battleTarget.method_1020(opponent.battleTarget);
            }

            away = away.method_1029();
            pet.velocity = pet.velocity.method_1019(away.method_1021(6.0)).method_1031(0.0, 1.6, 0.0);
            opponent.velocity = opponent.velocity.method_1019(away.method_1021(-6.0)).method_1031(0.0, 1.6, 0.0);
            pet.lastBattleStrikeAt = now;
            opponent.lastBattleStrikeAt = now;
         }
      }
   }

   private static int comboColor(com.ilyu2.kinetica.PlaytesterCrystalCosmetic.ComboLabel label, long now) {
      if (com.ilyu2.kinetica.CombatState.playtesterComboRainbow) {
         float hue = (float)((now - label.createdAt) / 1.5E9 % 1.0);
         return Color.HSBtoRGB(hue, 0.85F, 1.0F) & 16777215;
      } else {
         String hex = com.ilyu2.kinetica.CombatState.playtesterComboHexColor;

         try {
            return Integer.parseInt(hex.startsWith("#") ? hex.substring(1) : hex, 16);
         } catch (NumberFormatException var5) {
            return 16777215;
         }
      }
   }

   private static void refreshAuthorizedUsers() {
      if (FETCH_IN_PROGRESS.compareAndSet(false, true)) {
         nextRefreshAt = System.nanoTime() + Duration.ofMinutes(1L).toNanos();
         HttpRequest request = HttpRequest.newBuilder(PLAYTESTERS_URI)
            .timeout(Duration.ofSeconds(10L))
            .header("Accept", "text/plain")
            .header("User-Agent", "Kinetica-Mod")
            .GET()
            .build();
         HTTP_CLIENT.sendAsync(request, BodyHandlers.ofString(StandardCharsets.UTF_8)).whenComplete((response, error) -> {
            try {
               if (error != null) {
                  authorizedUsers = Set.of();
                  LOGGER.warn("Could not read the GitHub playtester list; the cosmetic is disabled until it can be verified.", error);
                  return;
               }

               if (response.statusCode() == 200) {
                  authorizedUsers = parseAuthorizedUsers(response.body());
                  nextRefreshAt = System.nanoTime() + Duration.ofMinutes(5L).toNanos();
                  return;
               }

               authorizedUsers = Set.of();
               LOGGER.warn("GitHub returned HTTP {} for the playtester list; the cosmetic is disabled until it can be verified.", response.statusCode());
            } finally {
               FETCH_IN_PROGRESS.set(false);
            }
         });
      }
   }

   private static Set<UUID> parseAuthorizedUsers(String contents) {
      Set<UUID> users = new HashSet<>();

      for (String line : contents.split("\\R")) {
         Matcher matcher = USER_ENTRY.matcher(line);
         if (matcher.matches()) {
            try {
               users.add(UUID.fromString(matcher.group(1)));
            } catch (IllegalArgumentException var8) {
            }
         }
      }

      return Set.copyOf(users);
   }

   private static double phaseFor(UUID playerId) {
      return (playerId.hashCode() & 65535) / 65535.0 * Math.PI * 2.0;
   }

   @Environment(EnvType.CLIENT)
   private static final class BattleState {
      private final long startedAt;
      private long nextClashAt;
      private long lastHitAt;
      private int combo;
      private int burstHitsRemaining;
      private boolean firstAttacksNext = true;
      private boolean burstAttackerFirst = true;
      private boolean inCombat;

      private BattleState(long now) {
         this.startedAt = now;
         this.nextClashAt = now + 900000000L;
      }
   }

   @Environment(EnvType.CLIENT)
   private record ComboLabel(class_243 position, int combo, long expiresAt, long createdAt) {
   }

   @Environment(EnvType.CLIENT)
   private static final class PetState {
      private class_1657 owner;
      private class_243 ownerPosition;
      private float ownerHeight;
      private class_1684 pearlTarget;
      private class_243 pearlPosition;
      private class_243 battleTarget;
      private com.ilyu2.kinetica.PlaytesterCrystalCosmetic.PetState battleOpponent;
      private com.ilyu2.kinetica.PlaytesterCrystalCosmetic.BattleState battleState;
      private final class_1511 crystal;
      private class_243 previousPosition;
      private class_243 position;
      private class_243 velocity = class_243.field_1353;
      private final double phase;
      private int punchCombo;
      private long lastPunchAt;
      private long lastBattleStrikeAt;
      private long combatActiveUntil;
      private boolean inCombat;
      private boolean fleeing;

      private PetState(class_1657 owner, class_243 initialPosition, double phase) {
         this.owner = owner;
         this.ownerPosition = owner.method_73189();
         this.ownerHeight = owner.method_17682();
         this.crystal = new class_1511(owner.method_73183(), initialPosition.field_1352, initialPosition.field_1351, initialPosition.field_1350);
         this.crystal.method_6839(false);
         this.previousPosition = initialPosition;
         this.position = initialPosition;
         this.phase = phase;
      }

      private void update(double delta, double time) {
         this.previousPosition = this.position;
         class_243 target;
         if (this.fleeing) {
            class_243 look = this.owner.method_5828(1.0F);
            class_243 behind = new class_243(-look.field_1352, 0.0, -look.field_1350);
            if (behind.method_1027() < 1.0E-6) {
               behind = new class_243(0.0, 0.0, 1.0);
            } else {
               behind = behind.method_1029();
            }

            target = this.ownerPosition.method_1019(behind.method_1021(7.0)).method_1031(0.0, this.ownerHeight + 2.5, 0.0);
         } else if (this.pearlTarget != null) {
            target = this.pearlPosition;
         } else if (this.battleTarget != null) {
            target = this.battleTarget;
         } else {
            double orbit = time * 1.4 * com.ilyu2.kinetica.CombatState.playtesterOrbitSpeed + this.phase;
            double bob = Math.sin(time * 2.1 + this.phase) * 0.12;
            target = this.ownerPosition
               .method_1031(
                  Math.cos(orbit) * 0.62 * com.ilyu2.kinetica.CombatState.playtesterOrbitDistance,
                  this.ownerHeight + 0.24 + bob,
                  Math.sin(orbit) * 0.62 * com.ilyu2.kinetica.CombatState.playtesterOrbitDistance
               );
         }

         double distance = target.method_1022(this.position);
         double stiffness = 20.0 + 32.0 * (1.0 - Math.exp(-distance / 12.0));
         class_243 acceleration = target.method_1020(this.position).method_1021(stiffness).method_1020(this.velocity.method_1021(1.35 * Math.sqrt(stiffness)));
         if (this.pearlTarget == null) {
            acceleration = acceleration.method_1031(0.0, (target.field_1351 - this.position.field_1351) * 32.0 - this.velocity.field_1351 * 12.0, 0.0);
         }

         this.velocity = this.velocity.method_1019(acceleration.method_1021(delta));
         this.position = this.position.method_1019(this.velocity.method_1021(delta));
      }
   }
}
