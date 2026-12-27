package com.ilyu2.kinetica;

import com.ilyu2.kinetica.CombatState;
import com.ilyu2.kinetica.EffectsScreen;
import com.ilyu2.kinetica.mixin.GameRendererAccess;
import com.ilyu2.kinetica.mixin.ParticleAccess;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.Stream;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientEntityEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.fabricmc.fabric.api.event.client.player.ClientPreAttackCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector3fc;

@Environment(value=EnvType.CLIENT)
public final class KineticaClient
implements ClientModInitializer {
    private static final Map<Integer, Float> HEALTH = new HashMap<Integer, Float>();
    private static final Map<UUID, Boolean> PLAYER_ALIVE = new HashMap<>();
    private static final Map<Integer, CrystalSnapshot> CRYSTALS = new HashMap<Integer, CrystalSnapshot>();
    private static final List<CrystalSnapshot> CRYSTAL_GHOSTS = new ArrayList<CrystalSnapshot>();
    private static final List<ExplosionWave> EXPLOSION_WAVES = new CopyOnWriteArrayList<ExplosionWave>();
    private static final List<AnchorWave> ANCHOR_WAVES = new CopyOnWriteArrayList<AnchorWave>();
    private static final List<BurstParticle> BURST_PARTICLES = new ArrayList<>();
    private static final int PARTICLE_BURST_DURATION_TICKS = 10;
    private static final double PARTICLE_BURST_MIN_REACH = 0.70;
    private static final double PLAYER_DEATH_BURST_RADIUS = 4.0;
    private static List<CrystalSnapshot> NEAR_CRYSTALS = List.of();
    private static final Map<Integer, PendingAttack> PENDING_ATTACKS = new HashMap<Integer, PendingAttack>();
    private static final Set<Integer> SEEN_CRYSTALS = new HashSet<Integer>();
    private static final Identifier COMBAT_EFFECT = Identifier.fromNamespaceAndPath((String)"kinetica", (String)"combat");
    private static final Identifier COMBAT_CLOSE_EFFECT = Identifier.fromNamespaceAndPath((String)"kinetica", (String)"combat_close");
    private static final Identifier COMBAT_FAR_EFFECT = Identifier.fromNamespaceAndPath((String)"kinetica", (String)"combat_far");
    private static final Identifier COMBAT_SOFT_EFFECT = Identifier.fromNamespaceAndPath((String)"kinetica", (String)"combat_soft");
    private static final Identifier COMBAT_FAINT_EFFECT = Identifier.fromNamespaceAndPath((String)"kinetica", (String)"combat_faint");
    private static final Identifier ANCHOR_EFFECT = Identifier.fromNamespaceAndPath((String)"kinetica", (String)"anchor");
    private static final Identifier ANCHOR_SOFT_EFFECT = Identifier.fromNamespaceAndPath((String)"kinetica", (String)"anchor_soft");
    private static final Identifier ANCHOR_FAINT_EFFECT = Identifier.fromNamespaceAndPath((String)"kinetica", (String)"anchor_faint");
    private static final Identifier PEARL_EFFECT = Identifier.fromNamespaceAndPath((String)"kinetica", (String)"pearl");
    private static final Identifier PEARL_SOFT_EFFECT = Identifier.fromNamespaceAndPath((String)"kinetica", (String)"pearl_soft");
    private static final Identifier PEARL_FAINT_EFFECT = Identifier.fromNamespaceAndPath((String)"kinetica", (String)"pearl_faint");
    private static final Identifier HEALTH_EFFECT = Identifier.fromNamespaceAndPath((String)"kinetica", (String)"health");
    private static final Identifier HEALTH_LOW_EFFECT = Identifier.fromNamespaceAndPath((String)"kinetica", (String)"health_low");
    private static final Identifier HEALTH_CRITICAL_EFFECT = Identifier.fromNamespaceAndPath((String)"kinetica", (String)"health_critical");
    private static final Identifier TOTEM_EFFECT = Identifier.fromNamespaceAndPath((String)"kinetica", (String)"totem");
    private static KeyMapping panicKey;
    private static KeyMapping settingsKey;
    private static KeyMapping swordModeKey;
    private static float previousHealth;
    private static long lastHeartbeat;
    private static long lastDamagePulseAt;
    private static boolean deathEffectActive;
    private static int deathEchoStage;
    private static Vec3 previousPlayerVelocity = Vec3.ZERO;
    private static long lastLungeEffectAt;
    private static int particleTick;
    private static long spearChargeStartedAt;
    private static boolean spearWasCharging;

    public void onInitializeClient() {
        KineticaSounds.register();
        CombatState.load();
        KeyMapping.Category category = KeyMapping.Category.register((Identifier)Identifier.fromNamespaceAndPath((String)"kinetica", (String)"main"));
        panicKey = KeyMappingHelper.registerKeyMapping((KeyMapping)new KeyMapping("key.kinetica.panic", InputConstants.Type.KEYBOARD, InputConstants.KEY_P, category));
        settingsKey = KeyMappingHelper.registerKeyMapping((KeyMapping)new KeyMapping("key.kinetica.settings", InputConstants.Type.KEYBOARD, InputConstants.KEY_O, category));
        swordModeKey = KeyMappingHelper.registerKeyMapping((KeyMapping)new KeyMapping("key.kinetica.sword_mode", InputConstants.Type.KEYBOARD, InputConstants.KEY_K, category));
        HudElementRegistry.addFirst((Identifier)Identifier.fromNamespaceAndPath((String)"kinetica", (String)"combat_overlay"), KineticaClient::renderHud);
        WorldRenderEvents.BEFORE_DEBUG_RENDER.register(KineticaClient::renderCrystalWorld);
        WorldRenderEvents.BEFORE_DEBUG_RENDER.register(SwordPvpClient::renderWorld);
        WorldRenderEvents.BEFORE_DEBUG_RENDER.register(PlaytesterCrystalCosmetic::render);
        WorldRenderEvents.BEFORE_DEBUG_RENDER.register(PlaytesterDragonCosmetic::render);
        ClientEntityEvents.ENTITY_LOAD.register(PlaytesterCrystalCosmetic::onEntityLoad);
        ClientEntityEvents.ENTITY_UNLOAD.register(PlaytesterCrystalCosmetic::onEntityUnload);
        ClientPreAttackCallback.EVENT.register(PlaytesterCrystalCosmetic::onClientPreAttack);
        ClientPreAttackCallback.EVENT.register(KineticaClient::onClientPreAttack);
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (player == Minecraft.getInstance().player) {
                SwordPvpClient.recordAttack(player, entity);
                PENDING_ATTACKS.put(entity.getId(), KineticaClient.pendingAttack(player, entity));
            }
            return InteractionResult.PASS;
        });
        ClientTickEvents.END_CLIENT_TICK.register(KineticaClient::tick);
        PlaytesterCrystalCosmetic.initialize();
        PlaytesterDragonCosmetic.initialize();
    }

    public static boolean matchesCrystalBlast(Vec3 center) {
        for (CrystalSnapshot crystal : CRYSTALS.values()) {
            if (!(crystal.position.distanceToSqr(center) <= 36.0)) continue;
            return true;
        }
        for (CrystalSnapshot crystal : CRYSTAL_GHOSTS) {
            if (!(crystal.position.distanceToSqr(center) <= 36.0)) continue;
            return true;
        }
        return false;
    }

    public static void beginDeathCinematic() {
        CombatState.beginDeath();
        deathEffectActive = true;
        deathEchoStage = 0;
    }

    public static void crystalExplosion(Vec3 center, float blastRadius) {
        float maximumRadius = Mth.clamp((float)(3.5f + blastRadius * 2.4f), (float)4.0f, (float)12.0f);
        EXPLOSION_WAVES.add(new ExplosionWave(center, System.nanoTime() + 500000000L, maximumRadius));
        while (EXPLOSION_WAVES.size() > 8) {
            EXPLOSION_WAVES.remove(0);
        }
    }

    public static void crystalPetExplosion(Vec3 center, boolean combat) {
        float maximumRadius = combat ? 2.8f : 2.0f;
        EXPLOSION_WAVES.add(new ExplosionWave(center, System.nanoTime() + 500000000L, maximumRadius));
        while (EXPLOSION_WAVES.size() > 8) {
            EXPLOSION_WAVES.remove(0);
        }
    }

    public static void anchorExplosion(Vec3 center, float blastRadius) {
        float maximumRadius = Mth.clamp((8.0f + blastRadius * 4.0f) * CombatState.settingsAnchorWaveSize, 2.0f, 36.0f);
        ANCHOR_WAVES.add(new AnchorWave(center, System.nanoTime() + 500000000L, maximumRadius));
        while (ANCHOR_WAVES.size() > 6) {
            ANCHOR_WAVES.remove(0);
        }
    }

    public static float deathBlackout() {
        return CombatState.deathBlackout();
    }

    public static void playerDamageEvent() {
        KineticaClient.applyPlayerDamagePulse(2.0f, 0.0f);
    }

    private static void applyPlayerDamagePulse(float amount, float direction) {
        long now = System.nanoTime();
        if (now - lastDamagePulseAt < 150_000_000L) {
            return;
        }
        lastDamagePulseAt = now;
        CombatState.hitTaken(amount, direction);
        SwordPvpClient.incomingDamage(amount, direction);
    }

    private static void tick(Minecraft client) {
        CombatState.tick();
        SwordPvpClient.tick(client);
        PlaytesterCrystalCosmetic.tick(client);
        PlaytesterDragonCosmetic.tick(client);
        long nowNanos = System.nanoTime();
        EXPLOSION_WAVES.removeIf(wave -> wave.expiresAt <= nowNanos);
        ANCHOR_WAVES.removeIf(wave -> wave.expiresAt <= nowNanos);
        if (client.level == null) {
            PLAYER_ALIVE.clear();
        } else {
            KineticaClient.tickPlayerDeathEffects(client);
        }
        if (client.player == null || client.level == null) {
            BURST_PARTICLES.clear();
            CombatState.maceWeaponActive = false;
            CombatState.setActiveMaceProfile(CombatState.MaceProfile.UNENCHANTED);
            previousPlayerVelocity = Vec3.ZERO;
            lastLungeUseAt = 0L;
            lastLungeEffectAt = 0L;
            spearChargeStartedAt = 0L;
            spearWasCharging = false;
            CombatState.updateSpearCharge(0.0f);
            KineticaClient.playDeathEcho(client);
            HEALTH.clear();
            CRYSTALS.clear();
            CRYSTAL_GHOSTS.clear();
            NEAR_CRYSTALS = List.of();
            SEEN_CRYSTALS.clear();
            PENDING_ATTACKS.clear();
            previousHealth = -1.0f;
            KineticaClient.updatePostEffect(client);
            return;
        }
        if (!CombatState.setupComplete && client.gui.screen() == null) {
            client.gui.setScreen(new SetupScreen(null));
        }
        var heldMace = client.player.getMainHandItem().is(Items.MACE)
            ? client.player.getMainHandItem()
            : (client.player.getOffhandItem().is(Items.MACE) ? client.player.getOffhandItem() : net.minecraft.world.item.ItemStack.EMPTY);
        var heldSpear = KineticaClient.isSpear(client.player.getMainHandItem())
            ? client.player.getMainHandItem()
            : (KineticaClient.isSpear(client.player.getOffhandItem()) ? client.player.getOffhandItem() : net.minecraft.world.item.ItemStack.EMPTY);
        CombatState.maceWeaponActive = !heldMace.isEmpty()
            || !heldSpear.isEmpty() && CombatState.settingsMaceSpearEffects;
        CombatState.setActiveMaceProfile(CombatState.profileForStack(heldMace));
        KineticaClient.detectSpearCharge(client);
        KineticaClient.detectLungeLaunch(client);
        KineticaClient.renderParticleWaves(client);
        while (panicKey.consumeClick()) {
            CombatState.panic = !CombatState.panic;
        }
        while (settingsKey.consumeClick()) {
            client.gui.setScreen((Screen)new EffectsScreen(client.gui.screen()));
        }
        while (swordModeKey.consumeClick()) {
            SwordPvpState.setEnabled("enabled", !SwordPvpState.enabled("enabled"));
            CombatState.save();
        }
        float health = client.player.getHealth();
        if (health <= 0.0f && !deathEffectActive) {
            KineticaClient.beginDeathCinematic();
        } else if (health > 0.0f) {
            deathEffectActive = false;
        }
        KineticaClient.playDeathEcho(client);
        if (previousHealth >= 0.0f && health < previousHealth) {
            float amount = previousHealth - health;
            KineticaClient.applyPlayerDamagePulse(amount, KineticaClient.inferDamageSide(client));
        }
        previousHealth = health;
        long now = System.currentTimeMillis();
        float hpRatio = health / Math.max(1.0f, client.player.getMaxHealth());
        if (hpRatio < 0.3f && now - lastHeartbeat > 1050L && !CombatState.panic && CombatState.settingsAudio > 0.0f && CombatState.settingsHeartbeat > 0.0f) {
            client.level.playLocalSound(client.player.getX(), client.player.getY(), client.player.getZ(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, (0.12f + (0.3f - hpRatio) * 0.5f) * CombatState.settingsAudio * CombatState.settingsHeartbeat, 0.82f + client.player.getRandom().nextFloat() * 0.18f, false);
            lastHeartbeat = now;
        }
        KineticaClient.detectEntityHits(client);
        KineticaClient.detectCrystals(client);
        KineticaClient.updatePostEffect(client);
    }

    private static void detectSpearCharge(Minecraft client) {
        boolean usingSpear = client.player.isUsingItem() && KineticaClient.isSpear(client.player.getUseItem());
        long now = System.currentTimeMillis();
        if (usingSpear) {
            if (!spearWasCharging) {
                spearChargeStartedAt = now;
            }
            float progress = Mth.clamp((float)(now - spearChargeStartedAt) / 850.0f, 0.0f, 1.0f);
            CombatState.updateSpearCharge(progress);
            if (client.hitResult instanceof net.minecraft.world.phys.EntityHitResult hit) {
                boolean aerial = !client.player.onGround() && client.player.getDeltaMovement().horizontalDistance() > 0.15D;
                PENDING_ATTACKS.put(hit.getEntity().getId(), new PendingAttack(
                    now + 250L, WeaponType.SPEAR, aerial, false, CombatState.MaceProfile.UNENCHANTED, false
                ));
            }
        } else {
            if (spearWasCharging && now - spearChargeStartedAt >= 100L
                && client.hitResult instanceof net.minecraft.world.phys.EntityHitResult hit) {
                boolean aerial = !client.player.onGround() && client.player.getDeltaMovement().horizontalDistance() > 0.15D;
                PENDING_ATTACKS.put(hit.getEntity().getId(), new PendingAttack(
                    now + 1200L, WeaponType.SPEAR, aerial, false, CombatState.MaceProfile.UNENCHANTED, false
                ));
            }
            spearChargeStartedAt = 0L;
            CombatState.updateSpearCharge(0.0f);
        }
        spearWasCharging = usingSpear;
    }

    private static void detectLungeLaunch(Minecraft client) {
        Vec3 velocity = client.player.getDeltaMovement();
        double forwardSpeed = velocity.dot(client.player.getLookAngle());
        var usedStack = client.player.getUseItem();
        boolean usingLungeSpear = client.player.isUsingItem()
            && KineticaClient.isSpear(usedStack)
            && CombatState.hasEnchantment(usedStack, net.minecraft.world.item.enchantment.Enchantments.LUNGE);
        long now = System.currentTimeMillis();
        double previousForwardSpeed = previousPlayerVelocity.dot(client.player.getLookAngle());
        if (CombatState.settingsLungeEffectEnabled
            && now - lastLungeEffectAt >= 850L
            && (usingLungeSpear || now - lastLungeUseAt < 900L)
            && forwardSpeed - previousForwardSpeed > 0.24D) {
            CombatState.triggerLungeEffect();
            client.level.playLocalSound(client.player.getX(), client.player.getY(), client.player.getZ(),
                SoundEvents.BREEZE_SHOOT, SoundSource.PLAYERS, 0.35f * CombatState.settingsAudio,
                1.15f, false);
            lastLungeEffectAt = now;
        }
        if (usingLungeSpear) {
            lastLungeUseAt = now;
        }
        previousPlayerVelocity = velocity;
    }

    private static void tickPlayerDeathEffects(Minecraft client) {
        Set<UUID> loadedPlayers = new HashSet<>();
        for (var player : client.level.players()) {
            UUID playerId = player.getUUID();
            loadedPlayers.add(playerId);
            boolean alive = !player.isDeadOrDying() && player.getHealth() > 0.0f;
            Boolean wasAlive = PLAYER_ALIVE.put(playerId, alive);
            if (CombatState.particleModeExplodePlayers && Boolean.TRUE.equals(wasAlive) && !alive) {
                Vec3 center = player.position().add(0.0, player.getBbHeight() * 0.5, 0.0);
                KineticaClient.spawnBurst(
                    client, center, PLAYER_DEATH_BURST_RADIUS, KineticaClient.selectedParticleOptions(), false
                );
            }
        }
        PLAYER_ALIVE.keySet().retainAll(loadedPlayers);
    }

    private static void renderParticleWaves(Minecraft client) {
        if (client.level == null) {
            BURST_PARTICLES.clear();
            return;
        }
        tickBurstParticles();
        if (!CombatState.particleModeEnabled) {
            return;
        }
        ParticleOptions selected = KineticaClient.selectedParticleOptions();
        long now = System.nanoTime();
        if (CombatState.particleModeBurst) {
            int emittedCrystalWaves = 0;
            if (CombatState.settingsShockwave > 0.0f || CombatState.settingsShockwaveGlow > 0.0f) {
                for (ExplosionWave wave : EXPLOSION_WAVES) {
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
            if (CombatState.settingsAnchorShockwave > 0.0f || CombatState.settingsShockwaveGlow > 0.0f) {
                for (AnchorWave wave : ANCHOR_WAVES) {
                    if (emittedAnchorWaves++ >= 4) {
                        break;
                    }
                    if (!wave.burstEmitted) {
                        spawnAnchorBurst(client, wave, selected);
                        wave.burstEmitted = true;
                    }
                }
            }
            return;
        }
        if (++particleTick % 2 != 0) {
            return;
        }
        int emittedCrystalWaves = 0;
        if (CombatState.settingsShockwave > 0.0f || CombatState.settingsShockwaveGlow > 0.0f) {
            for (ExplosionWave wave : EXPLOSION_WAVES) {
                if (emittedCrystalWaves >= 4) {
                    break;
                }
                emittedCrystalWaves++;
                float progress = Mth.clamp(1.0f - (float)(wave.expiresAt - now) / 5.0E8f, 0.0f, 1.0f);
                float radius = 0.28f + progress * wave.maximumRadius;
                KineticaClient.spawnParticleSphere(client, wave.center, radius, selected);
            }
        }
        int emittedAnchorWaves = 0;
        if (CombatState.settingsAnchorShockwave > 0.0f || CombatState.settingsShockwaveGlow > 0.0f) {
            for (AnchorWave wave : ANCHOR_WAVES) {
                if (emittedAnchorWaves >= 4) {
                    break;
                }
                emittedAnchorWaves++;
                float progress = Mth.clamp(1.0f - (float)(wave.expiresAt - now) / 5.0E8f, 0.0f, 1.0f);
                float radius = 0.35f + progress * wave.maximumRadius;
                KineticaClient.spawnParticleRing(client, wave.center, radius, selected);
            }
        }
    }

    private static void spawnParticleRing(
        Minecraft client,
        Vec3 center,
        float radius,
        ParticleOptions selected
    ) {
        int count = Mth.clamp(CombatState.particleModeCount, 8, 300);
        for (int point = 0; point < count; ++point) {
            double angle = Math.PI * 2.0 * point / count;
            double x = center.x + Math.cos(angle) * radius;
            double y = center.y + 0.12;
            double z = center.z + Math.sin(angle) * radius;
            KineticaClient.spawnWaveParticle(client, selected, x, y, z,
                0.0, 0.015, 0.0);
        }
    }

    private static void spawnParticleSphere(
        Minecraft client,
        Vec3 center,
        float radius,
        ParticleOptions selected
    ) {
        int count = Mth.clamp(CombatState.particleModeCount, 8, 300);
        double goldenAngle = Math.PI * (3.0 - Math.sqrt(5.0));
        for (int point = 0; point < count; ++point) {
            double vertical = 1.0 - 2.0 * (point + 0.5) / count;
            double horizontalRadius = Math.sqrt(1.0 - vertical * vertical);
            double angle = goldenAngle * point;
            double directionX = Math.cos(angle) * horizontalRadius;
            double directionZ = Math.sin(angle) * horizontalRadius;
            double x = center.x + directionX * radius;
            double y = center.y + vertical * radius;
            double z = center.z + directionZ * radius;
            KineticaClient.spawnWaveParticle(client, selected, x, y, z,
                directionX * 0.018, vertical * 0.018, directionZ * 0.018);
        }
    }

    private static void spawnCrystalBurst(Minecraft client, ExplosionWave wave, ParticleOptions selected) {
        spawnBurst(client, wave.center, wave.maximumRadius, selected, false);
    }

    private static void spawnAnchorBurst(Minecraft client, AnchorWave wave, ParticleOptions selected) {
        spawnBurst(client, wave.center, wave.maximumRadius, selected, true);
    }

    private static void spawnBurst(
        Minecraft client,
        Vec3 center,
        double maxRadius,
        ParticleOptions selected,
        boolean horizontal
    ) {
        int count = Mth.clamp(CombatState.particleModeCount, 8, 300);
        double goldenAngle = Math.PI * (3.0 - Math.sqrt(5.0));
        for (int index = 0; index < count; index++) {
            double angle = horizontal ? Math.PI * 2.0 * index / count : goldenAngle * index;
            double y = horizontal ? 0.0 : 1.0 - 2.0 * (index + 0.5) / count;
            double horizontalRadius = horizontal ? 1.0 : Math.sqrt(1.0 - y * y);
            Vec3 direction = new Vec3(Math.cos(angle) * horizontalRadius, y, Math.sin(angle) * horizontalRadius);
            double reachVariation = PARTICLE_BURST_MIN_REACH
                + (1.0 - PARTICLE_BURST_MIN_REACH) * fractionalPart(index * 0.6180339887498949);
            double reach = maxRadius * reachVariation;
            KineticaClient.createBurstParticle(client, selected, center, direction, reach);
            if (CombatState.particleModeGlow) {
                KineticaClient.createBurstParticle(client, ParticleTypes.GLOW, center, direction, reach);
            }
        }
    }

    private static double fractionalPart(double value) {
        return value - Math.floor(value);
    }

    private static void createBurstParticle(
        Minecraft client,
        ParticleOptions options,
        Vec3 center,
        Vec3 direction,
        double reach
    ) {
        Particle particle = client.particleEngine.createParticle(
            options, center.x, center.y, center.z, 0.0, 0.0, 0.0
        );
        if (particle == null) {
            return;
        }
        ((ParticleAccess)particle).kinetica$setHasPhysics(false);
        particle.setLifetime(Math.max(particle.getLifetime(), PARTICLE_BURST_DURATION_TICKS + 1));
        BURST_PARTICLES.add(new BurstParticle(
            particle, center, direction, reach, PARTICLE_BURST_DURATION_TICKS
        ));
    }

    private static void tickBurstParticles() {
        for (int index = BURST_PARTICLES.size() - 1; index >= 0; index--) {
            BurstParticle burst = BURST_PARTICLES.get(index);
            Particle particle = burst.particle;
            if (!particle.isAlive()) {
                BURST_PARTICLES.remove(index);
                continue;
            }
            burst.age++;
            double currentProgress = Mth.clamp(burst.age / (double)burst.durationTicks, 0.0, 1.0);
            double previousProgress = Mth.clamp((burst.age - 1.0) / burst.durationTicks, 0.0, 1.0);
            double currentDistance = burst.reach * easeOutCubic(currentProgress);
            double previousDistance = burst.reach * easeOutCubic(previousProgress);
            Vec3 currentPosition = burst.center.add(burst.direction.scale(currentDistance));
            Vec3 previousPosition = burst.center.add(burst.direction.scale(previousDistance));
            Vec3 step = currentPosition.subtract(previousPosition);
            particle.setParticleSpeed(step.x, step.y, step.z);
            particle.setPos(currentPosition.x, currentPosition.y, currentPosition.z);
            if (burst.age >= burst.durationTicks) {
                particle.setParticleSpeed(0.0, 0.0, 0.0);
                BURST_PARTICLES.remove(index);
            }
        }
    }

    private static double easeOutCubic(double progress) {
        double inverse = 1.0 - progress;
        return 1.0 - inverse * inverse * inverse;
    }

    private static void spawnWaveParticle(Minecraft client, ParticleOptions selected,
                                          double x, double y, double z, double velocityX, double velocityY,
                                          double velocityZ) {
        client.level.addParticle(selected, x, y, z, velocityX, velocityY, velocityZ);
        if (CombatState.particleModeGlow) {
            client.level.addParticle(ParticleTypes.GLOW, x, y, z, velocityX, velocityY, velocityZ);
        }
    }

    public static void spawnSwordPvpParticle(Vec3 position, Vec3 velocity) {
        Minecraft client = Minecraft.getInstance();
        if (!CombatState.particleModeEnabled || client.level == null) {
            return;
        }
        ParticleOptions selected = KineticaClient.selectedParticleOptions();
        client.level.addParticle(selected, position.x, position.y, position.z, velocity.x, velocity.y, velocity.z);
        if (CombatState.particleModeGlow) {
            client.level.addParticle(ParticleTypes.GLOW, position.x, position.y, position.z, velocity.x, velocity.y, velocity.z);
        }
    }

    private static ParticleOptions selectedParticleOptions() {
        Identifier id = Identifier.tryParse(CombatState.particleModeId);
        if (id == null) {
            return ParticleTypes.CLOUD;
        }
        if (id.getNamespace().equals("minecraft") && id.getPath().equals("dust")) {
            return new DustParticleOptions(KineticaClient.parseParticleColor(), 0.85f);
        }
        ParticleType<?> type = BuiltInRegistries.PARTICLE_TYPE.get(id).map(holder -> holder.value()).orElse(null);
        if (type instanceof SimpleParticleType simple) {
            return simple;
        }
        return ParticleTypes.CLOUD;
    }

    private static int parseParticleColor() {
        try {
            return Integer.parseInt(CombatState.particleModeColor.replace("#", ""), 16);
        } catch (NumberFormatException exception) {
            return 0x9BDDF5;
        }
    }

    public static List<String> particleChoices() {
        return Stream.concat(BuiltInRegistries.PARTICLE_TYPE.stream()
            .filter(type -> type instanceof SimpleParticleType)
            .map(type -> BuiltInRegistries.PARTICLE_TYPE.getKey(type).toString())
            , Stream.of("minecraft:dust"))
            .distinct()
            .sorted()
            .toList();
    }

    private static long lastLungeUseAt;

    private static float inferDamageSide(Minecraft client) {
        if (client.player.getLastHurtByMob() == null) {
            return 0.0f;
        }
        Vec3 direction = client.player.position().subtract(client.player.getLastHurtByMob().position());
        float side = (float)(direction.x * client.player.getLookAngle().z - direction.z * client.player.getLookAngle().x);
        return Mth.clamp((float)side, (float)-1.0f, (float)1.0f);
    }

    private static PendingAttack pendingAttack(Entity attacker, Entity target) {
        if (!(attacker instanceof net.minecraft.world.entity.player.Player player)) {
            return new PendingAttack(System.currentTimeMillis() + 1200L, null, false, false, CombatState.MaceProfile.UNENCHANTED, false);
        }
        var heldStack = player.getMainHandItem().is(Items.AIR) ? player.getOffhandItem() : player.getMainHandItem();
        var maceStack = player.getMainHandItem().is(Items.MACE) ? player.getMainHandItem() : (player.getOffhandItem().is(Items.MACE) ? player.getOffhandItem() : net.minecraft.world.item.ItemStack.EMPTY);
        if (!maceStack.isEmpty()) {
            CombatState.setActiveMaceProfile(CombatState.profileForStack(maceStack));
            CombatState.maceWeaponActive = true;
        }
        WeaponType weaponType = null;
        if (player.getMainHandItem().is(Items.MACE) || player.getOffhandItem().is(Items.MACE)) {
            weaponType = WeaponType.MACE;
        } else if (KineticaClient.isSpear(heldStack) || player.getMainHandItem().is(Items.TRIDENT) || player.getOffhandItem().is(Items.TRIDENT)) {
            weaponType = WeaponType.SPEAR;
        }
        boolean aerial = !player.onGround() && player.getDeltaMovement().horizontalDistance() > 0.15D;
        boolean strong = !maceStack.isEmpty();
        CombatState.MaceProfile profile = weaponType == WeaponType.MACE
            ? CombatState.profileForStack(maceStack)
            : CombatState.MaceProfile.UNENCHANTED;
        boolean windBurst = weaponType == WeaponType.MACE
            && CombatState.settingsMaceWindBurstEnabled
            && CombatState.hasEnchantment(maceStack, net.minecraft.world.item.enchantment.Enchantments.WIND_BURST);
        return new PendingAttack(System.currentTimeMillis() + 1200L, weaponType, aerial, strong && aerial, profile, windBurst);
    }

    private static boolean isSpear(net.minecraft.world.item.ItemStack stack) {
        return stack.is(Items.WOODEN_SPEAR)
            || stack.is(Items.STONE_SPEAR)
            || stack.is(Items.COPPER_SPEAR)
            || stack.is(Items.IRON_SPEAR)
            || stack.is(Items.GOLDEN_SPEAR)
            || stack.is(Items.DIAMOND_SPEAR)
            || stack.is(Items.NETHERITE_SPEAR);
    }

    private static boolean onClientPreAttack(Minecraft client, net.minecraft.world.entity.player.Player player, int clickCount) {
        if (player == client.player && client.hitResult instanceof net.minecraft.world.phys.EntityHitResult hit) {
            SwordPvpClient.recordAttack(player, hit.getEntity());
            PENDING_ATTACKS.put(hit.getEntity().getId(), KineticaClient.pendingAttack(player, hit.getEntity()));
        }
        return false;
    }

    private static void detectEntityHits(Minecraft client) {
        HashSet<Integer> active = new HashSet<Integer>();
        for (Entity entity : client.level.entitiesForRendering()) {
            if (!(entity instanceof LivingEntity)) continue;
            LivingEntity living = (LivingEntity)entity;
            if (entity == client.player) continue;
            int id = entity.getId();
            active.add(id);
            float current = living.getHealth();
            Float previous = HEALTH.put(id, Float.valueOf(current));
            PendingAttack pending = PENDING_ATTACKS.get(id);
            if (previous != null && current < previous.floatValue() && pending != null && pending.expiresAt >= System.currentTimeMillis()) {
                SwordPvpClient.confirmHit(living, previous.floatValue() - current,
                    KineticaClient.inferAttackDirection(client, living));
                if (pending.weaponType() != null) {
                    float damage = previous.floatValue() - current;
                    float direction = KineticaClient.inferAttackDirection(client, living);
                    boolean strongImpact = pending.strong() && damage >= 8.0f;
                    if (pending.weaponType() == WeaponType.SPEAR) {
                        CombatState.triggerSpearImpact(damage, direction, pending.aerial());
                    } else {
                        CombatState.triggerMaceImpact(damage, direction, pending.aerial(), false, strongImpact, pending.profile());
                        if (pending.windBurst()) {
                            CombatState.triggerWindBurstImpact(damage, pending.aerial());
                        }
                    }
                    KineticaClient.playMaceImpactSound(client, pending.profile(), pending.weaponType() == WeaponType.SPEAR, pending.windBurst());
                } else {
                    CombatState.hitDealt(previous.floatValue() - current);
                }
                PENDING_ATTACKS.remove(id);
            }
            if (!living.isDeadOrDying()) continue;
            PENDING_ATTACKS.remove(id);
        }
        HEALTH.keySet().retainAll(active);
        PENDING_ATTACKS.entrySet().removeIf(entry -> entry.getValue().expiresAt < System.currentTimeMillis());
    }

    private static float inferAttackDirection(Minecraft client, LivingEntity target) {
        if (client.player == null) {
            return 0.0f;
        }
        Vec3 delta = target.position().subtract(client.player.position());
        float side = (float)(delta.x * client.player.getLookAngle().z - delta.z * client.player.getLookAngle().x);
        return Mth.clamp(side, -1.0f, 1.0f);
    }

    private static void playMaceImpactSound(Minecraft client, CombatState.MaceProfile profile, boolean spear, boolean windBurst) {
        if (client.player == null || client.level == null || !CombatState.maceModeEnabled || CombatState.settingsAudio <= 0.0f || spear && !CombatState.settingsMaceSpearEffects) {
            return;
        }
        float volume = Mth.clamp(0.34f * CombatState.settingsAudio * CombatState.maceAudio, 0.0f, 0.85f);
        if (volume <= 0.01f) {
            return;
        }
        double x = client.player.getX();
        double y = client.player.getY();
        double z = client.player.getZ();
        if (spear || profile == CombatState.MaceProfile.BREACH) {
            client.level.playLocalSound(x, y, z, SoundEvents.TRIDENT_HIT, SoundSource.PLAYERS, volume * 0.72f, 1.25f, false);
            client.level.playLocalSound(x, y, z, SoundEvents.PLAYER_ATTACK_STRONG, SoundSource.PLAYERS, volume * 0.45f, 1.12f, false);
        } else if (profile == CombatState.MaceProfile.DENSITY) {
            client.level.playLocalSound(x, y, z, SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, volume * 0.65f, 0.72f, false);
            client.level.playLocalSound(x, y, z, SoundEvents.IRON_GOLEM_ATTACK, SoundSource.PLAYERS, volume * 0.42f, 0.8f, false);
        } else {
            client.level.playLocalSound(x, y, z, SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, volume * 0.48f, 0.95f, false);
            client.level.playLocalSound(x, y, z, SoundEvents.PLAYER_ATTACK_STRONG, SoundSource.PLAYERS, volume * 0.62f, 0.92f, false);
        }
        if (windBurst) {
            client.level.playLocalSound(x, y, z, SoundEvents.BREEZE_WHIRL, SoundSource.PLAYERS, volume * 0.5f, 0.9f, false);
        }
    }

    private enum WeaponType {
        MACE,
        SPEAR
    }

    private record PendingAttack(long expiresAt, WeaponType weaponType, boolean aerial, boolean strong, CombatState.MaceProfile profile, boolean windBurst) {
    }

    private static void playDeathEcho(Minecraft client) {
        if (!deathEffectActive || CombatState.deathElapsedSeconds() < 0.0f || CombatState.deathElapsedSeconds() >= 1.2f || CombatState.settingsAudio <= 0.0f) {
            return;
        }
        float elapsed = CombatState.deathElapsedSeconds();
        int[] delays = new int[]{90, 220, 410, 650};
        while (deathEchoStage < delays.length && elapsed * 1000.0f >= (float)delays[deathEchoStage]) {
            float volume = 0.13f / ((float)deathEchoStage + 1.0f) * CombatState.settingsAudio;
            float pitch = 0.68f - (float)deathEchoStage * 0.09f;
            client.getSoundManager().play((SoundInstance)SimpleSoundInstance.forUI((SoundEvent)SoundEvents.PLAYER_HURT, (float)volume, (float)pitch));
            ++deathEchoStage;
        }
    }

    private static void detectCrystals(Minecraft client) {
        HashMap<Integer, CrystalSnapshot> current = new HashMap<Integer, CrystalSnapshot>();
        float threat = 0.0f;
        for (Entity entity : client.level.entitiesForRendering()) {
            if (!(entity instanceof EndCrystal)) continue;
            EndCrystal crystal2 = (EndCrystal)entity;
            int n = crystal2.getId();
            CrystalSnapshot snapshot = new CrystalSnapshot(crystal2.position(), crystal2.tickCount, 0L);
            current.put(n, snapshot);
            double distance = crystal2.distanceTo((Entity)client.player);
            threat = Math.max(threat, 1.0f - Mth.clamp((float)((float)distance / 14.0f), (float)0.0f, (float)1.0f));
            if (!SEEN_CRYSTALS.contains(n) && crystal2.distanceToSqr((Entity)client.player) <= 400.0) {
                CombatState.crystalPlaced((float)distance);
            }
            SEEN_CRYSTALS.add(n);
        }
        long now = System.nanoTime();
        for (Map.Entry entry : CRYSTALS.entrySet()) {
            if (current.containsKey(entry.getKey()) || !(((CrystalSnapshot)entry.getValue()).position.distanceToSqr(client.player.position()) <= 400.0)) continue;
            CRYSTAL_GHOSTS.add(new CrystalSnapshot(((CrystalSnapshot)entry.getValue()).position, ((CrystalSnapshot)entry.getValue()).tick, now + 500000000L));
        }
        CRYSTAL_GHOSTS.removeIf(crystal -> crystal.fadeUntil <= now);
        CRYSTALS.clear();
        CRYSTALS.putAll(current);
        Vec3 playerPosition = client.player.position();
        NEAR_CRYSTALS = Stream.concat(current.values().stream(), CRYSTAL_GHOSTS.stream()).filter(crystal -> crystal.position.distanceToSqr(playerPosition) <= 400.0).sorted(Comparator.comparingDouble(crystal -> crystal.position.distanceToSqr(playerPosition))).limit(12L).toList();
        SEEN_CRYSTALS.retainAll(current.keySet());
        CombatState.crystalThreat = threat;
    }

    private static void updatePostEffect(Minecraft client) {
        Identifier active;
        boolean ownedEffect;
        Identifier requested = null;
        if (client.player != null && client.level != null && CombatState.settingsVisual > 0.0f) {
            float health = client.player.getHealth() / Math.max(1.0f, client.player.getMaxHealth());
            if (CombatState.settingsTotem > 0.0f && CombatState.totemPulse > 0.04f) {
                requested = TOTEM_EFFECT;
            } else if (CombatState.settingsAnchor > 0.0f && CombatState.anchorPulse > 0.04f) {
                requested = CombatState.anchorPulse > 0.66f ? ANCHOR_EFFECT : (CombatState.anchorPulse > 0.32f ? ANCHOR_SOFT_EFFECT : ANCHOR_FAINT_EFFECT);
            } else if (CombatState.settingsPearl > 0.0f && CombatState.pearlPulse > 0.04f) {
                requested = CombatState.pearlPulse > 0.66f ? PEARL_EFFECT : (CombatState.pearlPulse > 0.32f ? PEARL_SOFT_EFFECT : PEARL_FAINT_EFFECT);
            } else if (CombatState.settingsBlast > 0.0f && CombatState.blastPulse > 0.04f) {
                requested = CombatState.blastPulse < 0.14f ? COMBAT_FAINT_EFFECT : (CombatState.blastPulse < 0.38f ? COMBAT_SOFT_EFFECT : (CombatState.blastProximity > 0.62f ? COMBAT_CLOSE_EFFECT : (CombatState.blastProximity < 0.25f ? COMBAT_FAR_EFFECT : COMBAT_EFFECT)));
            } else if (CombatState.settingsHealth > 0.0f && health <= 0.1f) {
                requested = HEALTH_CRITICAL_EFFECT;
            } else if (CombatState.settingsHealth > 0.0f && health <= 0.2f) {
                requested = HEALTH_LOW_EFFECT;
            } else if (CombatState.settingsHealth > 0.0f && health <= 0.3f) {
                requested = HEALTH_EFFECT;
            }
        }
        boolean bl = ownedEffect = (active = client.gameRenderer.currentPostEffect()) != null && active.getNamespace().equals("kinetica");
        if (active != null && !ownedEffect) {
            return;
        }
        if (Objects.equals(active, requested) && (requested == null || ((GameRendererAccess)client.gameRenderer).kinetica$isPostEffectActive())) {
            return;
        }
        if (requested == null) {
            if (ownedEffect) {
                client.gameRenderer.clearPostEffect();
            }
            return;
        }
        ((GameRendererAccess)client.gameRenderer).kinetica$setPostEffect(requested);
    }

    private static void renderCrystalWorld(WorldRenderContext context) {
        boolean renderWaves;
        Minecraft client = Minecraft.getInstance();
        boolean renderTelegraphs = !NEAR_CRYSTALS.isEmpty() && CombatState.settingsTelegraph > 0.0f;
        boolean bl = renderWaves = !CombatState.particleModeEnabled && !EXPLOSION_WAVES.isEmpty() && (CombatState.settingsShockwave > 0.0f || CombatState.settingsShockwaveGlow > 0.0f);
        boolean renderAnchorWaves = !CombatState.particleModeEnabled && !ANCHOR_WAVES.isEmpty() && (CombatState.settingsAnchorShockwave > 0.0f || CombatState.settingsShockwaveGlow > 0.0f);
        if (client.player == null || client.level == null || client.gameRenderer == null
            || !renderTelegraphs && !renderWaves && !renderAnchorWaves || CombatState.panic) {
            return;
        }
        PoseStack matrices = context.matrices();
        if (matrices == null || context.consumers() == null) {
            return;
        }
        Vec3 camera = client.gameRenderer.mainCamera().position();
        PoseStack.Pose pose = matrices.last();
        Matrix4f matrix = pose.pose();
        VertexConsumer vertices = context.consumers().getBuffer(RenderTypes.debugQuads());
        if (renderTelegraphs) {
            for (CrystalSnapshot crystal : NEAR_CRYSTALS) {
                Vec3 relative = crystal.position.subtract(camera);
                float wave = 0.5f + 0.5f * Mth.sin((double)((float)crystal.tick * 0.12f));
                int alpha = Mth.clamp((int)((int)((35.0f + wave * 85.0f) * CombatState.settingsTelegraph * CombatState.performanceScale())), (int)0, (int)150);
                if ((alpha = (int)((float)alpha * KineticaClient.crystalFade(crystal))) <= 0) continue;
                float radius = 0.72f + wave * 0.1f;
                float bottom = (float)relative.y + 0.08f;
                float top = bottom + 1.75f;
                KineticaClient.drawCrystalRing(vertices, matrix, pose, (float)relative.x, bottom, (float)relative.z, radius, alpha);
                KineticaClient.drawCrystalRing(vertices, matrix, pose, (float)relative.x, top, (float)relative.z, radius, alpha);
                for (int index = 0; index < 4; ++index) {
                    double angle = 1.5707963267948966 * (double)index;
                    float x = (float)relative.x + (float)Math.cos(angle) * radius;
                    float z = (float)relative.z + (float)Math.sin(angle) * radius;
                    KineticaClient.drawCrystalLine(vertices, matrix, pose, x, bottom, z, x, top, z, alpha);
                }
            }
        }
        if (renderWaves) {
            long now = System.nanoTime();
            Vector3fc cameraLeft = client.gameRenderer.mainCamera().leftVector();
            Vector3fc cameraUp = client.gameRenderer.mainCamera().upVector();
            for (ExplosionWave wave : EXPLOSION_WAVES) {
                float progress = Mth.clamp((float)(1.0f - (float)(wave.expiresAt - now) / 5.0E8f), (float)0.0f, (float)1.0f);
                float eased = progress * progress * (3.0f - 2.0f * progress);
                float radius = 0.28f + eased * wave.maximumRadius;
                float waveEnvelope = (1.0f - progress) * CombatState.performanceScale();
                int alpha = Mth.clamp((int)((int)(waveEnvelope * 245.0f * CombatState.settingsShockwave)), (int)0, (int)245);
                int glowAlpha = Mth.clamp((int)(waveEnvelope * 110.0f * CombatState.settingsShockwaveGlow), 0, 220);
                Vec3 relative = wave.center.subtract(camera);
                if (CombatState.worldShockwaveMotionBlur) {
                    for (int blur = 1; blur <= 5; ++blur) {
                        float blurRadius = Math.max(0.2f, radius - wave.maximumRadius * blur * 0.04f);
                        int blurAlpha = alpha * (6 - blur) / 10;
                        KineticaClient.drawWaveRing(vertices, matrix, pose, relative, cameraLeft, cameraUp, blurRadius, 255, 236, 210, blurAlpha, 4.5f);
                    }
                }
                if (CombatState.worldShockwaveFadingTrail) {
                    for (int trail = 1; trail <= 4; ++trail) {
                        float trailRadius = Math.max(0.2f, radius - wave.maximumRadius * trail * 0.11f);
                        int trailAlpha = alpha * (6 - trail) / 10;
                        KineticaClient.drawWaveRing(vertices, matrix, pose, relative, cameraLeft, cameraUp, trailRadius, 255, 236, 210, trailAlpha, 4.0f);
                    }
                }
                if (glowAlpha > 0) {
                    float glowScale = CombatState.settingsShockwaveGlow;
                    KineticaClient.drawWaveRing(vertices, matrix, pose, relative, cameraLeft, cameraUp, radius + 0.07f, 255, 236, 210, glowAlpha, 4.0f + glowScale * 2.0f);
                    KineticaClient.drawWaveRing(vertices, matrix, pose, relative, cameraLeft, cameraUp, radius * 0.72f, 68, 224, 244, glowAlpha / 2, 2.0f + glowScale * 1.5f);
                }
                KineticaClient.drawWaveRing(vertices, matrix, pose, relative, cameraLeft, cameraUp, radius, 255, 236, 210, alpha, 3.0f);
                KineticaClient.drawWaveRing(vertices, matrix, pose, relative, cameraLeft, cameraUp, radius * 0.72f, 68, 224, 244, alpha / 2, 1.5f);
            }
        }
        if (renderAnchorWaves) {
            long now = System.nanoTime();
            for (AnchorWave wave : ANCHOR_WAVES) {
                float progress = Mth.clamp(1.0f - (float)(wave.expiresAt - now) / 5.0E8f, 0.0f, 1.0f);
                float eased = progress * progress * (3.0f - 2.0f * progress);
                float radius = 0.35f + eased * wave.maximumRadius;
                float waveEnvelope = (1.0f - progress) * CombatState.performanceScale();
                int alpha = Mth.clamp((int)(waveEnvelope * 255.0f * CombatState.settingsAnchorShockwave), 0, 255);
                int glowAlpha = Mth.clamp((int)(waveEnvelope * 110.0f * CombatState.settingsShockwaveGlow), 0, 220);
                Vec3 relative = wave.center.subtract(camera);
                float groundY = (float)relative.y - 0.42f + progress * 0.08f;
                if (CombatState.worldShockwaveMotionBlur) {
                    for (int blur = 1; blur <= 5; ++blur) {
                        float blurRadius = Math.max(0.2f, radius - wave.maximumRadius * blur * 0.04f);
                        int blurAlpha = alpha * (6 - blur) / 10;
                        KineticaClient.drawAnchorRing(vertices, matrix, pose, (float)relative.x, groundY, (float)relative.z, blurRadius, 255, 142, 54, blurAlpha, 5.5f);
                    }
                }
                if (CombatState.worldShockwaveFadingTrail) {
                    for (int trail = 1; trail <= 4; ++trail) {
                        float trailRadius = Math.max(0.2f, radius - wave.maximumRadius * trail * 0.11f);
                        int trailAlpha = alpha * (6 - trail) / 10;
                        KineticaClient.drawAnchorRing(vertices, matrix, pose, (float)relative.x, groundY, (float)relative.z, trailRadius, 255, 142, 54, trailAlpha, 5.0f);
                    }
                }
                if (glowAlpha > 0) {
                    float glowScale = CombatState.settingsShockwaveGlow;
                    KineticaClient.drawAnchorRing(vertices, matrix, pose, (float)relative.x, groundY, (float)relative.z, radius + 0.07f, 255, 142, 54, glowAlpha, 4.0f + glowScale * 2.0f);
                    KineticaClient.drawAnchorRing(vertices, matrix, pose, (float)relative.x, groundY + 0.035f, (float)relative.z, radius * 0.72f, 255, 218, 131, glowAlpha / 2, 2.0f + glowScale * 1.5f);
                }
                KineticaClient.drawAnchorRing(vertices, matrix, pose, (float)relative.x, groundY, (float)relative.z, radius, 255, 142, 54, alpha, 4.0f);
                KineticaClient.drawAnchorRing(vertices, matrix, pose, (float)relative.x, groundY + 0.035f, (float)relative.z, radius * 0.72f, 255, 218, 131, alpha / 2, 2.0f);
                for (int spoke = 0; spoke < 8; ++spoke) {
                    double angle = Math.PI * 2.0 * spoke / 8.0;
                    float innerRadius = radius * 0.78f;
                    float outerRadius = radius * 0.96f;
                    KineticaClient.drawWorldLine(vertices, matrix, pose,
                        (float)relative.x + (float)Math.cos(angle) * innerRadius, groundY, (float)relative.z + (float)Math.sin(angle) * innerRadius,
                        (float)relative.x + (float)Math.cos(angle) * outerRadius, groundY, (float)relative.z + (float)Math.sin(angle) * outerRadius,
                        255, 194, 102, alpha, 2.5f);
                }
            }
        }
    }

    private static void drawAnchorRing(VertexConsumer vertices, Matrix4f matrix, PoseStack.Pose pose, float x, float y, float z, float radius, int red, int green, int blue, int alpha, float lineWidth) {
        for (int index = 0; index < 64; ++index) {
            double firstAngle = Math.PI * 2.0 * index / 64.0;
            double secondAngle = Math.PI * 2.0 * (index + 1) / 64.0;
            KineticaClient.drawWorldLine(vertices, matrix, pose,
                x + (float)Math.cos(firstAngle) * radius, y, z + (float)Math.sin(firstAngle) * radius,
                x + (float)Math.cos(secondAngle) * radius, y, z + (float)Math.sin(secondAngle) * radius,
                red, green, blue, alpha, lineWidth);
        }
    }

    private static void drawWaveRing(VertexConsumer vertices, Matrix4f matrix, PoseStack.Pose pose, Vec3 center, Vector3fc left, Vector3fc up, float radius, int red, int green, int blue, int alpha, float lineWidth) {
        for (int index = 0; index < 64; ++index) {
            double firstAngle = Math.PI * 2 * (double)index / 64.0;
            double secondAngle = Math.PI * 2 * (double)(index + 1) / 64.0;
            float firstX = (float)center.x + (float)(Math.cos(firstAngle) * (double)radius) * left.x() + (float)(Math.sin(firstAngle) * (double)radius) * up.x();
            float firstY = (float)center.y + (float)(Math.cos(firstAngle) * (double)radius) * left.y() + (float)(Math.sin(firstAngle) * (double)radius) * up.y();
            float firstZ = (float)center.z + (float)(Math.cos(firstAngle) * (double)radius) * left.z() + (float)(Math.sin(firstAngle) * (double)radius) * up.z();
            float secondX = (float)center.x + (float)(Math.cos(secondAngle) * (double)radius) * left.x() + (float)(Math.sin(secondAngle) * (double)radius) * up.x();
            float secondY = (float)center.y + (float)(Math.cos(secondAngle) * (double)radius) * left.y() + (float)(Math.sin(secondAngle) * (double)radius) * up.y();
            float secondZ = (float)center.z + (float)(Math.cos(secondAngle) * (double)radius) * left.z() + (float)(Math.sin(secondAngle) * (double)radius) * up.z();
            KineticaClient.drawWorldLine(vertices, matrix, pose, firstX, firstY, firstZ, secondX, secondY, secondZ, red, green, blue, alpha, lineWidth);
        }
    }

    public static void drawWorldLine(VertexConsumer vertices, Matrix4f matrix, PoseStack.Pose pose, float x1, float y1, float z1, float x2, float y2, float z2, int red, int green, int blue, int alpha, float lineWidth) {
        float directionX = x2 - x1;
        float directionY = y2 - y1;
        float directionZ = z2 - z1;
        float midpointX = (x1 + x2) * 0.5f;
        float midpointY = (y1 + y2) * 0.5f;
        float midpointZ = (z1 + z2) * 0.5f;
        float sideX = directionY * midpointZ - directionZ * midpointY;
        float sideY = directionZ * midpointX - directionX * midpointZ;
        float sideZ = directionX * midpointY - directionY * midpointX;
        float sideLength = (float)Math.sqrt(sideX * sideX + sideY * sideY + sideZ * sideZ);
        if (sideLength < 1.0E-5f) {
            sideX = -directionY;
            sideY = directionX;
            sideZ = 0.0f;
            sideLength = (float)Math.sqrt(sideX * sideX + sideY * sideY);
        }
        if (sideLength < 1.0E-5f) {
            sideX = 1.0f;
            sideY = 0.0f;
            sideZ = 0.0f;
            sideLength = 1.0f;
        }
        float halfWidth = Math.max(0.003f, lineWidth * (float)Math.sqrt(midpointX * midpointX + midpointY * midpointY + midpointZ * midpointZ) * 0.0009f) / sideLength;
        sideX *= halfWidth;
        sideY *= halfWidth;
        sideZ *= halfWidth;
        vertices.addVertex((Matrix4fc)matrix, x1 - sideX, y1 - sideY, z1 - sideZ).setColor(red, green, blue, alpha);
        vertices.addVertex((Matrix4fc)matrix, x1 + sideX, y1 + sideY, z1 + sideZ).setColor(red, green, blue, alpha);
        vertices.addVertex((Matrix4fc)matrix, x2 + sideX, y2 + sideY, z2 + sideZ).setColor(red, green, blue, alpha);
        vertices.addVertex((Matrix4fc)matrix, x2 - sideX, y2 - sideY, z2 - sideZ).setColor(red, green, blue, alpha);
    }

    private static void drawCrystalRing(VertexConsumer vertices, Matrix4f matrix, PoseStack.Pose pose, float x, float y, float z, float radius, int alpha) {
        for (int index = 0; index < 20; ++index) {
            double firstAngle = Math.PI * 2 * (double)index / 20.0;
            double secondAngle = Math.PI * 2 * (double)(index + 1) / 20.0;
            KineticaClient.drawCrystalLine(vertices, matrix, pose, x + (float)Math.cos(firstAngle) * radius, y, z + (float)Math.sin(firstAngle) * radius, x + (float)Math.cos(secondAngle) * radius, y, z + (float)Math.sin(secondAngle) * radius, alpha);
        }
    }

    private static void drawCrystalLine(VertexConsumer vertices, Matrix4f matrix, PoseStack.Pose pose, float x1, float y1, float z1, float x2, float y2, float z2, int alpha) {
        KineticaClient.drawWorldLine(vertices, matrix, pose, x1, y1, z1, x2, y2, z2, 255, 166, 76, alpha, 1.0f);
    }

    private static void renderHud(GuiGraphicsExtractor graphics, DeltaTracker tickCounter) {
        Minecraft client = Minecraft.getInstance();
        if (client.player == null) {
            return;
        }
        int width = client.getWindow().getGuiScaledWidth();
        int height = client.getWindow().getGuiScaledHeight();
        float blackout = CombatState.deathBlackout();
        if (blackout > 0.0f && !(client.gui.screen() instanceof DeathScreen)) {
            graphics.fill(0, 0, width, height, Mth.clamp((int)((int)(blackout * 255.0f)), (int)0, (int)255) << 24);
        }
        if (CombatState.panic) {
            return;
        }
        float strength = CombatState.visualStrength() * CombatState.settingsHud;
        float lowHealth = 1.0f - Mth.clamp((float)(client.player.getHealth() / Math.max(1.0f, client.player.getMaxHealth())), (float)0.0f, (float)1.0f);
        float danger = Mth.clamp((float)(CombatState.blastPulse * CombatState.settingsBlast * 0.7f + CombatState.anchorPulse * CombatState.settingsAnchor * 0.5f + CombatState.takenPulse * 0.35f + lowHealth * CombatState.settingsHealth * 0.25f), (float)0.0f, (float)0.85f) * strength * CombatState.settingsFlash;
        if (danger > 0.01f) {
            int red = Mth.clamp((int)((int)(danger * 80.0f)), (int)0, (int)120) << 24 | 0xD83228;
            graphics.fill(0, 0, width, Math.max(2, height / 18), red);
            graphics.fill(0, height - Math.max(2, height / 18), width, height, red);
            graphics.fill(0, 0, Math.max(2, width / 40), height, red);
            graphics.fill(width - Math.max(2, width / 40), 0, width, height, red);
        }
        float blastFlash = CombatState.blastPulse * CombatState.settingsBlast * 0.12f;
        float totemFlash = CombatState.totemPulse * CombatState.settingsTotem * 0.32f;
        float anchorFlash = CombatState.anchorPulse * CombatState.settingsAnchor * 0.58f;
        float pearlFlash = CombatState.pearlPulse * CombatState.settingsPearl * 0.42f;
        float flash = Math.max(Math.max(blastFlash, totemFlash), Math.max(anchorFlash, pearlFlash)) * strength * CombatState.settingsFlash;
        if (flash > 0.01f) {
            int tint = totemFlash >= Math.max(anchorFlash, pearlFlash) && totemFlash > blastFlash ? 16766034 : (anchorFlash >= pearlFlash && anchorFlash > blastFlash ? 16739138 : (pearlFlash > blastFlash ? 5692651 : 0xFFFFFF));
            int color = Mth.clamp((int)((int)(flash * 255.0f)), (int)0, (int)150) << 24 | tint;
            graphics.fill(0, 0, width, height, color);
        }
        if (CombatState.screenRipples) {
            KineticaClient.renderShockwave(graphics, width, height, strength * CombatState.settingsBlast * CombatState.settingsShockwave, tickCounter.getGameTimeDeltaPartialTick(false));
            KineticaClient.renderPulseRing(graphics, width, height, CombatState.anchorPulse * CombatState.settingsAnchor * strength, -36538, 1.0f);
            KineticaClient.renderPulseRing(graphics, width, height, CombatState.pearlPulse * CombatState.settingsPearl * strength, -10690318, 0.72f);
        }
        KineticaClient.renderSpearCharge(graphics, width, height);
        KineticaClient.renderMaceImpact(graphics, width, height);
        SwordPvpClient.renderHud(graphics, width, height);
        KineticaClient.renderHitMarker(graphics, width, height, strength * CombatState.settingsHitMarker);
        KineticaClient.renderDamageDirection(graphics, width, height, strength * CombatState.settingsDamageArc);
        KineticaClient.renderCrystalIndicators(graphics, client, width, height);
        if (CombatState.showMeter) {
            KineticaClient.renderMeter(graphics, width, height);
        }
    }

    private static void renderSpearCharge(GuiGraphicsExtractor graphics, int width, int height) {
        float progress = CombatState.spearCharge * CombatState.settingsMaceSpear;
        if (!CombatState.maceModeEnabled || !CombatState.settingsMaceSpearEffects || progress < 0.025f) {
            return;
        }
        int barWidth = 48;
        int left = width / 2 - barWidth / 2;
        int top = height / 2 + 17;
        graphics.fill(left, top, left + barWidth, top + 3, 0x990B1820);
        graphics.fill(left, top, left + Math.round(barWidth * Mth.clamp(progress, 0.0f, 1.0f)), top + 3, 0xEE75E8FF);
    }

    private static void renderMaceImpact(GuiGraphicsExtractor graphics, int width, int height) {
        float pulse = Math.max(
            Math.max(CombatState.macePulse * CombatState.maceVisualStrength, CombatState.spearPulse),
            CombatState.lungePulse
        );
        if (!CombatState.maceModeEnabled || pulse <= 0.025f) {
            return;
        }
        float progress = 1.0f - CombatState.macePulse;
        int centerX = width / 2;
        int centerY = height / 2;
        int alpha = Mth.clamp((int)(pulse * CombatState.maceFlashStrength * 90.0f), 0, 90);
        int red;
        int green;
        int blue;
        if (CombatState.lungePulse > 0.025f) {
            red = 110;
            green = 220;
            blue = 255;
        } else if (CombatState.spearPulse > 0.025f) {
            red = 115;
            green = 225;
            blue = 255;
        } else if (CombatState.windBurstPulse > 0.025f) {
            red = 180;
            green = 240;
            blue = 255;
        } else switch (CombatState.activeMaceProfile) {
            case DENSITY -> {
                red = 255;
                green = 174;
                blue = 82;
            }
            case BREACH -> {
                red = 130;
                green = 226;
                blue = 255;
            }
            default -> {
                red = 246;
                green = 238;
                blue = 224;
            }
        }
        if (alpha > 0) {
            int tint = alpha << 24 | red << 16 | green << 8 | blue;
            graphics.fill(0, 0, width, height, tint);
        }
        int radius = 5 + (int)(progress * Math.min(width, height) * (CombatState.activeMaceProfile == CombatState.MaceProfile.DENSITY ? 0.24f : CombatState.spearPulse > 0.025f ? 0.07f : 0.13f));
        int ringAlpha = Mth.clamp((int)(pulse * 210.0f), 0, 210);
        int ringColor = ringAlpha << 24 | red << 16 | green << 8 | blue;
        int points = CombatState.activeMaceProfile == CombatState.MaceProfile.BREACH ? 24 : 40;
        for (int point = 0; point < points; ++point) {
            double angle = Math.PI * 2.0 * point / points;
            int x = centerX + (int)(Math.cos(angle) * radius);
            int y = centerY + (int)(Math.sin(angle) * radius * 0.62f);
            graphics.fill(x - 1, y - 1, x + 2, y + 2, ringColor);
        }
        if (CombatState.lungePulse > 0.025f) {
            int streak = Math.max(4, (int)(CombatState.lungePulse * Math.min(width, height) * 0.18f));
            graphics.fill(centerX - streak, centerY - 2, centerX + streak, centerY + 2, ringColor);
            graphics.fill(centerX - 2, centerY - streak, centerX + 2, centerY + streak, ringColor);
        } else if (CombatState.spearPulse > 0.025f) {
            int streak = Math.max(4, (int)(pulse * Math.min(width, height) * 0.13f));
            int direction = CombatState.maceDirection < 0.0f ? -1 : 1;
            graphics.fill(centerX - streak, centerY + direction * 2, centerX + streak, centerY + direction * 4, ringColor);
        } else if (CombatState.windBurstPulse > 0.025f) {
            int burst = Math.max(3, (int)(CombatState.windBurstPulse * Math.min(width, height) * 0.16f));
            graphics.fill(centerX - burst, centerY - burst / 3, centerX + burst, centerY - burst / 3 + 2, ringColor);
        } else if (CombatState.activeMaceProfile == CombatState.MaceProfile.BREACH) {
            int streak = Math.max(3, (int)(pulse * Math.min(width, height) * 0.11f));
            graphics.fill(centerX - streak, centerY - 1, centerX + streak, centerY + 1, ringColor);
            graphics.fill(centerX - 1, centerY - streak, centerX + 1, centerY + streak, ringColor);
        } else if (CombatState.activeMaceProfile == CombatState.MaceProfile.DENSITY) {
            int compressionWidth = Math.max(4, (int)(pulse * Math.min(width, height) * 0.08f));
            graphics.fill(centerX - compressionWidth, centerY + 3, centerX + compressionWidth, centerY + 6, ringColor);
        }
    }

    private static void renderShockwave(GuiGraphicsExtractor graphics, int width, int height, float strength, float partialTick) {
        float pulse = CombatState.blastPulse * strength;
        if (pulse <= 0.03f) {
            return;
        }
        float interpolated = Mth.clamp((float)(CombatState.blastPulse + partialTick * 0.035f), (float)0.0f, (float)1.0f);
        KineticaClient.renderPulseRing(graphics, width, height, pulse, -10297870, 1.0f - interpolated * 0.12f);
        KineticaClient.renderPulseRing(graphics, width, height, pulse * 0.72f, -40079, 0.63f - interpolated * 0.08f);
    }

    private static void renderPulseRing(GuiGraphicsExtractor graphics, int width, int height, float pulse, int rgb, float radiusScale) {
        if (pulse <= 0.035f) {
            return;
        }
        float eased = 1.0f - pulse;
        int radiusX = 10 + (int)(eased * (float)Math.min(width, height) * 0.3f * radiusScale);
        int radiusY = Math.max(8, (int)((float)radiusX * 0.62f));
        int alpha = Mth.clamp((int)((int)(pulse * 205.0f)), (int)0, (int)205);
        int color = alpha << 24 | rgb & 0xFFFFFF;
        int centerX = width / 2;
        int centerY = height / 2;
        for (int point = 0; point < 48; ++point) {
            double angle = Math.PI * 2 * (double)point / 48.0;
            int x = centerX + (int)(Math.cos(angle) * (double)radiusX);
            int y = centerY + (int)(Math.sin(angle) * (double)radiusY);
            graphics.fill(x - 1, y - 1, x + 2, y + 2, color);
        }
    }

    private static void renderHitMarker(GuiGraphicsExtractor graphics, int width, int height, float strength) {
        int alpha = Mth.clamp((int)((int)(Math.max(CombatState.dealtPulse, CombatState.takenPulse) * 230.0f * strength)), (int)0, (int)230);
        if (alpha <= 2) {
            return;
        }
        int color = alpha << 24 | (CombatState.dealtPulse > CombatState.takenPulse ? 16250077 : 16737623);
        int centerX = width / 2;
        int centerY = height / 2;
        graphics.fill(centerX - 7, centerY - 1, centerX - 3, centerY + 1, color);
        graphics.fill(centerX + 3, centerY - 1, centerX + 7, centerY + 1, color);
        graphics.fill(centerX - 1, centerY - 7, centerX + 1, centerY - 3, color);
        graphics.fill(centerX - 1, centerY + 3, centerX + 1, centerY + 7, color);
    }

    private static void renderDamageDirection(GuiGraphicsExtractor graphics, int width, int height, float strength) {
        int alpha = Mth.clamp((int)((int)(CombatState.takenPulse * 190.0f * strength)), (int)0, (int)190);
        if (alpha <= 2) {
            return;
        }
        int side = CombatState.damageDirection < 0.0f ? -1 : 1;
        int centerX = width / 2;
        int centerY = height / 2;
        int color = alpha << 24 | 0xFF6557;
        for (int segment = 0; segment <= 10; ++segment) {
            double angle = -1.5707963267948966 + Math.PI * (double)segment / 10.0;
            int x = centerX + side * (16 + (int)(Math.cos(angle) * 6.0));
            int y = centerY + (int)(Math.sin(angle) * 22.0);
            graphics.fill(x - 1, y - 1, x + 2, y + 2, color);
        }
    }

    private static void renderCrystalIndicators(GuiGraphicsExtractor graphics, Minecraft client, int width, int height) {
        if (CombatState.settingsTelegraph <= 0.0f) {
            return;
        }
        for (CrystalSnapshot crystal : NEAR_CRYSTALS) {
            Vec3 relative = crystal.position.subtract(client.player.position());
            double distance = relative.length();
            if (distance > 20.0) continue;
            double targetYaw = Math.toDegrees(Math.atan2(relative.z, relative.x)) - 90.0;
            double delta = Mth.wrapDegrees((float)((float)targetYaw - client.player.getYRot()));
            int x = width / 2 + (int)(Mth.clamp((float)((float)delta / 90.0f), (float)-1.0f, (float)1.0f) * Math.min((float)width * 0.42f, 180.0f));
            int y = height / 2 - Math.max(18, height / 5);
            int alpha = Mth.clamp((int)((int)((1.0f - (float)distance / 24.0f) * 180.0f * CombatState.settingsTelegraph * KineticaClient.crystalFade(crystal))), (int)0, (int)180);
            if (alpha <= 0) continue;
            int color = alpha << 24 | 0xFFB347;
            graphics.fill(x - 5, y - 5, x + 6, y + 6, color);
            graphics.fill(x - 2, y - 8, x + 3, y + 9, color);
        }
    }

    private static void renderMeter(GuiGraphicsExtractor graphics, int width, int height) {
        int barWidth = 62;
        int x = width / 2 - barWidth / 2;
        int y = height / 2 + 18;
        graphics.fill(x, y, x + barWidth, y + 3, 0x77000000);
        graphics.fill(x, y, x + (int)((float)barWidth * CombatState.intensity), y + 3, -655186342);
    }

    private static float crystalFade(CrystalSnapshot crystal) {
        return crystal.fadeUntil == 0L ? 1.0f : Mth.clamp((float)((float)(crystal.fadeUntil - System.nanoTime()) / 5.0E8f), (float)0.0f, (float)1.0f);
    }

    static {
        previousHealth = -1.0f;
    }

    @Environment(value=EnvType.CLIENT)
    private record CrystalSnapshot(Vec3 position, int tick, long fadeUntil) {
    }

    @Environment(value=EnvType.CLIENT)
    private static final class ExplosionWave {
        private final Vec3 center;
        private final long expiresAt;
        private final float maximumRadius;
        private boolean burstEmitted;

        private ExplosionWave(Vec3 center, long expiresAt, float maximumRadius) {
            this.center = center;
            this.expiresAt = expiresAt;
            this.maximumRadius = maximumRadius;
        }
    }

    private static final class AnchorWave {
        private final Vec3 center;
        private final long expiresAt;
        private final float maximumRadius;
        private boolean burstEmitted;

        private AnchorWave(Vec3 center, long expiresAt, float maximumRadius) {
            this.center = center;
            this.expiresAt = expiresAt;
            this.maximumRadius = maximumRadius;
        }

    }

    private static final class BurstParticle {
        private final Particle particle;
        private final Vec3 center;
        private final Vec3 direction;
        private final double reach;
        private final int durationTicks;
        private int age;

        private BurstParticle(Particle particle, Vec3 center, Vec3 direction, double reach, int durationTicks) {
            this.particle = particle;
            this.center = center;
            this.direction = direction;
            this.reach = reach;
            this.durationTicks = durationTicks;
        }
    }
}
