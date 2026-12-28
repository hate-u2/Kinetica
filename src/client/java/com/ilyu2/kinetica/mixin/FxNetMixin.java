package com.ilyu2.kinetica.mixin;
import com.ilyu2.kinetica.CartFx;
import com.ilyu2.kinetica.Finishers;
import com.ilyu2.kinetica.KineticaFx;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundDamageEventPacket;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import net.minecraft.network.protocol.game.ClientboundExplodePacket;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
// we hook in at HEAD so another mod can't cancel early and eat the event
// HEAD also runs once on another thread, so isSameThread checks we're on the client thread
@Mixin(ClientPacketListener.class)
public abstract class FxNetMixin {
    @Inject(method = "handleEntityEvent", at = @At("HEAD"))
    private void kineticafx$pop(ClientboundEntityEventPacket packet, CallbackInfo ci) {
        Minecraft mc = Minecraft.getInstance();
        if (!mc.isSameThread() || mc.level == null) return;
        byte id = packet.getEventId();
        if (id != 35 && id != 3) return;
        Entity e = packet.getEntity(mc.level);
        if (e == null) return;
        if (id == 35) KineticaFx.totemPop(e);
        else Finishers.died(e);
    }
    @Inject(method = "handleExplosion", at = @At("HEAD"))
    private void kineticafx$wind(ClientboundExplodePacket packet, CallbackInfo ci) {
        if (!Minecraft.getInstance().isSameThread()) return;
        KineticaFx.explosion(packet.center(), packet.explosionSound());
        CartFx.explosion(packet.center());
    }
    @Inject(method = "handleSoundEvent", at = @At("HEAD"))
    private void kineticafx$sound(ClientboundSoundPacket packet, CallbackInfo ci) {
        if (Minecraft.getInstance().isSameThread()) KineticaFx.sound(packet);
    }
    @Inject(method = "handleDamageEvent", at = @At("HEAD"))
    private void kineticafx$damage(ClientboundDamageEventPacket packet, CallbackInfo ci) {
        if (Minecraft.getInstance().isSameThread()) {
            KineticaFx.damaged(packet.entityId());
            Finishers.damaged(packet);
        }
    }
}
