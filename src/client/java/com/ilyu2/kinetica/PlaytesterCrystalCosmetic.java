package com.ilyu2.kinetica;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.mojang.blaze3d.vertex.PoseStack;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEnderpearl;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

@Environment(EnvType.CLIENT)
public final class PlaytesterCrystalCosmetic {
    private static final Logger LOGGER = LoggerFactory.getLogger("Kinetica/PlaytesterCrystal");
    private static final URI PLAYTESTERS_URI = URI.create(
        "https://raw.githubusercontent.com/fur-cord/Kinetica-ByJam/main/playtesters.json"
    );
    private static final Pattern USER_ENTRY = Pattern.compile(
        "^\\s*[^=\\r\\n]+\\s*=\\s*([0-9a-fA-F-]{36})\\s*$"
    );
    private static final HttpClient HTTP_CLIENT = HttpClient.newBuilder()
        .connectTimeout(Duration.ofSeconds(10))
        .build();
    private static final AtomicBoolean FETCH_IN_PROGRESS = new AtomicBoolean();
    private static final Map<UUID, PetState> PETS = new HashMap<>();
    private static final Map<UUID, ThrownEnderpearl> LATEST_PEARLS = new HashMap<>();
    private static final ArrayList<ComboLabel> COMBO_LABELS = new ArrayList<>();
    private static volatile Set<UUID> authorizedUsers = Set.of();
    private static volatile long nextRefreshAt;
    private static net.minecraft.client.multiplayer.ClientLevel currentLevel;
    private static long lastPhysicsNanos;
    private static double physicsAccumulator;
    private static double simulationSeconds;
    private static final double PHYSICS_STEP = 1.0 / 120.0;
    private static long lastPunchAt;
    private static boolean nextPunchSide;

    private PlaytesterCrystalCosmetic() {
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
            LATEST_PEARLS.clear();
            currentLevel = client.level;
            lastPhysicsNanos = now;
            physicsAccumulator = 0.0;
        }
        if (client.level == null) {
            return;
        }

