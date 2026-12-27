package com.ilyu2.kinetica;

import com.mojang.blaze3d.vertex.PoseStack;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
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
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Environment(EnvType.CLIENT)
public final class PlaytesterDragonCosmetic {
    private static final Logger LOGGER = LoggerFactory.getLogger("Kinetica/PlaytesterDragon");
    private static final URI DRAGON_URI = URI.create(
        "https://raw.githubusercontent.com/fur-cord/Kinetica-ByJam/main/dragon.json"
    );
    private static final Pattern USER_ENTRY = Pattern.compile(
        "^\\s*[^=\\r\\n]+\\s*=\\s*([0-9a-fA-F-]{36})\\s*$"
    );
    private static final HttpClient HTTP_CLIENT = HttpClient.newBuilder()
        .connectTimeout(Duration.ofSeconds(10))
        .build();
    private static final Map<UUID, DragonPet> PETS = new HashMap<>();
    private static final AtomicBoolean FETCH_IN_PROGRESS = new AtomicBoolean();
    private static volatile Set<UUID> authorizedUsers = Set.of();
    private static volatile long nextRefreshAt;
    private static net.minecraft.client.multiplayer.ClientLevel currentLevel;
    private static long lastUpdateNanos;
    private static double simulationSeconds;
    private static double physicsAccumulator;
    private static final double PHYSICS_STEP = 1.0 / 60.0;

    private PlaytesterDragonCosmetic() {
    }

    public static void initialize() {
        refreshAuthorizedUsers();
    }

    public static void tick(Minecraft client) {
        long now = System.nanoTime();
        if (now >= nextRefreshAt) {
            refreshAuthorizedUsers();
        }
        if (client.level != currentLevel) {
            PETS.clear();
            currentLevel = client.level;
            lastUpdateNanos = now;
            physicsAccumulator = 0.0;
        }
        if (client.level == null) {
            return;
        }

        Set<UUID> activePlayers = new HashSet<>();
        for (Player player : client.level.players()) {
            UUID id = player.getUUID();
            if (!authorizedUsers.contains(id)) {
                continue;
            }
            activePlayers.add(id);
            DragonPet pet = PETS.computeIfAbsent(id, ignored -> new DragonPet(
                player,
                client.level,
                player.position().add(0.0, player.getBbHeight() + 1.0, 0.0),
                phaseFor(id)
            ));
            pet.owner = player;
            if (player.hurtTime > 0) {
                pet.combatActiveUntil = now + 2_500_000_000L;
            }
            boolean inCombat = now < pet.combatActiveUntil
                || (player == client.player && CombatState.isCombatActive());
            pet.fleeing = player == client.player
                && CombatState.playtesterCrystalFleeInCombat
                && inCombat;
            pet.ownerPosition = player.position();
            pet.ownerHeight = player.getBbHeight();
        }
        PETS.keySet().retainAll(activePlayers);

    }

    public static void render(WorldRenderContext context) {
        Minecraft client = Minecraft.getInstance();
        if (client.level == null || PETS.isEmpty()) {
            return;
        }
        var worldState = context.worldState();
        if (worldState == null) {
            return;
        }
        CameraRenderState camera = worldState.cameraRenderState;
        if (camera == null || !camera.initialized || camera.pos == null) {
            return;
        }

        float partialTick = client.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        long now = System.nanoTime();
        if (lastUpdateNanos == 0L) {
            lastUpdateNanos = now;
        }
        for (DragonPet pet : PETS.values()) {
            pet.ownerPosition = pet.owner.getPosition(partialTick);
            pet.ownerHeight = pet.owner.getBbHeight();
        }
        physicsAccumulator += Math.min(Math.max((now - lastUpdateNanos) / 1.0E9, 0.0), 0.1);
        lastUpdateNanos = now;
        int steps = 0;
        while (physicsAccumulator >= PHYSICS_STEP && steps < 12) {
            simulationSeconds += PHYSICS_STEP;
            for (DragonPet pet : PETS.values()) {
                pet.update(PHYSICS_STEP, simulationSeconds);
            }
            physicsAccumulator -= PHYSICS_STEP;
            steps++;
        }
        if (steps == 12 && physicsAccumulator >= PHYSICS_STEP) {
            physicsAccumulator %= PHYSICS_STEP;
        }
        float interpolation = (float)(physicsAccumulator / PHYSICS_STEP);
        Vec3 cameraPosition = camera.pos;
        PoseStack matrices = context.matrices();
        var dispatcher = client.getEntityRenderDispatcher();
        for (DragonPet pet : PETS.values()) {
            Vec3 position = pet.previousPosition.lerp(pet.position, interpolation);
            pet.dragon.setPos(position);
            float yaw = pet.previousYaw + Mth.wrapDegrees(pet.yaw - pet.previousYaw) * interpolation;
            pet.dragon.setYRot(yaw);
            pet.dragon.setOldPosAndRot();
            pet.dragon.tickCount = (int)client.level.getGameTime();
            pet.dragon.oFlapTime = pet.previousFlapTime;
            pet.dragon.flapTime = pet.flapTime;
            EntityRenderState state = dispatcher.extractEntity(pet.dragon, partialTick);

            matrices.pushPose();
            float scale = 0.055f * CombatState.playtesterDragonSize;
            matrices.scale(scale, scale, scale);
            dispatcher.submit(
                state,
                camera,
                (position.x - cameraPosition.x) / scale,
                (position.y - cameraPosition.y) / scale,
                (position.z - cameraPosition.z) / scale,
                matrices,
                context.commandQueue()
            );
            matrices.popPose();
        }
    }

