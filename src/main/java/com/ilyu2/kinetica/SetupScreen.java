package com.ilyu2.kinetica;

import java.util.function.Consumer;
import net.minecraft.*;

// Setup wizard
// four quick steps, nothing changes until you press Finish
public final class SetupScreen extends class_437 {
    private static final String[] TITLES = {"What do you play?", "How should it feel?", "Pick your extras", "You're all set"};
    private static final String[] HINTS = {"This picks which effects start on.", "You can fine tune every slider later.",
            "Turn these on or off any time.", "Press Finish to save your choices."};
    private final class_437 parent;
    private int step, top;
    private String mode, strength;
    private boolean motion, flashes, totem, wind, flourish, music;
    private final boolean hadMotion, hadFlashes;

    public SetupScreen(class_437 parent) {
        super(class_2561.method_43470("Kinetica Setup"));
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

    protected void method_25426() {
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
        int width = Math.min(105, (this.field_22789 - 24) / 2), y = this.field_22790 - 50, middle = this.field_22789 / 2;
        if (this.step > 0) this.button("Back", middle - width - 3, y, width, () -> this.step--);
        this.button(this.step == 3 ? "Finish" : "Next", this.step > 0 ? middle + 3 : middle - width / 2, y, width, () -> {
            if (this.step == 3) this.finish(); else this.step++;
        });
        this.button("Skip setup", middle - width / 2, y + 24, width, this::method_25419);
    }

    private void button(String text, int x, int y, int width, Runnable action) {
        this.method_37063(class_4185.method_46430(class_2561.method_43470(text), b -> {
            int before = this.step;
            action.run();
            if (this.step != before) this.method_41843();
        }).method_46434(x, y, width, 20).method_46431());
    }

    // a full width button, the screen redraws after you press it
    private void wide(String text, Runnable action) {
        int width = Math.min(230, this.field_22789 - 32);
        this.method_37063(class_4185.method_46430(class_2561.method_43470(text), b -> {
            action.run();
            this.method_41843();
        }).method_46434((this.field_22789 - width) / 2, this.top, width, 20).method_46431());
        this.top += Math.min(23, (this.field_22790 - 112) / 5);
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
        this.method_25419();
    }

    // closing or skipping keeps your settings as they are
    public void method_25419() {
        CombatState.setupComplete = true;
        CombatState.save();
        this.field_22787.method_1507(this.parent);
    }

    public void method_25394(class_332 g, int mouseX, int mouseY, float delta) {
        int middle = this.field_22789 / 2;
        g.method_25294(0, 0, this.field_22789, this.field_22790, 0xF00B0B12);
        g.method_25300(this.field_22793, "Step " + (this.step + 1) + " of 4", middle, 8, 0xFFB7ABFF);
        g.method_25300(this.field_22793, TITLES[this.step], middle, 22, 0xFFFFFFFF);
        g.method_25300(this.field_22793, HINTS[this.step], middle, 36, 0xFFC0C0D0);
        if (this.step == 3) {
            g.method_25300(this.field_22793, "Mode: " + this.mode + ", strength: " + this.strength, middle, 70, 0xFFFFFFFF);
            g.method_25300(this.field_22793, "O opens settings and P is panic mode,", middle, 90, 0xFFFFD452);
            g.method_25300(this.field_22793, "unless you changed your keys.", middle, 102, 0xFFFFD452);
        }
        super.method_25394(g, mouseX, mouseY, delta);
    }

    public boolean method_25421() { return false; }
}
