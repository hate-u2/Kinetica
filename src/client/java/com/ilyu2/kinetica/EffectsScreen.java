package com.ilyu2.kinetica;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.util.Mth;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.Button.Builder;

@Environment(EnvType.CLIENT)
public final class EffectsScreen extends Screen {
   private static final List<String> CATEGORIES = List.of("Camera", "Mace", "Sword PvP", "Cart PvP", "Finishers", "Particles", "Visuals", "Hitboxes", "Motion Blur", "Events", "Audio", "HUD", "Cosmetics", "Totem & Wind", "Music");
   private final Screen parent;
   private String selectedCategory = "Camera";
   private String selectedMacePage = "Main";
   private String selectedSwordPage = "General";
   private String particleSearch = "";
   private int particleResultPage;
   private List<Button> particleButtons;
   private String[] particleIds;
   private final Map<AbstractWidget, Integer> scrollBaseY = new IdentityHashMap<>();
   private final List<Heading> headings = new ArrayList<>();
   private final List<Mark> marks = new ArrayList<>();
   private final List<Swatch> swatches = new ArrayList<>();
   private final List<Maker> pending = new ArrayList<>();
   private AbstractWidget musicStatus, lyricsStatus;
   private int contentLeft, contentWidth, columns, cursor;
   private int scrollTop, scrollBottom, maxScroll, scrollOffset;

   public EffectsScreen(Screen parent) {
      super(Badge.title());
      this.parent = parent;
   }

   // makes one button or slider
   private interface Maker { AbstractWidget make(int x, int y, int width); }
   private record Heading(String text, int x, int y) { }
   private record Mark(AbstractWidget widget, boolean side) { }
   private record Swatch(AbstractWidget widget, java.util.function.Supplier<String> color) { }

   // Menu frame
   // the mode switch, sidebar and bottom buttons

   protected void init() {
      this.scrollBaseY.clear();
      this.headings.clear();
      this.marks.clear();
      this.swatches.clear();
      this.pending.clear();
      this.musicStatus = null;
      this.lyricsStatus = null;
      this.particleButtons = null;
      int w = this.width, h = this.height;
      boolean advanced = KineticaFx.advancedMenu;
      this.scrollTop = 46;
      this.scrollBottom = h - 34;

      this.modeButton("Normal", "The settings most players need.", w / 2 - 92, !advanced, false);
      this.modeButton("Advanced", "Every setting, sorted by category.", w / 2 + 2, advanced, true);

      int side = 0;
      if (advanced) {
         side = Math.max(74, Math.min(104, w / 4));
         int step = Math.max(12, Math.min(23, (this.scrollBottom - this.scrollTop) / CATEGORIES.size()));
         for (int i = 0; i < CATEGORIES.size(); i++) {
            String category = CATEGORIES.get(i);
            Component name = category.equals("Sword PvP")
               ? Component.translatable("kinetica.sword_pvp.category") : Component.literal(category);
            AbstractWidget tab = this.addRenderableWidget(Button.builder(name, button -> {
               this.selectedCategory = category;
               this.scrollOffset = 0;
               this.rebuildWidgets();
            }).bounds(8, this.scrollTop + i * step, side - 8, step - 2).build());
            if (category.equals(this.selectedCategory)) this.marks.add(new Mark(tab, true));
         }
      }

      int areaLeft = advanced ? side + 10 : 8;
      int areaWidth = w - areaLeft - 12;
      this.contentWidth = Math.min(advanced ? 390 : 420, areaWidth);
      this.contentLeft = areaLeft + (areaWidth - this.contentWidth) / 2;
      this.columns = this.contentWidth >= 280 ? 2 : 1;
      this.cursor = this.scrollTop + 4;

      if (advanced) this.buildAdvanced(); else this.buildNormal();
      this.flush();

      boolean sword = advanced && this.selectedCategory.equals("Sword PvP");
      int footer = Math.min(sword ? 150 : 200, (w - 24) / (sword ? 2 : 1));
      if (sword) {
         this.addRenderableWidget(Button.builder(Component.translatable("kinetica.sword_pvp.reset"), button -> {
               com.ilyu2.kinetica.SwordPvpState.reset();
               com.ilyu2.kinetica.CombatState.save();
               this.rebuildWidgets();
            })
            .tooltip(Tooltip.create(Component.translatable("kinetica.sword_pvp.reset_description")))
            .bounds(w / 2 - footer - 4, h - 26, footer, 20).build());
      }
      this.addRenderableWidget(Button.builder(Component.literal("Save & Quit"), button -> this.onClose())
         .bounds(sword ? w / 2 + 4 : (w - footer) / 2, h - 26, footer, 20).build());

      this.maxScroll = Math.max(0, this.cursor - this.scrollBottom);
      this.scrollOffset = Mth.clamp(this.scrollOffset, 0, this.maxScroll);
      this.updateScrollPositions();
   }

   private void modeButton(String name, String tip, int x, boolean selected, boolean advanced) {
      AbstractWidget button = this.addRenderableWidget(Button.builder(Component.literal(name), b -> {
            KineticaFx.advancedMenu = advanced;
            KineticaFx.saveConfig();
            this.scrollOffset = 0;
            this.rebuildWidgets();
         }).tooltip(Tooltip.create(Component.literal(tip)))
         .bounds(x, 20, 90, 18).build());
      if (selected) this.marks.add(new Mark(button, false));
   }

   // Layout
   // this lines everything up

   private void head(String text) {
      this.flush();
      if (this.cursor > this.scrollTop + 4) this.cursor += 6;
      this.headings.add(new Heading(text, this.contentLeft + this.contentWidth / 2, this.cursor));
      this.cursor += 13;
   }

   // adds a control to the two column grid
   private void add(Maker maker) {
      this.pending.add(maker);
      if (this.pending.size() == this.columns) this.flush();
   }

   private void flush() {
      if (this.pending.isEmpty()) return;
      int width = (this.contentWidth - 6 * (this.columns - 1)) / this.columns;
      for (int i = 0; i < this.pending.size(); i++) this.place(this.pending.get(i), this.contentLeft + i * (width + 6), width);
      this.pending.clear();
      this.cursor += 22;
   }

   // one wide control
   private AbstractWidget full(Maker maker) {
      this.flush();
      AbstractWidget widget = this.place(maker, this.contentLeft, this.contentWidth);
      this.cursor += 22;
      return widget;
   }

   private AbstractWidget place(Maker maker, int x, int width) {
      AbstractWidget widget = this.addRenderableWidget(maker.make(x, this.cursor, width));
      this.scrollBaseY.put(widget, this.cursor);
      return widget;
   }

   private void chips(List<String> pages, java.util.function.Function<String, Component> name, String selected, Consumer<String> pick) {
      this.flush();
      int perRow = Math.max(3, Math.min(pages.size(), this.contentWidth / 72));
      int width = (this.contentWidth - 3 * (perRow - 1)) / perRow;
      for (int i = 0; i < pages.size(); i++) {
         String page = pages.get(i);
         AbstractWidget chip = this.place((x, y, unused) -> Button.builder(name.apply(page), b -> {
            pick.accept(page);      // picking an option keeps your place
            this.rebuildWidgets();
         }).bounds(x, y, width, 18).build(), this.contentLeft + (i % perRow) * (width + 3), width);
         if (page.equals(selected)) this.marks.add(new Mark(chip, false));
         if (i % perRow == perRow - 1 || i == pages.size() - 1) this.cursor += 21;
      }
      this.cursor += 3;
   }

   private void sliders(String... labels) {
      List<EffectsScreen.Setting> all = this.settings();
      for (String label : labels) {
         for (EffectsScreen.Setting setting : all) {
            if (setting.label.equals(label)) this.add((x, y, w) -> this.slider(setting, x, y, w));
         }
      }
   }

   private void range(String label, float value, Consumer<Float> setter, float min, float max) {
      this.add((x, y, w) -> this.slider(label, value, setter, x, y, w, min, max));
   }

   private void flag(String label, boolean value, Consumer<Boolean> setter) {
      this.add((x, y, w) -> this.toggle(label, value, setter).bounds(x, y, w, 20).build());
   }

   // a Normal page toggle with a nicer name
   private void named(String label, String tip, boolean value, Consumer<Boolean> setter) {
      boolean[] on = {value};
      this.add((x, y, w) -> Button.builder(this.state(label, on[0]), button -> {
            on[0] = !on[0];
            setter.accept(on[0]);
            button.setMessage(this.state(label, on[0]));
            com.ilyu2.kinetica.CombatState.save();
         }).tooltip(Tooltip.create(Component.literal(tip))).bounds(x, y, w, 20).build());
   }

   private Component state(String label, boolean on) {
      return Component.literal(label + ": " + (on ? "\u00a7aOn" : "\u00a7cOff"));
   }

   private void previews() {
      this.add((x, y, w) -> Button.builder(Component.literal("Preview totem pop"), button -> {
         KineticaFx.preview(true);
         this.closeForPreview();
      }).bounds(x, y, w, 20).build());
      this.add((x, y, w) -> Button.builder(Component.literal("Preview wind burst"), button -> {
         KineticaFx.preview(false);
         this.closeForPreview();
      }).bounds(x, y, w, 20).build());
   }

   // Normal mode
   // your simple settings page

   private void buildNormal() {
      this.head("Screen and camera");
      this.sliders("Camera strength", "Impact kick", "Visual strength", "Exposure flash", "Shockwave", "HUD strength");
      this.head("Sound");
      this.sliders("Audio strength", "Heartbeat", "Combat music");
      this.head("Combat moments");
      this.sliders("Crystal blast", "Anchor blast", "Totem pop", "Pearl teleport");
      this.head("Features");
      this.named("Mace effects", "Turns all Mace and Lunge feedback on or off.",
         com.ilyu2.kinetica.CombatState.maceModeEnabled, v -> com.ilyu2.kinetica.CombatState.maceModeEnabled = v);
      this.named("Sword PvP effects", "Turns all Sword PvP effects on or off.",
         com.ilyu2.kinetica.SwordPvpState.enabled("enabled"), v -> com.ilyu2.kinetica.SwordPvpState.setEnabled("enabled", v));
      this.named("Weapon flourishes", "Extra shapes for sword, axe, shield, bow and crossbow.", KineticaFx.swordFx, v -> { KineticaFx.swordFx = v; KineticaFx.saveConfig(); });
      this.named("Finishers", "A short effect when you get the kill, different for each weapon.", Finishers.enabled, v -> { Finishers.enabled = v; KineticaFx.saveConfig(); });
      this.named("Totem pop wings", "Wings and shards when a totem pops.", KineticaFx.totemEffect, v -> { KineticaFx.totemEffect = v; KineticaFx.saveConfig(); });
      this.named("Wind charge effects", "Gusts and arrows when a wind charge bursts.", KineticaFx.windEffect, v -> { KineticaFx.windEffect = v; KineticaFx.saveConfig(); });
      this.flag("Particle mode", com.ilyu2.kinetica.CombatState.particleModeEnabled, v -> com.ilyu2.kinetica.CombatState.particleModeEnabled = v);
      this.flag("Auto-scale on low FPS", com.ilyu2.kinetica.CombatState.autoScale, v -> com.ilyu2.kinetica.CombatState.autoScale = v);
      this.previews();
      this.head("Your settings");
      this.full((x, y, w) -> Button.builder(Component.literal("Run setup wizard"), button -> {
         com.ilyu2.kinetica.CombatState.save();
         KineticaFx.saveConfig();
         this.minecraft.setScreen(new SetupScreen(this));
      }).bounds(x, y, w, 20).build());
      this.full((x, y, w) -> Button.builder(Component.literal("\u00a7cReset all settings"),
         button -> this.minecraft.setScreen(new ResetScreen(this))).bounds(x, y, w, 20).build());
   }

