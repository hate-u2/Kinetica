package com.ilyu2.kinetica.mixin;

import com.ilyu2.kinetica.CombatState;
import com.ilyu2.kinetica.KineticaClient;
import com.ilyu2.kinetica.KineticaSounds;
import com.ilyu2.kinetica.PlaytesterCrystalCosmetic;
import com.ilyu2.kinetica.SwordPvpClient;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundSectionBlocksUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundDamageEventPacket;
import net.minecraft.network.protocol.game.ClientboundExplodePacket;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Environment(value=EnvType.CLIENT)
@Mixin(value={ClientPacketListener.class})
public abstract class ClientPacketListenerMixin {
    private static final Map<BlockPos, Long> kinetica$knownAnchors = new HashMap<>();
    private static final Map<BlockPos, Long> kinetica$removedAnchors = new HashMap<>();
    private static long kinetica$lastBlastAccent;
    private static long kinetica$lastAnchorEffectAt;
    private static Vec3 kinetica$lastAnchorEffectPosition;

    @Inject(method={"handleDamageEvent"}, at={@At(value="TAIL")})
    private void kinetica$onPlayerDamageEvent(ClientboundDamageEventPacket packet, CallbackInfo callbackInfo) {
        Minecraft client = Minecraft.getInstance();
        if (!callbackInfo.isCancelled() && client.player != null && packet.entityId() == client.player.getId()) {
            KineticaClient.playerDamageEvent();
        }
    }

    @Inject(method={"handleExplosion"}, at={@At(value="TAIL")})
    private void kinetica$onExplosion(ClientboundExplodePacket packet, CallbackInfo callbackInfo) {
        if (callbackInfo.isCancelled()) {
            return;
        }
        Minecraft client = Minecraft.getInstance();
        if (client.player == null) {
            return;
        }
        Vec3 center = packet.center();
        PlaytesterCrystalCosmetic.onExplosion(center, packet.radius());
        boolean anchor = packet.explosionSound().value().location().equals(SoundEvents.RESPAWN_ANCHOR_DEPLETE.value().location())
            || kinetica$consumeNearbyAnchor(client, center);
        if (!anchor && !KineticaClient.matchesCrystalBlast(center)) {
            return;
        }
        double distance = center.distanceTo(client.player.position());
        if (distance > 32.0) {
            return;
        }
        if (anchor) {
            kinetica$triggerAnchorEffect(client, center, packet.radius());
            return;
        }
        if (!KineticaClient.matchesCrystalBlast(center)) {
            return;
        }
        Vec3 relative = center.subtract(client.player.position());
        Vec3 look = client.player.getLookAngle();
        float direction = (float)(relative.x * look.z - relative.z * look.x);
        float clampedDirection = Math.max(-1.0f, Math.min(1.0f, direction));
        CombatState.blast((float)distance, packet.radius(), clampedDirection);
        KineticaClient.crystalExplosion(center, packet.radius());
        if (CombatState.enhancedExplosionSounds) {
            kinetica$playEnhancedExplosion(client, center, distance);
        } else if (client.level != null && distance < 18.0 && CombatState.settingsAudio > 0.0f && CombatState.settingsBlastLayers > 0.0f && System.currentTimeMillis() - kinetica$lastBlastAccent > 90L) {
            float proximity = 1.0f - (float)distance / 18.0f;
            float volume = proximity * CombatState.settingsAudio * CombatState.settingsBlastLayers;
            client.level.playLocalSound(center.x, center.y, center.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.BLOCKS, volume * 0.16f, 0.58f, false);
            if (distance < 8.0) {
                client.level.playLocalSound(center.x, center.y, center.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.BLOCKS, volume * 0.09f, 0.42f, false);
                client.level.playLocalSound(client.player.getX(), client.player.getY(), client.player.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, volume * 0.08f, 1.8f, false);
            }
            kinetica$lastBlastAccent = System.currentTimeMillis();
        }
    }

