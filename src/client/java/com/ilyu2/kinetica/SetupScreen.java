package com.ilyu2.kinetica;

import java.util.function.Consumer;
import net.minecraft.client.Camera;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

// Setup wizard
// four quick steps, nothing changes until you press Finish
public final class SetupScreen extends Screen {
    private static final String[] TITLES = {"What do you play?", "How should it feel?", "Pick your extras", "You're all set"};
    private static final String[] HINTS = {"This picks which effects start on.", "You can fine tune every slider later.",
            "Turn these on or off any time.", "Press Finish to save your choices."};
    private final Screen parent;
    private int step, top;
    private String mode, strength;
    private boolean motion, flashes, totem, wind, flourish, music;
    private final boolean hadMotion, hadFlashes;

    public SetupScreen(Screen parent) {
        super(Component.literal("Kinetica Setup"));
        this.parent = parent;
        boolean mace = CombatState.maceModeEnabled, sword = SwordPvpState.enabled("enabled");
        // first time you see everything picked, later we show what you have now
        this.mode = !CombatState.setupComplete || mace && sword ? "Everything" : mace ? "Mace PvP" : sword ? "Sword PvP" : "Crystal PvP";
        this.strength = CombatState.setupComplete ? "Keep mine" : "Balanced";
        this.motion = this.hadMotion = CombatState.settingsCamera > 0;
        this.flashes = this.hadFlashes = CombatState.settingsFlash > 0;
        this.totem = KineticaFx.totemEffect;
        this.wind = KineticaFx.windEffect;
        this.flourish = KineticaFx.swordFx;
        this.music = MusicFx.enabled;
    }

    protected void init() {
        this.top = 54;
        if (this.step == 0) {
            for (String name : new String[] {"Crystal PvP", "Mace PvP", "Sword PvP", "Everything"})
                this.choice(name, name.equals(this.mode), () -> this.mode = name);
        } else if (this.step == 1) {
            for (String name : CombatState.setupComplete
                    ? new String[] {"Keep mine", "Subtle", "Balanced", "Strong"} : new String[] {"Subtle", "Balanced", "Strong"})
                this.choice(name, name.equals(this.strength), () -> this.strength = name);
            this.flag("Camera movement", this.motion, v -> this.motion = v);
            this.flag("Screen flashes", this.flashes, v -> this.flashes = v);
        } else if (this.step == 2) {
            this.flag("Totem pop wings", this.totem, v -> this.totem = v);
            this.flag("Wind charge effects", this.wind, v -> this.wind = v);
            this.flag("Weapon flourishes", this.flourish, v -> this.flourish = v);
            this.flag("Music sync (players and browsers)", this.music, v -> this.music = v);
        }
        int width = Math.min(105, (this.width - 24) / 2), y = this.height - 50, middle = this.width / 2;
        if (this.step > 0) this.button("Back", middle - width - 3, y, width, () -> this.step--);
        this.button(this.step == 3 ? "Finish" : "Next", this.step > 0 ? middle + 3 : middle - width / 2, y, width, () -> {
            if (this.step == 3) this.finish(); else this.step++;
        });
        this.button("Skip setup", middle - width / 2, y + 24, width, this::onClose);
    }

    private void button(String text, int x, int y, int width, Runnable action) {
        this.addRenderableWidget(Button.builder(Component.literal(text), b -> {
            int before = this.step;
            action.run();
            if (this.step != before) this.rebuildWidgets();
        }).bounds(x, y, width, 20).build());
    }

    // a full width button, the screen redraws after you press it
    private void wide(String text, Runnable action) {
        int width = Math.min(230, this.width - 32);
        this.addRenderableWidget(Button.builder(Component.literal(text), b -> {
            action.run();
            this.rebuildWidgets();
        }).bounds((this.width - width) / 2, this.top, width, 20).build());
        this.top += Math.min(23, (this.height - 112) / 5);
    }

    private void choice(String name, boolean picked, Runnable action) {
        this.wide(picked ? "\u00a7a> " + name + " <" : name, action);
    }

    private void flag(String name, boolean on, Consumer<Boolean> setter) {
        this.wide(name + ": " + (on ? "\u00a7aOn" : "\u00a7cOff"), () -> setter.accept(!on));
    }

    private void finish() {
        boolean everything = this.mode.equals("Everything");
        CombatState.maceModeEnabled = everything || this.mode.equals("Mace PvP");
        SwordPvpState.setEnabled("enabled", everything || this.mode.equals("Sword PvP"));
        if (!this.strength.equals("Keep mine")) {
            float s = this.strength.equals("Subtle") ? 0.65f : this.strength.equals("Strong") ? 1.3f : 1;
            CombatState.settingsCamera = CombatState.settingsVisual = CombatState.settingsAudio = s;
            CombatState.settingsMaceCamera = CombatState.settingsMaceImpact = CombatState.settingsMaceFov = s;
            CombatState.settingsMaceFlash = CombatState.settingsMaceAudio = s;
        }
        if (!this.motion) CombatState.settingsCamera = CombatState.settingsMaceCamera = CombatState.settingsMaceFov = 0;
        else if (!this.hadMotion && CombatState.settingsCamera == 0)
            CombatState.settingsCamera = CombatState.settingsMaceCamera = CombatState.settingsMaceFov = 1;
        if (!this.flashes) {
            CombatState.settingsFlash = 0;
            CombatState.settingsMaceFlashEnabled = KineticaFx.popFlash = false;
        } else if (!this.hadFlashes) {
            CombatState.settingsFlash = 1;
            CombatState.settingsMaceFlashEnabled = KineticaFx.popFlash = true;
        }
        KineticaFx.totemEffect = this.totem;
        KineticaFx.windEffect = this.wind;
        KineticaFx.swordFx = this.flourish;
        MusicFx.enabled = this.music;
        MusicFx.update();
        KineticaFx.saveConfig();
        this.onClose();
    }

    // closing or skipping keeps your settings as they are
    public void onClose() {
        CombatState.setupComplete = true;
        CombatState.save();
        this.minecraft.gui.setScreen(this.parent);
    }

    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        int middle = this.width / 2;
        g.fill(0, 0, this.width, this.height, 0xF00B0B12);
        g.centeredText(this.font, "Step " + (this.step + 1) + " of 4", middle, 8, 0xFFB7ABFF);
        g.centeredText(this.font, TITLES[this.step], middle, 22, 0xFFFFFFFF);
        g.centeredText(this.font, HINTS[this.step], middle, 36, 0xFFC0C0D0);
        if (this.step == 3) {
            g.centeredText(this.font, "Mode: " + this.mode + ", strength: " + this.strength, middle, 70, 0xFFFFFFFF);
            g.centeredText(this.font, "O opens settings and P is panic mode,", middle, 90, 0xFFFFD452);
            g.centeredText(this.font, "unless you changed your keys.", middle, 102, 0xFFFFD452);
        }
        super.extractRenderState(g, mouseX, mouseY, delta);
    }

    public boolean isPauseScreen() { return false; }
}