   // Advanced mode
   // every setting, sorted by tab

   private void buildAdvanced() {
      switch (this.selectedCategory) {
         case "Camera" -> {
            this.head("Overall and hits");
            this.sliders("Camera strength", "Impact kick", "Anchor impact", "Anchor FOV pulse");
            this.head("Movement");
            this.sliders("Sprint FOV", "Strafe roll");
            this.head("Low health");
            this.sliders("Panic side tilt", "Panic health threshold");
         }
         case "Mace" -> this.buildMace();
         case "Sword PvP" -> this.buildSword();
         case "Particles" -> this.buildParticles();
         case "Visuals" -> {
            this.head("Kinetica badge (others can still see yours when off)");
            this.flag("Show badges", Badge.enabled, v -> { Badge.enabled = v; KineticaFx.saveConfig(); });
            this.head("Sky");
            this.flag("Permanent night", NightMode.enabled, v -> { NightMode.enabled = v; KineticaFx.saveConfig(); });
            this.head("Custom sky colour (experimental)");
            this.flag("Custom sky", SkyFx.custom, v -> { SkyFx.custom = v; KineticaFx.saveConfig(); });
            this.range("Sky colour strength", SkyFx.strength, v -> { SkyFx.strength = v; KineticaFx.saveConfig(); }, 0.1F, 1.0F);
            this.buildBaseSkyColor();
            this.head("Sky with music (uses your Listen to pick)");
            this.musicOnly("Sky reacts to music", SkyFx.reacts, v -> { SkyFx.reacts = v; KineticaFx.saveConfig(); });
            this.musicOnly("Sky follows rainbow", SkyFx.rainbow, v -> { SkyFx.rainbow = v; KineticaFx.saveConfig(); });
            this.head("Screen");
            this.sliders("Visual strength", "Exposure flash", "Health treatment");
            this.head("Crystal shockwaves");
            this.sliders("Shockwave", "Shockwave glow");
            this.flag("Block-wave fading trail", com.ilyu2.kinetica.CombatState.worldShockwaveFadingTrail,
               v -> com.ilyu2.kinetica.CombatState.worldShockwaveFadingTrail = v);
            this.flag("Block-wave motion blur", com.ilyu2.kinetica.CombatState.worldShockwaveMotionBlur,
               v -> com.ilyu2.kinetica.CombatState.worldShockwaveMotionBlur = v);
            this.head("Anchor shockwaves");
            this.sliders("Anchor shockwave", "Anchor shockwave spread");
         }
         case "Cart PvP" -> {
            this.head("TNT cart explosions");
            this.flag("Cart blast", CartFx.boom, v -> { CartFx.boom = v; KineticaFx.saveConfig(); });
            this.flag("Rail shards", CartFx.rails, v -> { CartFx.rails = v; KineticaFx.saveConfig(); });
            this.flag("Ground ring", CartFx.cracks, v -> { CartFx.cracks = v; KineticaFx.saveConfig(); });
            this.flag("Blast sounds", CartFx.sounds, v -> { CartFx.sounds = v; KineticaFx.saveConfig(); });
            this.flag("Camera kick", CartFx.shake, v -> { CartFx.shake = v; KineticaFx.saveConfig(); });
            this.sliders("Cart effect size");
            this.head("Setting up the shot");
            this.flag("Fire arrow trail", CartFx.arrowTrail, v -> { CartFx.arrowTrail = v; KineticaFx.saveConfig(); });
            this.flag("TNT cart marker", CartFx.marker, v -> { CartFx.marker = v; KineticaFx.saveConfig(); });
         }
         case "Finishers" -> {
            this.head("When you get the kill");
            this.flag("Finishers", Finishers.enabled, v -> { Finishers.enabled = v; KineticaFx.saveConfig(); });
            this.flag("Finisher sounds", Finishers.sounds, v -> { Finishers.sounds = v; KineticaFx.saveConfig(); });
            this.flag("Gold screen corners", Finishers.corners, v -> { Finishers.corners = v; KineticaFx.saveConfig(); });
            this.range("Finisher size", Finishers.size, v -> { Finishers.size = v; KineticaFx.saveConfig(); }, 0.25F, 2.0F);
            this.head("Which kills");
            for (int i = 0; i < Finishers.NAMES.length; i++) {
               int type = i;
               this.flag(Finishers.NAMES[i] + " finisher", Finishers.TYPES[i], v -> { Finishers.TYPES[type] = v; KineticaFx.saveConfig(); });
            }
            this.head("Experimental: sky ripple (empty colour matches the finisher)");
            this.flag("Sky ripple", Finishers.sky, v -> { Finishers.sky = v; KineticaFx.saveConfig(); });
            this.buildSkyColor();
            this.range("Sky colour seconds", Finishers.skyHold, v -> { Finishers.skyHold = v; KineticaFx.saveConfig(); }, 5.0F, 10.0F);
            this.head("Lightning strike (only you see it)");
            this.chips(Finishers.STRIKES, Component::literal, Finishers.lightning, v -> { Finishers.lightning = v; KineticaFx.saveConfig(); });
            this.full((x, y, w) -> Button.builder(Component.literal("Preview lightning"), button -> {
               Finishers.previewStrike();
               this.closeForPreview();
            }).bounds(x, y, w, 20).build());
            this.head("Preview");
            for (int i = 0; i < Finishers.NAMES.length; i++) {
               int type = i;
               this.add((x, y, w) -> Button.builder(Component.literal("Preview " + Finishers.NAMES[type].toLowerCase(Locale.ROOT)), button -> {
                  Finishers.preview(type);
                  this.closeForPreview();
               }).bounds(x, y, w, 20).build());
            }
         }
         case "Hitboxes" -> {
            this.head("Player hitboxes (press your hitbox key to toggle)");
            this.flag("Player hitboxes", Hitboxes.enabled, v -> { Hitboxes.enabled = v; KineticaFx.saveConfig(); });
            this.head("Colour");
            this.buildHitboxColor();
            this.head("With your music (turn music on first)");
            this.musicOnly("Follow the music", Hitboxes.music, v -> { Hitboxes.music = v; KineticaFx.saveConfig(); });
         }
         case "Motion Blur" -> {
            this.head("Motion blur");
            this.flag("Motion blur", MotionBlur.enabled, v -> { MotionBlur.enabled = v; KineticaFx.saveConfig(); });
            this.sliders("Motion blur strength", "Motion blur clear middle");
            this.head("Style");
            this.chips(MotionBlur.STYLES, Component::literal, MotionBlur.style, v -> { MotionBlur.style = v; KineticaFx.saveConfig(); });
            this.head("Trail colour");
            this.buildTrailColor();
            this.head("When to blur");
            this.chips(MotionBlur.WHEN, Component::literal, MotionBlur.when, v -> { MotionBlur.when = v; KineticaFx.saveConfig(); });
            this.head("With your music (turn Music on first)");
            this.musicOnly("Trails on the beat", MotionBlur.beatTrail, v -> { MotionBlur.beatTrail = v; KineticaFx.saveConfig(); });
            this.musicOnly("Zoom on the beat", MotionBlur.beatZoom, v -> { MotionBlur.beatZoom = v; KineticaFx.saveConfig(); });
         }
         case "Events" -> {
            this.head("Blasts");
            this.sliders("Crystal blast", "Anchor blast", "Crystal telegraph");
            this.head("Player events");
            this.sliders("Pearl teleport", "Totem pop");
         }
         case "Audio" -> {
            this.head("Mix");
            this.sliders("Audio strength", "Combat music", "Ambient duck", "Heartbeat");
            this.head("Explosions");
            this.sliders("Blast layers");
            this.flag("Enhanced explosion sounds", com.ilyu2.kinetica.CombatState.enhancedExplosionSounds,
               v -> com.ilyu2.kinetica.CombatState.enhancedExplosionSounds = v);
         }
         case "HUD" -> this.buildHud();
         case "Cosmetics" -> this.buildCosmetics();
         case "Music" -> this.buildMusic();
         default -> {
            this.head("Totem pop");
            this.flag("Totem pop wings", KineticaFx.totemEffect, v -> { KineticaFx.totemEffect = v; KineticaFx.saveConfig(); });
            this.flag("Pop screen corners", KineticaFx.popFlash, v -> { KineticaFx.popFlash = v; KineticaFx.saveConfig(); });
            this.sliders("Totem wing size");
            this.head("Wind charge");
            this.flag("Wind charge effects", KineticaFx.windEffect, v -> { KineticaFx.windEffect = v; KineticaFx.saveConfig(); });
            this.sliders("Wind FOV", "Wind screen arrows");
            this.head("Seen this session: " + KineticaFx.seenPops + " pops, " + KineticaFx.seenBursts + " wind bursts");
            this.previews();
         }
      }
   }

   // you can't click these until Music is on
   private void musicOnly(String label, boolean value, Consumer<Boolean> setter) {
      this.add((x, y, w) -> {
         Button button = this.toggle(label, value, setter).bounds(x, y, w, 20).build();
         button.active = MusicFx.enabled;
         return button;
      });
   }

   private void buildHitboxColor() {
      AbstractWidget field = this.full((x, y, w) -> {
         EditBox box = new EditBox(this.font, x, y, w, 20, Component.literal("Hitbox colour"));
         box.setMaxLength(7);
         box.setHint(Component.literal("#FFFFFF"));
         box.setFilter(v -> v.matches("#?[0-9a-fA-F]{0,6}"));
         box.setValue(Hitboxes.color);
         box.setTooltip(Tooltip.create(Component.literal("Type a hex colour for your hitboxes.")));
         box.setResponder(v -> {
            String hex = MotionBlur.hex(v);
            if (hex.isEmpty()) return;   // still typing
            Hitboxes.color = hex;
            KineticaFx.saveConfig();
         });
         return box;
      });
      this.swatches.add(new Swatch(field, () -> Hitboxes.color));
   }

