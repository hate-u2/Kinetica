package com.ilyu2.kinetica.mixin;

import com.ilyu2.kinetica.CombatState;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Environment(value=EnvType.CLIENT)
@Mixin(value={Hud.class})
public abstract class GuiMixin {
    @Inject(method={"extractScoreboardSidebar"}, at={@At(value="HEAD")}, cancellable=true)
    private void kinetica$fadeScoreboardDuringCombat(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker, CallbackInfo callbackInfo) {
        if (CombatState.isCombatActive() && CombatState.hideScoreboardInCombat) {
            callbackInfo.cancel();
        }
    }

    @Inject(method={"extractChat"}, at={@At(value="HEAD")}, cancellable=true)
    private void kinetica$hideChatDuringCombat(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker, CallbackInfo callbackInfo) {
        if (CombatState.isCombatActive() && CombatState.hideChatInCombat) {
            callbackInfo.cancel();
        }
    }

    @Inject(method={"extractTitle"}, at={@At(value="HEAD")}, cancellable=true)
    private void kinetica$hideTitlesDuringCombat(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker, CallbackInfo callbackInfo) {
        if (CombatState.isCombatActive() && CombatState.hideTitlesInCombat) {
            callbackInfo.cancel();
        }
    }

    @Inject(method={"extractSubtitleOverlay"}, at={@At(value="HEAD")}, cancellable=true)
    private void kinetica$hideSubtitleDuringCombat(GuiGraphicsExtractor graphics, boolean animate, CallbackInfo callbackInfo) {
        if (CombatState.isCombatActive() && CombatState.hideTitlesInCombat) {
            callbackInfo.cancel();
        }
    }

    @Inject(method={"extractSelectedItemName"}, at={@At(value="HEAD")}, cancellable=true)
    private void kinetica$fadeItemNameDuringCombat(GuiGraphicsExtractor graphics, CallbackInfo callbackInfo) {
        if (!CombatState.panic && CombatState.autoMinimalHud && CombatState.settingsHud > 0.0f && CombatState.intensity > 0.55f) {
            callbackInfo.cancel();
        }
    }
}
