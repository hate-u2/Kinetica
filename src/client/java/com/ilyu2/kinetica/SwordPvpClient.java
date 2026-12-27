package com.ilyu2.kinetica;

import java.util.HashMap;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

@Environment(EnvType.CLIENT)
public final class SwordPvpClient {
    private static final Map<Integer, PendingMelee> PENDING_MELEE = new HashMap<>();
    private static final Map<Integer, ArrowTrail> ARROW_TRAILS = new HashMap<>();
    private static final List<WorldSlash> WORLD_SLASHES = new ArrayList<>(8);
    private static final List<WorldPulse> WORLD_PULSES = new ArrayList<>(16);
    private static long drawStartedAt;
    private static boolean wasUsingBow;
    private static boolean wasUsingCrossbow;
    private static boolean wasCrossbowCharged;
    private static ItemStack trackedCrossbow = ItemStack.EMPTY;
    private static PendingCrossbowShot pendingCrossbowShot;
    private static boolean fullDrawCuePlayed;
    private static long quickChargeSoundAt;
    private static int sonicArrowCount;
    private static boolean nextArrowSonic;

    private SwordPvpClient() {
    }

    public static void recordAttack(Player player, Entity target) {
        Minecraft client = Minecraft.getInstance();
        if (player != client.player || target == null || !SwordPvpState.isEnabled()) {
            return;
        }
        ItemStack stack = player.getMainHandItem();
        boolean axe = stack.getItem() instanceof AxeItem;
        if (!axe && !SwordPvpClient.isSword(stack)) {
            return;
        }
        if (axe && !SwordPvpState.enabled("axeEnabled") || !axe && !SwordPvpState.enabled("swordEnabled")) {
            return;
        }
        float attackCharge = player.getAttackStrengthScale(0.0f);
        boolean critical = attackCharge >= SwordPvpState.value("chargeThreshold")
            && player.fallDistance > 0.0f && !player.onGround() && !player.isInWater()
            && !player.isInLava() && !player.isSprinting() && !player.isPassenger()
            && !player.onClimbable() && !player.isFallFlying();
        PendingMelee attack = new PendingMelee(
            stack.copy(),
            axe,
            attackCharge,
            critical,
            player.isSprinting(),
            System.currentTimeMillis() + 1200L
        );
        PENDING_MELEE.put(target.getId(), attack);
        if (PENDING_MELEE.size() > 16) {
            PENDING_MELEE.entrySet().removeIf(entry -> entry.getValue().expiresAt() < System.currentTimeMillis());
        }

    }

    public static void confirmHit(LivingEntity target, float damage, float direction) {
        PendingMelee attack = PENDING_MELEE.remove(target.getId());
        if (attack == null || attack.expiresAt() < System.currentTimeMillis()) {
            return;
        }
        boolean killed = target.isDeadOrDying() || target.getHealth() <= 0.0f;
        SwordPvpState.hit(
            attack.stack(),
            target,
            damage,
            direction,
            attack.charge(),
            attack.axe(),
            attack.critical(),
            attack.sprinting(),
            killed
        );
        if (SwordPvpState.isEnabled() && SwordPvpState.enabled("worldSlashEnabled")) {
            addWorldSlash(target, attack.critical(), attack.sprinting(), attack.axe());
        }
    }

