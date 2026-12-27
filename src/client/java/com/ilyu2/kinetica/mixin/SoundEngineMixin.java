package com.ilyu2.kinetica.mixin;

import com.ilyu2.kinetica.CombatState;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundEngine;
import net.minecraft.sounds.SoundSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Environment(value=EnvType.CLIENT)
@Mixin(value={SoundEngine.class})
public abstract class SoundEngineMixin {
    @Inject(method={"calculateVolume(FLnet/minecraft/sounds/SoundSource;)F"}, at={@At(value="RETURN")}, cancellable=true)
    private void kinetica$mixCombatVolume(float volume, SoundSource source, CallbackInfoReturnable<Float> callbackInfo) {
        if (CombatState.panic || CombatState.settingsAudio <= 0.0f) {
            return;
        }
        float pulse = CombatState.audioPulse * CombatState.settingsAudio;
        float scale = 1.0f;
        if (source == SoundSource.AMBIENT || source == SoundSource.WEATHER) {
            scale = 1.0f - pulse * CombatState.settingsAmbientDuck * 0.58f;
        }
        if (source == SoundSource.MUSIC && CombatState.settingsMusic > 0.0f) {
            scale = Math.max(0.04f, 1.0f + CombatState.intensity * 0.24f * CombatState.settingsMusic - CombatState.blastPulse * 0.92f * CombatState.settingsMusic);
        }
        callbackInfo.setReturnValue(Float.valueOf(callbackInfo.getReturnValue().floatValue() * (scale *= 1.0f - CombatState.deathAudioDuck())));
    }

    @Inject(method={"calculatePitch"}, at={@At(value="RETURN")}, cancellable=true)
    private void kinetica$duckCombatPitch(SoundInstance sound, CallbackInfoReturnable<Float> callbackInfo) {
        if (CombatState.panic || CombatState.settingsAudio <= 0.0f) {
            return;
        }
        if (sound.getSource() == SoundSource.AMBIENT || sound.getSource() == SoundSource.WEATHER) {
            callbackInfo.setReturnValue(Float.valueOf(callbackInfo.getReturnValue().floatValue() * (1.0f - CombatState.audioPulse * CombatState.settingsAudio * CombatState.settingsAmbientDuck * 0.12f)));
        }
        if (CombatState.deathBlackout() > 0.0f) {
            callbackInfo.setReturnValue(Float.valueOf(callbackInfo.getReturnValue().floatValue() * (1.0f - CombatState.deathBlackout() * 0.14f)));
        }
    }
}