   private void buildBaseSkyColor() {
      AbstractWidget field = this.full((x, y, w) -> {
         EditBox box = new EditBox(this.font, x, y, w, 20, Component.literal("Your sky colour"));
         box.setMaxLength(7);
         box.setHint(Component.literal("#FFFFFF"));
         box.setFilter(v -> v.matches("#?[0-9a-fA-F]{0,6}"));
         box.setValue(SkyFx.color);
         box.setTooltip(Tooltip.create(Component.literal("Type a hex colour for your sky.")));
         box.setResponder(v -> {
            String hex = MotionBlur.hex(v);
            if (hex.isEmpty()) return;   // still typing
            SkyFx.color = hex;
            KineticaFx.saveConfig();
         });
         return box;
      });
      this.swatches.add(new Swatch(field, () -> SkyFx.color));
   }

   private void buildSkyColor() {
      AbstractWidget field = this.full((x, y, w) -> {
         EditBox box = new EditBox(this.font, x, y, w, 20, Component.literal("Sky colour"));
         box.setMaxLength(7);
         box.setHint(Component.literal("#FFFFFF"));
         box.setFilter(v -> v.matches("#?[0-9a-fA-F]{0,6}"));
         box.setValue(Finishers.skyColor);
         box.setTooltip(Tooltip.create(Component.literal("Type a hex colour. Leave it empty to match each finisher.")));
         box.setResponder(v -> {
            String hex = MotionBlur.hex(v);
            if (hex.isEmpty() && !v.isEmpty()) return;   // still typing
            Finishers.skyColor = hex;
            KineticaFx.saveConfig();
         });
         return box;
      });
      this.swatches.add(new Swatch(field, () -> Finishers.skyColor));
   }

   // type a hex colour, then save the ones you like
   private void buildTrailColor() {
      AbstractWidget field = this.full((x, y, w) -> {
         EditBox box = new EditBox(this.font, x, y, w, 20, Component.literal("Trail colour"));
         box.setMaxLength(7);
         box.setHint(Component.literal("#FFFFFF"));
         box.setFilter(v -> v.matches("#?[0-9a-fA-F]{0,6}"));
         box.setValue(MotionBlur.trail);
         box.setTooltip(Tooltip.create(Component.literal("Type a hex colour. Leave it empty for normal colours.")));
         box.setResponder(v -> {
            String hex = MotionBlur.hex(v);
            if (hex.isEmpty() && !v.isEmpty()) return;   // still typing
            MotionBlur.trail = hex;
            KineticaFx.saveConfig();
         });
         return box;
      });
      this.swatches.add(new Swatch(field, () -> MotionBlur.trail));
      for (int i = 0; i < MotionBlur.PRESETS.length; i++) {
         int slot = i;
         String saved = MotionBlur.PRESETS[slot];
         this.add((x, y, w) -> {
            Button use = Button.builder(Component.literal("Preset " + (slot + 1) + ": " + (saved.isEmpty() ? "empty" : saved)), button -> {
               MotionBlur.trail = MotionBlur.PRESETS[slot];
               KineticaFx.saveConfig();
               this.rebuildWidgets();
            }).bounds(x, y, w, 20).build();
            use.active = !saved.isEmpty();
            this.swatches.add(new Swatch(use, () -> saved));
            return use;
         });
         this.add((x, y, w) -> Button.builder(Component.literal("Save to preset " + (slot + 1)), button -> {
            if (MotionBlur.trail.isEmpty()) return;
            MotionBlur.PRESETS[slot] = MotionBlur.trail;
            KineticaFx.saveConfig();
            this.rebuildWidgets();
         }).bounds(x, y, w, 20).build());
         this.flush();
      }
   }

   private void buildMusic() {
      this.head("Music sync (Windows)");
      this.named("Music", "React to your music player or browser, not voice chat apps. Starts a small PowerShell helper.", MusicFx.enabled,
         v -> { MusicFx.enabled = v; MusicFx.update(); KineticaFx.saveConfig(); });
      this.musicStatus = this.full((x, y, w) -> Button.builder(Component.literal(MusicFx.statusText()), b -> { })
         .bounds(x, y, w, 20).build());
      this.head("Listen to");
      this.chips(MusicFx.MODES, Component::literal, MusicFx.mode, v -> { MusicFx.mode = v; KineticaFx.saveConfig(); });
      this.head("Effect around you (Drum kit picks its own)");
      this.chips(MusicFx.STYLES, Component::literal, MusicFx.style, v -> { MusicFx.style = v; KineticaFx.saveConfig(); });
      this.head("With your effects");
      this.musicFlag("Boost effects", MusicFx.boost, v -> MusicFx.boost = v);
      this.musicFlag("Rainbow effects", MusicFx.rainbow, v -> MusicFx.rainbow = v);
      this.musicFlag("Effects around you", MusicFx.ring, v -> MusicFx.ring = v);
      this.musicFlag("Beat camera pulse", MusicFx.camera, v -> MusicFx.camera = v);
      this.head("Bass visual (needs Windows 10 2004 or newer)");
      this.musicFlag("Bass visual", MusicFx.bassRing, v -> MusicFx.bassRing = v);
      this.range("Bass visual size", MusicFx.bassSize, v -> { MusicFx.bassSize = v; KineticaFx.saveConfig(); }, 0.25F, 2.0F);
      this.head("On screen");
      this.musicFlag("Edge glow", MusicFx.edges, v -> MusicFx.edges = v);
      this.musicFlag("Loudness bars", MusicFx.bars, v -> MusicFx.bars = v);
      this.musicFlag("Song title", MusicFx.title, v -> MusicFx.title = v);
      this.head("Lyrics (turn music on first)");
      this.musicOnly("Lyrics", Lyrics.enabled, v -> { Lyrics.enabled = v; Lyrics.clear(); KineticaFx.saveConfig(); });
      this.lyricsStatus = this.full((x, y, w) -> Button.builder(Component.literal(Lyrics.statusText()), b -> { })
         .bounds(x, y, w, 20).build());
      this.musicOnly("Show next line", Lyrics.nextLine, v -> { Lyrics.nextLine = v; KineticaFx.saveConfig(); });
      this.musicOnly("3D lyrics", Lyrics.threeD, v -> { Lyrics.threeD = v; KineticaFx.saveConfig(); this.rebuildWidgets(); });
      if (Lyrics.threeD) {      // these only matter in 3D
         this.head("Show 3D lyrics on");
         this.chips(Lyrics.VIEWS, Component::literal, Lyrics.view, v -> { Lyrics.view = v; KineticaFx.saveConfig(); });
         this.sliders("3D lyrics size", "3D lyrics spread");
         this.add((x, y, w) -> this.lyricsDistanceSlider(x, y, w));
      }
      this.head("Screen lyrics position");
      this.chips(Lyrics.PLACES, Component::literal, Lyrics.place, v -> { Lyrics.place = v; KineticaFx.saveConfig(); });
      this.head("Lyrics timing (+ shows words sooner)");
      this.chips(Lyrics.TIMING, Component::literal, Lyrics.timing, v -> { Lyrics.timing = v; KineticaFx.saveConfig(); });
      this.head("Lyrics colour");
      this.buildLyricsColor();
      this.sliders("Lyrics size");
      this.head("Tuning");
      this.sliders("Music intensity", "Beat sensitivity");
   }

   private void buildLyricsColor() {
      AbstractWidget field = this.full((x, y, w) -> {
         EditBox box = new EditBox(this.font, x, y, w, 20, Component.literal("Lyrics colour"));
         box.setMaxLength(7);
         box.setHint(Component.literal("#C58CFF"));
         box.setFilter(v -> v.matches("#?[0-9a-fA-F]{0,6}"));
         box.setValue(Lyrics.color);
         box.setTooltip(Tooltip.create(Component.literal("Type a hex colour for the lyrics. Rainbow effects overrides it.")));
         box.setResponder(v -> {
            String hex = MotionBlur.hex(v);
            if (hex.isEmpty()) return;   // still typing
            Lyrics.color = hex;
            KineticaFx.saveConfig();
         });
         return box;
      });
      this.swatches.add(new Swatch(field, () -> Lyrics.color));
   }

   private void musicFlag(String label, boolean value, Consumer<Boolean> setter) {
      this.flag(label, value, v -> { setter.accept(v); KineticaFx.saveConfig(); });
   }

   private void buildMace() {
      this.flag("Master toggle", com.ilyu2.kinetica.CombatState.maceModeEnabled, v -> com.ilyu2.kinetica.CombatState.maceModeEnabled = v);
      this.flush();
      this.chips(List.of("Main", "Flight", "Raw", "Dense", "Breach"), Component::literal, this.selectedMacePage, p -> { this.selectedMacePage = p; this.scrollOffset = 0; });
      switch (this.selectedMacePage) {
         case "Main" -> {
            this.head("Strength");
            this.sliders("Impact multiplier", "Flash intensity", "Audio intensity");
            this.head("Behaviour");
            this.flag("Camera roll", com.ilyu2.kinetica.CombatState.settingsMaceCameraRoll, v -> com.ilyu2.kinetica.CombatState.settingsMaceCameraRoll = v);
            this.flag("Flash effects", com.ilyu2.kinetica.CombatState.settingsMaceFlashEnabled, v -> com.ilyu2.kinetica.CombatState.settingsMaceFlashEnabled = v);
            this.head("Profile sync");
            this.flag("Sync profiles", com.ilyu2.kinetica.CombatState.settingsMaceSyncProfiles, v -> com.ilyu2.kinetica.CombatState.settingsMaceSyncProfiles = v);
            this.sliders("Global sync");
         }
         case "Flight" -> {
            this.head("Toggles");
            this.flag("Lunge effect", com.ilyu2.kinetica.CombatState.settingsLungeEffectEnabled, v -> com.ilyu2.kinetica.CombatState.settingsLungeEffectEnabled = v);
            this.flag("Wind Burst effects", com.ilyu2.kinetica.CombatState.settingsMaceWindBurstEnabled, v -> com.ilyu2.kinetica.CombatState.settingsMaceWindBurstEnabled = v);
            this.flag("Aerial response", com.ilyu2.kinetica.CombatState.settingsMaceAerialEffects, v -> com.ilyu2.kinetica.CombatState.settingsMaceAerialEffects = v);
            this.flag("Spear charge effects", com.ilyu2.kinetica.CombatState.settingsMaceSpearEffects, v -> com.ilyu2.kinetica.CombatState.settingsMaceSpearEffects = v);
            this.head("Strength");
            this.sliders("Aerial combat", "Spear response", "Strong impact bias", "Lunge strength");
         }
         case "Dense" -> {
            this.head("Density mace");
            this.flag("Profile flash", com.ilyu2.kinetica.CombatState.settingsMaceDensityFlash, v -> com.ilyu2.kinetica.CombatState.settingsMaceDensityFlash = v);
            this.flush();
            this.sliders("Density camera", "Density FOV", "Density visual", "Density audio");
         }
         case "Breach" -> {
            this.head("Breach mace");
            this.flag("Profile flash", com.ilyu2.kinetica.CombatState.settingsMaceBreachFlash, v -> com.ilyu2.kinetica.CombatState.settingsMaceBreachFlash = v);
            this.flush();
            this.sliders("Breach camera", "Breach FOV", "Breach visual", "Breach audio");
         }
         default -> {
            this.head("Unenchanted mace");
            this.flag("Profile flash", com.ilyu2.kinetica.CombatState.settingsMaceUnenchantedFlash, v -> com.ilyu2.kinetica.CombatState.settingsMaceUnenchantedFlash = v);
            this.flush();
            this.sliders("Unenchanted camera", "Unenchanted FOV", "Unenchanted visual", "Unenchanted audio");
         }
      }
   }