    @Inject(method={"handleBlockUpdate"}, at={@At(value="TAIL")})
    private void kinetica$trackAnchorRemoval(ClientboundBlockUpdatePacket packet, CallbackInfo callbackInfo) {
        Minecraft client = Minecraft.getInstance();
        if (client.level == null || callbackInfo.isCancelled()) {
            return;
        }
        kinetica$recordAnchorUpdate(client, packet.getPos(), packet.getBlockState());
    }

    @Inject(method={"handleChunkBlocksUpdate"}, at={@At(value="TAIL")})
    private void kinetica$trackAnchorSectionUpdates(ClientboundSectionBlocksUpdatePacket packet, CallbackInfo callbackInfo) {
        Minecraft client = Minecraft.getInstance();
        if (client.level == null || callbackInfo.isCancelled()) {
            return;
        }
        packet.runUpdates((position, state) -> kinetica$recordAnchorUpdate(client, position, state));
    }

    @Inject(method={"handleSoundEvent"}, at={@At(value="TAIL")})
    private void kinetica$onSoundEvent(ClientboundSoundPacket packet, CallbackInfo callbackInfo) {
        if (callbackInfo.isCancelled()) {
            return;
        }
        Minecraft client = Minecraft.getInstance();
        if (client.player == null) {
            return;
        }
        if (packet.getSound().value().location().toString().equals("minecraft:item.shield.block")) {
            double dx = packet.getX() - client.player.getX();
            double dy = packet.getY() - client.player.getY();
            double dz = packet.getZ() - client.player.getZ();
            if (dx * dx + dy * dy + dz * dz <= 1.0) {
                SwordPvpClient.onShieldBlockSound();
            }
        }
        if (packet.getSound().value().location().equals(SoundEvents.RESPAWN_ANCHOR_DEPLETE.value().location())) {
            Vec3 center = new Vec3(packet.getX(), packet.getY(), packet.getZ());
            if (center.distanceTo(client.player.position()) <= 32.0) {
                kinetica$triggerAnchorEffect(client, center, 5.0f);
            }
            return;
        }
        if (packet.getSource() != SoundSource.PLAYERS) {
            return;
        }
        if (!packet.getSound().value().location().equals(SoundEvents.PLAYER_TELEPORT.location())) {
            return;
        }
        double dx = packet.getX() - client.player.getX();
        double dy = packet.getY() - client.player.getY();
        double dz = packet.getZ() - client.player.getZ();
        if (dx * dx + dy * dy + dz * dz <= 100.0) {
            CombatState.pearlTeleport();
        }
    }

    private static void kinetica$triggerAnchorEffect(Minecraft client, Vec3 center, float blastRadius) {
        long now = System.nanoTime();
        if (kinetica$lastAnchorEffectPosition != null
            && now - kinetica$lastAnchorEffectAt < 150_000_000L
            && kinetica$lastAnchorEffectPosition.distanceToSqr(center) < 2.25) {
            return;
        }
        Vec3 relative = center.subtract(client.player.position());
        Vec3 look = client.player.getLookAngle();
        float direction = (float)(relative.x * look.z - relative.z * look.x);
        float clampedDirection = Math.max(-1.0f, Math.min(1.0f, direction));
        CombatState.anchorBlast((float)center.distanceTo(client.player.position()), blastRadius, clampedDirection);
        KineticaClient.anchorExplosion(center, blastRadius);
        if (CombatState.enhancedExplosionSounds) {
            kinetica$playEnhancedExplosion(client, center, center.distanceTo(client.player.position()));
        }
        kinetica$lastAnchorEffectAt = now;
        kinetica$lastAnchorEffectPosition = center;
    }