        Set<UUID> activePlayers = new HashSet<>();
        for (Player player : client.level.players()) {
            UUID playerId = player.getUUID();
            if (!authorizedUsers.contains(playerId)) {
                continue;
            }

            activePlayers.add(playerId);
            PetState pet = PETS.computeIfAbsent(playerId, ignored -> new PetState(
                player,
                player.position().add(0.0, player.getBbHeight() + 0.25, 0.0),
                phaseFor(playerId)
            ));
            pet.owner = player;
            if (player.hurtTime > 0) {
                pet.combatActiveUntil = now + 2_500_000_000L;
            }
            pet.inCombat = now < pet.combatActiveUntil
                || (player == client.player && CombatState.isCombatActive());
            boolean wasFleeing = pet.fleeing;
            pet.fleeing = player == client.player
                && CombatState.playtesterCrystalFleeInCombat
                && pet.inCombat;
            if (!wasFleeing && pet.fleeing) {
                Vec3 look = player.getViewVector(1.0f);
                Vec3 away = new Vec3(-look.x, 0.0, -look.z);
                if (away.lengthSqr() < 1.0E-6) {
                    away = new Vec3(0.0, 0.0, 1.0);
                } else {
                    away = away.normalize();
                }
                pet.velocity = pet.velocity.add(away.scale(5.0)).add(0.0, 1.5, 0.0);
            }
            ThrownEnderpearl pearl = LATEST_PEARLS.get(playerId);
            pet.pearlTarget = CombatState.playtesterFollowEnderPearl
                && pearl != null
                && !pearl.isRemoved()
                && pearl.level() == client.level
                    ? pearl
                    : null;
            pet.ownerPosition = player.position();
            pet.ownerHeight = player.getBbHeight();
            pet.pearlPosition = pet.pearlTarget == null
                ? null
                : pet.pearlTarget.position().add(0.0, 0.2, 0.0);
        }
        PETS.keySet().retainAll(activePlayers);
        updateSparringPairs(now);
        playSparringClashes(client, now);
    }

    private static void updateSparringPairs(long now) {
        Map<UUID, PetState> previousOpponents = new HashMap<>();
        for (PetState pet : PETS.values()) {
            if (pet.battleOpponent != null) {
                previousOpponents.put(pet.owner.getUUID(), pet.battleOpponent);
            }
        }
        List<PetState> pets = PETS.values().stream()
            .sorted(Comparator.comparing(pet -> pet.owner.getUUID()))
            .toList();
        for (PetState pet : pets) {
            pet.battleTarget = null;
            pet.battleOpponent = null;
        }

        Set<UUID> paired = new HashSet<>();
        for (int firstIndex = 0; firstIndex < pets.size(); firstIndex++) {
            PetState first = pets.get(firstIndex);
            if (paired.contains(first.owner.getUUID()) || first.fleeing || first.pearlTarget != null) {
                continue;
            }
            for (int secondIndex = firstIndex + 1; secondIndex < pets.size(); secondIndex++) {
                PetState second = pets.get(secondIndex);
                if (paired.contains(second.owner.getUUID()) || second.fleeing || second.pearlTarget != null) {
                    continue;
                }
                double distanceSquared = first.ownerPosition.distanceToSqr(second.ownerPosition);
                if (distanceSquared > 144.0) {
                    continue;
                }
                boolean playersInCombat = first.inCombat || second.inCombat;
                boolean sparringEnabled = playersInCombat
                    ? CombatState.playtesterCombatCrystalFighting
                    : CombatState.playtesterIdleCrystalFighting;
                if (!sparringEnabled) {
                    continue;
                }

                Vec3 towardSecond = second.ownerPosition.subtract(first.ownerPosition);
                Vec3 axis = new Vec3(towardSecond.x, 0.0, towardSecond.z);
                if (axis.lengthSqr() < 1.0E-6) {
                    axis = new Vec3(1.0, 0.0, 0.0);
                } else {
                    axis = axis.normalize();
                }
                Vec3 side = new Vec3(-axis.z, 0.0, axis.x);
                Vec3 midpoint = first.ownerPosition.lerp(second.ownerPosition, 0.5)
                    .add(side.scale(5.0))
                    .add(0.0, (first.ownerHeight + second.ownerHeight) * 0.5 + 0.25, 0.0);
                BattleState battle = first.battleState;
                if (previousOpponents.get(first.owner.getUUID()) != second
                    || previousOpponents.get(second.owner.getUUID()) != first
                    || battle == null
                    || battle != second.battleState) {
                    battle = new BattleState(now);
                }
                double seconds = (now - battle.startedAt) / 1.0E9;
                double angle = seconds * 3.2;
                double orbitSide = Math.sin(angle) * 0.7;
                double orbitHeight = Math.sin(angle * 1.5) * 0.35;
                first.battleTarget = midpoint
                    .subtract(axis.scale(1.15))
                    .add(side.scale(orbitSide))
                    .add(0.0, orbitHeight, 0.0);
                second.battleTarget = midpoint
                    .add(axis.scale(1.15))
                    .add(side.scale(-orbitSide))
                    .add(0.0, -orbitHeight, 0.0);
                first.battleOpponent = second;
                second.battleOpponent = first;
                first.battleState = battle;
                second.battleState = battle;
                battle.inCombat = playersInCombat;
                paired.add(first.owner.getUUID());
                paired.add(second.owner.getUUID());
                break;
            }
        }
    }

    private static void playSparringClashes(Minecraft client, long now) {
        if (client.level == null) {
            return;
        }
        for (PetState first : PETS.values()) {
            PetState second = first.battleOpponent;
            BattleState battle = first.battleState;
            if (second == null || battle == null
                || first.owner.getUUID().compareTo(second.owner.getUUID()) >= 0
                || now < battle.nextClashAt) {
                continue;
            }
            if (battle.burstHitsRemaining == 0
                && first.position.distanceToSqr(second.position) > 4.5 * 4.5) {
                continue;
            }
            if (battle.burstHitsRemaining == 0) {
                battle.burstAttackerFirst = battle.firstAttacksNext;
                battle.burstHitsRemaining = 3;
            }

            PetState attacker = battle.burstAttackerFirst ? first : second;
            PetState defender = attacker == first ? second : first;
            Vec3 towardDefender = defender.position.subtract(attacker.position);
            Vec3 horizontalDirection = new Vec3(towardDefender.x, 0.0, towardDefender.z);
            if (horizontalDirection.lengthSqr() < 1.0E-6) {
                horizontalDirection = attacker.battleTarget.subtract(defender.battleTarget);
                horizontalDirection = new Vec3(horizontalDirection.x, 0.0, horizontalDirection.z);
            }
            if (horizontalDirection.lengthSqr() < 1.0E-6) {
                horizontalDirection = new Vec3(1.0, 0.0, 0.0);
            } else {
                horizontalDirection = horizontalDirection.normalize();
            }
            if (now - battle.lastHitAt > 2_500_000_000L) {
                battle.combo = 0;
            }
            battle.combo++;
            battle.lastHitAt = now;
            double comboScale = Math.min(1.65, 1.0 + (battle.combo - 1) * 0.12);
            double knockback = (battle.inCombat ? 24.0 : 15.0) * comboScale;
            double lift = (battle.inCombat ? 3.5 : 2.2) * comboScale;
            attacker.velocity = attacker.velocity.add(horizontalDirection.scale(5.0)).add(0.0, 0.9, 0.0);
            defender.velocity = defender.velocity.add(horizontalDirection.scale(-knockback)).add(0.0, lift, 0.0);

            Vec3 impact = defender.position;
            KineticaClient.crystalPetExplosion(impact, battle.inCombat);
            if (CombatState.playtesterComboCounterEnabled) {
                COMBO_LABELS.add(new ComboLabel(
                    impact.add(0.0, 0.45, 0.0),
                    battle.combo,
                    now + 1_200_000_000L,
                    now
                ));
            }
            battle.burstHitsRemaining--;
            if (battle.burstHitsRemaining > 0) {
                battle.nextClashAt = now + 180_000_000L;
            } else {
                battle.firstAttacksNext = !battle.firstAttacksNext;
                battle.nextClashAt = now + 1_450_000_000L;
            }
        }
    }

    public static void onEntityLoad(Entity entity, ClientLevel level) {
        if (!(entity instanceof ThrownEnderpearl pearl) || !(pearl.getOwner() instanceof Player owner)) {
            return;
        }
        LATEST_PEARLS.put(owner.getUUID(), pearl);
    }

    public static void onEntityUnload(Entity entity, ClientLevel level) {
        if (!(entity instanceof ThrownEnderpearl pearl) || !(pearl.getOwner() instanceof Player owner)) {
            return;
        }
        LATEST_PEARLS.remove(owner.getUUID(), pearl);
    }

    public static boolean onClientPreAttack(Minecraft client, Player player, int clickCount) {
        if (client.level == null || player != client.player || PETS.isEmpty()) {
            return false;
        }

        float partialTick = client.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        Vec3 start = player.getEyePosition(partialTick);
        double reach = 4.5;
        Vec3 end = start.add(player.getViewVector(partialTick).scale(reach));
        PetState closestPet = null;
        double closestDistance = Double.POSITIVE_INFINITY;
        float interpolation = (float)Math.max(0.0, Math.min(1.0, physicsAccumulator / PHYSICS_STEP));

        for (PetState pet : PETS.values()) {
            Vec3 position = pet.previousPosition.lerp(pet.position, interpolation);
            double size = 0.125 * CombatState.playtesterCrystalSize;
            AABB bounds = new AABB(position, position).inflate(size * 1.15);
            var hit = bounds.clip(start, end);
            if (hit.isEmpty()) {
                continue;
            }
            double hitDistance = start.distanceToSqr(hit.get());
            if (hitDistance < closestDistance) {
                closestDistance = hitDistance;
                closestPet = pet;
            }
        }

        if (closestPet == null) {
            return false;
        }

        if (client.hitResult != null && client.hitResult.getType() == HitResult.Type.BLOCK) {
            double blockDistance = start.distanceToSqr(client.hitResult.getLocation());
            if (blockDistance < closestDistance) {
                return false;
            }
        }

        long now = System.nanoTime();
        if (now - lastPunchAt < 180_000_000L) {
            return false;
        }
        lastPunchAt = now;

        double sensitivity = CombatState.playtesterExplosionSensitivity;
        if (sensitivity > 0.0) {
            Vec3 look = player.getViewVector(partialTick);
            Vec3 horizontal = new Vec3(look.x, 0.0, look.z);
            if (horizontal.lengthSqr() < 1.0E-6) {
                horizontal = new Vec3(0.0, 0.0, 1.0);
            } else {
                horizontal = horizontal.normalize();
            }
            Vec3 sideways = new Vec3(-horizontal.z, 0.0, horizontal.x)
                .scale(nextPunchSide ? 1.0 : -1.0);
            nextPunchSide = !nextPunchSide;
            Vec3 punchImpulse = look.normalize().scale(8.0 * sensitivity)
                .add(sideways.scale(2.2 * sensitivity))
                .add(0.0, 0.25 * sensitivity, 0.0);
            closestPet.velocity = closestPet.velocity.add(punchImpulse);
        }
        Vec3 hitPosition = closestPet.previousPosition.lerp(closestPet.position, interpolation);
        if (CombatState.playtesterComboCounterEnabled) {
            if (now - closestPet.lastPunchAt > 1_200_000_000L) {
                closestPet.punchCombo = 1;
            } else {
                closestPet.punchCombo++;
            }
            closestPet.lastPunchAt = now;
            COMBO_LABELS.add(new ComboLabel(
                hitPosition.add(0.0, 0.45, 0.0),
                closestPet.punchCombo,
                now + 1_200_000_000L,
                now
            ));
        }
        if (CombatState.playtesterCrystalCritSound && client.level != null) {
            client.level.playLocalSound(
                hitPosition.x, hitPosition.y, hitPosition.z,
                SoundEvents.PLAYER_ATTACK_CRIT,
                SoundSource.PLAYERS,
                0.8f,
                1.0f,
                false
            );
        }
        return false;
    }

    public static void onExplosion(Vec3 center, float blastRadius) {
        float sensitivity = CombatState.playtesterExplosionSensitivity;
        if (sensitivity <= 0.0f) {
            return;
        }
        double radius = Math.max(3.0, blastRadius * 2.5 + 1.0);
        double radiusSquared = radius * radius;
        double strengthScale = Math.max(0.5, Math.min(2.0, blastRadius / 2.0));

        for (PetState pet : PETS.values()) {
            Vec3 away = pet.position.subtract(center);
            double distanceSquared = away.lengthSqr();
            if (distanceSquared >= radiusSquared) {
                continue;
            }

            double distance = Math.sqrt(distanceSquared);
            if (distance < 1.0E-6) {
                away = new Vec3(0.0, 1.0, 0.0);
            } else {
                away = away.scale(1.0 / distance);
            }
            double falloff = 1.0 - distance / radius;
            pet.velocity = pet.velocity
                .add(away.scale((4.0 + falloff * 7.0) * strengthScale * sensitivity))
                .add(0.0, (2.0 + falloff * 4.0) * strengthScale * sensitivity, 0.0);
        }
    }

    public static void render(WorldRenderContext context) {
        Minecraft client = Minecraft.getInstance();
        if (client.level == null || PETS.isEmpty()) {
            return;
        }

        long now = System.nanoTime();
        if (lastPhysicsNanos == 0L) {
            lastPhysicsNanos = now;
        }
        float partialTick = client.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        for (PetState pet : PETS.values()) {
            if (pet.owner != null) {
                pet.ownerPosition = pet.owner.getPosition(partialTick);
                pet.ownerHeight = pet.owner.getBbHeight();
            }
            if (pet.pearlTarget == null || pet.pearlTarget.isRemoved()) {
                pet.pearlTarget = null;
                pet.pearlPosition = null;
            } else {
                pet.pearlPosition = pet.pearlTarget.getPosition(partialTick).add(0.0, 0.2, 0.0);
            }
        }
        launchSparringCrystals(now);
        physicsAccumulator += Math.min((now - lastPhysicsNanos) / 1.0E9, 0.1);
        lastPhysicsNanos = now;
        int steps = 0;
        while (physicsAccumulator >= PHYSICS_STEP && steps < 12) {
            simulationSeconds += PHYSICS_STEP;
            for (PetState pet : PETS.values()) {
                pet.update(PHYSICS_STEP, simulationSeconds);
            }
            physicsAccumulator -= PHYSICS_STEP;
            steps++;
        }
        if (steps == 12 && physicsAccumulator >= PHYSICS_STEP) {
            physicsAccumulator %= PHYSICS_STEP;
        }

        float interpolation = (float)(physicsAccumulator / PHYSICS_STEP);
        var worldState = context.worldState();
        if (worldState == null) {
            return;
        }
        CameraRenderState cameraState = worldState.cameraRenderState;
        if (cameraState == null || !cameraState.initialized || cameraState.pos == null) {
            return;
        }
        COMBO_LABELS.removeIf(label -> label.expiresAt <= now);
        Vec3 cameraPosition = cameraState.pos;
        PoseStack matrices = context.matrices();
        var dispatcher = client.getEntityRenderDispatcher();
        for (PetState pet : PETS.values()) {
            Vec3 position = pet.previousPosition.lerp(pet.position, interpolation);
            pet.crystal.setPos(position);
            pet.crystal.setOldPosAndRot();
            pet.crystal.setGlowingTag(CombatState.playtesterCrystalGlow);
            pet.crystal.tickCount = (int)client.level.getGameTime();
            pet.crystal.time = pet.crystal.tickCount;
            EntityRenderState renderState = dispatcher.extractEntity(pet.crystal, partialTick);

            matrices.pushPose();
            float size = 0.125f * CombatState.playtesterCrystalSize;
            matrices.scale(size, size, size);
            dispatcher.submit(
                renderState,
                cameraState,
                (position.x - cameraPosition.x) / size,
                (position.y - cameraPosition.y) / size,
                (position.z - cameraPosition.z) / size,
                matrices,
                context.commandQueue()
            );
            matrices.popPose();
        }
        for (ComboLabel label : COMBO_LABELS) {
            matrices.pushPose();
            matrices.translate(
                label.position.x - cameraPosition.x,
                label.position.y - cameraPosition.y,
                label.position.z - cameraPosition.z
            );
            int color = comboColor(label, now);
            Component text = Component.literal("x" + label.combo)
                .setStyle(Style.EMPTY.withColor(color).withBold(true));
            context.commandQueue().submitNameTag(
                matrices,
                Vec3.ZERO,
                0,
                text,
                false,
                0,
                0.0,
                cameraState
            );
            matrices.popPose();
        }
    }

    private static void launchSparringCrystals(long now) {
        for (PetState pet : PETS.values()) {
            PetState opponent = pet.battleOpponent;
            if (opponent == null || pet.owner.getUUID().compareTo(opponent.owner.getUUID()) >= 0) {
                continue;
            }
            if (pet.position.distanceToSqr(opponent.position) > 3.1 * 3.1
                || now - Math.max(pet.lastBattleStrikeAt, opponent.lastBattleStrikeAt) < 850_000_000L) {
                continue;
            }

            Vec3 away = pet.position.subtract(opponent.position);
            if (away.lengthSqr() < 1.0E-6) {
                away = pet.battleTarget.subtract(opponent.battleTarget);
            }
            away = away.normalize();
            pet.velocity = pet.velocity.add(away.scale(6.0)).add(0.0, 1.6, 0.0);
            opponent.velocity = opponent.velocity.add(away.scale(-6.0)).add(0.0, 1.6, 0.0);
            pet.lastBattleStrikeAt = now;
            opponent.lastBattleStrikeAt = now;
        }
    }

    private static int comboColor(ComboLabel label, long now) {
        if (CombatState.playtesterComboRainbow) {
            float hue = (float)((now - label.createdAt) / 1_500_000_000.0 % 1.0);
            return java.awt.Color.HSBtoRGB(hue, 0.85f, 1.0f) & 0xFFFFFF;
        }
        String hex = CombatState.playtesterComboHexColor;
        try {
            return Integer.parseInt(hex.startsWith("#") ? hex.substring(1) : hex, 16);
        } catch (NumberFormatException ignored) {
            return 0xFFFFFF;
        }
    }

    private static void refreshAuthorizedUsers() {
        if (!FETCH_IN_PROGRESS.compareAndSet(false, true)) {
            return;
        }
        nextRefreshAt = System.nanoTime() + Duration.ofMinutes(1).toNanos();

        HttpRequest request = HttpRequest.newBuilder(PLAYTESTERS_URI)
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
                        LOGGER.warn("Could not read the GitHub playtester list; the cosmetic is disabled until it can be verified.", error);
                        return;
                    }
                    if (response.statusCode() != 200) {
                        authorizedUsers = Set.of();
                        LOGGER.warn("GitHub returned HTTP {} for the playtester list; the cosmetic is disabled until it can be verified.", response.statusCode());
                        return;
                    }

                    authorizedUsers = parseAuthorizedUsers(response.body());
                    nextRefreshAt = System.nanoTime() + Duration.ofMinutes(5).toNanos();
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
                // Ignore malformed entries; no non-UUID value can authorize a cosmetic.
            }
        }
        return Set.copyOf(users);
    }

    private static double phaseFor(UUID playerId) {
        return (playerId.hashCode() & 0xFFFF) / 65535.0 * Math.PI * 2.0;
    }

    private static final class PetState {
        private Player owner;
        private Vec3 ownerPosition;
        private float ownerHeight;
        private ThrownEnderpearl pearlTarget;
        private Vec3 pearlPosition;
        private Vec3 battleTarget;
        private PetState battleOpponent;
        private BattleState battleState;
        private final EndCrystal crystal;
        private Vec3 previousPosition;
        private Vec3 position;
        private Vec3 velocity = Vec3.ZERO;
        private final double phase;
        private int punchCombo;
        private long lastPunchAt;
        private long lastBattleStrikeAt;
        private long combatActiveUntil;
        private boolean inCombat;
        private boolean fleeing;

        private PetState(Player owner, Vec3 initialPosition, double phase) {
            this.owner = owner;
            this.ownerPosition = owner.position();
            this.ownerHeight = owner.getBbHeight();
            this.crystal = new EndCrystal(owner.level(), initialPosition.x, initialPosition.y, initialPosition.z);
            this.crystal.setShowBottom(false);
            this.previousPosition = initialPosition;
            this.position = initialPosition;
            this.phase = phase;
        }

        private void update(double delta, double time) {
            previousPosition = position;
            Vec3 target;
            if (fleeing) {
                Vec3 look = owner.getViewVector(1.0f);
                Vec3 behind = new Vec3(-look.x, 0.0, -look.z);
                if (behind.lengthSqr() < 1.0E-6) {
                    behind = new Vec3(0.0, 0.0, 1.0);
                } else {
                    behind = behind.normalize();
                }
                target = ownerPosition.add(behind.scale(7.0)).add(0.0, ownerHeight + 2.5, 0.0);
            } else if (pearlTarget != null) {
                target = pearlPosition;
            } else if (battleTarget != null) {
                target = battleTarget;
            } else {
                double orbit = time * 1.4 * CombatState.playtesterOrbitSpeed + phase;
                double bob = Math.sin(time * 2.1 + phase) * 0.12;
                target = ownerPosition.add(
                    Math.cos(orbit) * 0.62 * CombatState.playtesterOrbitDistance,
                    ownerHeight + 0.24 + bob,
                    Math.sin(orbit) * 0.62 * CombatState.playtesterOrbitDistance
                );
            }
            double distance = target.distanceTo(position);
            double stiffness = 20.0 + 32.0 * (1.0 - Math.exp(-distance / 12.0));
            Vec3 acceleration = target.subtract(position).scale(stiffness)
                .subtract(velocity.scale(1.35 * Math.sqrt(stiffness)));
            if (pearlTarget == null) {
                acceleration = acceleration.add(
                    0.0,
                    (target.y - position.y) * 32.0 - velocity.y * 12.0,
                    0.0
                );
            }
            velocity = velocity.add(acceleration.scale(delta));
            position = position.add(velocity.scale(delta));
        }
    }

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
            this.nextClashAt = now + 900_000_000L;
        }
    }

    private record ComboLabel(Vec3 position, int combo, long expiresAt, long createdAt) {
    }
}