   private void buildSword() {
      String page = this.selectedSwordPage;
      this.chips(com.ilyu2.kinetica.SwordPvpState.PAGES,
         p -> Component.translatable("kinetica.sword_pvp.page." + p.toLowerCase(Locale.ROOT)), page, p -> { this.selectedSwordPage = p; this.scrollOffset = 0; });

      for (com.ilyu2.kinetica.SwordPvpState.SliderSpec spec : com.ilyu2.kinetica.SwordPvpState.SLIDERS) {
         if (spec.page().equals(page)) {
            this.add((x, y, w) -> this.slider(spec, com.ilyu2.kinetica.SwordPvpState.value(spec.key()),
               v -> com.ilyu2.kinetica.SwordPvpState.setValue(spec.key(), v), x, y, w));
         }
      }
      this.flush();

      if (page.equals("General")) {
         this.flag("Weapon flourishes", KineticaFx.swordFx, v -> { KineticaFx.swordFx = v; KineticaFx.saveConfig(); });
         this.range("Flourish size", KineticaFx.swordFxSize, v -> KineticaFx.swordFxSize = v, 0.5F, 2.0F);
      }
      if (page.equals("Visuals")) this.buildSlashColor();
      if (page.equals("Slashes")) this.buildSlashStyle();
      if (page.equals("Audio")) this.buildSwordSound();

      for (com.ilyu2.kinetica.SwordPvpState.ToggleSpec spec : com.ilyu2.kinetica.SwordPvpState.TOGGLES) {
         if (spec.page().equals(page)) {
            this.flag(spec.label(), com.ilyu2.kinetica.SwordPvpState.enabled(spec.key()), v -> com.ilyu2.kinetica.SwordPvpState.setEnabled(spec.key(), v));
         }
      }
   }

   private void buildSlashColor() {
      this.full((x, y, w) -> Button.builder(this.colorModeComponent(), button -> {
            com.ilyu2.kinetica.SwordPvpState.cycleColorMode();
            button.setMessage(this.colorModeComponent());
            com.ilyu2.kinetica.CombatState.save();
         })
         .tooltip(Tooltip.create(Component.translatable("kinetica.sword_pvp.color_mode_description")))
         .bounds(x, y, w, 20).build());
      this.full((x, y, w) -> {
         EditBox box = new EditBox(this.font, x, y, w, 20, Component.translatable("kinetica.sword_pvp.custom_color"));
         box.setMaxLength(7);
         box.setHint(Component.translatable("kinetica.sword_pvp.custom_color_hint"));
         box.setFilter(v -> v.matches("#?[0-9a-fA-F]{0,6}"));
         box.setValue(com.ilyu2.kinetica.SwordPvpState.customColor());
         box.setTooltip(Tooltip.create(Component.translatable("kinetica.sword_pvp.custom_color_description")));
         box.setResponder(v -> {
            com.ilyu2.kinetica.SwordPvpState.setCustomColor(v);
            com.ilyu2.kinetica.CombatState.save();
         });
         return box;
      });
   }

   private void buildSlashStyle() {
      this.full((x, y, w) -> Button.builder(this.particleStyleComponent(), button -> {
            com.ilyu2.kinetica.SwordPvpState.cycleParticleSlashStyle();
            button.setMessage(this.particleStyleComponent());
            com.ilyu2.kinetica.CombatState.save();
         })
         .tooltip(Tooltip.create(Component.translatable("kinetica.sword_pvp.particle_style_description")))
         .bounds(x, y, w, 20).build());
      this.preset("high_visibility", true);
      this.preset("subtle", false);
      this.flush();
   }

   private void preset(String key, boolean bright) {
      this.add((x, y, w) -> Button.builder(Component.translatable("kinetica.sword_pvp." + key), button -> {
            com.ilyu2.kinetica.SwordPvpState.applySlashPreset(bright);
            com.ilyu2.kinetica.CombatState.save();
            this.rebuildWidgets();
         })
         .tooltip(Tooltip.create(Component.translatable("kinetica.sword_pvp." + key + "_description")))
         .bounds(x, y, w, 20).build());
   }

   private Component particleStyleComponent() {
      String key = com.ilyu2.kinetica.SwordPvpState.particleSlashStyle().toLowerCase(Locale.ROOT).replace(' ', '_').replace('+', 'p');
      return Component.translatable("kinetica.sword_pvp.particle_style",
         new Object[]{Component.translatable("kinetica.sword_pvp.particle_style." + key)});
   }

   private void buildSwordSound() {
      this.full((x, y, w) -> Button.builder(this.soundSlotComponent(), button -> {
            com.ilyu2.kinetica.SwordPvpState.cycleSoundSlot();
            com.ilyu2.kinetica.CombatState.save();
            this.rebuildWidgets();   // the sound, volume and pitch below go with this slot
         })
         .tooltip(Tooltip.create(Component.translatable("kinetica.sword_pvp.sound_slot_description")))
         .bounds(x, y, w, 20).build());
      this.full((x, y, w) -> Button.builder(this.soundValueComponent(), button -> {
            com.ilyu2.kinetica.SwordPvpState.cycleSelectedSound();
            button.setMessage(this.soundValueComponent());
            com.ilyu2.kinetica.CombatState.save();
         })
         .tooltip(Tooltip.create(Component.translatable("kinetica.sword_pvp.sound_description")))
         .bounds(x, y, w, 20).build());
      this.add((x, y, w) -> this.slider(Component.translatable("kinetica.sword_pvp.sound_volume"), "sound_volume",
         com.ilyu2.kinetica.SwordPvpState.selectedSoundVolume(), com.ilyu2.kinetica.SwordPvpState::setSelectedSoundVolume, x, y, w, 0.0F, 1.0F));
      this.add((x, y, w) -> this.slider(Component.translatable("kinetica.sword_pvp.sound_pitch"), "sound_pitch",
         com.ilyu2.kinetica.SwordPvpState.selectedSoundPitch(), com.ilyu2.kinetica.SwordPvpState::setSelectedSoundPitch, x, y, w, 0.5F, 2.0F));
      this.flush();
   }

   private Component soundValueComponent() {
      return Component.translatable("kinetica.sword_pvp.sound_value", new Object[]{com.ilyu2.kinetica.SwordPvpState.selectedSound()});
   }

   private void buildParticles() {
      this.head("Particle waves");
      this.flag("Particle mode", com.ilyu2.kinetica.CombatState.particleModeEnabled, v -> com.ilyu2.kinetica.CombatState.particleModeEnabled = v);
      this.add((x, y, w) -> this.particleCountSlider(x, y, w));
      this.flag("Glow particles", com.ilyu2.kinetica.CombatState.particleModeGlow, v -> com.ilyu2.kinetica.CombatState.particleModeGlow = v);
      this.flag("Burst particles from center", com.ilyu2.kinetica.CombatState.particleModeBurst, v -> com.ilyu2.kinetica.CombatState.particleModeBurst = v);
      this.flag("Explode players", com.ilyu2.kinetica.CombatState.particleModeExplodePlayers, v -> com.ilyu2.kinetica.CombatState.particleModeExplodePlayers = v);

      this.head("Dust color");
      this.full((x, y, w) -> {
         EditBox box = new EditBox(this.font, x, y, w, 20, Component.literal("Particle color"));
         box.setMaxLength(7);
         box.setHint(Component.literal("Hex color, like #9BDDF5"));
         box.setFilter(v -> v.matches("#?[0-9a-fA-F]{0,6}"));
         box.setValue(com.ilyu2.kinetica.CombatState.particleModeColor);
         box.setTooltip(Tooltip.create(Component.literal("Sets the color when using the dust particle.")));
         box.setResponder(v -> {
            if (v.matches("#?[0-9a-fA-F]{6}")) {
               com.ilyu2.kinetica.CombatState.particleModeColor = v.startsWith("#") ? v : "#" + v;
               com.ilyu2.kinetica.CombatState.save();
            }
         });
         return box;
      });
      this.buildParticlePicker();
   }

   private void buildParticlePicker() {
      this.head("Choose a particle");
      EditBox search = (EditBox) this.full((x, y, w) -> {
         EditBox box = new EditBox(this.font, x, y, w, 20, Component.literal("Search particles"));
         box.setMaxLength(128);
         box.setHint(Component.literal("Search particle ID, such as lava"));
         box.setValue(this.particleSearch);
         box.setTooltip(Tooltip.create(Component.literal("Filter the particle list by its registry ID, then select a result.")));
         return box;
      });
      List<Button> results = new ArrayList<>();
      String[] ids = new String[4];
      Button[] pager = new Button[2];
      Runnable refresh = () -> {
         this.updateParticleResults(this.particleSearch, results, ids, this.particleResultPage, pager[0], pager[1]);
         this.updateScrollPositions();
      };
      for (int i = 0; i < ids.length; i++) {
         int slot = i;
         results.add((Button) this.full((x, y, w) -> Button.builder(Component.empty(), button -> {
            if (ids[slot] != null) {
               com.ilyu2.kinetica.CombatState.particleModeId = ids[slot];
               com.ilyu2.kinetica.CombatState.save();
               refresh.run();
            }
         }).bounds(x, y, w, 20).build()));
      }
      int half = (this.contentWidth - 6) / 2;
      pager[0] = (Button) this.place((x, y, w) -> Button.builder(Component.literal("Previous"), button -> {
         this.particleResultPage = Math.max(0, this.particleResultPage - 1);
         refresh.run();
      }).bounds(x, y, w, 20).build(), this.contentLeft, half);
      pager[1] = (Button) this.place((x, y, w) -> Button.builder(Component.literal("Next"), button -> {
         this.particleResultPage++;
         refresh.run();
      }).bounds(x, y, w, 20).build(), this.contentLeft + half + 6, half);
      this.cursor += 22;
      search.setResponder(value -> {
         this.particleSearch = value;
         this.particleResultPage = 0;
         refresh.run();
      });
      this.particleButtons = results;
      this.particleIds = ids;
      this.updateParticleResults(this.particleSearch, results, ids, this.particleResultPage, pager[0], pager[1]);
   }

