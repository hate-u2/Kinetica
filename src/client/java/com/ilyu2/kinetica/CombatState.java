package com.ilyu2.kinetica;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.nio.file.attribute.FileAttribute;
import java.io.OutputStream;
import java.util.Properties;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

@Environment(value=EnvType.CLIENT)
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
    public static float settingsCamera;
    public static float settingsVisual;
    public static float settingsImpact;
    public static float settingsBlast;
    public static float settingsAnchor;
    public static float settingsAnchorFov;
    public static float settingsAnchorImpact;
    public static float settingsAnchorShockwave;
    public static float settingsAnchorWaveSize;
    public static float settingsPearl;
    public static float settingsHealth;
    public static float settingsTotem;
    public static float settingsMovementFov;
    public static float settingsStrafeRoll;
    public static float settingsPanicTilt;
    public static float settingsPanicThreshold;
    public static float settingsShockwave;
    public static float settingsShockwaveGlow;
    public static float settingsFlash;
    public static float settingsAudio;
    public static float settingsHeartbeat;
    public static float settingsAmbientDuck;
    public static float settingsMusic;
    public static float settingsBlastLayers;
    public static float settingsTelegraph;
    public static float settingsHud;
    public static float settingsDamageArc;
    public static float settingsHitMarker;
    public static boolean maceModeEnabled;
    public static float settingsMaceCamera;
    public static float settingsMaceImpact;
    public static float settingsMaceFov;
    public static float settingsMaceFlash;
    public static float settingsMaceAudio;
    public static float settingsMaceAerial;
    public static float settingsMaceSpear;
    public static float settingsMaceStrongImpact;
    public static float settingsMaceGlobalSync;
    public static float settingsMaceUnenchantedCamera;
    public static float settingsMaceUnenchantedFov;
    public static float settingsMaceUnenchantedVisual;
    public static float settingsMaceUnenchantedAudio;
    public static boolean settingsMaceUnenchantedFlash;
    public static float settingsMaceDensityCamera;
    public static float settingsMaceDensityFov;
    public static float settingsMaceDensityVisual;
    public static float settingsMaceDensityAudio;
    public static boolean settingsMaceDensityFlash;
    public static float settingsMaceBreachCamera;
    public static float settingsMaceBreachFov;
    public static float settingsMaceBreachVisual;
    public static float settingsMaceBreachAudio;
    public static boolean settingsMaceBreachFlash;
    public static boolean settingsMaceCameraRoll;
    public static boolean settingsMaceFlashEnabled;
    public static boolean settingsMaceAerialEffects;
    public static boolean settingsMaceSpearEffects;
    public static boolean settingsMaceSyncProfiles;
    public static boolean settingsMaceWindBurstEnabled;
    public static boolean settingsLungeEffectEnabled;
    public static float settingsLungeEffect;
    public static boolean particleModeEnabled;
    public static String particleModeId;
    public static String particleModeColor;
    public static int particleModeCount;
    public static boolean particleModeGlow;
    public static boolean particleModeBurst;
    public static boolean particleModeExplodePlayers;
    public static boolean setupComplete;
    public static float macePulse;
    public static float maceFovPulse;
    public static float maceImpactKick;
    public static float maceRoll;
    public static float maceAudio;
    public static float maceDirection;
    public static MaceProfile activeMaceProfile = MaceProfile.UNENCHANTED;
    public static float maceVisualStrength;
    public static float maceFlashStrength;
    public static boolean maceWeaponActive;
    public static float windBurstPulse;
    public static float spearPulse;
    public static float lungePulse;
    public static float spearCharge;
    public static boolean panic;
    public static boolean showMeter;
    public static boolean autoScale;
    public static boolean autoMinimalHud;
    public static boolean hideScoreboardInCombat;
    public static boolean hideChatInCombat;
    public static boolean hideTitlesInCombat;
    public static boolean screenRipples;
    public static boolean worldShockwaveFadingTrail;
    public static boolean worldShockwaveMotionBlur;
    public static boolean enhancedExplosionSounds;
    public static boolean playtesterCrystalGlow;
    public static float playtesterExplosionSensitivity;
    public static float playtesterCrystalSize;
    public static float playtesterOrbitDistance;
    public static float playtesterOrbitSpeed;
    public static boolean playtesterFollowEnderPearl;
    public static boolean playtesterCrystalCritSound;
    public static boolean playtesterComboCounterEnabled;
    public static boolean playtesterComboRainbow;
    public static boolean playtesterIdleCrystalFighting;
    public static boolean playtesterCombatCrystalFighting;
    public static boolean playtesterCrystalFleeInCombat;
    public static String playtesterComboHexColor;
    public static float playtesterDragonSize;
    public static float playtesterDragonOrbitDistance;
    public static float playtesterDragonFlightSpeed;
    private static long lastUpdate;

    private CombatState() {
    }

    public static void tick() {
        long now = System.nanoTime();
        float delta = Math.min((float)(now - lastUpdate) / 1.0E9f, 0.1f);
        lastUpdate = now;
        float healthThreat = 0.0f;
        Minecraft client = Minecraft.getInstance();
        if (client.player != null) {
            float health = client.player.getHealth() / Math.max(1.0f, client.player.getMaxHealth());
            healthThreat = Mth.clamp((float)((0.3f - health) / 0.3f), (float)0.0f, (float)1.0f);
        }
        float panicTarget = settingsPanicThreshold <= 0.0f || client.player == null ? 0.0f : Mth.clamp((float)((settingsPanicThreshold - client.player.getHealth() / Math.max(1.0f, client.player.getMaxHealth())) / settingsPanicThreshold), (float)0.0f, (float)1.0f);
        panicSway = Mth.lerp((float)Mth.clamp((float)(delta * 4.5f), (float)0.0f, (float)1.0f), (float)panicSway, (float)panicTarget);
        intensity = Mth.clamp((float)(CombatState.decay(intensity, delta, 1.8f) + delta * (crystalThreat * 0.22f + healthThreat * 0.12f)), (float)0.0f, (float)1.0f);
        zoomPulse = CombatState.release(zoomPulse, delta, 6.8f);
        widenPulse = CombatState.release(widenPulse, delta, 6.8f);
        blastPulse = CombatState.release(blastPulse, delta, 6.8f);
        takenPulse = CombatState.release(takenPulse, delta, 6.8f);
        dealtPulse = CombatState.release(dealtPulse, delta, 6.8f);
        totemPulse = CombatState.release(totemPulse, delta, 6.8f);
        anchorPulse = CombatState.release(anchorPulse, delta, 6.8f);
        anchorZoomPulse = CombatState.release(anchorZoomPulse, delta, 6.8f);
        pearlPulse = CombatState.release(pearlPulse, delta, 6.8f);
        crystalPulse = CombatState.release(crystalPulse, delta, 6.8f);
        macePulse = CombatState.release(macePulse, delta, 5.8f);
        maceFovPulse = CombatState.release(maceFovPulse, delta, 5.2f);
        windBurstPulse = CombatState.release(windBurstPulse, delta, 3.8f);
        spearPulse = CombatState.release(spearPulse, delta, 7.0f);
        lungePulse = CombatState.release(lungePulse, delta, 4.5f);
        spearCharge = Mth.lerp(Mth.clamp(delta * 9.0f, 0.0f, 1.0f), spearCharge, 0.0f);
        SwordPvpState.tick(delta);
        maceImpactKick = CombatState.decay(maceImpactKick, delta, 0.13f);
        maceRoll = CombatState.decay(maceRoll, delta, 0.11f);
        maceAudio = CombatState.decay(maceAudio, delta, 1.25f);
        cameraKick = CombatState.decay(cameraKick, delta, 0.09f);
        cameraYawKick = CombatState.decay(cameraYawKick, delta, 0.09f);
        anchorCameraKick = CombatState.decay(anchorCameraKick, delta, 0.09f);
        anchorCameraYawKick = CombatState.decay(anchorCameraYawKick, delta, 0.09f);
        roll = CombatState.decay(roll, delta, 0.09f);
        audioPulse = CombatState.decay(audioPulse, delta, 1.0f);
    }

    public static boolean isCombatActive() {
        if (panic) {
            return false;
        }
        long now = System.nanoTime();
        if (intensity > 0.25f) {
            combatActiveUntil = now + 2_500_000_000L;
            return true;
        }
        return now < combatActiveUntil;
    }

    public static void hitTaken(float amount, float direction) {
        if (Math.abs(direction) < 0.1f && System.nanoTime() - lastBlastAt < 500000000L) {
            direction = lastBlastDirection;
        }
        float strength = Mth.clamp((float)(amount / 8.0f), (float)0.15f, (float)1.0f);
        intensity = Math.min(1.0f, intensity + 0.25f + strength * 0.25f);
        takenPulse = Math.min(1.0f, takenPulse + 0.75f + strength * 0.4f);
        widenPulse = Math.min(1.0f, widenPulse + 0.9f + strength * 0.3f);
        damageDirection = direction;
        roll = Mth.clamp((float)(roll + direction * (0.018f + strength * 0.018f)), (float)-0.045f, (float)0.045f);
        audioPulse = Math.min(1.0f, audioPulse + strength * 0.7f);
    }

    public static void hitDealt(float amount) {
        float strength = Mth.clamp((float)(amount / 8.0f), (float)0.15f, (float)1.0f);
        intensity = Math.min(1.0f, intensity + 0.2f + strength * 0.25f);
        dealtPulse = Math.min(1.0f, dealtPulse + 1.0f);
        zoomPulse = Math.min(1.0f, zoomPulse + 0.9f);
    }

    public static void triggerMaceImpact(float amount, float direction, boolean aerial, boolean spear, boolean strong) {
        triggerMaceImpact(amount, direction, aerial, spear, strong, activeMaceProfile);
    }

    public static void triggerMaceImpact(float amount, float direction, boolean aerial, boolean spear, boolean strong, MaceProfile profile) {
        if (!maceModeEnabled || spear && !settingsMaceSpearEffects) {
            return;
        }
        if (profile == null) {
            profile = MaceProfile.UNENCHANTED;
        }
        setActiveMaceProfile(profile);
        float strength = Mth.clamp((float)(amount / 10.0f), (float)0.2f, (float)1.2f);
        float aerialBoost = aerial && settingsMaceAerialEffects ? settingsMaceAerial : 0.0f;
        float weaponBias = spear && settingsMaceSpearEffects ? settingsMaceSpear : 1.0f;
        float strongBias = strong ? settingsMaceStrongImpact : 1.0f;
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
        float flashScale = (settingsMaceFlashEnabled ? switch (profile) {
            case DENSITY -> settingsMaceDensityFlash ? settingsMaceFlash : 0.0f;
            case BREACH -> settingsMaceBreachFlash ? settingsMaceFlash : 0.0f;
            default -> settingsMaceUnenchantedFlash ? settingsMaceFlash : 0.0f;
        } : 0.0f);
        maceVisualStrength = intensityScale * (settingsMaceSyncProfiles ? settingsMaceGlobalSync : 1.0f);
        maceFlashStrength = flashScale;
        float impactStrength = strength * strongBias * weaponBias * intensityScale * (settingsMaceSyncProfiles ? settingsMaceGlobalSync : 1.0f);
        float fovBoost = fovScale * (settingsMaceSyncProfiles ? settingsMaceGlobalSync : 1.0f);
        float audioBoost = audioScale * settingsMaceAudio * (settingsMaceSyncProfiles ? settingsMaceGlobalSync : 1.0f);
        float cameraBoost = cameraScale * (settingsMaceSyncProfiles ? settingsMaceGlobalSync : 1.0f);
        maceDirection = direction;
        macePulse = Math.min(1.0f, macePulse + (0.75f + impactStrength * 0.65f) * (profile == MaceProfile.DENSITY ? 1.2f : profile == MaceProfile.BREACH ? 0.9f : 1.0f));
        maceFovPulse = Math.min(1.0f, maceFovPulse + (0.7f + impactStrength * 0.5f + aerialBoost * 0.3f) * fovBoost);
        maceImpactKick = Math.min(0.09f, maceImpactKick + impactStrength * 0.065f * (profile == MaceProfile.DENSITY ? 1.25f : 1.0f) + aerialBoost * 0.025f);
        maceRoll = Mth.clamp((float)(maceRoll + direction * (0.016f + impactStrength * 0.03f) * (profile == MaceProfile.BREACH ? 0.85f : 1.0f)), (float)-0.08f, (float)0.08f);
        maceAudio = Math.min(1.0f, maceAudio + (0.45f + impactStrength * (profile == MaceProfile.DENSITY ? 0.6f : profile == MaceProfile.BREACH ? 0.5f : 0.45f)) * audioBoost);
        cameraKick = Math.min(0.08f, cameraKick + impactStrength * 0.035f * cameraBoost + (aerial ? 0.012f : 0.0f));
        cameraYawKick = Mth.clamp((float)(cameraYawKick + direction * (0.02f + impactStrength * 0.035f) * (profile == MaceProfile.BREACH ? 1.15f : 1.0f)), (float)-0.08f, (float)0.08f);
        intensity = Math.min(1.0f, intensity + 0.16f + impactStrength * 0.35f + aerialBoost * 0.12f);
        zoomPulse = Math.min(1.0f, zoomPulse + (0.45f + impactStrength * 0.25f) * (1.0f + flashScale * 0.9f));
        dealtPulse = Math.min(1.0f, dealtPulse + 0.75f + impactStrength * 0.2f);
        audioPulse = Math.min(1.0f, audioPulse + (0.55f + impactStrength * 0.4f) * audioBoost);
        widenPulse = Math.min(1.0f, widenPulse + (0.18f + flashScale * 0.75f) * impactStrength);
    }

    public static void triggerWindBurstImpact(float amount, boolean aerial) {
        if (!maceModeEnabled) {
            return;
        }
        float impact = Mth.clamp(amount / 12.0f, 0.2f, 1.0f);
        windBurstPulse = Math.min(1.0f, windBurstPulse + 0.55f + impact * 0.5f + (aerial ? 0.25f : 0.0f));
        maceFovPulse = Math.min(1.0f, maceFovPulse + 0.35f + impact * 0.35f);
        maceImpactKick = Math.min(0.09f, maceImpactKick + 0.018f + impact * 0.018f);
    }

    public static void triggerSpearImpact(float amount, float direction, boolean aerial) {
        if (!maceModeEnabled || !settingsMaceSpearEffects) {
            return;
        }
        float force = Mth.clamp(amount / 10.0f, 0.2f, 1.0f) * settingsMaceSpear;
        spearPulse = Math.min(1.0f, spearPulse + 0.7f + force * 0.3f);
        maceDirection = direction;
        maceImpactKick = Math.min(0.09f, maceImpactKick + force * 0.022f + (aerial ? 0.008f : 0.0f));
        maceRoll = Mth.clamp(maceRoll + direction * force * 0.012f, -0.08f, 0.08f);
        cameraKick = Math.min(0.08f, cameraKick + force * 0.012f);
        cameraYawKick = Mth.clamp(cameraYawKick + direction * force * 0.025f, -0.08f, 0.08f);
        maceAudio = Math.min(1.0f, maceAudio + force * 0.65f);
        maceFovPulse = Math.min(1.0f, maceFovPulse + force * 0.28f);
    }

    public static void updateSpearCharge(float progress) {
        if (!maceModeEnabled || !settingsMaceSpearEffects) {
            spearCharge = 0.0f;
            return;
        }
        spearCharge = Math.max(spearCharge, Mth.clamp(progress, 0.0f, 1.0f));
        maceFovPulse = Math.max(maceFovPulse, spearCharge * 0.12f);
    }

    public static void triggerLungeEffect() {
        if (!maceModeEnabled || !settingsLungeEffectEnabled) {
            return;
        }
        float strength = settingsLungeEffect;
        lungePulse = Math.min(1.0f, lungePulse + 0.9f * strength);
        maceFovPulse = Math.min(1.0f, maceFovPulse + 0.6f * strength);
        maceImpactKick = Math.min(0.09f, maceImpactKick + 0.016f * strength);
        maceRoll = Mth.clamp(maceRoll - 0.012f * strength, -0.08f, 0.08f);
    }

    public static void setActiveMaceProfile(MaceProfile profile) {
        if (profile == null) {
            profile = MaceProfile.UNENCHANTED;
        }
        if (activeMaceProfile != profile) {
            macePulse = 0.0f;
            maceFovPulse = 0.0f;
            maceImpactKick = 0.0f;
            maceRoll = 0.0f;
            maceAudio = 0.0f;
        }
        activeMaceProfile = profile;
    }

    public static float maceFovOffset() {
        if (!maceModeEnabled || settingsMaceFov <= 0.0f || Minecraft.getInstance().player == null || !maceWeaponActive) {
            return 0.0f;
        }
        Minecraft client = Minecraft.getInstance();
        float speed = (float)client.player.getDeltaMovement().horizontalDistance();
        float aerialBonus = client.player.onGround() ? 0.0f : Mth.clamp(speed * 18.0f, 0.0f, 8.0f);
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
        float sync = settingsMaceSyncProfiles ? settingsMaceGlobalSync : 1.0f;
        float aerialScale = settingsMaceAerialEffects ? settingsMaceAerial : 0.0f;
        return (aerialBonus * aerialScale + maceFovPulse * 5.5f) * profileFov * profileCamera * sync;
    }

    public static void blast(float distance, float amount, float direction) {
        float proximity;
        blastProximity = proximity = 1.0f - Mth.clamp((float)(distance / 14.0f), (float)0.0f, (float)1.0f);
        lastBlastDirection = direction;
        lastBlastAt = System.nanoTime();
        float strength = Mth.clamp((float)(amount / 12.0f), (float)0.0f, (float)1.0f);
        float pulse = Mth.clamp((float)(0.25f + proximity * 0.55f + strength * 0.25f), (float)0.0f, (float)1.0f);
        intensity = Math.min(1.0f, intensity + pulse * 0.55f);
        blastPulse = Math.min(1.0f, blastPulse + pulse);
        cameraKick = Math.min(0.035f, cameraKick + proximity * 0.022f + strength * 0.008f);
        cameraYawKick = Mth.clamp((float)(cameraYawKick + direction * (proximity * 0.025f + strength * 0.008f)), (float)-0.035f, (float)0.035f);
        zoomPulse = Math.min(1.0f, zoomPulse + proximity * 0.3f);
        audioPulse = Math.min(1.0f, audioPulse + pulse);
    }

    public static void totem() {
        intensity = Math.min(1.0f, intensity + 0.65f);
        totemPulse = 1.0f;
        zoomPulse = Math.min(1.0f, zoomPulse + 1.0f);
        audioPulse = 1.0f;
    }

    public static void anchorBlast(float distance, float amount, float direction) {
        float proximity = 1.0f - Mth.clamp((float)(distance / 20.0f), 0.0f, 1.0f);
        float strength = Mth.clamp(amount / 8.0f, 0.0f, 1.0f);
        float pulse = Mth.clamp(0.4f + proximity * 0.8f + strength * 0.25f, 0.0f, 1.0f);
        lastBlastDirection = direction;
        lastBlastAt = System.nanoTime();
        anchorPulse = Math.min(1.0f, anchorPulse + pulse);
        anchorZoomPulse = Math.min(1.0f, anchorZoomPulse + 0.85f + proximity * 0.35f);
        anchorCameraKick = Math.min(0.05f, anchorCameraKick + proximity * 0.032f + strength * 0.014f);
        anchorCameraYawKick = Mth.clamp(anchorCameraYawKick + direction * (proximity * 0.04f + strength * 0.012f), -0.05f, 0.05f);
        audioPulse = Math.min(1.0f, audioPulse + pulse);
        intensity = Math.min(1.0f, intensity + pulse * 0.72f);
    }

    public static void pearlTeleport() {
        pearlPulse = 1.0f;
        zoomPulse = Math.min(1.0f, zoomPulse + 1.0f);
        cameraKick = Math.min(0.035f, cameraKick + 0.025f);
        audioPulse = Math.min(1.0f, audioPulse + 0.55f);
    }

    public static void beginDeath() {
        deathStartedAt = System.nanoTime();
    }

    public static float deathBlackout() {
        float elapsed = CombatState.deathElapsedSeconds();
        if (elapsed < 0.0f) {
            return 0.0f;
        }
        if (elapsed < 1.0f) {
            return 1.0f;
        }
        if (elapsed >= 3.0f) {
            return 0.0f;
        }
        float progress = (elapsed - 1.0f) * 0.5f;
        float eased = progress * progress * (3.0f - 2.0f * progress);
        return 1.0f - eased;
    }

    public static float deathElapsedSeconds() {
        return deathStartedAt == 0L ? -1.0f : (float)(System.nanoTime() - deathStartedAt) / 1.0E9f;
    }

    public static float deathAudioDuck() {
        return CombatState.deathBlackout() * 0.62f;
    }

    public static void crystalPlaced(float distance) {
        float proximity = 1.0f - Mth.clamp((float)(distance / 20.0f), (float)0.0f, (float)1.0f);
        crystalPulse = Math.min(1.0f, crystalPulse + proximity * 0.3f);
        intensity = Math.min(1.0f, intensity + proximity * 0.025f);
    }

    public static float fovOffset() {
        if (panic) {
            return 0.0f;
        }
        Minecraft client = Minecraft.getInstance();
        float movement = 0.0f;
        if (client.player != null) {
            float speed = (float)client.player.getDeltaMovement().horizontalDistance();
            movement = (Math.min(speed, 0.24f) * 8.0f + (client.player.isSprinting() ? 0.65f : 0.0f)) * settingsMovementFov;
        }
        float eventFov = -zoomPulse * 5.0f + widenPulse * 4.5f - blastPulse * 1.2f - anchorZoomPulse * 7.0f * settingsAnchorFov + anchorPulse * 2.0f * settingsAnchorFov;
        return (eventFov + intensity * 0.4f + movement + maceFovOffset()) * settingsCamera * CombatState.performanceScale();
    }

    public static float cameraRoll() {
        if (panic) {
            return 0.0f;
        }
        Minecraft client = Minecraft.getInstance();
        float movementRoll = 0.0f;
        if (client.player != null) {
            Vec3 velocity = client.player.getDeltaMovement();
            Vec3 look = client.player.getLookAngle();
            movementRoll = (float)(velocity.x * look.z - velocity.z * look.x) * 0.08f * settingsStrafeRoll;
        }
        float panicTilt = (float)Math.sin((double)System.nanoTime() / 1.0E9 * 4.6) * panicSway * settingsPanicTilt * 0.12f;
        float maceRollValue = settingsMaceCameraRoll && maceModeEnabled ? maceRoll * settingsMaceCamera : 0.0f;
        return (roll * settingsImpact + movementRoll + panicTilt + maceRollValue) * settingsCamera * CombatState.performanceScale();
    }

    public static float cameraPitchKick() {
        if (panic || Minecraft.getInstance().player == null) {
            return 0.0f;
        }
        float profileCamera = switch (activeMaceProfile) {
            case DENSITY -> settingsMaceDensityCamera;
            case BREACH -> settingsMaceBreachCamera;
            default -> settingsMaceUnenchantedCamera;
        };
        float sync = settingsMaceSyncProfiles ? settingsMaceGlobalSync : 1.0f;
        float maceKick = maceModeEnabled ? maceImpactKick * settingsMaceImpact * profileCamera * sync : 0.0f;
        return (cameraKick * settingsImpact + anchorCameraKick * settingsAnchorImpact + maceKick) * settingsCamera * CombatState.performanceScale();
    }

    public static float cameraYawKick() {
        if (panic || Minecraft.getInstance().player == null) {
            return 0.0f;
        }
        float profileCamera = switch (activeMaceProfile) {
            case DENSITY -> settingsMaceDensityCamera;
            case BREACH -> settingsMaceBreachCamera;
            default -> settingsMaceUnenchantedCamera;
        };
        float sync = settingsMaceSyncProfiles ? settingsMaceGlobalSync : 1.0f;
        float maceKick = maceModeEnabled ? maceImpactKick * settingsMaceImpact * profileCamera * sync : 0.0f;
        return (cameraYawKick * settingsImpact + anchorCameraYawKick * settingsAnchorImpact + maceKick * maceDirection) * settingsCamera * CombatState.performanceScale();
    }

    public static float shakePitch() {
        if (panic) {
            return 0.0f;
        }
        double time = (double)System.nanoTime() / 1.0E9 * 28.0;
        float maceShake = maceModeEnabled ? (CombatState.noise(time, 12) + CombatState.noise(time * 0.7, 51) * 0.5f) * macePulse * 0.015f * settingsMaceImpact : 0.0f;
        return ((CombatState.noise(time, 17) + CombatState.noise(time * 0.63, 43) * 0.5f) * blastPulse * 0.008f * settingsImpact + (CombatState.noise(time, 29) + CombatState.noise(time * 0.57, 53) * 0.5f) * anchorPulse * 0.013f * settingsAnchorImpact + maceShake) * settingsCamera * CombatState.performanceScale();
    }

    public static float shakeYaw() {
        if (panic) {
            return 0.0f;
        }
        double time = (double)System.nanoTime() / 1.0E9 * 28.0;
        float maceShake = maceModeEnabled ? (CombatState.noise(time, 41) + CombatState.noise(time * 0.8, 91) * 0.5f) * macePulse * 0.015f * settingsMaceImpact : 0.0f;
        return ((CombatState.noise(time, 71) + CombatState.noise(time * 0.71, 11) * 0.5f) * blastPulse * 0.008f * settingsImpact + (CombatState.noise(time, 37) + CombatState.noise(time * 0.61, 19) * 0.5f) * anchorPulse * 0.013f * settingsAnchorImpact + maceShake) * settingsCamera * CombatState.performanceScale();
    }

    public static float visualStrength() {
        if (panic) {
            return 0.0f;
        }
        return settingsVisual * CombatState.performanceScale();
    }

    public static float performanceScale() {
        if (panic) {
            return 0.0f;
        }
        Minecraft client = Minecraft.getInstance();
        if (autoScale && client.getFps() > 0 && client.getFps() < 50) {
            return Mth.clamp((float)((float)client.getFps() / 50.0f), (float)0.35f, (float)1.0f);
        }
        return 1.0f;
    }

    public enum MaceProfile {
        UNENCHANTED,
        DENSITY,
        BREACH;
    }

    public static MaceProfile profileForStack(net.minecraft.world.item.ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return MaceProfile.UNENCHANTED;
        }
        if (!stack.is(net.minecraft.world.item.Items.MACE)) {
            return MaceProfile.UNENCHANTED;
        }
        Minecraft client = Minecraft.getInstance();
        if (client.level == null) {
            return MaceProfile.UNENCHANTED;
        }
        var enchantments = client.level.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT);
        if (net.minecraft.world.item.enchantment.EnchantmentHelper.getItemEnchantmentLevel(
            enchantments.getOrThrow(net.minecraft.world.item.enchantment.Enchantments.DENSITY),
            stack
        ) > 0) {
            return MaceProfile.DENSITY;
        }
        if (net.minecraft.world.item.enchantment.EnchantmentHelper.getItemEnchantmentLevel(
            enchantments.getOrThrow(net.minecraft.world.item.enchantment.Enchantments.BREACH),
            stack
        ) > 0) {
            return MaceProfile.BREACH;
        }
        return MaceProfile.UNENCHANTED;
    }

    public static boolean hasEnchantment(net.minecraft.world.item.ItemStack stack, net.minecraft.resources.ResourceKey<net.minecraft.world.item.enchantment.Enchantment> enchantment) {
        Minecraft client = Minecraft.getInstance();
        if (stack == null || stack.isEmpty() || client.level == null) {
            return false;
        }
        var enchantments = client.level.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT);
        return net.minecraft.world.item.enchantment.EnchantmentHelper.getItemEnchantmentLevel(enchantments.getOrThrow(enchantment), stack) > 0;
    }

    public static void load() {
        Path path = Minecraft.getInstance().gameDirectory.toPath().resolve("config/kinetica.properties");
        if (!Files.exists(path, new LinkOption[0])) {
            return;
        }
        Properties properties = new Properties();
        try (InputStream input = Files.newInputStream(path, new OpenOption[0]);){
            properties.load(input);
            SwordPvpState.load(properties);
            settingsCamera = CombatState.read(properties, "camera", settingsCamera);
            settingsVisual = CombatState.read(properties, "visual", settingsVisual);
            settingsImpact = CombatState.read(properties, "impact", settingsImpact);
            settingsBlast = CombatState.read(properties, "blast", settingsBlast);
            settingsAnchor = CombatState.read(properties, "anchor", settingsAnchor);
            settingsAnchorFov = CombatState.read(properties, "anchorFov", settingsAnchorFov);
            settingsAnchorImpact = CombatState.read(properties, "anchorImpact", settingsAnchorImpact);
            settingsAnchorShockwave = CombatState.read(properties, "anchorShockwave", settingsAnchorShockwave);
            settingsAnchorWaveSize = CombatState.read(properties, "anchorWaveSize", settingsAnchorWaveSize);
            settingsPearl = CombatState.read(properties, "pearl", settingsPearl);
            settingsHealth = CombatState.read(properties, "health", settingsHealth);
            settingsTotem = CombatState.read(properties, "totem", settingsTotem);
            settingsMovementFov = CombatState.read(properties, "movementFov", settingsMovementFov);
            settingsStrafeRoll = CombatState.read(properties, "strafeRoll", settingsStrafeRoll);
            settingsPanicTilt = CombatState.read(properties, "panicTilt", settingsPanicTilt);
            settingsPanicThreshold = CombatState.read(properties, "panicThreshold", settingsPanicThreshold);
            settingsShockwave = CombatState.read(properties, "shockwave", settingsShockwave);
            float legacyShockwaveGlow = Boolean.parseBoolean(properties.getProperty("glowingShockwaves", "false")) ? 0.85f : settingsShockwaveGlow;
            settingsShockwaveGlow = CombatState.read(properties, "shockwaveGlow", legacyShockwaveGlow, 2.0f);
            settingsFlash = CombatState.read(properties, "flash", settingsFlash);
            settingsAudio = CombatState.read(properties, "audio", settingsAudio);
            settingsHeartbeat = CombatState.read(properties, "heartbeat", settingsHeartbeat);
            settingsAmbientDuck = CombatState.read(properties, "ambientDuck", settingsAmbientDuck);
            settingsMusic = CombatState.read(properties, "music", settingsMusic);
            settingsBlastLayers = CombatState.read(properties, "blastLayers", settingsBlastLayers);
            settingsTelegraph = CombatState.read(properties, "telegraph", settingsTelegraph);
            settingsHud = CombatState.read(properties, "hud", settingsHud);
            settingsDamageArc = CombatState.read(properties, "damageArc", settingsDamageArc);
            settingsHitMarker = CombatState.read(properties, "hitMarker", settingsHitMarker);
            maceModeEnabled = Boolean.parseBoolean(properties.getProperty("maceModeEnabled", "true"));
            settingsMaceCamera = CombatState.read(properties, "maceCamera", settingsMaceCamera);
            settingsMaceImpact = CombatState.read(properties, "maceImpact", settingsMaceImpact);
            settingsMaceFov = CombatState.read(properties, "maceFov", settingsMaceFov);
            settingsMaceFlash = CombatState.read(properties, "maceFlash", settingsMaceFlash);
            settingsMaceAudio = CombatState.read(properties, "maceAudio", settingsMaceAudio);
            settingsMaceAerial = CombatState.read(properties, "maceAerial", settingsMaceAerial);
            settingsMaceSpear = CombatState.read(properties, "maceSpear", settingsMaceSpear);
            settingsMaceStrongImpact = CombatState.read(properties, "maceStrongImpact", settingsMaceStrongImpact);
            settingsMaceGlobalSync = CombatState.read(properties, "maceGlobalSync", settingsMaceGlobalSync);
            settingsMaceUnenchantedCamera = CombatState.read(properties, "maceUnenchantedCamera", settingsMaceUnenchantedCamera);
            settingsMaceUnenchantedFov = CombatState.read(properties, "maceUnenchantedFov", settingsMaceUnenchantedFov);
            settingsMaceUnenchantedVisual = CombatState.read(properties, "maceUnenchantedVisual", settingsMaceUnenchantedVisual);
            settingsMaceUnenchantedAudio = CombatState.read(properties, "maceUnenchantedAudio", settingsMaceUnenchantedAudio);
            settingsMaceUnenchantedFlash = Boolean.parseBoolean(properties.getProperty("maceUnenchantedFlash", Boolean.toString(settingsMaceUnenchantedFlash)));
            settingsMaceDensityCamera = CombatState.read(properties, "maceDensityCamera", settingsMaceDensityCamera);
            settingsMaceDensityFov = CombatState.read(properties, "maceDensityFov", settingsMaceDensityFov);
            settingsMaceDensityVisual = CombatState.read(properties, "maceDensityVisual", settingsMaceDensityVisual);
            settingsMaceDensityAudio = CombatState.read(properties, "maceDensityAudio", settingsMaceDensityAudio);
            settingsMaceDensityFlash = Boolean.parseBoolean(properties.getProperty("maceDensityFlash", Boolean.toString(settingsMaceDensityFlash)));
            settingsMaceBreachCamera = CombatState.read(properties, "maceBreachCamera", settingsMaceBreachCamera);
            settingsMaceBreachFov = CombatState.read(properties, "maceBreachFov", settingsMaceBreachFov);
            settingsMaceBreachVisual = CombatState.read(properties, "maceBreachVisual", settingsMaceBreachVisual);
            settingsMaceBreachAudio = CombatState.read(properties, "maceBreachAudio", settingsMaceBreachAudio);
            settingsMaceBreachFlash = Boolean.parseBoolean(properties.getProperty("maceBreachFlash", Boolean.toString(settingsMaceBreachFlash)));
            settingsMaceCameraRoll = Boolean.parseBoolean(properties.getProperty("maceCameraRoll", "true"));
            settingsMaceFlashEnabled = Boolean.parseBoolean(properties.getProperty("maceFlashEnabled", "true"));
            settingsMaceAerialEffects = Boolean.parseBoolean(properties.getProperty("maceAerialEffects", "true"));
            settingsMaceSpearEffects = Boolean.parseBoolean(properties.getProperty("maceSpearEffects", "true"));
            settingsMaceSyncProfiles = Boolean.parseBoolean(properties.getProperty("maceSyncProfiles", "false"));
            settingsMaceWindBurstEnabled = Boolean.parseBoolean(properties.getProperty("maceWindBurstEnabled", "true"));
            settingsLungeEffectEnabled = Boolean.parseBoolean(properties.getProperty("lungeEffectEnabled", "true"));
            settingsLungeEffect = CombatState.read(properties, "lungeEffect", settingsLungeEffect);
            particleModeEnabled = Boolean.parseBoolean(properties.getProperty("particleModeEnabled", "false"));
            particleModeId = properties.getProperty("particleModeId", particleModeId);
            particleModeColor = readHexColor(properties.getProperty("particleModeColor", particleModeColor), "#9BDDF5");
            particleModeCount = CombatState.readInt(properties, "particleModeCount", particleModeCount, 8, 300);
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
            playtesterExplosionSensitivity = CombatState.read(properties, "playtesterExplosionSensitivity", playtesterExplosionSensitivity, 0.0f, 8.0f);
            playtesterCrystalSize = CombatState.read(properties, "playtesterCrystalSize", playtesterCrystalSize, 1.0f, 4.0f);
            playtesterOrbitDistance = CombatState.read(properties, "playtesterOrbitDistance", playtesterOrbitDistance, 0.5f, 2.0f);
            playtesterOrbitSpeed = CombatState.read(properties, "playtesterOrbitSpeed", playtesterOrbitSpeed, 0.5f, 2.0f);
            playtesterFollowEnderPearl = Boolean.parseBoolean(properties.getProperty("playtesterFollowEnderPearl", "false"));
            playtesterCrystalCritSound = Boolean.parseBoolean(properties.getProperty("playtesterCrystalCritSound", "true"));
            playtesterComboCounterEnabled = Boolean.parseBoolean(properties.getProperty("playtesterComboCounterEnabled", "false"));
            playtesterComboRainbow = Boolean.parseBoolean(properties.getProperty("playtesterComboRainbow", "true"));
            playtesterIdleCrystalFighting = Boolean.parseBoolean(properties.getProperty("playtesterIdleCrystalFighting", "false"));
            playtesterCombatCrystalFighting = Boolean.parseBoolean(properties.getProperty("playtesterCombatCrystalFighting", "false"));
            playtesterCrystalFleeInCombat = Boolean.parseBoolean(properties.getProperty("playtesterCrystalFleeInCombat", "false"));
            playtesterDragonSize = CombatState.read(properties, "playtesterDragonSize", playtesterDragonSize, 0.5f, 2.0f);
            playtesterDragonOrbitDistance = CombatState.read(properties, "playtesterDragonOrbitDistance", playtesterDragonOrbitDistance, 0.5f, 2.5f);
            playtesterDragonFlightSpeed = CombatState.read(properties, "playtesterDragonFlightSpeed", playtesterDragonFlightSpeed, 0.5f, 2.0f);
            playtesterComboHexColor = readHexColor(properties.getProperty("playtesterComboHexColor", "#FFFFFF"), "#FFFFFF");
        } catch (IOException iOException) {
        }
    }

    public static void save() {
        Path path = Minecraft.getInstance().gameDirectory.toPath().resolve("config/kinetica.properties");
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
        SwordPvpState.save(properties);
        try {
            Files.createDirectories(path.getParent(), new FileAttribute[0]);
            try (OutputStream output = Files.newOutputStream(path)) {
                properties.store(output, "Kinetica settings");
            }
        } catch (IOException iOException) {
        }
    }

    private static float read(Properties properties, String key, float fallback) {
        return CombatState.read(properties, key, fallback, 1.5f);
    }

    private static float read(Properties properties, String key, float fallback, float maximum) {
        return CombatState.read(properties, key, fallback, 0.0f, maximum);
    }

    private static float read(Properties properties, String key, float fallback, float minimum, float maximum) {
        try {
            return Mth.clamp((float)Float.parseFloat(properties.getProperty(key, Float.toString(fallback))), minimum, maximum);
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    private static int readInt(Properties properties, String key, int fallback, int minimum, int maximum) {
        try {
            return Mth.clamp(Integer.parseInt(properties.getProperty(key, Integer.toString(fallback))), minimum, maximum);
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    private static String readHexColor(String value, String fallback) {
        return value != null && value.matches("#?[0-9a-fA-F]{6}") ? value : fallback;
    }

    private static float decay(float value, float delta, float rate) {
        return Math.max(0.0f, value - delta * rate);
    }

    private static float release(float value, float delta, float rate) {
        return value * (float)Math.exp(-rate * delta);
    }

    private static float noise(double position, int seed) {
        long lower = (long)Math.floor(position);
        float fraction = (float)(position - (double)lower);
        float smooth = fraction * fraction * fraction * (fraction * (fraction * 6.0f - 15.0f) + 10.0f);
        float first = CombatState.gradient(lower, seed) * fraction;
        float second = CombatState.gradient(lower + 1L, seed) * (fraction - 1.0f);
        return (first + (second - first) * smooth) * 2.0f;
    }

    private static float gradient(long position, int seed) {
        return CombatState.hash(position, seed) < 0.0f ? -1.0f : 1.0f;
    }

    private static float hash(long position, int seed) {
        long value = position * -7046029254386353131L + (long)seed * 7146057691288625177L;
        value = (value ^ value >>> 30) * -4658895280553007687L;
        value = (value ^ value >>> 27) * -7723592293110705685L;
        value ^= value >>> 31;
        return (float)((double)(value >>> 40) / 1.6777215E7) * 2.0f - 1.0f;
    }

    static {
        settingsCamera = 1.0f;
        settingsVisual = 1.0f;
        settingsImpact = 1.0f;
        settingsBlast = 1.0f;
        settingsAnchor = 1.0f;
        settingsAnchorFov = 1.0f;
        settingsAnchorImpact = 1.0f;
        settingsAnchorShockwave = 1.0f;
        settingsAnchorWaveSize = 1.0f;
        settingsPearl = 1.0f;
        settingsHealth = 1.0f;
        settingsTotem = 1.0f;
        settingsMovementFov = 1.0f;
        settingsStrafeRoll = 1.0f;
        settingsPanicTilt = 0.8f;
        settingsPanicThreshold = 0.2f;
        settingsShockwave = 1.0f;
        screenRipples = true;
        settingsFlash = 1.0f;
        settingsAudio = 1.0f;
        settingsHeartbeat = 1.0f;
        settingsAmbientDuck = 1.0f;
        settingsMusic = 1.0f;
        settingsBlastLayers = 1.0f;
        settingsTelegraph = 1.0f;
        settingsHud = 1.0f;
        settingsDamageArc = 1.0f;
        settingsHitMarker = 1.0f;
        maceModeEnabled = true;
        settingsMaceCamera = 1.0f;
        settingsMaceImpact = 1.0f;
        settingsMaceFov = 1.0f;
        settingsMaceFlash = 1.0f;
        settingsMaceAudio = 1.0f;
        settingsMaceAerial = 1.0f;
        settingsMaceSpear = 0.8f;
        settingsMaceStrongImpact = 1.0f;
        settingsMaceGlobalSync = 1.0f;
        settingsMaceUnenchantedCamera = 1.0f;
        settingsMaceUnenchantedFov = 1.0f;
        settingsMaceUnenchantedVisual = 1.0f;
        settingsMaceUnenchantedAudio = 1.0f;
        settingsMaceUnenchantedFlash = true;
        settingsMaceDensityCamera = 1.2f;
        settingsMaceDensityFov = 1.2f;
        settingsMaceDensityVisual = 1.2f;
        settingsMaceDensityAudio = 1.2f;
        settingsMaceDensityFlash = true;
        settingsMaceBreachCamera = 1.0f;
        settingsMaceBreachFov = 1.1f;
        settingsMaceBreachVisual = 1.0f;
        settingsMaceBreachAudio = 1.0f;
        settingsMaceBreachFlash = true;
        settingsMaceCameraRoll = true;
        settingsMaceFlashEnabled = true;
        settingsMaceAerialEffects = true;
        settingsMaceSpearEffects = true;
        settingsMaceSyncProfiles = false;
        settingsMaceWindBurstEnabled = true;
        settingsLungeEffectEnabled = true;
        settingsLungeEffect = 1.0f;
        particleModeId = "minecraft:cloud";
        particleModeColor = "#9BDDF5";
        particleModeCount = 24;
        particleModeGlow = false;
        particleModeBurst = false;
        particleModeExplodePlayers = false;
        playtesterExplosionSensitivity = 1.0f;
        playtesterCrystalSize = 1.0f;
        playtesterOrbitDistance = 1.0f;
        playtesterOrbitSpeed = 1.0f;
        playtesterComboCounterEnabled = false;
        playtesterComboRainbow = true;
        playtesterIdleCrystalFighting = false;
        playtesterCombatCrystalFighting = false;
        playtesterCrystalFleeInCombat = false;
        playtesterDragonSize = 1.0f;
        playtesterDragonOrbitDistance = 1.0f;
        playtesterDragonFlightSpeed = 1.0f;
        playtesterComboHexColor = "#FFFFFF";
        autoScale = true;
        autoMinimalHud = true;
        lastUpdate = System.nanoTime();
    }
}