    private static void refreshAuthorizedUsers() {
        if (!FETCH_IN_PROGRESS.compareAndSet(false, true)) {
            return;
        }
        nextRefreshAt = System.nanoTime() + Duration.ofMinutes(1).toNanos();
        HttpRequest request = HttpRequest.newBuilder(DRAGON_URI)
            .timeout(Duration.ofSeconds(10))
            .header("Accept", "text/plain")
            .header("User-Agent", "Kinetica-Mod")
            .GET()
            .build();

        HTTP_CLIENT.sendAsync(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8))
            .whenComplete((response, error) -> {
                try {
                    if (error != null) {
                        authorizedUsers = Set.of();
                        LOGGER.warn("Could not read the GitHub dragon list; the cosmetic is disabled until it can be verified.", error);
                    } else if (response.statusCode() != 200) {
                        authorizedUsers = Set.of();
                        LOGGER.warn("GitHub returned HTTP {} for the dragon list; the cosmetic is disabled until it can be verified.", response.statusCode());
                    } else {
                        authorizedUsers = parseAuthorizedUsers(response.body());
                        nextRefreshAt = System.nanoTime() + Duration.ofMinutes(5).toNanos();
                    }
                } finally {
                    FETCH_IN_PROGRESS.set(false);
                }
            });
    }

    private static Set<UUID> parseAuthorizedUsers(String contents) {
        Set<UUID> users = new HashSet<>();
        for (String line : contents.split("\\R")) {
            Matcher matcher = USER_ENTRY.matcher(line);
            if (!matcher.matches()) {
                continue;
            }
            try {
                users.add(UUID.fromString(matcher.group(1)));
            } catch (IllegalArgumentException ignored) {
                // Invalid UUIDs cannot authorize the dragon cosmetic.
            }
        }
        return Set.copyOf(users);
    }

    private static double phaseFor(UUID playerId) {
        return (playerId.hashCode() & 0xFFFF) / 65535.0 * Math.PI * 2.0;
    }

    private static final class DragonPet {
        private Player owner;
        private final EnderDragon dragon;
        private Vec3 ownerPosition;
        private float ownerHeight;
        private Vec3 previousPosition;
        private Vec3 position;
        private Vec3 velocity = Vec3.ZERO;
        private final double phase;
        private long combatActiveUntil;
        private boolean fleeing;
        private float yaw;
        private float previousYaw;
        private float previousFlapTime;
        private float flapTime;

        private DragonPet(Player owner, net.minecraft.world.level.Level level, Vec3 position, double phase) {
            this.owner = owner;
            this.ownerPosition = owner.position();
            this.ownerHeight = owner.getBbHeight();
            this.dragon = new EnderDragon(EntityType.ENDER_DRAGON, level);
            this.dragon.setNoAi(true);
            this.dragon.setPos(position);
            this.previousPosition = position;
            this.position = position;
            this.phase = phase;
            for (int sample = 0; sample < 64; sample++) {
                this.dragon.flightHistory.record(position.y, yaw);
            }
        }

        private void update(double delta, double time) {
            previousPosition = position;
            previousYaw = yaw;
            previousFlapTime = flapTime;
            double orbit = time * 0.65 * CombatState.playtesterDragonFlightSpeed + phase;
            Vec3 target;
            if (fleeing) {
                Vec3 look = owner.getViewVector(1.0f);
                Vec3 behind = new Vec3(-look.x, 0.0, -look.z);
                if (behind.lengthSqr() < 1.0E-6) {
                    behind = new Vec3(0.0, 0.0, 1.0);
                } else {
                    behind = behind.normalize();
                }
                target = ownerPosition.add(behind.scale(7.0 * CombatState.playtesterDragonOrbitDistance))
                    .add(0.0, ownerHeight + 3.5, 0.0);
            } else {
                double radius = 2.4 * CombatState.playtesterDragonOrbitDistance;
                target = ownerPosition.add(
                    Math.cos(orbit) * radius,
                    ownerHeight + 1.0 + Math.sin(orbit * 2.0) * 0.8,
                    Math.sin(orbit * 0.5) * radius
                );
            }
            double spring = (fleeing ? 7.0 : 4.2) * CombatState.playtesterDragonFlightSpeed;
            Vec3 acceleration = target.subtract(position).scale(spring)
                .subtract(velocity.scale(fleeing ? 4.2 : 2.8));
            velocity = velocity.add(acceleration.scale(delta));
            position = position.add(velocity.scale(delta));

            if (velocity.horizontalDistanceSqr() > 1.0E-5) {
                float targetYaw = (float)Math.toDegrees(Math.atan2(velocity.x, -velocity.z));
                yaw += Mth.clamp(Mth.wrapDegrees(targetYaw - yaw), (float)(-100.0 * delta), (float)(100.0 * delta));
            }
            dragon.setYRot(yaw);
            dragon.setPos(position);
            dragon.flightHistory.record(position.y, yaw);
            double flightSpeed = velocity.length();
            flapTime += (float)(delta * (1.8 + Math.min(flightSpeed, 8.0) * 0.22));
        }
    }
}