   private void buildHud() {
      this.head("Strength");
      this.sliders("HUD strength", "Directional damage arc", "Hit marker");
      this.head("Overlays");
      this.flag("Center-screen ripples", com.ilyu2.kinetica.CombatState.screenRipples, v -> com.ilyu2.kinetica.CombatState.screenRipples = v);
      this.flag("Intensity meter", com.ilyu2.kinetica.CombatState.showMeter, v -> com.ilyu2.kinetica.CombatState.showMeter = v);
      this.flag("Auto-scale on low FPS", com.ilyu2.kinetica.CombatState.autoScale, v -> com.ilyu2.kinetica.CombatState.autoScale = v);
      this.head("During combat");
      this.flag("Minimal HUD in combat", com.ilyu2.kinetica.CombatState.autoMinimalHud, v -> com.ilyu2.kinetica.CombatState.autoMinimalHud = v);
      this.flag("Disable scoreboard during combat", com.ilyu2.kinetica.CombatState.hideScoreboardInCombat, v -> com.ilyu2.kinetica.CombatState.hideScoreboardInCombat = v);
      this.flag("Disable chat during combat", com.ilyu2.kinetica.CombatState.hideChatInCombat, v -> com.ilyu2.kinetica.CombatState.hideChatInCombat = v);
      this.flag("Disable titles during combat", com.ilyu2.kinetica.CombatState.hideTitlesInCombat, v -> com.ilyu2.kinetica.CombatState.hideTitlesInCombat = v);
   }

   private void buildCosmetics() {
      this.head("Crystal pet");
      this.flag("Follow latest ender pearl", com.ilyu2.kinetica.CombatState.playtesterFollowEnderPearl, v -> com.ilyu2.kinetica.CombatState.playtesterFollowEnderPearl = v);
      this.range("Explosion sensitivity", com.ilyu2.kinetica.CombatState.playtesterExplosionSensitivity, v -> com.ilyu2.kinetica.CombatState.playtesterExplosionSensitivity = v, 0.0F, 8.0F);
      this.range("Playtester crystal size", com.ilyu2.kinetica.CombatState.playtesterCrystalSize, v -> com.ilyu2.kinetica.CombatState.playtesterCrystalSize = v, 1.0F, 4.0F);
      this.range("Playtester orbit distance", com.ilyu2.kinetica.CombatState.playtesterOrbitDistance, v -> com.ilyu2.kinetica.CombatState.playtesterOrbitDistance = v, 0.5F, 2.0F);
      this.range("Playtester orbit speed", com.ilyu2.kinetica.CombatState.playtesterOrbitSpeed, v -> com.ilyu2.kinetica.CombatState.playtesterOrbitSpeed = v, 0.5F, 2.0F);
      this.flag("Playtester crystal glow", com.ilyu2.kinetica.CombatState.playtesterCrystalGlow, v -> com.ilyu2.kinetica.CombatState.playtesterCrystalGlow = v);
      this.flag("Playtester punch crit sound", com.ilyu2.kinetica.CombatState.playtesterCrystalCritSound, v -> com.ilyu2.kinetica.CombatState.playtesterCrystalCritSound = v);
      this.head("Combo counter");
      this.flag("Combo counter", com.ilyu2.kinetica.CombatState.playtesterComboCounterEnabled, v -> com.ilyu2.kinetica.CombatState.playtesterComboCounterEnabled = v);
      this.flag("Rainbow combo color", com.ilyu2.kinetica.CombatState.playtesterComboRainbow, v -> com.ilyu2.kinetica.CombatState.playtesterComboRainbow = v);
      this.full((x, y, w) -> {
         EditBox comboColor = new EditBox(this.font, x, y, w, 20, Component.literal("Combo hex color"));
         comboColor.setMaxLength(7);
         comboColor.setHint(Component.literal("Hex color (#RRGGBB)"));
         comboColor.setTooltip(Tooltip.create(Component.literal(this.descriptionFor("Combo hex color"))));
         comboColor.setFilter(value -> value.matches("#?[0-9a-fA-F]{0,6}"));
         comboColor.setValue(com.ilyu2.kinetica.CombatState.playtesterComboHexColor);
         comboColor.setResponder(value -> {
            if (value.matches("#?[0-9a-fA-F]{6}")) {
               com.ilyu2.kinetica.CombatState.playtesterComboHexColor = value.startsWith("#") ? value : "#" + value;
            }
         });
         return comboColor;
      });
      this.head("Sparring");
      this.flag("Idle crystal sparring", com.ilyu2.kinetica.CombatState.playtesterIdleCrystalFighting, v -> com.ilyu2.kinetica.CombatState.playtesterIdleCrystalFighting = v);
      this.flag("Combat crystal sparring", com.ilyu2.kinetica.CombatState.playtesterCombatCrystalFighting, v -> com.ilyu2.kinetica.CombatState.playtesterCombatCrystalFighting = v);
      this.flag("Send crystal away in combat", com.ilyu2.kinetica.CombatState.playtesterCrystalFleeInCombat, v -> com.ilyu2.kinetica.CombatState.playtesterCrystalFleeInCombat = v);
      this.head("Dragon pet");
      this.range("Dragon size", com.ilyu2.kinetica.CombatState.playtesterDragonSize, v -> com.ilyu2.kinetica.CombatState.playtesterDragonSize = v, 0.5F, 2.0F);
      this.range("Dragon flight distance", com.ilyu2.kinetica.CombatState.playtesterDragonOrbitDistance, v -> com.ilyu2.kinetica.CombatState.playtesterDragonOrbitDistance = v, 0.5F, 2.5F);
      this.range("Dragon flight speed", com.ilyu2.kinetica.CombatState.playtesterDragonFlightSpeed, v -> com.ilyu2.kinetica.CombatState.playtesterDragonFlightSpeed = v, 0.5F, 2.0F);
   }

   private void updateScrollPositions() {
      this.scrollBaseY.forEach((widget, base) -> {
         int y = base - this.scrollOffset;
         widget.setY(y);
         widget.visible = y >= this.scrollTop && y + widget.getHeight() <= this.scrollBottom;
      });
      // hide empty search results
      if (this.particleButtons != null) {
         for (int i = 0; i < this.particleIds.length; i++) {
            if (this.particleIds[i] == null) this.particleButtons.get(i).visible = false;
         }
      }
   }