    private static void kinetica$playEnhancedExplosion(Minecraft client, Vec3 center, double distance) {
        long now = System.currentTimeMillis();
        if (client.level == null || distance >= 18.0 || CombatState.settingsAudio <= 0.0f || CombatState.settingsBlastLayers <= 0.0f || now - kinetica$lastBlastAccent <= 90L) {
            return;
        }
        float proximity = 1.0f - (float)distance / 18.0f;
        float volume = proximity * CombatState.settingsAudio * CombatState.settingsBlastLayers;
        client.level.playLocalSound(center.x, center.y, center.z, KineticaSounds.ENHANCED_EXPLOSION, SoundSource.BLOCKS, volume, 1.0f, false);
        kinetica$lastBlastAccent = now;
    }

    @Inject(method={"handleEntityEvent"}, at={@At(value="HEAD")})
    private void kinetica$onEntityEvent(ClientboundEntityEventPacket packet, CallbackInfo callbackInfo) {
        if (callbackInfo.isCancelled()) {
            return;
        }
        Minecraft client = Minecraft.getInstance();
        if (client.player == null || client.level == null || packet.getEntity((Level)client.level) != client.player) {
            return;
        }
        if (packet.getEventId() == 35) {
            CombatState.totem();
        } else if (packet.getEventId() == 3) {
            KineticaClient.beginDeathCinematic();
        }
    }

    private static boolean kinetica$consumeRemovedAnchor(Vec3 explosionCenter) {
        long now = System.nanoTime();
        boolean matched = false;
        matched |= kinetica$consumeAnchorPositions(kinetica$removedAnchors, explosionCenter, now);
        matched |= kinetica$consumeAnchorPositions(kinetica$knownAnchors, explosionCenter, now);
        return matched;
    }

    private static boolean kinetica$consumeNearbyAnchor(Minecraft client, Vec3 center) {
        if (kinetica$consumeRemovedAnchor(center)) {
            return true;
        }
        if (client.level == null) {
            return false;
        }
        BlockPos origin = BlockPos.containing(center);
        for (BlockPos position : BlockPos.betweenClosed(
            origin.getX() - 1, origin.getY() - 1, origin.getZ() - 1,
            origin.getX() + 1, origin.getY() + 1, origin.getZ() + 1)) {
            if (client.level.getBlockState(position).is(Blocks.RESPAWN_ANCHOR)
                && Vec3.atCenterOf(position).distanceToSqr(center) <= 4.0) {
                return true;
            }
        }
        return false;
    }

    private static boolean kinetica$consumeAnchorPositions(Map<BlockPos, Long> positions, Vec3 center, long now) {
        boolean matched = false;
        Iterator<Map.Entry<BlockPos, Long>> anchors = positions.entrySet().iterator();
        while (anchors.hasNext()) {
            Map.Entry<BlockPos, Long> anchor = anchors.next();
            if (now - anchor.getValue() > 5_000_000_000L) {
                anchors.remove();
                continue;
            }
            if (Vec3.atCenterOf(anchor.getKey()).distanceToSqr(center) <= 4.0) {
                anchors.remove();
                matched = true;
            }
        }
        return matched;
    }

    private static void kinetica$recordAnchorUpdate(Minecraft client, BlockPos position, net.minecraft.world.level.block.state.BlockState state) {
        if (client.level == null) {
            return;
        }
        BlockPos immutable = position.immutable();
        if (state.is(Blocks.RESPAWN_ANCHOR)) {
            kinetica$knownAnchors.put(immutable, System.nanoTime());
            kinetica$removedAnchors.remove(immutable);
        } else if (client.level.getBlockState(position).is(Blocks.RESPAWN_ANCHOR)
            || kinetica$knownAnchors.remove(immutable) != null) {
            kinetica$removedAnchors.put(immutable, System.nanoTime());
        }
        while (kinetica$knownAnchors.size() > 64) {
            Iterator<BlockPos> oldest = kinetica$knownAnchors.keySet().iterator();
            oldest.next();
            oldest.remove();
        }
        while (kinetica$removedAnchors.size() > 64) {
            Iterator<BlockPos> oldest = kinetica$removedAnchors.keySet().iterator();
            oldest.next();
            oldest.remove();
        }
    }
}