    public static void tick(Minecraft client) {
        long now = System.currentTimeMillis();
        PENDING_MELEE.entrySet().removeIf(entry -> entry.getValue().expiresAt() < now);
        if (client.player == null || client.level == null) {
            resetTransientState();
            return;
        }
        if (!SwordPvpState.isEnabled()) {
            WORLD_SLASHES.clear();
            WORLD_PULSES.clear();
            pendingCrossbowShot = null;
        }
        tickWorldSlashes(client);
        ItemStack using = client.player.isUsingItem() ? client.player.getUseItem() : ItemStack.EMPTY;
        boolean usingBow = using.is(Items.BOW);
        boolean usingCrossbow = using.is(Items.CROSSBOW);
        if (usingBow && !wasUsingBow) {
            drawStartedAt = now;
            fullDrawCuePlayed = false;
        } else if (usingBow) {
            long drawDuration = now - drawStartedAt;
            SwordPvpState.updateBowDraw(Mth.clamp(drawDuration / 1000.0f, 0.0f, 1.0f));
            if (drawDuration >= 350L && now - quickChargeSoundAt >= 420L
                && SwordPvpState.isEnabled() && SwordPvpState.enabled("bowEnabled") && SwordPvpState.enabled("bowDraw")) {
                SwordPvpState.playSound("Bow draw", 0.18f, 0.8f + Mth.clamp(drawDuration / 1400.0f, 0.0f, 0.8f));
                quickChargeSoundAt = now;
            }
            if (!fullDrawCuePlayed && drawDuration >= 1000L
                && SwordPvpState.isEnabled() && SwordPvpState.enabled("bowEnabled") && SwordPvpState.enabled("bowDraw")) {
                SwordPvpState.playSound("Bow full charge", 0.45f);
                fullDrawCuePlayed = true;
            }
        } else if (wasUsingBow && SwordPvpState.isEnabled() && SwordPvpState.enabled("bowEnabled")) {
            SwordPvpState.updateBowDraw(0.0f);
            ItemStack bow = client.player.getMainHandItem().is(Items.BOW)
                ? client.player.getMainHandItem()
                : client.player.getOffhandItem().is(Items.BOW) ? client.player.getOffhandItem() : ItemStack.EMPTY;
            SwordPvpState.bowReleased(bow);
            if (fullDrawCuePlayed && SwordPvpState.enabled("sonicPower")
                && CombatState.hasEnchantment(bow, net.minecraft.world.item.enchantment.Enchantments.POWER)) {
                nextArrowSonic = true;
                sonicArrowCount = 1;
                SwordPvpState.playSound("Sonic crack", 0.45f, 1.25f);
            }
        }
        if (usingCrossbow && !wasUsingCrossbow) {
            drawStartedAt = now;
        } else if (usingCrossbow && SwordPvpState.isEnabled() && SwordPvpState.enabled("crossbowEnabled")
            && SwordPvpState.enabled("quickCharge") && CombatState.hasEnchantment(using, net.minecraft.world.item.enchantment.Enchantments.QUICK_CHARGE)
            && now - quickChargeSoundAt >= 260L) {
            SwordPvpState.playSound("Quick Charge", 0.16f, 1.1f);
            quickChargeSoundAt = now;
        }
        ItemStack crossbow = heldCrossbow(client.player);
        boolean crossbowCharged = !crossbow.isEmpty() && CrossbowItem.isCharged(crossbow);
        if (crossbow != trackedCrossbow) {
            trackedCrossbow = crossbow;
            wasCrossbowCharged = crossbowCharged;
        } else {
            if (SwordPvpState.isEnabled() && SwordPvpState.enabled("crossbowEnabled")
                && SwordPvpState.enabled("crossbowLoad") && crossbowCharged && !wasCrossbowCharged
                && wasUsingCrossbow) {
                SwordPvpState.playSound("Crossbow loaded", 0.45f);
            }
            if (SwordPvpState.isEnabled() && SwordPvpState.enabled("crossbowEnabled")
                && wasCrossbowCharged && !crossbowCharged) {
                boolean multiShot = SwordPvpState.enabled("multiShot")
                    && CombatState.hasEnchantment(trackedCrossbow, net.minecraft.world.item.enchantment.Enchantments.MULTISHOT);
                boolean piercing = SwordPvpState.enabled("sonicEnabled")
                    && CombatState.hasEnchantment(trackedCrossbow, net.minecraft.world.item.enchantment.Enchantments.PIERCING);
                pendingCrossbowShot = new PendingCrossbowShot(
                    crossbow,
                    multiShot,
                    piercing,
                    now + 500L
                );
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
        SwordPvpClient.updateArrowTrails(client);
    }

    public static void incomingDamage(float amount, float direction) {
        SwordPvpState.incomingDamage(amount, direction);
        Minecraft client = Minecraft.getInstance();
        if (client.player != null && SwordPvpState.isEnabled() && SwordPvpState.enabled("showTakenHits")) {
            addWorldPulse(client.player, false, 0xE84B4B);
        }
    }

    public static void onShieldBlockSound() {
        SwordPvpState.shieldBlockSound();
        if (SwordPvpState.isEnabled() && SwordPvpState.enabled("shieldEnabled") && SwordPvpState.enabled("shieldBlock")) {
            addPlayerShieldPulse();
        }
    }

    private static boolean isSword(ItemStack stack) {
        return stack.is(Items.WOODEN_SWORD)
            || stack.is(Items.STONE_SWORD)
            || stack.is(Items.COPPER_SWORD)
            || stack.is(Items.IRON_SWORD)
            || stack.is(Items.GOLDEN_SWORD)
            || stack.is(Items.DIAMOND_SWORD)
            || stack.is(Items.NETHERITE_SWORD);
    }

    private static void addWorldSlash(LivingEntity target, boolean critical, boolean sprinting, boolean axe) {
        while (WORLD_SLASHES.size() >= 8) {
            WORLD_SLASHES.remove(0);
        }
        Minecraft client = Minecraft.getInstance();
        Vec3 targetPosition = target.position();
        Vec3 towardAttacker = client.player.position().subtract(targetPosition);
        towardAttacker = new Vec3(towardAttacker.x, 0.0, towardAttacker.z);
        if (towardAttacker.lengthSqr() < 1.0E-4) {
            towardAttacker = new Vec3(client.player.getLookAngle().x, 0.0, client.player.getLookAngle().z);
        }
        if (towardAttacker.lengthSqr() < 1.0E-4) {
            towardAttacker = new Vec3(0.0, 0.0, 1.0);
        }
        towardAttacker = towardAttacker.normalize();
        int durationTicks = Math.max(8, Mth.ceil(SwordPvpState.value("worldSlashDuration") * 20.0f));
        float angle = critical || axe ? 90.0f : sprinting ? 0.0f : SwordPvpState.slashAngle();
        WORLD_SLASHES.add(new WorldSlash(
            target.getId(),
            targetPosition,
            towardAttacker,
            SwordPvpState.slashColor(),
            angle,
            durationTicks
        ));
    }

    private static void tickWorldSlashes(Minecraft client) {
        for (int index = WORLD_SLASHES.size() - 1; index >= 0; index--) {
            WorldSlash slash = WORLD_SLASHES.get(index);
            slash.age++;
            if (slash.age >= slash.durationTicks) {
                WORLD_SLASHES.remove(index);
                continue;
            }
            if (!CombatState.particleModeEnabled || slash.age >= slash.durationTicks * 0.55f) {
                continue;
            }
            Entity attached = client.level.getEntity(slash.targetId);
            Vec3 center = SwordPvpState.enabled("followTarget") && attached instanceof LivingEntity
                ? attached.position()
                : slash.center;
            float radius = SwordPvpState.value("arcSize") * Mth.clamp(SwordPvpState.slashScale(), 0.55f, 1.8f);
            int requestedParticles = Mth.clamp(CombatState.particleModeCount, 8, 300);
            int visibleParticles = Mth.floor(requestedParticles * slash.age / (slash.durationTicks * 0.55f));
            int firstParticle = slash.lastParticleIndex;
            slash.lastParticleIndex = Math.max(slash.lastParticleIndex, visibleParticles);
            for (int particle = firstParticle; particle < visibleParticles; particle++) {
                float fraction = (particle + 0.5f) / requestedParticles;
                Vec3 position = worldSlashPoint(slash, center, fraction, radius);
                Vec3 tangent = slashTangent(slash, fraction);
                KineticaClient.spawnSwordPvpParticle(position, tangent.scale(0.025));
            }
        }
        for (int index = WORLD_PULSES.size() - 1; index >= 0; index--) {
            WorldPulse pulse = WORLD_PULSES.get(index);
            pulse.age++;
            if (pulse.age >= pulse.durationTicks) {
                WORLD_PULSES.remove(index);
                continue;
            }
            if (!CombatState.particleModeEnabled || pulse.age != 1) {
                continue;
            }
            Entity attached = pulse.targetId < 0 ? null : client.level.getEntity(pulse.targetId);
            Vec3 center = attached == null ? pulse.center : attached.position();
            int count = Mth.clamp(CombatState.particleModeCount / 6, 1, 50);
            for (int particle = 0; particle < count; particle++) {
                double angle = Math.PI * 2.0 * particle / count;
                Vec3 position = center.add(Math.cos(angle) * 0.45, pulse.ground ? 0.08 : 0.9, Math.sin(angle) * 0.45);
                KineticaClient.spawnSwordPvpParticle(position,
                    new Vec3(Math.cos(angle) * 0.04, 0.02, Math.sin(angle) * 0.04));
            }
        }
    }

    private static void addWorldPulse(Entity target, boolean ground, int color) {
        while (WORLD_PULSES.size() >= 16) {
            WORLD_PULSES.remove(0);
        }
        WORLD_PULSES.add(new WorldPulse(target.getId(), target.position(), color, ground, 10));
    }

    private static void addPlayerShieldPulse() {
        Minecraft client = Minecraft.getInstance();
        if (client.player == null) {
            return;
        }
        while (WORLD_PULSES.size() >= 16) {
            WORLD_PULSES.remove(0);
        }
        WORLD_PULSES.add(new WorldPulse(client.player.getId(), client.player.position(), 0xA9E9FF, false, 8));
    }

    private static Vec3 slashTangent(WorldSlash slash, float fraction) {
        double angle = (fraction - 0.5) * Math.toRadians(150.0) + Math.toRadians(slash.angle);
        Vec3 right = new Vec3(-slash.towardAttacker.z, 0.0, slash.towardAttacker.x);
        return right.scale(-Math.sin(angle)).add(0.0, Math.cos(angle) * 0.62, 0.0).normalize();
    }

    private static ItemStack heldCrossbow(Player player) {
        ItemStack mainHand = player.getMainHandItem();
        return mainHand.is(Items.CROSSBOW)
            ? mainHand
            : player.getOffhandItem().is(Items.CROSSBOW) ? player.getOffhandItem() : ItemStack.EMPTY;
    }

    public static void renderHud(GuiGraphicsExtractor graphics, int width, int height) {
        if (!SwordPvpState.isEnabled()) {
            return;
        }
        float progress = SwordPvpState.slashProgress();
        if (progress > 0.01f) {
            float opacity = Mth.clamp(SwordPvpState.value("slashOpacity") * CombatState.settingsVisual, 0.0f, 1.0f);
            int alpha = Mth.clamp((int)(progress * opacity * 225.0f), 0, 225);
            int color = alpha << 24 | SwordPvpState.slashColor() & 0x00FFFFFF;
            int slashWidth = Math.max(12, (int)(Math.min(width, height) * 0.26f * SwordPvpState.slashScale() * progress));
            int thickness = Math.max(1, (int)(5.0f * SwordPvpState.value("swordThickness") * progress));
            int centerX = width / 2;
            int centerY = height / 2;
            if (SwordPvpState.enabled("slashEnabled") || SwordPvpState.enabled("showTakenHits")) {
                if (Math.abs(SwordPvpState.slashAngle()) > 60.0f) {
                    graphics.fill(centerX - thickness / 2, centerY - slashWidth / 2, centerX + thickness / 2 + 1,
                        centerY + slashWidth / 2, color);
                } else if (SwordPvpState.slashAngle() == 0.0f) {
                    graphics.fill(centerX - slashWidth / 2, centerY - thickness / 2, centerX + slashWidth / 2,
                        centerY + thickness / 2 + 1, color);
                } else {
                    boolean leftToRight = SwordPvpState.slashAngle() < 0.0f;
                    int pieces = 8;
                    for (int piece = 0; piece < pieces; piece++) {
                        int pieceWidth = slashWidth / pieces + 1;
                        int x = centerX - slashWidth / 2 + piece * slashWidth / pieces;
                        int y = centerY + (leftToRight ? -1 : 1) * (piece * 2 - pieces) * thickness;
                        graphics.fill(x, y, x + pieceWidth, y + thickness, color);
                        if (SwordPvpState.enabled("glow")) {
                            int glow = alpha / 3 << 24 | SwordPvpState.slashColor() & 0x00FFFFFF;
                            graphics.fill(x, y - thickness, x + pieceWidth, y + thickness * 2, glow);
                        }
                    }
                }
                if (SwordPvpState.enabled("cutLine")) {
                    graphics.fill(width / 2 - 9, height / 2 + 13, width / 2 + 9, height / 2 + 14,
                        alpha / 3 << 24 | 0x00FFFFFF);
                }
            }
        }
        if (SwordPvpState.enabled("comboEnabled") && SwordPvpState.comboCount() > 1) {
            graphics.centeredText(Minecraft.getInstance().font, "COMBO " + SwordPvpState.comboCount(),
                width / 2, height / 2 + 26, 0xFFFFE6A3);
        }
        float drawProgress = SwordPvpState.bowDrawProgress();
        if (drawProgress > 0.02f) {
            int barWidth = 56;
            int x = width / 2 - barWidth / 2;
            int y = height / 2 + 19;
            graphics.fill(x, y, x + barWidth, y + 3, 0x880A1720);
            graphics.fill(x, y, x + Math.round(barWidth * drawProgress), y + 3, 0xCCDBF4FF);
        }
        float shieldFlash = SwordPvpState.shieldFlash();
        if (shieldFlash > 0.02f) {
            int alpha = Mth.clamp((int)(shieldFlash * 44.0f), 0, 60) << 24;
            graphics.fill(0, 0, width, 2, alpha | 0x00E8F4FF);
            graphics.fill(0, height - 2, width, height, alpha | 0x00E8F4FF);
        }
    }

    private static void updateArrowTrails(Minecraft client) {
        boolean bowTrailEnabled = SwordPvpState.enabled("bowEnabled") && SwordPvpState.enabled("bowTrail");
        boolean sonicTrailEnabled = SwordPvpState.enabled("crossbowEnabled") && SwordPvpState.enabled("sonicEnabled");
        if (!SwordPvpState.isEnabled() || client.level == null) {
            ARROW_TRAILS.clear();
            pendingCrossbowShot = null;
            return;
        }
        if (!bowTrailEnabled && !sonicTrailEnabled && pendingCrossbowShot == null) {
            ARROW_TRAILS.clear();
            return;
        }
        ARROW_TRAILS.entrySet().removeIf(entry -> client.level.getEntity(entry.getKey()) == null);
        int tracked = 0;
        for (Entity entity : client.level.entitiesForRendering()) {
            if (!(entity instanceof AbstractArrow arrow) || arrow.getOwner() != client.player) {
                continue;
            }
            ArrowTrail trail = ARROW_TRAILS.get(arrow.getId());
            if (trail == null) {
                PendingCrossbowShot shot = pendingCrossbowShot;
                if (shot != null && shot.expiresAt() >= System.currentTimeMillis()
                    && arrow.tickCount <= 4 && arrow.position().distanceToSqr(client.player.position()) <= 64.0) {
                    SwordPvpState.crossbowFired(shot.multiShot());
                    SwordPvpState.playSound("Crossbow fire", 0.6f);
                    if (shot.piercing()) {
                        nextArrowSonic = true;
                        sonicArrowCount = shot.multiShot() ? 3 : 1;
                        SwordPvpState.playSound("Sonic crack", 0.5f, 1.25f);
                    }
                    pendingCrossbowShot = null;
                }
                boolean sonic = nextArrowSonic && sonicArrowCount > 0;
                if (!bowTrailEnabled && !sonic) continue;
                trail = new ArrowTrail(sonic, arrow.position());
                ARROW_TRAILS.put(arrow.getId(), trail);
                if (sonic) {
                    addWorldPulse(arrow, false, 0xA9E9FF);
                }
                if (sonicArrowCount > 0) {
                    sonicArrowCount--;
                    if (sonicArrowCount == 0) nextArrowSonic = false;
                }
            }
            if (!trail.sonic && !bowTrailEnabled) continue;
            if (tracked++ >= 4) break;
            Vec3 position = arrow.position();
            trail.distance += position.distanceTo(trail.lastPosition);
            trail.lastPosition = position;
            if (trail.sonic && SwordPvpState.canPlaySonicFlyby() && !trail.flybyPlayed && trail.distance >= SwordPvpState.value("sonicDelay")
                && position.distanceToSqr(client.player.position()) <= SwordPvpState.value("sonicRange") * SwordPvpState.value("sonicRange")) {
                SwordPvpState.playSound("Sonic flyby", 0.5f, 0.8f);
                trail.flybyPlayed = true;
            }
            if (trail.sonic && !trail.impactPlayed && arrow.onGround()) {
                SwordPvpState.sonicImpact();
                trail.impactPlayed = true;
            }
            if (CombatState.particleModeEnabled && arrow.tickCount % 3 == 0) {
                Vec3 velocity = arrow.getDeltaMovement();
                int particles = Mth.clamp((CombatState.particleModeCount + 23) / 24, 1, 13);
                for (int particle = 0; particle < particles; particle++) {
                    float fraction = (particle + 1.0f) / (particles + 1.0f);
                    KineticaClient.spawnSwordPvpParticle(position.subtract(velocity.scale(fraction * 0.45f)), velocity.scale(0.015));
                }
            }
        }
    }

    public static void renderWorld(net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext context) {
        Minecraft client = Minecraft.getInstance();
        renderWorldSlashes(context, client);
        boolean bowTrailEnabled = SwordPvpState.enabled("bowEnabled") && SwordPvpState.enabled("bowTrail");
        boolean sonicTrailEnabled = SwordPvpState.enabled("crossbowEnabled") && SwordPvpState.enabled("sonicEnabled");
        if (!SwordPvpState.isEnabled() || !bowTrailEnabled && !sonicTrailEnabled
            || client.player == null || client.level == null || client.gameRenderer == null || ARROW_TRAILS.isEmpty()) {
            return;
        }
        PoseStack matrices = context.matrices();
        if (matrices == null || context.consumers() == null) {
            return;
        }
        Vec3 camera = client.gameRenderer.mainCamera().position();
        PoseStack.Pose pose = matrices.last();
        var matrix = pose.pose();
        VertexConsumer vertices = context.consumers().getBuffer(RenderTypes.debugQuads());
        int rendered = 0;
        for (Entity entity : client.level.entitiesForRendering()) {
            if (!(entity instanceof AbstractArrow arrow) || arrow.getOwner() != client.player || rendered++ >= 4) {
                continue;
            }
            ArrowTrail trail = ARROW_TRAILS.get(arrow.getId());
            if (trail == null || !trail.sonic && !bowTrailEnabled) continue;
            Vec3 end = arrow.position().subtract(camera);
            Vec3 direction = arrow.getDeltaMovement().normalize();
            Vec3 start = end.subtract(direction.scale(SwordPvpState.value("bowTrailLength") * 3.0f));
            int color = trail.sonic ? 0xA9E9FF : SwordPvpState.slashColor();
            int alpha = trail.sonic ? 185 : 135;
            KineticaClient.drawWorldLine(vertices, matrix, pose,
                (float)start.x, (float)start.y, (float)start.z, (float)end.x, (float)end.y, (float)end.z,
                color >> 16 & 255, color >> 8 & 255, color & 255, alpha, trail.sonic ? 2.2f : 1.0f);
        }
    }

    private static void renderWorldSlashes(
        net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext context,
        Minecraft client
    ) {
        if (!SwordPvpState.isEnabled() || client.player == null || client.level == null || client.gameRenderer == null) {
            return;
        }
        PoseStack matrices = context.matrices();
        if (matrices == null || context.consumers() == null) {
            return;
        }
        boolean particleMode = CombatState.particleModeEnabled;
        String particleStyle = SwordPvpState.particleSlashStyle();
        Vec3 camera = client.gameRenderer.mainCamera().position();
        PoseStack.Pose pose = matrices.last();
        var matrix = pose.pose();
        VertexConsumer vertices = context.consumers().getBuffer(RenderTypes.debugQuads());
        renderWorldPulses(client, camera, vertices, matrix, pose);
        if (WORLD_SLASHES.isEmpty() || particleMode && particleStyle.equals("Replace ribbon")) {
            return;
        }
        for (WorldSlash slash : WORLD_SLASHES) {
            Entity attached = client.level.getEntity(slash.targetId);
            Vec3 center = SwordPvpState.enabled("followTarget") && attached instanceof LivingEntity
                ? attached.position()
                : slash.center;
            double distance = center.distanceTo(camera);
            float radius = SwordPvpState.value("arcSize")
                * Mth.clamp(SwordPvpState.slashScale(), 0.55f, 1.8f)
                * (1.0f + Mth.clamp((float)distance / 48.0f, 0.0f, 1.0f) * SwordPvpState.value("distanceBoost"));
            float reveal = Mth.clamp(slash.age / (slash.durationTicks * 0.55f), 0.0f, 1.0f);
            float fade = 1.0f - Mth.clamp((slash.age / (float)slash.durationTicks - 0.45f) / 0.55f, 0.0f, 1.0f);
            int segments = Math.max(1, Mth.ceil(24.0f * reveal));
            for (int segment = 0; segment < segments; segment++) {
                float from = segment / 24.0f;
                float to = Math.min((segment + 1) / 24.0f, reveal);
                float taper = Mth.clamp(Math.min(from, 1.0f - to) * 8.0f, 0.25f, 1.0f);
                float tailFade = Mth.clamp((reveal - from) * 8.0f, 0.12f, 1.0f);
                int alpha = Mth.clamp((int)(255.0f * (SwordPvpState.value("minimumAlpha")
                    + (1.0f - SwordPvpState.value("minimumAlpha")) * fade) * taper * tailFade
                    * SwordPvpState.value("slashOpacity") * CombatState.settingsVisual), 0, 255);
                Vec3 first = worldSlashPoint(slash, center, from, radius).subtract(camera);
                Vec3 second = worldSlashPoint(slash, center, to, radius).subtract(camera);
                if (!particleMode || particleStyle.equals("Ribbon + particles")
                    || particleStyle.equals("Particles only on core")) {
                    float thickness = Mth.clamp(SwordPvpState.value("coreThickness") / 16.0f, 0.8f, 5.0f);
                    KineticaClient.drawWorldLine(vertices, matrix, pose,
                        (float)first.x, (float)first.y, (float)first.z, (float)second.x, (float)second.y, (float)second.z,
                        255, 255, 255, alpha, thickness * taper);
                }
            }
        }
    }

    private static void renderWorldPulses(
        Minecraft client,
        Vec3 camera,
        VertexConsumer vertices,
        org.joml.Matrix4f matrix,
        PoseStack.Pose pose
    ) {
        for (WorldPulse pulse : WORLD_PULSES) {
            Entity attached = pulse.targetId < 0 ? null : client.level.getEntity(pulse.targetId);
            Vec3 center = attached != null
                ? attached.position()
                : pulse.center;
            float progress = pulse.age / (float)pulse.durationTicks;
            float radius = 0.25f + progress * (pulse.ground ? 1.0f : 0.7f);
            float y = pulse.ground ? 0.08f : 0.9f;
            int alpha = Mth.clamp((int)(220.0f * (1.0f - progress) * CombatState.settingsVisual), 0, 220);
            for (int segment = 0; segment < 24; segment++) {
                double firstAngle = Math.PI * 2.0 * segment / 24.0;
                double secondAngle = Math.PI * 2.0 * (segment + 1) / 24.0;
                Vec3 first = center.add(Math.cos(firstAngle) * radius, y, Math.sin(firstAngle) * radius).subtract(camera);
                Vec3 second = center.add(Math.cos(secondAngle) * radius, y, Math.sin(secondAngle) * radius).subtract(camera);
                KineticaClient.drawWorldLine(vertices, matrix, pose,
                    (float)first.x, (float)first.y, (float)first.z, (float)second.x, (float)second.y, (float)second.z,
                    pulse.color >> 16 & 255, pulse.color >> 8 & 255, pulse.color & 255, alpha, 36.0f);
            }
        }
    }

    private static Vec3 worldSlashPoint(WorldSlash slash, Vec3 center, float fraction, float radius) {
        Vec3 right = new Vec3(-slash.towardAttacker.z, 0.0, slash.towardAttacker.x);
        double angle = Math.toRadians(slash.angle);
        Vec3 direction = right.scale(Math.cos(angle)).add(0.0, Math.sin(angle), 0.0);
        return center.add(slash.towardAttacker.scale(0.24)).add(0.0, 1.0, 0.0)
            .add(direction.scale((fraction - 0.5) * radius * 1.6));
    }

    private static void resetTransientState() {
        PENDING_MELEE.clear();
        ARROW_TRAILS.clear();
        WORLD_SLASHES.clear();
        WORLD_PULSES.clear();
        SwordPvpState.resetTransient();
        drawStartedAt = 0L;
        wasUsingBow = false;
        wasUsingCrossbow = false;
        wasCrossbowCharged = false;
        trackedCrossbow = ItemStack.EMPTY;
        pendingCrossbowShot = null;
        fullDrawCuePlayed = false;
        sonicArrowCount = 0;
        nextArrowSonic = false;
    }

    private static final class ArrowTrail {
        private final boolean sonic;
        private Vec3 lastPosition;
        private double distance;
        private boolean flybyPlayed;
        private boolean impactPlayed;

        private ArrowTrail(boolean sonic, Vec3 position) {
            this.sonic = sonic;
            this.lastPosition = position;
        }
    }

    private record PendingMelee(ItemStack stack, boolean axe, float charge, boolean critical, boolean sprinting, long expiresAt) {
    }

    private record PendingCrossbowShot(ItemStack sourceStack, boolean multiShot, boolean piercing, long expiresAt) {
    }

    private static final class WorldSlash {
        private final int targetId;
        private final Vec3 center;
        private final Vec3 towardAttacker;
        private final int color;
        private final float angle;
        private final int durationTicks;
        private int age;
        private int lastParticleIndex;

        private WorldSlash(int targetId, Vec3 center, Vec3 towardAttacker, int color, float angle, int durationTicks) {
            this.targetId = targetId;
            this.center = center;
            this.towardAttacker = towardAttacker;
            this.color = color;
            this.angle = angle;
            this.durationTicks = durationTicks;
        }
    }

    private static final class WorldPulse {
        private final int targetId;
        private final Vec3 center;
        private final int color;
        private final boolean ground;
        private final int durationTicks;
        private int age;

        private WorldPulse(int targetId, Vec3 center, int color, boolean ground, int durationTicks) {
            this.targetId = targetId;
            this.center = center;
            this.color = color;
            this.ground = ground;
            this.durationTicks = durationTicks;
        }
    }
}