   public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
      if (this.maxScroll > 0 && mouseY >= this.scrollTop && mouseY <= this.scrollBottom) {
         this.scrollOffset = Mth.clamp(this.scrollOffset - (int)Math.signum(verticalAmount) * 20, 0, this.maxScroll);
         this.updateScrollPositions();
         return true;
      } else {
         return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
      }
   }

   public boolean keyPressed(KeyEvent event) {
      if (this.maxScroll > 0) {
         if (event.key() == 266) {
            this.scrollOffset = Mth.clamp(this.scrollOffset - (this.scrollBottom - this.scrollTop), 0, this.maxScroll);
            this.updateScrollPositions();
            return true;
         }

         if (event.key() == 267) {
            this.scrollOffset = Mth.clamp(this.scrollOffset + (this.scrollBottom - this.scrollTop), 0, this.maxScroll);
            this.updateScrollPositions();
            return true;
         }
      }

      return super.keyPressed(event);
   }

   private List<com.ilyu2.kinetica.EffectsScreen.Setting> settings() {
      return List.of(
         new EffectsScreen.Setting("Motion Blur", "Motion blur strength", MotionBlur.strength, value -> MotionBlur.strength = value, 1.0F),
         new EffectsScreen.Setting("Motion Blur", "Motion blur clear middle", MotionBlur.clear, value -> MotionBlur.clear = value, 1.0F),
         new EffectsScreen.Setting("Cart PvP", "Cart effect size", CartFx.size, value -> CartFx.size = value, 2.0F),
         new EffectsScreen.Setting("Music", "Lyrics size", Lyrics.size, value -> Lyrics.size = value, 2.0F),
         new EffectsScreen.Setting("Music", "3D lyrics size", Lyrics.worldSize, value -> Lyrics.worldSize = value, 2.0F),
         new EffectsScreen.Setting("Music", "3D lyrics spread", Lyrics.spread, value -> Lyrics.spread = value, 2.0F),
         new EffectsScreen.Setting("Music", "Music intensity", MusicFx.intensity, value -> MusicFx.intensity = value, 2.0F),
         new EffectsScreen.Setting("Music", "Beat sensitivity", MusicFx.sensitivity, value -> MusicFx.sensitivity = value, 2.0F),
         new EffectsScreen.Setting("Totem & Wind", "Totem wing size", KineticaFx.novaSize, value -> KineticaFx.novaSize = value, 2.0F),
         new EffectsScreen.Setting("Totem & Wind", "Wind FOV", KineticaFx.windFov, value -> KineticaFx.windFov = value, 2.0F),
         new EffectsScreen.Setting("Totem & Wind", "Wind screen arrows", KineticaFx.windLines, value -> KineticaFx.windLines = value, 2.0F),
         new com.ilyu2.kinetica.EffectsScreen.Setting(
            "Camera", "Camera strength", com.ilyu2.kinetica.CombatState.settingsCamera, value -> com.ilyu2.kinetica.CombatState.settingsCamera = value
         ),
         new com.ilyu2.kinetica.EffectsScreen.Setting(
            "Camera", "Impact kick", com.ilyu2.kinetica.CombatState.settingsImpact, value -> com.ilyu2.kinetica.CombatState.settingsImpact = value
         ),
         new com.ilyu2.kinetica.EffectsScreen.Setting(
            "Camera",
            "Anchor impact",
            com.ilyu2.kinetica.CombatState.settingsAnchorImpact,
            value -> com.ilyu2.kinetica.CombatState.settingsAnchorImpact = value
         ),
         new com.ilyu2.kinetica.EffectsScreen.Setting(
            "Camera", "Anchor FOV pulse", com.ilyu2.kinetica.CombatState.settingsAnchorFov, value -> com.ilyu2.kinetica.CombatState.settingsAnchorFov = value
         ),
         new com.ilyu2.kinetica.EffectsScreen.Setting(
            "Camera", "Sprint FOV", com.ilyu2.kinetica.CombatState.settingsMovementFov, value -> com.ilyu2.kinetica.CombatState.settingsMovementFov = value
         ),
         new com.ilyu2.kinetica.EffectsScreen.Setting(
            "Camera", "Strafe roll", com.ilyu2.kinetica.CombatState.settingsStrafeRoll, value -> com.ilyu2.kinetica.CombatState.settingsStrafeRoll = value
         ),
         new com.ilyu2.kinetica.EffectsScreen.Setting(
            "Camera", "Panic side tilt", com.ilyu2.kinetica.CombatState.settingsPanicTilt, value -> com.ilyu2.kinetica.CombatState.settingsPanicTilt = value
         ),
         new com.ilyu2.kinetica.EffectsScreen.Setting(
            "Camera",
            "Panic health threshold",
            com.ilyu2.kinetica.CombatState.settingsPanicThreshold,
            value -> com.ilyu2.kinetica.CombatState.settingsPanicThreshold = value
         ),
         new com.ilyu2.kinetica.EffectsScreen.Setting(
            "Mace", "Impact multiplier", com.ilyu2.kinetica.CombatState.settingsMaceImpact, value -> com.ilyu2.kinetica.CombatState.settingsMaceImpact = value
         ),
         new com.ilyu2.kinetica.EffectsScreen.Setting(
            "Mace", "Flash intensity", com.ilyu2.kinetica.CombatState.settingsMaceFlash, value -> com.ilyu2.kinetica.CombatState.settingsMaceFlash = value
         ),
         new com.ilyu2.kinetica.EffectsScreen.Setting(
            "Mace", "Audio intensity", com.ilyu2.kinetica.CombatState.settingsMaceAudio, value -> com.ilyu2.kinetica.CombatState.settingsMaceAudio = value
         ),
         new com.ilyu2.kinetica.EffectsScreen.Setting(
            "Mace",
            "Unenchanted camera",
            com.ilyu2.kinetica.CombatState.settingsMaceUnenchantedCamera,
            value -> com.ilyu2.kinetica.CombatState.settingsMaceUnenchantedCamera = value
         ),
         new com.ilyu2.kinetica.EffectsScreen.Setting(
            "Mace",
            "Unenchanted FOV",
            com.ilyu2.kinetica.CombatState.settingsMaceUnenchantedFov,
            value -> com.ilyu2.kinetica.CombatState.settingsMaceUnenchantedFov = value
         ),
         new com.ilyu2.kinetica.EffectsScreen.Setting(
            "Mace",
            "Unenchanted visual",
            com.ilyu2.kinetica.CombatState.settingsMaceUnenchantedVisual,
            value -> com.ilyu2.kinetica.CombatState.settingsMaceUnenchantedVisual = value
         ),
         new com.ilyu2.kinetica.EffectsScreen.Setting(
            "Mace",
            "Unenchanted audio",
            com.ilyu2.kinetica.CombatState.settingsMaceUnenchantedAudio,
            value -> com.ilyu2.kinetica.CombatState.settingsMaceUnenchantedAudio = value
         ),
         new com.ilyu2.kinetica.EffectsScreen.Setting(
            "Mace",
            "Density camera",
            com.ilyu2.kinetica.CombatState.settingsMaceDensityCamera,
            value -> com.ilyu2.kinetica.CombatState.settingsMaceDensityCamera = value
         ),
         new com.ilyu2.kinetica.EffectsScreen.Setting(
            "Mace",
            "Density FOV",
            com.ilyu2.kinetica.CombatState.settingsMaceDensityFov,
            value -> com.ilyu2.kinetica.CombatState.settingsMaceDensityFov = value
         ),
         new com.ilyu2.kinetica.EffectsScreen.Setting(
            "Mace",
            "Density visual",
            com.ilyu2.kinetica.CombatState.settingsMaceDensityVisual,
            value -> com.ilyu2.kinetica.CombatState.settingsMaceDensityVisual = value
         ),
         new com.ilyu2.kinetica.EffectsScreen.Setting(
            "Mace",
            "Density audio",
            com.ilyu2.kinetica.CombatState.settingsMaceDensityAudio,
            value -> com.ilyu2.kinetica.CombatState.settingsMaceDensityAudio = value
         ),
         new com.ilyu2.kinetica.EffectsScreen.Setting(
            "Mace",
            "Breach camera",
            com.ilyu2.kinetica.CombatState.settingsMaceBreachCamera,
            value -> com.ilyu2.kinetica.CombatState.settingsMaceBreachCamera = value
         ),
         new com.ilyu2.kinetica.EffectsScreen.Setting(
            "Mace", "Breach FOV", com.ilyu2.kinetica.CombatState.settingsMaceBreachFov, value -> com.ilyu2.kinetica.CombatState.settingsMaceBreachFov = value
         ),
         new com.ilyu2.kinetica.EffectsScreen.Setting(
            "Mace",
            "Breach visual",
            com.ilyu2.kinetica.CombatState.settingsMaceBreachVisual,
            value -> com.ilyu2.kinetica.CombatState.settingsMaceBreachVisual = value
         ),
         new com.ilyu2.kinetica.EffectsScreen.Setting(
            "Mace",
            "Breach audio",
            com.ilyu2.kinetica.CombatState.settingsMaceBreachAudio,
            value -> com.ilyu2.kinetica.CombatState.settingsMaceBreachAudio = value
         ),
         new com.ilyu2.kinetica.EffectsScreen.Setting(
            "Mace",
            "Global sync",
            com.ilyu2.kinetica.CombatState.settingsMaceGlobalSync,
            value -> com.ilyu2.kinetica.CombatState.settingsMaceGlobalSync = value
         ),
         new com.ilyu2.kinetica.EffectsScreen.Setting(
            "Mace", "Aerial combat", com.ilyu2.kinetica.CombatState.settingsMaceAerial, value -> com.ilyu2.kinetica.CombatState.settingsMaceAerial = value
         ),
         new com.ilyu2.kinetica.EffectsScreen.Setting(
            "Mace", "Spear response", com.ilyu2.kinetica.CombatState.settingsMaceSpear, value -> com.ilyu2.kinetica.CombatState.settingsMaceSpear = value
         ),
         new com.ilyu2.kinetica.EffectsScreen.Setting(
            "Mace",
            "Strong impact bias",
            com.ilyu2.kinetica.CombatState.settingsMaceStrongImpact,
            value -> com.ilyu2.kinetica.CombatState.settingsMaceStrongImpact = value
         ),
         new com.ilyu2.kinetica.EffectsScreen.Setting(
            "Mace", "Lunge strength", com.ilyu2.kinetica.CombatState.settingsLungeEffect, value -> com.ilyu2.kinetica.CombatState.settingsLungeEffect = value
         ),
         new com.ilyu2.kinetica.EffectsScreen.Setting(
            "Visuals", "Visual strength", com.ilyu2.kinetica.CombatState.settingsVisual, value -> com.ilyu2.kinetica.CombatState.settingsVisual = value
         ),
         new com.ilyu2.kinetica.EffectsScreen.Setting(
            "Visuals", "Health treatment", com.ilyu2.kinetica.CombatState.settingsHealth, value -> com.ilyu2.kinetica.CombatState.settingsHealth = value
         ),
         new com.ilyu2.kinetica.EffectsScreen.Setting(
            "Visuals", "Shockwave", com.ilyu2.kinetica.CombatState.settingsShockwave, value -> com.ilyu2.kinetica.CombatState.settingsShockwave = value
         ),
         new com.ilyu2.kinetica.EffectsScreen.Setting(
            "Visuals",
            "Shockwave glow",
            com.ilyu2.kinetica.CombatState.settingsShockwaveGlow,
            value -> com.ilyu2.kinetica.CombatState.settingsShockwaveGlow = value,
            2.0F
         ),
         new com.ilyu2.kinetica.EffectsScreen.Setting(
            "Visuals",
            "Anchor shockwave",
            com.ilyu2.kinetica.CombatState.settingsAnchorShockwave,
            value -> com.ilyu2.kinetica.CombatState.settingsAnchorShockwave = value
         ),
         new com.ilyu2.kinetica.EffectsScreen.Setting(
            "Visuals",
            "Anchor shockwave spread",
            com.ilyu2.kinetica.CombatState.settingsAnchorWaveSize,
            value -> com.ilyu2.kinetica.CombatState.settingsAnchorWaveSize = value
         ),
         new com.ilyu2.kinetica.EffectsScreen.Setting(
            "Visuals", "Exposure flash", com.ilyu2.kinetica.CombatState.settingsFlash, value -> com.ilyu2.kinetica.CombatState.settingsFlash = value
         ),
         new com.ilyu2.kinetica.EffectsScreen.Setting(
            "Events", "Crystal blast", com.ilyu2.kinetica.CombatState.settingsBlast, value -> com.ilyu2.kinetica.CombatState.settingsBlast = value
         ),
         new com.ilyu2.kinetica.EffectsScreen.Setting(
            "Events", "Anchor blast", com.ilyu2.kinetica.CombatState.settingsAnchor, value -> com.ilyu2.kinetica.CombatState.settingsAnchor = value
         ),
         new com.ilyu2.kinetica.EffectsScreen.Setting(
            "Events", "Pearl teleport", com.ilyu2.kinetica.CombatState.settingsPearl, value -> com.ilyu2.kinetica.CombatState.settingsPearl = value
         ),
         new com.ilyu2.kinetica.EffectsScreen.Setting(
            "Events", "Totem pop", com.ilyu2.kinetica.CombatState.settingsTotem, value -> com.ilyu2.kinetica.CombatState.settingsTotem = value
         ),
         new com.ilyu2.kinetica.EffectsScreen.Setting(
            "Events", "Crystal telegraph", com.ilyu2.kinetica.CombatState.settingsTelegraph, value -> com.ilyu2.kinetica.CombatState.settingsTelegraph = value
         ),
         new com.ilyu2.kinetica.EffectsScreen.Setting(
            "Audio", "Audio strength", com.ilyu2.kinetica.CombatState.settingsAudio, value -> com.ilyu2.kinetica.CombatState.settingsAudio = value
         ),
         new com.ilyu2.kinetica.EffectsScreen.Setting(
            "Audio", "Heartbeat", com.ilyu2.kinetica.CombatState.settingsHeartbeat, value -> com.ilyu2.kinetica.CombatState.settingsHeartbeat = value
         ),
         new com.ilyu2.kinetica.EffectsScreen.Setting(
            "Audio", "Ambient duck", com.ilyu2.kinetica.CombatState.settingsAmbientDuck, value -> com.ilyu2.kinetica.CombatState.settingsAmbientDuck = value
         ),
         new com.ilyu2.kinetica.EffectsScreen.Setting(
            "Audio", "Combat music", com.ilyu2.kinetica.CombatState.settingsMusic, value -> com.ilyu2.kinetica.CombatState.settingsMusic = value
         ),
         new com.ilyu2.kinetica.EffectsScreen.Setting(
            "Audio", "Blast layers", com.ilyu2.kinetica.CombatState.settingsBlastLayers, value -> com.ilyu2.kinetica.CombatState.settingsBlastLayers = value
         ),
         new com.ilyu2.kinetica.EffectsScreen.Setting(
            "HUD", "HUD strength", com.ilyu2.kinetica.CombatState.settingsHud, value -> com.ilyu2.kinetica.CombatState.settingsHud = value
         ),
         new com.ilyu2.kinetica.EffectsScreen.Setting(
            "HUD",
            "Directional damage arc",
            com.ilyu2.kinetica.CombatState.settingsDamageArc,
            value -> com.ilyu2.kinetica.CombatState.settingsDamageArc = value
         ),
         new com.ilyu2.kinetica.EffectsScreen.Setting(
            "HUD", "Hit marker", com.ilyu2.kinetica.CombatState.settingsHitMarker, value -> com.ilyu2.kinetica.CombatState.settingsHitMarker = value
         )
      );
   }

   public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
      int w = this.width, h = this.height;
      graphics.fill(0, 0, w, h, 0xE00B0B12);
      graphics.fill(this.contentLeft - 6, this.scrollTop - 2, this.contentLeft + this.contentWidth + 6, this.scrollBottom + 2, 0x66181826);
      graphics.fill(0, 41, w, 42, 0x608C7BFF);
      graphics.fill(0, h - 31, w, h - 30, 0x608C7BFF);
      graphics.drawCenteredString(this.font, this.title, w / 2, 7, 0xFFF3EEFF);
      for (Heading heading : this.headings) {
         int y = heading.y() - this.scrollOffset;
         if (y >= this.scrollTop && y + 10 <= this.scrollBottom) {
            graphics.drawCenteredString(this.font, heading.text(), heading.x(), y + 2, 0xFFB7ABFF);
         }
      }
      if (this.musicStatus != null) this.musicStatus.setMessage(Component.literal(MusicFx.statusText()));
      if (this.lyricsStatus != null) this.lyricsStatus.setMessage(Component.literal(Lyrics.statusText()));
      super.render(graphics, mouseX, mouseY, partialTick);
      // little squares that show each colour
      for (Swatch swatch : this.swatches) {
         AbstractWidget on = swatch.widget();
         String hex = swatch.color().get();
         if (!on.visible || hex.isEmpty()) continue;
         int x = on.getX() + on.getWidth() - 15, y = on.getY() + 5;
         graphics.fill(x - 1, y - 1, x + 11, y + 11, 0xFFFFFFFF);
         graphics.fill(x, y, x + 10, y + 10, 0xFF000000 | Integer.parseInt(hex.substring(1), 16));
      }
      for (Mark mark : this.marks) {
         AbstractWidget on = mark.widget();
         if (!on.visible) continue;
         int x = on.getX(), y = on.getY();
         if (mark.side()) graphics.fill(x - 4, y, x - 1, y + on.getHeight(), 0xFF8C7BFF);
         else graphics.fill(x + 3, y + on.getHeight(), x + on.getWidth() - 3, y + on.getHeight() + 2, 0xFF8C7BFF);
      }
      if (this.maxScroll > 0) {
         int trackX = w - 6;
         int track = Math.max(1, this.scrollBottom - this.scrollTop);
         int thumb = Math.max(14, track * track / (track + this.maxScroll));
         int y = this.scrollTop + (track - thumb) * this.scrollOffset / this.maxScroll;
         graphics.fill(trackX, this.scrollTop, trackX + 2, this.scrollBottom, 1716539472);
         graphics.fill(trackX, y, trackX + 2, y + thumb, -4671304);
      }
   }

   private void closeForPreview() {
      com.ilyu2.kinetica.CombatState.save();
      KineticaFx.saveConfig();
      this.minecraft.setScreen(null);
   }

   public void onClose() {
      KineticaFx.saveConfig();
      com.ilyu2.kinetica.CombatState.save();
      this.minecraft.setScreen(this.parent);
   }

   public boolean isPauseScreen() {
      return false;
   }

   private AbstractSliderButton slider(String label, float initial, Consumer<Float> setter, int x, int y, int sliderWidth, float maximum) {
      return this.slider(label, initial, setter, x, y, sliderWidth, 0.0F, maximum);
   }

   private AbstractSliderButton particleCountSlider(int x, int y, int width) {
      return new AbstractSliderButton(x, y, width, 20, Component.empty(), (com.ilyu2.kinetica.CombatState.particleModeCount - 8.0) / 292.0) {
         {
            this.updateMessage();
            this.setTooltip(Tooltip.create(Component.literal(EffectsScreen.this.descriptionFor("Particle count"))));
         }

         protected void updateMessage() {
            int count = 8 + Math.round((float)this.value * 292.0F);
            this.setMessage(Component.literal("Particle count  " + count));
         }

         protected void applyValue() {
            com.ilyu2.kinetica.CombatState.particleModeCount = Mth.clamp(8 + Math.round((float)this.value * 292.0F), 8, 300);
         }
      };
   }

   private AbstractSliderButton lyricsDistanceSlider(int x, int y, int width) {
      float range = Lyrics.FARTHEST - Lyrics.NEAREST;
      return new AbstractSliderButton(x, y, width, 20, Component.empty(), (Lyrics.distance - Lyrics.NEAREST) / range) {
         {
            this.updateMessage();
            this.setTooltip(Tooltip.create(Component.literal("How far away the lines land. Farther looks smaller.")));
         }

         protected void updateMessage() {
            this.setMessage(Component.literal("3D lyrics distance  " + Math.round(Lyrics.NEAREST + (float)this.value * range) + " blocks"));
         }

         protected void applyValue() {
            Lyrics.distance = Math.round(Lyrics.NEAREST + (float)this.value * range);
         }
      };
   }

   private void updateParticleResults(
      String query, List<Button> buttons, String[] resultIds, int requestedPage, Button previousButton, Button nextButton
   ) {
      List<String> matches = com.ilyu2.kinetica.KineticaClient.particleChoices()
         .stream()
         .filter(idx -> idx.toLowerCase(Locale.ROOT).contains(query.toLowerCase(Locale.ROOT)))
         .toList();
      int pageSize = buttons.size();
      int pageCount = Math.max(1, (matches.size() + pageSize - 1) / pageSize);
      this.particleResultPage = Mth.clamp(requestedPage, 0, pageCount - 1);
      int start = this.particleResultPage * pageSize;

      for (int index = 0; index < pageSize; index++) {
         int matchIndex = start + index;
         Button button = buttons.get(index);
         if (matchIndex >= matches.size()) {
            resultIds[index] = null;
            button.visible = false;
            button.active = false;
         } else {
            String id = matches.get(matchIndex);
            resultIds[index] = id;
            String label = id.equals(com.ilyu2.kinetica.CombatState.particleModeId) ? "* " + id : id;
            button.setMessage(Component.literal(label));
            button.setTooltip(Tooltip.create(Component.literal(id)));
            button.visible = true;
            button.active = true;
         }
      }

      if (previousButton != null) {
         previousButton.active = this.particleResultPage > 0;
      }

      if (nextButton != null) {
         nextButton.active = this.particleResultPage + 1 < pageCount;
      }
   }

   private AbstractSliderButton slider(com.ilyu2.kinetica.EffectsScreen.Setting setting, int x, int y, int sliderWidth) {
      return this.slider(setting.label, setting.value, setting.setter, x, y, sliderWidth, setting.minimum, setting.maximum);
   }

   private AbstractSliderButton slider(String label, float initial, Consumer<Float> setter, int x, int y, int sliderWidth, float minimum, float maximum) {
      final float range = maximum - minimum;
      float initialValue = Math.max(0.0F, Math.min(1.0F, (initial - minimum) / range));
      final Component translatedLabel = this.swordSettingText(label, false);
      final Component translatedDescription = this.swordSettingText(label, true);
      final boolean localizable = this.isSwordSetting(label);
      return new AbstractSliderButton(x, y, sliderWidth, 20, Component.empty(), initialValue) {
         {
            this.updateMessage();
            this.setTooltip(Tooltip.create(translatedDescription));
         }

         protected void updateMessage() {
            float settingValue = minimum + (float)this.value * range;
            this.setMessage(
               localizable
                  ? Component.translatable("kinetica.sword_pvp.slider_value", new Object[]{translatedLabel, Math.round(settingValue * 100.0F)})
                  : Component.literal(label + "  " + Math.round(settingValue * 100.0F) + "%")
            );
         }

         protected void applyValue() {
            setter.accept(minimum + (float)this.value * range);
         }
      };
   }

   private Builder toggle(String label, boolean enabled, Consumer<Boolean> setter) {
      Component translatedLabel = this.swordSettingText(label, false);
      Component translatedDescription = this.swordSettingText(label, true);
      boolean localizable = this.isSwordSetting(label);
      boolean[] currentValue = new boolean[]{enabled};
      Component initialMessage = localizable
         ? Component.translatable(
            "kinetica.sword_pvp.toggle_value",
            new Object[]{translatedLabel, Component.translatable(enabled ? "kinetica.sword_pvp.on" : "kinetica.sword_pvp.off")}
         )
         : Component.literal(label + ": " + (enabled ? "\u00a7aOn" : "\u00a7cOff"));
      return Button.builder(
            initialMessage,
            button -> {
               currentValue[0] = !currentValue[0];
               setter.accept(currentValue[0]);
               button.setMessage(
                  localizable
                     ? Component.translatable(
                        "kinetica.sword_pvp.toggle_value",
                        new Object[]{translatedLabel, Component.translatable(currentValue[0] ? "kinetica.sword_pvp.on" : "kinetica.sword_pvp.off")}
                     )
                     : Component.literal(label + ": " + (currentValue[0] ? "\u00a7aOn" : "\u00a7cOff"))
               );
               com.ilyu2.kinetica.CombatState.save();
            }
         )
         .tooltip(Tooltip.create(translatedDescription));
   }

   private AbstractSliderButton slider(Component label, String key, float initial, Consumer<Float> setter, int x, int y, int sliderWidth, float minimum, float maximum) {
      final float range = maximum - minimum;
      float initialValue = Mth.clamp((initial - minimum) / range, 0.0F, 1.0F);
      final Component description = Component.translatable("kinetica.sword_pvp." + key + "_description");
      return new AbstractSliderButton(x, y, sliderWidth, 20, Component.empty(), initialValue) {
         {
            this.updateMessage();
            this.setTooltip(Tooltip.create(description));
         }

         protected void updateMessage() {
            float settingValue = minimum + (float)this.value * range;
            this.setMessage(Component.translatable("kinetica.sword_pvp.slider_value", new Object[]{label, Math.round(settingValue * 100.0F)}));
         }

         protected void applyValue() {
            setter.accept(minimum + (float)this.value * range);
         }
      };
   }

   private AbstractSliderButton slider(com.ilyu2.kinetica.SwordPvpState.SliderSpec spec, float initial, Consumer<Float> setter, int x, int y, int sliderWidth) {
      final float range = spec.maximum() - spec.minimum();
      float initialValue = Mth.clamp((initial - spec.minimum()) / range, 0.0F, 1.0F);
      final Component label = Component.translatable("kinetica.sword_pvp.setting." + spec.key());
      final Component description = Component.translatable("kinetica.sword_pvp.description." + spec.key());
      return new AbstractSliderButton(x, y, sliderWidth, 20, Component.empty(), initialValue) {
         {
            this.updateMessage();
            this.setTooltip(Tooltip.create(description));
         }

         protected void updateMessage() {
            float value = spec.minimum() + (float)this.value * range;
            String unit = switch (spec.key()) {
               case "arcSize", "sonicRange", "sonicDelay" -> "blocks";
               case "worldSlashDuration", "comboWindow" -> "seconds";
               case "parryWindow" -> "ticks";
               case "coreThickness", "glowWidth" -> "number";
               default -> "percent";
            };
            Object shown = unit.equals("percent") ? (Object)Math.round(value)
               : unit.equals("ticks") || unit.equals("number") ? (Object)Math.round(value)
               : String.format(Locale.ROOT, "%.1f", value);
            this.setMessage(Component.translatable("kinetica.sword_pvp.slider_value_" + unit, new Object[]{label, shown}));
         }

         protected void applyValue() {
            setter.accept(spec.minimum() + (float)this.value * range);
         }
      };
   }

   private Component colorModeComponent() {
      String var2 = com.ilyu2.kinetica.SwordPvpState.colorMode();

      String modeKey = switch (var2) {
         case "Custom" -> "custom";
         case "Team-based" -> "team";
         default -> "enchantment";
      };
      return Component.translatable("kinetica.sword_pvp.color_mode", new Object[]{Component.translatable("kinetica.sword_pvp.color_mode." + modeKey)});
   }

   private Component soundSlotComponent() {
      String slotKey = com.ilyu2.kinetica.SwordPvpState.selectedSoundSlot().toLowerCase(Locale.ROOT).replace(' ', '_');
      return Component.translatable("kinetica.sword_pvp.sound_slot", new Object[]{Component.translatable("kinetica.sword_pvp.sound_slot." + slotKey)});
   }

   private boolean isSwordSetting(String label) {
      return com.ilyu2.kinetica.SwordPvpState.SLIDERS.stream().anyMatch(spec -> spec.label().equals(label))
         || com.ilyu2.kinetica.SwordPvpState.TOGGLES.stream().anyMatch(spec -> spec.label().equals(label));
   }

   private Component swordSettingText(String label, boolean description) {
      for (com.ilyu2.kinetica.SwordPvpState.SliderSpec spec : com.ilyu2.kinetica.SwordPvpState.SLIDERS) {
         if (spec.label().equals(label)) {
            return Component.translatable("kinetica.sword_pvp." + (description ? "description." : "setting.") + spec.key());
         }
      }

      for (com.ilyu2.kinetica.SwordPvpState.ToggleSpec specx : com.ilyu2.kinetica.SwordPvpState.TOGGLES) {
         if (specx.label().equals(label)) {
            return Component.translatable("kinetica.sword_pvp." + (description ? "description." : "setting.") + specx.key());
         }
      }

      return Component.literal(description ? this.descriptionFor(label) : label);
   }

   private String descriptionFor(String label) {
      for (com.ilyu2.kinetica.SwordPvpState.SliderSpec spec : com.ilyu2.kinetica.SwordPvpState.SLIDERS) {
         if (spec.label().equals(label)) {
            return spec.description();
         }
      }

      for (com.ilyu2.kinetica.SwordPvpState.ToggleSpec specx : com.ilyu2.kinetica.SwordPvpState.TOGGLES) {
         if (specx.label().equals(label)) {
            return specx.description();
         }
      }
      String exactDescription = switch (label) {
         case "Sword PvP" -> "Configure separate cosmetic feedback for swords, axes, shields, bows, and crossbows.";
         case "Permanent night" -> "Your sky stays at midnight. Only you see it. Takes a second to change.";
         case "Cart blast" -> "A flash, shockwave and sparks when a TNT cart blows.";
         case "Rail shards" -> "A few bits of rail spin away.";
         case "Ground ring" -> "A glowing ring spreads across the ground.";
         case "Blast sounds" -> "Adds a crunch of breaking rock and chain to the boom.";
         case "Camera kick" -> "Kicks your view. Uses your camera strength.";
         case "Cart effect size" -> "How big the explosion is.";
         case "Fire arrow trail" -> "A blazing streak with arrowheads and embers behind burning arrows.";
         case "TNT cart marker" -> "A pulsing red diamond under TNT carts.";
         case "Player hitboxes" -> "Boxes around players only. Invisible players stay hidden.";
         case "Follow the music" -> "New colour and thicker lines on each beat.";
         case "Motion blur" -> "Smears your screen as things move. Your HUD stays sharp.";
         case "Motion blur strength" -> "Sets how strong the blur is. Higher is harder to aim with.";
         case "Motion blur clear middle" -> "Keeps the area around your crosshair sharp.";
         case "Trails on the beat" -> "Trails get longer on each beat. Does nothing with the Zoom style.";
         case "Zoom on the beat" -> "A quick zoom blur on each beat.";
         case "Show badges" -> "Shows Kinetica badges on your screen. Others still see yours when off.";
         case "Totem pop wings" -> "Wings and shards when a totem pops.";
         case "Pop screen corners" -> "Gold corners around your crosshair when a nearby enemy pops.";
         case "Wind charge effects" -> "Gusts and arrows when a wind charge bursts.";
         case "Boost effects" -> "Thicker effect lines on the beat.";
         case "Rainbow effects" -> "Effect colours change with the beat.";
         case "Effects around you" -> "Shows a shape around you on each beat.";
         case "Beat camera pulse" -> "A small view pulse on each beat.";
         case "Edge glow" -> "Glows at the sides of your screen on the beat.";
         case "Loudness bars" -> "Small bars at the top that follow the sound.";
         case "Song title" -> "Shows the current song at the top of your screen.";
         case "Lyrics" -> "Sends the song name and artist to lrclib.net to find the words. Browser video titles count too.";
         case "3D lyrics" -> "Each line lands in its own spot in the world near you.";
         case "Show next line" -> "Shows the coming line underneath.";
         case "Lyrics size" -> "How big the words are on your screen.";
         case "3D lyrics size" -> "How big the words are in the world.";
         case "3D lyrics spread" -> "How far to the sides the lines land. 0% is dead center. Long lines shrink past 100%.";
         case "Music intensity" -> "Sets how strong the music effects are.";
         case "Beat sensitivity" -> "Higher picks up softer beats.";
         case "Master toggle" -> "Turns all Mace and Lunge feedback on or off.";
         case "Particle count" -> "Sets how many particles appear in each crystal or anchor wave. You can choose from 8 to 300.";
         case "Glow particles" -> "Adds a small glow particle to each point in a wave.";
         case "Burst particles from center" -> "Spawn particles together at the effect center, then send them outward. Off keeps the expanding wave.";
         case "Explode players" -> "Launches the selected particles outward from a player's position when they die, whatever the cause.";
         case "Spear charge effects" -> "Shows a charge bar and a light view response while you hold use with a spear.";
         case "Sync profiles" -> "Use one strength value for all three mace profiles.";
         case "Global sync" -> "Sets the shared strength used when profile sync is on.";
         case "Impact multiplier" -> "Sets the strength of the camera response on a mace hit.";
         case "Strong impact bias" -> "Adds extra feedback when a hit deals high damage.";
         case "Auto-scale on low FPS" -> "Lower effect strength when the game frame rate drops.";
         case "Enhanced explosion sounds" -> "Play extra sound layers for crystal explosions.";
         case "Crystal blast" -> "Sets the visual response to nearby crystal blasts.";
         case "Anchor blast" -> "Sets the visual response to respawn anchor blasts.";
         case "Pearl teleport" -> "Sets the visual response when you teleport with a pearl.";
         case "Totem pop" -> "Sets the visual response when a totem saves you.";
         case "Crystal telegraph" -> "Sets how clearly nearby crystals are marked.";
         case "Exposure flash" -> "Sets how bright screen flashes appear.";
         case "Health treatment" -> "Sets the screen effect shown at low health.";
         case "Panic health threshold" -> "Sets the health level that starts panic effects.";
         case "Aerial combat" -> "Adds extra feedback while moving fast in the air.";
         case "Wind Burst effects" -> "Show a short wind effect when a mace hit with Wind Burst lands.";
         case "Lunge effect" -> "Show camera and visual feedback when Lunge launches you.";
         case "Follow latest ender pearl" -> "Move the cosmetic crystal pet to your newest pearl.";
         case "Idle crystal sparring" -> "Let cosmetic crystals spar when players are not fighting.";
         case "Combat crystal sparring" -> "Let cosmetic crystals spar during combat.";
         case "Send crystal away in combat" -> "Move the cosmetic crystal away while you fight.";
         case "Combo counter" -> "Show a count of your recent hits.";
         case "Rainbow combo color" -> "Cycle the combo counter through colors.";
         case "Center-screen ripples" -> "Show ring effects near the center of the screen.";
         case "Intensity meter" -> "Show the current combat effect strength.";
         case "Minimal HUD in combat" -> "Hide extra HUD parts while combat is active.";
         case "Disable scoreboard during combat" -> "Hide the scoreboard while combat is active.";
         case "Disable chat during combat" -> "Hide chat while combat is active.";
         case "Disable titles during combat" -> "Hide title text while combat is active.";
         default -> "";
      };
      if (!exactDescription.isEmpty()) {
         return exactDescription;
      } else {
         String setting = label.toLowerCase();
         if (setting.contains("particle mode")) {
            return "Replace the crystal and anchor rings with particles.";
         } else if (setting.contains("camera") || setting.contains("kick") || setting.contains("roll") || setting.contains("tilt")) {
            return "Sets how much the camera moves during this effect.";
         } else if (setting.contains("fov")) {
            return "Sets how much the view widens or narrows.";
         } else if (setting.contains("audio")
            || setting.contains("sound")
            || setting.contains("heartbeat")
            || setting.contains("duck")
            || setting.contains("music")) {
            return "Sets the volume or strength of this sound effect.";
         } else if (setting.contains("flash") || setting.contains("visual") || setting.contains("glow")) {
            return "Sets the strength of the visual effect.";
         } else if (setting.contains("shockwave") || setting.contains("wave")) {
            return "Sets the size or strength of the shockwave.";
         } else if (setting.contains("health") || setting.contains("threshold")) {
            return "Sets when this health effect starts.";
         } else if (setting.contains("spear")) {
            return "Turns spear hit feedback on or sets its strength.";
         } else if (setting.contains("lunge")) {
            return "Sets the camera and visual response to a spear Lunge launch.";
         } else if (setting.contains("wind burst")) {
            return "Shows a short wind effect when a Wind Burst mace hit lands.";
         } else if (setting.contains("toggle")
            || setting.contains("effect")
            || setting.contains("enabled")
            || setting.contains("trail")
            || setting.contains("blur")) {
            return "Turns this Kinetica effect on or off.";
         } else if (setting.contains("hud")
            || setting.contains("meter")
            || setting.contains("marker")
            || setting.contains("arc")
            || setting.contains("chat")
            || setting.contains("scoreboard")
            || setting.contains("title")) {
            return "Changes the display shown during combat.";
         } else {
            return !setting.contains("cosmetic")
                  && !setting.contains("dragon")
                  && !setting.contains("crystal")
                  && !setting.contains("combo")
                  && !setting.contains("orbit")
                  && !setting.contains("sparring")
               ? "Sets the strength of " + setting + ". Higher values make it stronger."
               : "Changes how this cosmetic or combat indicator looks.";
         }
      }
   }

   @Environment(EnvType.CLIENT)
   private record Setting(String category, String label, float value, Consumer<Float> setter, float minimum, float maximum) {
      private Setting(String category, String label, float value, Consumer<Float> setter) {
         this(category, label, value, setter, 0.0F, 1.5F);
      }

      private Setting(String category, String label, float value, Consumer<Float> setter, float maximum) {
         this(category, label, value, setter, 0.0F, maximum);
      }
   }
}
