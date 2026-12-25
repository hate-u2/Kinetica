package com.ilyu2.kinetica;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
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
import net.minecraft.class_1299;
import net.minecraft.class_1510;
import net.minecraft.class_1657;
import net.minecraft.class_1937;
import net.minecraft.class_243;
import net.minecraft.class_310;
import net.minecraft.class_3532;
import net.minecraft.class_4587;
import net.minecraft.class_638;
import net.minecraft.class_898;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Environment(EnvType.CLIENT)
public final class PlaytesterDragonCosmetic {
   private static final Logger LOGGER = LoggerFactory.getLogger("Kinetica/PlaytesterDragon");
   private static final URI DRAGON_URI = URI.create("https://raw.githubusercontent.com/fur-cord/Kinetica-ByJam/main/dragon.json");
   private static final Pattern USER_ENTRY = Pattern.compile("^\\s*[^=\\r\\n]+\\s*=\\s*([0-9a-fA-F-]{36})\\s*$");
   private static final HttpClient HTTP_CLIENT = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10L)).build();
   private static final Map<UUID, com.ilyu2.kinetica.PlaytesterDragonCosmetic.DragonPet> PETS = new HashMap<>();
   private static final AtomicBoolean FETCH_IN_PROGRESS = new AtomicBoolean();
   private static volatile Set<UUID> authorizedUsers = Set.of();
   private static volatile long nextRefreshAt;
   private static class_638 currentLevel;
   private static long lastUpdateNanos;
   private static double simulationSeconds;
   private static double physicsAccumulator;
   private static final double PHYSICS_STEP = 0.016666666666666666;

   private PlaytesterDragonCosmetic() {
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
         currentLevel = client.field_1687;
         lastUpdateNanos = now;
         physicsAccumulator = 0.0;
      }

      if (client.field_1687 != null) {
         Set<UUID> activePlayers = new HashSet<>();

         for (class_1657 player : client.field_1687.method_18456()) {
            UUID id = player.method_5667();
            if (authorizedUsers.contains(id)) {
               activePlayers.add(id);
               com.ilyu2.kinetica.PlaytesterDragonCosmetic.DragonPet pet = PETS.computeIfAbsent(
                  id,
                  ignored -> new com.ilyu2.kinetica.PlaytesterDragonCosmetic.DragonPet(
                     player, client.field_1687, player.method_73189().method_1031(0.0, player.method_17682() + 1.0, 0.0), phaseFor(id)
                  )
               );
               pet.owner = player;
               if (player.field_6235 > 0) {
                  pet.combatActiveUntil = now + 2500000000L;
               }

               boolean inCombat = now < pet.combatActiveUntil || player == client.field_1724 && com.ilyu2.kinetica.CombatState.isCombatActive();
               pet.fleeing = player == client.field_1724 && com.ilyu2.kinetica.CombatState.playtesterCrystalFleeInCombat && inCombat;
               pet.ownerPosition = player.method_73189();
               pet.ownerHeight = player.method_17682();
            }
         }

         PETS.keySet().retainAll(activePlayers);
      }
   }

   public static void render(WorldRenderContext context) {
      class_310 client = class_310.method_1551();
      if (client.field_1687 != null && !PETS.isEmpty()) {
         class_11658 worldState = context.worldState();
         if (worldState != null) {
            class_12075 camera = worldState.field_63082;
            if (camera != null && camera.field_63079 && camera.field_63078 != null) {
               float partialTick = client.method_61966().method_60637(false);
               long now = System.nanoTime();
               if (lastUpdateNanos == 0L) {
                  lastUpdateNanos = now;
               }

               for (com.ilyu2.kinetica.PlaytesterDragonCosmetic.DragonPet pet : PETS.values()) {
                  pet.ownerPosition = pet.owner.method_30950(partialTick);
                  pet.ownerHeight = pet.owner.method_17682();
               }

               physicsAccumulator = physicsAccumulator + Math.min(Math.max((now - lastUpdateNanos) / 1.0E9, 0.0), 0.1);
               lastUpdateNanos = now;

               int steps;
               for (steps = 0; physicsAccumulator >= 0.016666666666666666 && steps < 12; steps++) {
                  simulationSeconds += 0.016666666666666666;

                  for (com.ilyu2.kinetica.PlaytesterDragonCosmetic.DragonPet pet : PETS.values()) {
                     pet.update(0.016666666666666666, simulationSeconds);
                  }

                  physicsAccumulator -= 0.016666666666666666;
               }

               if (steps == 12 && physicsAccumulator >= 0.016666666666666666) {
                  physicsAccumulator %= 0.016666666666666666;
               }

               float interpolation = (float)(physicsAccumulator / 0.016666666666666666);
               class_243 cameraPosition = camera.field_63078;
               class_4587 matrices = context.matrices();
               class_898 dispatcher = client.method_1561();

               for (com.ilyu2.kinetica.PlaytesterDragonCosmetic.DragonPet pet : PETS.values()) {
                  class_243 position = pet.previousPosition.method_35590(pet.position, interpolation);
                  pet.dragon.method_33574(position);
                  float yaw = pet.previousYaw + class_3532.method_15393(pet.yaw - pet.previousYaw) * interpolation;
                  pet.dragon.method_36456(yaw);
                  pet.dragon.method_22862();
                  pet.dragon.field_6012 = (int)client.field_1687.method_75260();
                  pet.dragon.field_7019 = pet.previousFlapTime;
                  pet.dragon.field_7030 = pet.flapTime;
                  class_10017 state = dispatcher.method_72977(pet.dragon, partialTick);
                  matrices.method_22903();
                  float scale = 0.055F * com.ilyu2.kinetica.CombatState.playtesterDragonSize;
                  matrices.method_22905(scale, scale, scale);
                  dispatcher.method_72976(
                     state,
                     camera,
                     (position.field_1352 - cameraPosition.field_1352) / scale,
                     (position.field_1351 - cameraPosition.field_1351) / scale,
                     (position.field_1350 - cameraPosition.field_1350) / scale,
                     matrices,
                     context.commandQueue()
                  );
                  matrices.method_22909();
               }
            }
         }
      }
   }

   private static void refreshAuthorizedUsers() {
      if (FETCH_IN_PROGRESS.compareAndSet(false, true)) {
         nextRefreshAt = System.nanoTime() + Duration.ofMinutes(1L).toNanos();
         HttpRequest request = HttpRequest.newBuilder(DRAGON_URI)
            .timeout(Duration.ofSeconds(10L))
            .header("Accept", "text/plain")
            .header("User-Agent", "Kinetica-Mod")
            .GET()
            .build();
         HTTP_CLIENT.sendAsync(request, BodyHandlers.ofString(StandardCharsets.UTF_8)).whenComplete((response, error) -> {
            try {
               if (error != null) {
                  authorizedUsers = Set.of();
                  LOGGER.warn("Could not read the GitHub dragon list; the cosmetic is disabled until it can be verified.", error);
               } else if (response.statusCode() != 200) {
                  authorizedUsers = Set.of();
                  LOGGER.warn("GitHub returned HTTP {} for the dragon list; the cosmetic is disabled until it can be verified.", response.statusCode());
               } else {
                  authorizedUsers = parseAuthorizedUsers(response.body());
                  nextRefreshAt = System.nanoTime() + Duration.ofMinutes(5L).toNanos();
               }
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
   private static final class DragonPet {
      private class_1657 owner;
      private final class_1510 dragon;
      private class_243 ownerPosition;
      private float ownerHeight;
      private class_243 previousPosition;
      private class_243 position;
      private class_243 velocity = class_243.field_1353;
      private final double phase;
      private long combatActiveUntil;
      private boolean fleeing;
      private float yaw;
      private float previousYaw;
      private float previousFlapTime;
      private float flapTime;

      private DragonPet(class_1657 owner, class_1937 level, class_243 position, double phase) {
         this.owner = owner;
         this.ownerPosition = owner.method_73189();
         this.ownerHeight = owner.method_17682();
         this.dragon = new class_1510(class_1299.field_6116, level);
         this.dragon.method_5977(true);
         this.dragon.method_33574(position);
         this.previousPosition = position;
         this.position = position;
         this.phase = phase;

         for (int sample = 0; sample < 64; sample++) {
            this.dragon.field_52493.method_61483(position.field_1351, this.yaw);
         }
      }

      private void update(double delta, double time) {
         this.previousPosition = this.position;
         this.previousYaw = this.yaw;
         this.previousFlapTime = this.flapTime;
         double orbit = time * 0.65 * com.ilyu2.kinetica.CombatState.playtesterDragonFlightSpeed + this.phase;
         class_243 target;
         if (this.fleeing) {
            class_243 look = this.owner.method_5828(1.0F);
            class_243 behind = new class_243(-look.field_1352, 0.0, -look.field_1350);
            if (behind.method_1027() < 1.0E-6) {
               behind = new class_243(0.0, 0.0, 1.0);
            } else {
               behind = behind.method_1029();
            }

            target = this.ownerPosition
               .method_1019(behind.method_1021(7.0 * com.ilyu2.kinetica.CombatState.playtesterDragonOrbitDistance))
               .method_1031(0.0, this.ownerHeight + 3.5, 0.0);
         } else {
            double radius = 2.4 * com.ilyu2.kinetica.CombatState.playtesterDragonOrbitDistance;
            target = this.ownerPosition
               .method_1031(Math.cos(orbit) * radius, this.ownerHeight + 1.0 + Math.sin(orbit * 2.0) * 0.8, Math.sin(orbit * 0.5) * radius);
         }

         double spring = (this.fleeing ? 7.0 : 4.2) * com.ilyu2.kinetica.CombatState.playtesterDragonFlightSpeed;
         class_243 acceleration = target.method_1020(this.position).method_1021(spring).method_1020(this.velocity.method_1021(this.fleeing ? 4.2 : 2.8));
         this.velocity = this.velocity.method_1019(acceleration.method_1021(delta));
         this.position = this.position.method_1019(this.velocity.method_1021(delta));
         if (this.velocity.method_37268() > 1.0E-5) {
            float targetYaw = (float)Math.toDegrees(Math.atan2(this.velocity.field_1352, -this.velocity.field_1350));
            this.yaw = this.yaw + class_3532.method_15363(class_3532.method_15393(targetYaw - this.yaw), (float)(-100.0 * delta), (float)(100.0 * delta));
         }

         this.dragon.method_36456(this.yaw);
         this.dragon.method_33574(this.position);
         this.dragon.field_52493.method_61483(this.position.field_1351, this.yaw);
         double flightSpeed = this.velocity.method_1033();
         this.flapTime = this.flapTime + (float)(delta * (1.8 + Math.min(flightSpeed, 8.0) * 0.22));
      }
   }
}
