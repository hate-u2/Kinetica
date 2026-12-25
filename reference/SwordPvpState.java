package com.ilyu2.kinetica;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.class_1309;
import net.minecraft.class_1799;
import net.minecraft.class_1893;
import net.minecraft.class_2960;
import net.minecraft.class_310;
import net.minecraft.class_3414;
import net.minecraft.class_3419;
import net.minecraft.class_3532;
import net.minecraft.class_746;
import net.minecraft.class_7923;

@Environment(EnvType.CLIENT)
public final class SwordPvpState {
   public static final List<String> PAGES = List.of("General", "Sword", "Axe", "Shield", "Bow", "Crossbow", "Slashes", "Visuals", "Audio");
   public static final List<String> SOUND_SLOTS = List.of(
      "Sword plain",
      "Sword full charge",
      "Sword flick",
      "Sword crit",
      "Sharpness",
      "Fire Aspect",
      "Knockback",
      "Sweeping Edge",
      "Smite",
      "Bane",
      "Looting kill",
      "Axe slam",
      "Shield block",
      "Shield parry",
      "Bow draw",
      "Bow full charge",
      "Bow release",
      "Flame",
      "Infinity",
      "Crossbow loaded",
      "Crossbow fire",
      "Quick Charge",
      "Sonic crack",
      "Sonic flyby",
      "Kill flourish",
      "Perfect timing"
   );
   public static final List<String> SOUND_CHOICES = List.of(
      "None",
      "minecraft:entity.player.attack.sweep",
      "minecraft:entity.player.attack.strong",
      "minecraft:entity.player.attack.weak",
      "minecraft:entity.player.attack.crit",
      "minecraft:entity.player.attack.knockback",
      "minecraft:block.amethyst_block.chime",
      "minecraft:item.firecharge.use",
      "minecraft:block.beacon.activate",
      "minecraft:entity.spider.hurt",
      "minecraft:entity.experience_orb.pickup",
      "minecraft:block.anvil.land",
      "minecraft:item.shield.break",
      "minecraft:block.glass.break",
      "minecraft:item.shield.block",
      "minecraft:item.break",
      "minecraft:item.crossbow.loading_middle",
      "minecraft:item.crossbow.loading_start",
      "minecraft:item.crossbow.loading_end",
      "minecraft:entity.arrow.shoot",
      "minecraft:entity.arrow.hit_player",
      "minecraft:entity.player.levelup",
      "minecraft:item.elytra.flying",
      "minecraft:item.crossbow.shoot",
      "minecraft:entity.firework_rocket.blast",
      "minecraft:entity.warden.sonic_boom",
      "minecraft:entity.generic.explode",
      "minecraft:block.note_block.chime",
      "minecraft:block.amethyst_block.resonate"
   );
   public static final List<com.ilyu2.kinetica.SwordPvpState.SliderSpec> SLIDERS = List.of(
      new com.ilyu2.kinetica.SwordPvpState.SliderSpec(
         "General",
         "strength",
         "Mode strength",
         "Sets the overall response. Low values stay subtle; high values make all Sword PvP effects stronger.",
         1.0F,
         0.0F,
         2.0F
      ),
      new com.ilyu2.kinetica.SwordPvpState.SliderSpec(
         "General",
         "chargeThreshold",
         "Full-charge threshold",
         "Sets the attack cooldown needed for a full slash. Low values count more attacks as charged; high values require a near-full cooldown.",
         0.9F,
         0.5F,
         1.0F
      ),
      new com.ilyu2.kinetica.SwordPvpState.SliderSpec(
         "General",
         "comboWindow",
         "Combo window",
         "Sets how long hits can be apart and still count as a combo. Low values reset quickly; high values allow longer gaps.",
         2.0F,
         0.5F,
         5.0F
      ),
      new com.ilyu2.kinetica.SwordPvpState.SliderSpec(
         "Sword",
         "swordIntensity",
         "Sword intensity",
         "Sets sword camera, slash, and sound strength. Low values are light; high values feel sharper.",
         1.0F,
         0.0F,
         2.0F
      ),
      new com.ilyu2.kinetica.SwordPvpState.SliderSpec(
         "Sword",
         "swordDuration",
         "Slash duration",
         "Sets how long the slash stays visible. Low values are quick; high values linger longer.",
         0.5F,
         0.4F,
         1.5F
      ),
      new com.ilyu2.kinetica.SwordPvpState.SliderSpec(
         "Sword", "swordLength", "Slash length", "Sets the width of the slash. Low values make a short flick; high values make a broad arc.", 0.65F, 0.2F, 1.0F
      ),
      new com.ilyu2.kinetica.SwordPvpState.SliderSpec(
         "Sword", "swordThickness", "Slash thickness", "Sets the stroke thickness. Low values are fine lines; high values are bold.", 0.5F, 0.15F, 1.0F
      ),
      new com.ilyu2.kinetica.SwordPvpState.SliderSpec(
         "Sword",
         "profilePlain",
         "Plain profile strength",
         "Sets unenchanted sword feedback. Low values are restrained; high values are stronger.",
         0.7F,
         0.0F,
         2.0F
      ),
      new com.ilyu2.kinetica.SwordPvpState.SliderSpec(
         "Sword",
         "profileSharpness",
         "Sharpness profile strength",
         "Sets Sharpness feedback. Low values are subtle; high values are crisp and forceful.",
         1.0F,
         0.0F,
         2.0F
      ),
      new com.ilyu2.kinetica.SwordPvpState.SliderSpec(
         "Sword",
         "profileFire",
         "Fire Aspect profile strength",
         "Sets Fire Aspect feedback. Low values are warm accents; high values are brighter.",
         1.0F,
         0.0F,
         2.0F
      ),
      new com.ilyu2.kinetica.SwordPvpState.SliderSpec(
         "Sword",
         "profileKnockback",
         "Knockback profile strength",
         "Sets Knockback feedback. Low values are small; high values give a stronger shove.",
         1.0F,
         0.0F,
         2.0F
      ),
      new com.ilyu2.kinetica.SwordPvpState.SliderSpec(
         "Sword",
         "profileSweep",
         "Sweeping Edge profile strength",
         "Sets Sweeping Edge feedback. Low values are narrow; high values make broader arcs.",
         1.1F,
         0.0F,
         2.0F
      ),
      new com.ilyu2.kinetica.SwordPvpState.SliderSpec(
         "Sword",
         "profileSmite",
         "Smite profile strength",
         "Sets Smite feedback. Low values are soft; high values make the gold flash more visible.",
         1.0F,
         0.0F,
         2.0F
      ),
      new com.ilyu2.kinetica.SwordPvpState.SliderSpec(
         "Sword",
         "profileBane",
         "Bane profile strength",
         "Sets Bane of Arthropods feedback. Low values are subtle; high values make the venom tint stronger.",
         1.0F,
         0.0F,
         2.0F
      ),
      new com.ilyu2.kinetica.SwordPvpState.SliderSpec(
         "Axe", "axeIntensity", "Axe intensity", "Sets axe impact strength. Low values are controlled; high values are heavier.", 1.0F, 0.0F, 2.0F
      ),
      new com.ilyu2.kinetica.SwordPvpState.SliderSpec(
         "Axe", "axeMultiplier", "Axe weight", "Scales axe feedback over sword feedback. Low values are lighter; high values are heavier.", 1.35F, 0.5F, 2.5F
      ),
      new com.ilyu2.kinetica.SwordPvpState.SliderSpec(
         "Axe", "axeDuration", "Axe slam duration", "Sets how long the overhead slash remains. Low values are brief; high values linger.", 0.55F, 0.4F, 1.5F
      ),
      new com.ilyu2.kinetica.SwordPvpState.SliderSpec(
         "Shield",
         "shieldIntensity",
         "Shield intensity",
         "Sets block and parry response strength. Low values are soft; high values are more forceful.",
         1.0F,
         0.0F,
         2.0F
      ),
      new com.ilyu2.kinetica.SwordPvpState.SliderSpec(
         "Shield",
         "parryWindow",
         "Parry window",
         "Sets the client-side time window after raising a shield. Low values are strict; high values are forgiving.",
         5.0F,
         1.0F,
         10.0F
      ),
      new com.ilyu2.kinetica.SwordPvpState.SliderSpec(
         "Bow",
         "bowIntensity",
         "Bow intensity",
         "Sets bow draw and release feedback. Low values are subtle; high values are more pronounced.",
         1.0F,
         0.0F,
         2.0F
      ),
      new com.ilyu2.kinetica.SwordPvpState.SliderSpec(
         "Bow",
         "bowTrailLength",
         "Arrow trail length",
         "Sets how long arrow streaks appear. Low values fade quickly; high values leave longer streaks.",
         0.35F,
         0.1F,
         1.0F
      ),
      new com.ilyu2.kinetica.SwordPvpState.SliderSpec(
         "Crossbow",
         "crossbowIntensity",
         "Crossbow intensity",
         "Sets crossbow recoil and cue strength. Low values are light; high values are stronger.",
         1.0F,
         0.0F,
         2.0F
      ),
      new com.ilyu2.kinetica.SwordPvpState.SliderSpec(
         "Crossbow",
         "sonicIntensity",
         "Sonic boom strength",
         "Sets the piercing shot response. Low values are subtle; high values are stronger.",
         1.0F,
         0.0F,
         2.0F
      ),
      new com.ilyu2.kinetica.SwordPvpState.SliderSpec(
         "Crossbow",
         "sonicRange",
         "Sonic boom range",
         "Sets how far a sonic shot can trigger its flyby cue. Low values are close; high values reach farther.",
         24.0F,
         6.0F,
         48.0F
      ),
      new com.ilyu2.kinetica.SwordPvpState.SliderSpec(
         "Crossbow",
         "sonicDelay",
         "Sonic cue distance",
         "Sets the distance a sonic shot travels before its second cue. Low values play sooner; high values wait longer.",
         6.0F,
         2.0F,
         16.0F
      ),
      new com.ilyu2.kinetica.SwordPvpState.SliderSpec(
         "Slashes",
         "slashBrightness",
         "Brightness / glow strength",
         "Sets how bright the world slash appears. Values above 100% make the glow wider and stronger.",
         1.5F,
         0.0F,
         2.5F
      ),
      new com.ilyu2.kinetica.SwordPvpState.SliderSpec(
         "Slashes",
         "coreThickness",
         "Core thickness",
         "Sets the width of the bright center line. Higher values make the slash easier to see.",
         48.0F,
         8.0F,
         100.0F
      ),
      new com.ilyu2.kinetica.SwordPvpState.SliderSpec(
         "Slashes", "glowWidth", "Glow width", "Sets the width of the colored edge around the slash.", 110.0F, 20.0F, 220.0F
      ),
      new com.ilyu2.kinetica.SwordPvpState.SliderSpec(
         "Slashes", "arcSize", "Arc size", "Sets the size of the slash around the target in blocks.", 1.7F, 0.8F, 3.0F
      ),
      new com.ilyu2.kinetica.SwordPvpState.SliderSpec(
         "Slashes",
         "worldSlashDuration",
         "World slash duration",
         "Sets how long the world slash sweeps and fades. The minimum keeps it visible for about eight ticks.",
         0.5F,
         0.4F,
         1.5F
      ),
      new com.ilyu2.kinetica.SwordPvpState.SliderSpec(
         "Slashes", "distanceBoost", "Distance boost", "Makes distant target slashes slightly larger so they stay visible.", 0.25F, 0.0F, 1.0F
      ),
      new com.ilyu2.kinetica.SwordPvpState.SliderSpec(
         "Slashes", "minimumAlpha", "Minimum visible alpha", "Sets the lowest alpha used while the slash is fading.", 0.35F, 0.0F, 0.8F
      ),
      new com.ilyu2.kinetica.SwordPvpState.SliderSpec(
         "Visuals", "slashOpacity", "Slash opacity", "Sets slash visibility. Low values are faint; high values are brighter.", 0.95F, 0.1F, 1.0F
      ),
      new com.ilyu2.kinetica.SwordPvpState.SliderSpec(
         "Visuals",
         "hitStop",
         "Hit-stop feel",
         "Sets a brief camera and FOV emphasis on full-charge hits. Low values are subtle; high values are stronger. Gameplay never pauses.",
         0.35F,
         0.0F,
         1.0F
      )
   );
   public static final List<com.ilyu2.kinetica.SwordPvpState.ToggleSpec> TOGGLES = List.of(
      new com.ilyu2.kinetica.SwordPvpState.ToggleSpec("General", "enabled", "Master toggle", "Turns all Sword PvP effects on or off.", true),
      new com.ilyu2.kinetica.SwordPvpState.ToggleSpec(
         "General", "syncProfiles", "Sync profiles", "Uses Mode strength for weapon and enchantment profile sliders. Axe weight remains separate.", false
      ),
      new com.ilyu2.kinetica.SwordPvpState.ToggleSpec(
         "General",
         "reduceMotion",
         "Reduce flashing and motion",
         "Softens camera movement and flashes. On is calmer; off uses the configured intensity.",
         false
      ),
      new com.ilyu2.kinetica.SwordPvpState.ToggleSpec(
         "General", "killFlourish", "Kill flourish", "Adds a short visual cue on a confirmed kill. On enables it; off disables it.", false
      ),
      new com.ilyu2.kinetica.SwordPvpState.ToggleSpec(
         "General", "lowHealth", "Low-health duel boost", "Raises visual intensity when you are low on health. On enables it; off disables it.", false
      ),
      new com.ilyu2.kinetica.SwordPvpState.ToggleSpec(
         "General", "perfectCue", "Perfect timing cue", "Plays a quiet cue on a full-cooldown hit. On enables it; off disables it.", false
      ),
      new com.ilyu2.kinetica.SwordPvpState.ToggleSpec("Sword", "swordEnabled", "Sword effects", "Enables sword-specific slash and camera effects.", true),
      new com.ilyu2.kinetica.SwordPvpState.ToggleSpec(
         "Sword", "slashEnabled", "Slash streak", "Draws an optional screen-space streak after a confirmed sword hit.", false
      ),
      new com.ilyu2.kinetica.SwordPvpState.ToggleSpec(
         "Sword", "slashAlternate", "Alternate slash direction", "Alternates the slash direction on consecutive hits.", true
      ),
      new com.ilyu2.kinetica.SwordPvpState.ToggleSpec("Sword", "critEnabled", "Critical slash", "Uses a vertical slash for a confirmed critical hit.", true),
      new com.ilyu2.kinetica.SwordPvpState.ToggleSpec("Sword", "sprintThrust", "Sprint thrust", "Uses a thin thrust streak on sprinting hits.", true),
      new com.ilyu2.kinetica.SwordPvpState.ToggleSpec("Sword", "sweepArc", "Sweep crescent", "Widens the slash for a sweeping attack.", true),
      new com.ilyu2.kinetica.SwordPvpState.ToggleSpec(
         "Sword", "showTakenHits", "Show hits you take", "Adds a red directional response when you take damage.", false
      ),
      new com.ilyu2.kinetica.SwordPvpState.ToggleSpec(
         "Sword", "cutLine", "Impact cut line", "Shows a short line at the screen center after a confirmed hit.", true
      ),
      new com.ilyu2.kinetica.SwordPvpState.ToggleSpec(
         "Sword", "hitStopEnabled", "Hit-stop feel", "Adds a short visual emphasis without freezing game ticks.", true
      ),
      new com.ilyu2.kinetica.SwordPvpState.ToggleSpec(
         "Sword", "comboEnabled", "Combo counter", "Shows the current short combo count after confirmed hits.", false
      ),
      new com.ilyu2.kinetica.SwordPvpState.ToggleSpec("Axe", "axeEnabled", "Axe effects", "Enables the heavier axe slash and camera response.", true),
      new com.ilyu2.kinetica.SwordPvpState.ToggleSpec("Shield", "shieldEnabled", "Shield effects", "Enables shield block and parry feedback.", true),
      new com.ilyu2.kinetica.SwordPvpState.ToggleSpec(
         "Shield", "shieldBlock", "Block feedback", "Shows feedback when you block an incoming hit with a shield.", true
      ),
      new com.ilyu2.kinetica.SwordPvpState.ToggleSpec(
         "Shield", "shieldParry", "Parry feedback", "Adds a sharper response when a shield block happens soon after raising it.", true
      ),
      new com.ilyu2.kinetica.SwordPvpState.ToggleSpec("Bow", "bowEnabled", "Bow effects", "Enables bow draw, release, and arrow feedback.", true),
      new com.ilyu2.kinetica.SwordPvpState.ToggleSpec("Bow", "bowDraw", "Draw response", "Adds a gentle FOV and audio cue while drawing a bow.", true),
      new com.ilyu2.kinetica.SwordPvpState.ToggleSpec("Bow", "bowRelease", "Release response", "Adds a small recoil cue when releasing a bow.", true),
      new com.ilyu2.kinetica.SwordPvpState.ToggleSpec("Bow", "bowTrail", "Arrow streak", "Draws a non-particle streak behind visible arrows.", true),
      new com.ilyu2.kinetica.SwordPvpState.ToggleSpec(
         "Crossbow", "crossbowEnabled", "Crossbow effects", "Enables crossbow load, fire, and projectile feedback.", true
      ),
      new com.ilyu2.kinetica.SwordPvpState.ToggleSpec("Crossbow", "crossbowLoad", "Loaded cue", "Plays a sound when a crossbow becomes loaded.", true),
      new com.ilyu2.kinetica.SwordPvpState.ToggleSpec(
         "Crossbow", "quickCharge", "Quick Charge cue", "Adds short loading clicks while drawing a Quick Charge crossbow.", true
      ),
      new com.ilyu2.kinetica.SwordPvpState.ToggleSpec(
         "Crossbow", "multiShot", "Multishot recoil", "Adds a stronger recoil cue when firing a Multishot crossbow.", true
      ),
      new com.ilyu2.kinetica.SwordPvpState.ToggleSpec(
         "Crossbow", "sonicEnabled", "Piercing sonic boom", "Adds a sonic crack and flyby response for Piercing crossbow shots.", true
      ),
      new com.ilyu2.kinetica.SwordPvpState.ToggleSpec(
         "Crossbow", "sonicFlyby", "Sonic travel cue", "Plays a delayed cue after a sonic shot travels a short distance.", true
      ),
      new com.ilyu2.kinetica.SwordPvpState.ToggleSpec(
         "Crossbow", "sonicImpact", "Sonic ground impact", "Adds a brief screen ripple when a sonic arrow lands on a block.", true
      ),
      new com.ilyu2.kinetica.SwordPvpState.ToggleSpec(
         "Crossbow", "sonicPower", "Sonic boom on Power", "Also uses sonic feedback for a fully drawn Power bow shot.", false
      ),
      new com.ilyu2.kinetica.SwordPvpState.ToggleSpec(
         "Slashes", "slashOutline", "Slash outline", "Adds a dark edge to help the slash stand out against bright backgrounds.", true
      ),
      new com.ilyu2.kinetica.SwordPvpState.ToggleSpec(
         "Slashes", "followTarget", "Follow target", "Keeps the slash attached to the target while it fades.", true
      ),
      new com.ilyu2.kinetica.SwordPvpState.ToggleSpec(
         "Slashes", "worldSlashEnabled", "World slash", "Draws the confirmed-hit slash in the world around the target.", true
      ),
      new com.ilyu2.kinetica.SwordPvpState.ToggleSpec("Visuals", "glow", "Slash glow", "Adds a soft edge glow around slash streaks.", false),
      new com.ilyu2.kinetica.SwordPvpState.ToggleSpec(
         "Visuals", "colorByProfile", "Enchantment colors", "Colors slash streaks by the detected enchantment profile.", true
      ),
      new com.ilyu2.kinetica.SwordPvpState.ToggleSpec(
         "Audio",
         "layerVanilla",
         "Layer sounds over vanilla",
         "Plays the configured sound cue alongside vanilla sounds. Turn off to mute extra attack cues.",
         true
      )
   );
   private static final Map<String, Float> SLIDER_VALUES = new LinkedHashMap<>();
   private static final Map<String, Boolean> TOGGLE_VALUES = new LinkedHashMap<>();
   private static final Map<String, String> SOUND_VALUES = new LinkedHashMap<>();
   private static final Map<String, Float> SOUND_VOLUMES = new LinkedHashMap<>();
   private static final Map<String, Float> SOUND_PITCHES = new LinkedHashMap<>();
   private static String selectedSoundSlot = SOUND_SLOTS.get(0);
   private static int comboCount;
   private static long lastHitAt;
   private static float slashProgress;
   private static float slashScale = 1.0F;
   private static float slashAngle = -22.0F;
   private static float cameraPitch;
   private static float cameraYaw;
   private static float fovPulse;
   private static boolean nextSlashLeft = true;
   private static int slashColor = 15267071;
   private static String colorMode = "Per enchantment";
   private static String customColor = "#E8F4FF";
   private static String particleSlashStyle = "Replace ribbon";
   private static float bowDrawProgress;
   private static float slashDecayRate = 6.0F;
   private static float shieldFlash;
   private static long lastShieldFeedbackAt;
   private static long parryRaisedAt;
   private static boolean wasBlocking;

   private SwordPvpState() {
   }

   public static float value(String key) {
      return SLIDER_VALUES.getOrDefault(key, 0.0F);
   }

   public static void setValue(String key, float value) {
      com.ilyu2.kinetica.SwordPvpState.SliderSpec spec = sliderSpec(key);
      if (spec != null) {
         SLIDER_VALUES.put(key, class_3532.method_15363(value, spec.minimum(), spec.maximum()));
      }
   }

   public static boolean enabled(String key) {
      return TOGGLE_VALUES.getOrDefault(key, false);
   }

   public static void setEnabled(String key, boolean value) {
      if (toggleSpec(key) != null) {
         TOGGLE_VALUES.put(key, value);
      }
   }

   public static com.ilyu2.kinetica.SwordPvpState.SliderSpec sliderSpec(String key) {
      return SLIDERS.stream().filter(spec -> spec.key().equals(key)).findFirst().orElse(null);
   }

   public static com.ilyu2.kinetica.SwordPvpState.ToggleSpec toggleSpec(String key) {
      return TOGGLES.stream().filter(spec -> spec.key().equals(key)).findFirst().orElse(null);
   }

   public static boolean isEnabled() {
      return enabled("enabled") && !com.ilyu2.kinetica.CombatState.panic;
   }

   public static void save(Properties properties) {
      for (com.ilyu2.kinetica.SwordPvpState.SliderSpec spec : SLIDERS) {
         properties.setProperty("swordPvp." + spec.key(), Float.toString(value(spec.key())));
      }

      for (com.ilyu2.kinetica.SwordPvpState.ToggleSpec spec : TOGGLES) {
         properties.setProperty("swordPvp." + spec.key(), Boolean.toString(enabled(spec.key())));
      }

      properties.setProperty("swordPvp.selectedSoundSlot", selectedSoundSlot);
      properties.setProperty("swordPvp.slashColor", Integer.toHexString(slashColor));
      properties.setProperty("swordPvp.colorMode", colorMode);
      properties.setProperty("swordPvp.customColor", customColor);
      properties.setProperty("swordPvp.particleSlashStyle", particleSlashStyle);

      for (String slot : SOUND_SLOTS) {
         properties.setProperty("swordPvp.sound." + slot, SOUND_VALUES.getOrDefault(slot, defaultSound(slot)));
         properties.setProperty("swordPvp.volume." + slot, Float.toString(SOUND_VOLUMES.getOrDefault(slot, 0.45F)));
         properties.setProperty("swordPvp.pitch." + slot, Float.toString(SOUND_PITCHES.getOrDefault(slot, 1.0F)));
      }
   }

   public static void load(Properties properties) {
      for (com.ilyu2.kinetica.SwordPvpState.SliderSpec spec : SLIDERS) {
         String raw = properties.getProperty("swordPvp." + spec.key());

         try {
            SLIDER_VALUES.put(spec.key(), raw == null ? spec.defaultValue() : class_3532.method_15363(Float.parseFloat(raw), spec.minimum(), spec.maximum()));
         } catch (NumberFormatException var6) {
            SLIDER_VALUES.put(spec.key(), spec.defaultValue());
         }
      }

      for (com.ilyu2.kinetica.SwordPvpState.ToggleSpec spec : TOGGLES) {
         TOGGLE_VALUES.put(spec.key(), Boolean.parseBoolean(properties.getProperty("swordPvp." + spec.key(), Boolean.toString(spec.defaultValue()))));
      }

      selectedSoundSlot = properties.getProperty("swordPvp.selectedSoundSlot", SOUND_SLOTS.get(0));
      if (!SOUND_SLOTS.contains(selectedSoundSlot)) {
         selectedSoundSlot = SOUND_SLOTS.get(0);
      }

      try {
         slashColor = Integer.parseUnsignedInt(properties.getProperty("swordPvp.slashColor", "e8f4ff"), 16);
      } catch (NumberFormatException var5) {
         slashColor = 15267071;
      }

      colorMode = properties.getProperty("swordPvp.colorMode", "Per enchantment");
      if (!List.of("Per enchantment", "Custom", "Team-based").contains(colorMode)) {
         colorMode = "Per enchantment";
      }

      customColor = readHexColor(properties.getProperty("swordPvp.customColor", "#E8F4FF"));
      particleSlashStyle = properties.getProperty("swordPvp.particleSlashStyle", "Replace ribbon");
      if (!List.of("Replace ribbon", "Ribbon + particles", "Particles only on core").contains(particleSlashStyle)) {
         particleSlashStyle = "Replace ribbon";
      }

      for (String slot : SOUND_SLOTS) {
         String sound = properties.getProperty("swordPvp.sound." + slot, defaultSound(slot));
         SOUND_VALUES.put(slot, SOUND_CHOICES.contains(sound) ? sound : defaultSound(slot));
         SOUND_VOLUMES.put(slot, readFloat(properties, "swordPvp.volume." + slot, 0.45F, 0.0F, 1.0F));
         SOUND_PITCHES.put(slot, readFloat(properties, "swordPvp.pitch." + slot, 1.0F, 0.5F, 2.0F));
      }
   }

   public static void reset() {
      for (com.ilyu2.kinetica.SwordPvpState.SliderSpec spec : SLIDERS) {
         SLIDER_VALUES.put(spec.key(), spec.defaultValue());
      }

      for (com.ilyu2.kinetica.SwordPvpState.ToggleSpec spec : TOGGLES) {
         TOGGLE_VALUES.put(spec.key(), spec.defaultValue());
      }

      for (String slot : SOUND_SLOTS) {
         SOUND_VALUES.put(slot, defaultSound(slot));
         SOUND_VOLUMES.put(slot, 0.45F);
         SOUND_PITCHES.put(slot, 1.0F);
      }

      selectedSoundSlot = SOUND_SLOTS.get(0);
      colorMode = "Per enchantment";
      customColor = "#E8F4FF";
      particleSlashStyle = "Replace ribbon";
      slashColor = 15267071;
   }

   private static float readFloat(Properties properties, String key, float fallback, float minimum, float maximum) {
      try {
         return class_3532.method_15363(Float.parseFloat(properties.getProperty(key, Float.toString(fallback))), minimum, maximum);
      } catch (NumberFormatException var6) {
         return fallback;
      }
   }

   private static String defaultSound(String slot) {
      return switch (slot) {
         case "Sword plain", "Sweeping Edge" -> "minecraft:entity.player.attack.sweep";
         case "Sword full charge", "Sharpness" -> "minecraft:entity.player.attack.strong";
         case "Sword flick" -> "minecraft:entity.player.attack.weak";
         case "Sword crit" -> "minecraft:entity.player.attack.crit";
         case "Fire Aspect" -> "minecraft:item.firecharge.use";
         case "Knockback", "Axe slam" -> "minecraft:entity.player.attack.knockback";
         case "Smite" -> "minecraft:block.beacon.activate";
         case "Bane" -> "minecraft:entity.spider.hurt";
         case "Looting kill", "Bow full charge", "Perfect timing" -> "minecraft:entity.experience_orb.pickup";
         case "Shield block" -> "minecraft:block.amethyst_block.chime";
         case "Shield parry" -> "minecraft:block.note_block.chime";
         case "Bow draw", "Quick Charge" -> "minecraft:item.crossbow.loading_middle";
         case "Bow release" -> "minecraft:entity.arrow.shoot";
         case "Flame" -> "minecraft:item.firecharge.use";
         case "Infinity" -> "minecraft:block.amethyst_block.chime";
         case "Crossbow loaded" -> "minecraft:item.crossbow.loading_end";
         case "Crossbow fire" -> "minecraft:item.crossbow.shoot";
         case "Sonic crack" -> "minecraft:entity.firework_rocket.blast";
         case "Sonic flyby" -> "minecraft:entity.warden.sonic_boom";
         case "Kill flourish" -> "minecraft:entity.player.levelup";
         default -> "None";
      };
   }

   public static String selectedSoundSlot() {
      return selectedSoundSlot;
   }

   public static void cycleSoundSlot() {
      selectedSoundSlot = SOUND_SLOTS.get((SOUND_SLOTS.indexOf(selectedSoundSlot) + 1) % SOUND_SLOTS.size());
   }

   public static String selectedSound() {
      return SOUND_VALUES.getOrDefault(selectedSoundSlot, defaultSound(selectedSoundSlot));
   }

   public static void cycleSelectedSound() {
      int index = SOUND_CHOICES.indexOf(selectedSound());
      SOUND_VALUES.put(selectedSoundSlot, SOUND_CHOICES.get((index + 1 + SOUND_CHOICES.size()) % SOUND_CHOICES.size()));
   }

   public static void setSelectedSoundVolume(float value) {
      SOUND_VOLUMES.put(selectedSoundSlot, class_3532.method_15363(value, 0.0F, 1.0F));
   }

   public static float selectedSoundVolume() {
      return SOUND_VOLUMES.getOrDefault(selectedSoundSlot, 0.45F);
   }

   public static void setSelectedSoundPitch(float value) {
      SOUND_PITCHES.put(selectedSoundSlot, class_3532.method_15363(value, 0.5F, 2.0F));
   }

   public static float selectedSoundPitch() {
      return SOUND_PITCHES.getOrDefault(selectedSoundSlot, 1.0F);
   }

   public static float soundVolume(String slot) {
      return SOUND_VOLUMES.getOrDefault(slot, 0.45F);
   }

   public static void playSound(String slot, float scale) {
      playSound(slot, scale, 1.0F);
   }

   public static void playSound(String slot, float scale, float pitchMultiplier) {
      if (isEnabled()
         && enabled("layerVanilla")
         && !(com.ilyu2.kinetica.CombatState.settingsAudio <= 0.0F)
         && class_310.method_1551().field_1724 != null
         && class_310.method_1551().field_1687 != null) {
         String id = SOUND_VALUES.getOrDefault(slot, defaultSound(slot));
         if (!id.equals("None")) {
            class_2960 parsed = class_2960.method_12829(id);
            if (parsed != null) {
               class_3414 event = class_7923.field_41172.method_10223(parsed).map(holder -> (class_3414)holder.comp_349()).orElse(null);
               if (event != null) {
                  class_746 player = class_310.method_1551().field_1724;
                  class_310.method_1551()
                     .field_1687
                     .method_8486(
                        player.method_23317(),
                        player.method_23318(),
                        player.method_23321(),
                        event,
                        class_3419.field_15248,
                        class_3532.method_15363(soundVolume(slot) * scale * com.ilyu2.kinetica.CombatState.settingsAudio, 0.0F, 1.0F),
                        class_3532.method_15363(SOUND_PITCHES.getOrDefault(slot, 1.0F) * pitchMultiplier, 0.5F, 2.0F),
                        false
                     );
               }
            }
         }
      }
   }

   public static com.ilyu2.kinetica.SwordPvpState.Profile profileForStack(class_1799 stack) {
      if (stack.method_7960()) {
         return com.ilyu2.kinetica.SwordPvpState.Profile.PLAIN;
      } else if (com.ilyu2.kinetica.CombatState.hasEnchantment(stack, class_1893.field_9124)) {
         return com.ilyu2.kinetica.SwordPvpState.Profile.FIRE_ASPECT;
      } else if (com.ilyu2.kinetica.CombatState.hasEnchantment(stack, class_1893.field_9121)) {
         return com.ilyu2.kinetica.SwordPvpState.Profile.KNOCKBACK;
      } else if (com.ilyu2.kinetica.CombatState.hasEnchantment(stack, class_1893.field_9115)) {
         return com.ilyu2.kinetica.SwordPvpState.Profile.SWEEPING;
      } else if (com.ilyu2.kinetica.CombatState.hasEnchantment(stack, class_1893.field_9118)) {
         return com.ilyu2.kinetica.SwordPvpState.Profile.SHARPNESS;
      } else if (com.ilyu2.kinetica.CombatState.hasEnchantment(stack, class_1893.field_9123)) {
         return com.ilyu2.kinetica.SwordPvpState.Profile.SMITE;
      } else {
         return com.ilyu2.kinetica.CombatState.hasEnchantment(stack, class_1893.field_9112)
            ? com.ilyu2.kinetica.SwordPvpState.Profile.BANE
            : com.ilyu2.kinetica.SwordPvpState.Profile.PLAIN;
      }
   }

   public static void hit(
      class_1799 stack, class_1309 target, float damage, float direction, float charge, boolean axe, boolean critical, boolean sprinting, boolean killed
   ) {
      if (isEnabled() && (!axe || enabled("axeEnabled")) && (axe || enabled("swordEnabled"))) {
         long now = System.currentTimeMillis();
         comboCount = now - lastHitAt <= (long)(value("comboWindow") * 1000.0F) ? comboCount + 1 : 1;
         lastHitAt = now;
         com.ilyu2.kinetica.SwordPvpState.Profile profile = profileForStack(stack);

         String profileKey = switch (profile) {
            case SHARPNESS -> "profileSharpness";
            case FIRE_ASPECT -> "profileFire";
            case KNOCKBACK -> "profileKnockback";
            case SWEEPING -> "profileSweep";
            case SMITE -> "profileSmite";
            case BANE -> "profileBane";
            default -> "profilePlain";
         };
         float weaponIntensity = enabled("syncProfiles") ? 1.0F : value(axe ? "axeIntensity" : "swordIntensity");
         float profileIntensity = enabled("syncProfiles") ? 1.0F : value(profileKey);
         float factor = value("strength") * weaponIntensity * profileIntensity;
         if (axe && !enabled("syncProfiles")) {
            factor *= value("axeMultiplier");
         }

         if (enabled("lowHealth")
            && class_310.method_1551().field_1724 != null
            && (
               class_310.method_1551().field_1724.method_6032() / Math.max(1.0F, class_310.method_1551().field_1724.method_6063()) < 0.35F
                  || target.method_6032() / Math.max(1.0F, target.method_6063()) < 0.35F
            )) {
            factor *= 1.2F;
         }

         float motion = enabled("reduceMotion") ? 0.4F : 1.0F;
         float impact = class_3532.method_15363(factor * (0.25F + damage / 18.0F) * motion, 0.0F, 2.0F);
         float fullCharge = charge >= value("chargeThreshold") ? 1.0F : Math.max(0.35F, charge);
         slashProgress = 1.0F;
         slashDecayRate = (enabled("reduceMotion") ? 1.5F : 1.0F) / Math.max(0.08F, value(axe ? "axeDuration" : "swordDuration"));
         slashScale = class_3532.method_15363(
            (0.55F + charge * 0.65F)
               * weaponIntensity
               * profileIntensity
               * value("strength")
               * (axe && !enabled("syncProfiles") ? 1.15F * value("axeMultiplier") : 1.0F)
               * value("swordLength")
               * (profile == com.ilyu2.kinetica.SwordPvpState.Profile.SWEEPING && enabled("sweepArc") ? 1.35F : 1.0F)
               * (sprinting && enabled("sprintThrust") ? 0.7F : 1.0F),
            0.2F,
            2.0F
         );
         slashAngle = critical && enabled("critEnabled") ? 90.0F : (sprinting && enabled("sprintThrust") ? 0.0F : (nextSlashLeft ? -22.0F : 22.0F));
         slashColor = profileColor(profile, target);
         cameraPitch = Math.min(0.08F, cameraPitch + impact * (axe ? 0.035F : 0.018F) * fullCharge);
         cameraYaw = class_3532.method_15363(cameraYaw + direction * impact * 0.035F, -0.07F, 0.07F);
         fovPulse = Math.min(1.0F, fovPulse + impact * (fullCharge > 0.9F ? 0.26F : 0.1F));
         if (enabled("hitStopEnabled") && fullCharge > 0.9F) {
            cameraPitch = Math.min(0.08F, cameraPitch + value("hitStop") * 0.015F * motion);
            fovPulse = Math.min(1.0F, fovPulse + value("hitStop") * 0.12F);
         }

         float soundScale = 0.7F * class_3532.method_15363(factor, 0.25F, 1.4F);
         if (enabled("perfectCue") && fullCharge > 0.9F) {
            playSound("Perfect timing", 0.24F * soundScale);
         } else if (profile == com.ilyu2.kinetica.SwordPvpState.Profile.FIRE_ASPECT) {
            playSound("Fire Aspect", soundScale);
         } else if (profile == com.ilyu2.kinetica.SwordPvpState.Profile.KNOCKBACK) {
            playSound("Knockback", soundScale);
         } else if (profile == com.ilyu2.kinetica.SwordPvpState.Profile.SWEEPING) {
            playSound("Sweeping Edge", soundScale);
         } else if (profile == com.ilyu2.kinetica.SwordPvpState.Profile.SMITE) {
            playSound("Smite", soundScale);
         } else if (profile == com.ilyu2.kinetica.SwordPvpState.Profile.BANE) {
            playSound("Bane", soundScale);
         } else if (profile == com.ilyu2.kinetica.SwordPvpState.Profile.SHARPNESS) {
            playSound("Sharpness", soundScale);
         } else {
            playSound(fullCharge > 0.9F ? "Sword full charge" : "Sword flick", soundScale);
         }

         if (critical) {
            playSound("Sword crit", 0.6F * soundScale);
         }

         if (axe) {
            playSound("Axe slam", 0.65F * soundScale);
         }

         if (killed && enabled("killFlourish")) {
            slashColor = 16770723;
            slashScale = Math.min(2.0F, slashScale * 1.2F);
            fovPulse = Math.min(1.0F, fovPulse + 0.12F);
            playSound("Kill flourish", 0.4F);
         }

         if (killed && com.ilyu2.kinetica.CombatState.hasEnchantment(stack, class_1893.field_9110)) {
            playSound("Looting kill", 0.35F);
         }

         if (enabled("comboEnabled") && comboCount > 1) {
            slashProgress = Math.min(1.0F, slashProgress + 0.1F);
         }

         if (enabled("slashAlternate")) {
            nextSlashLeft = !nextSlashLeft;
         }
      }
   }

   public static void tick(float delta) {
      slashProgress = Math.max(0.0F, slashProgress - delta * slashDecayRate);
      cameraPitch = cameraPitch * (float)Math.exp(-9.0F * delta);
      cameraYaw = cameraYaw * (float)Math.exp(-9.0F * delta);
      fovPulse = fovPulse * (float)Math.exp(-7.0F * delta);
      bowDrawProgress = Math.max(0.0F, bowDrawProgress - delta * 2.0F);
      shieldFlash = shieldFlash * (float)Math.exp(-8.0F * delta);
      if (lastHitAt > 0L && System.currentTimeMillis() - lastHitAt > (long)(value("comboWindow") * 1000.0F)) {
         comboCount = 0;
      }

      class_746 player = class_310.method_1551().field_1724;
      boolean blocking = player != null && player.method_6039();
      if (blocking && !wasBlocking) {
         parryRaisedAt = System.currentTimeMillis();
      }

      wasBlocking = blocking;
   }

   public static void resetTransient() {
      slashProgress = 0.0F;
      slashDecayRate = 6.0F;
      cameraPitch = 0.0F;
      cameraYaw = 0.0F;
      fovPulse = 0.0F;
      bowDrawProgress = 0.0F;
      shieldFlash = 0.0F;
      wasBlocking = false;
      parryRaisedAt = 0L;
      lastShieldFeedbackAt = 0L;
      lastHitAt = 0L;
      comboCount = 0;
      nextSlashLeft = true;
   }

   public static void incomingDamage(float amount, float direction) {
      class_746 player = class_310.method_1551().field_1724;
      if (isEnabled() && player != null) {
         float scale = enabled("reduceMotion") ? 0.4F : 1.0F;
         if (enabled("showTakenHits")) {
            slashProgress = 0.45F;
            slashDecayRate = 6.0F;
            slashColor = 15223627;
            cameraPitch = Math.min(0.08F, cameraPitch + amount * 0.001F * value("strength") * scale);
            cameraYaw = class_3532.method_15363(cameraYaw + direction * 0.012F * scale, -0.07F, 0.07F);
         }
      }
   }

   public static void shieldBlockSound() {
      class_746 player = class_310.method_1551().field_1724;
      if (isEnabled() && enabled("shieldEnabled") && enabled("shieldBlock") && player != null && player.method_6039()) {
         applyShieldFeedback(2.0F, 0.0F);
      }
   }

   private static void applyShieldFeedback(float amount, float direction) {
      class_746 player = class_310.method_1551().field_1724;
      if (player != null && player.method_6039()) {
         long now = System.currentTimeMillis();
         if (now - lastShieldFeedbackAt >= 120L) {
            lastShieldFeedbackAt = now;
            float scale = enabled("reduceMotion") ? 0.4F : 1.0F;
            shieldFlash = Math.min(1.0F, shieldFlash + 0.45F * value("shieldIntensity"));
            cameraPitch = Math.min(0.08F, cameraPitch + amount * 0.002F * value("shieldIntensity") * scale);
            cameraYaw = class_3532.method_15363(cameraYaw + direction * 0.018F * scale, -0.07F, 0.07F);
            boolean parry = enabled("shieldParry") && now - parryRaisedAt <= (long)(value("parryWindow") * 50.0F);
            fovPulse = Math.min(1.0F, fovPulse + (parry ? 0.35F : 0.12F) * value("shieldIntensity"));
            playSound(parry ? "Shield parry" : "Shield block", parry ? 0.8F : 0.65F);
         }
      }
   }

   public static float cameraPitch() {
      return isEnabled() ? cameraPitch : 0.0F;
   }

   public static float cameraYaw() {
      return isEnabled() ? cameraYaw : 0.0F;
   }

   public static float fovOffset() {
      float drawOffset = enabled("bowEnabled") && enabled("bowDraw") ? -bowDrawProgress * value("bowIntensity") * 2.0F : 0.0F;
      return isEnabled() ? -fovPulse * value("strength") * (enabled("reduceMotion") ? 1.2F : 3.2F) + drawOffset : 0.0F;
   }

   public static int comboCount() {
      return comboCount;
   }

   public static float slashProgress() {
      return slashProgress;
   }

   public static void updateBowDraw(float progress) {
      bowDrawProgress = enabled("reduceMotion") ? progress * 0.5F : progress;
   }

   public static float bowDrawProgress() {
      return isEnabled() && enabled("bowEnabled") && enabled("bowDraw") ? bowDrawProgress : 0.0F;
   }

   public static float shieldFlash() {
      return isEnabled() && enabled("shieldEnabled") ? shieldFlash : 0.0F;
   }

   public static void crossbowFired(boolean multishot) {
      if (isEnabled() && enabled("crossbowEnabled")) {
         float scale = value("strength") * value("crossbowIntensity") * (enabled("reduceMotion") ? 0.45F : 1.0F);
         cameraPitch = Math.min(0.08F, cameraPitch + (multishot ? 0.028F : 0.016F) * scale);
         cameraYaw = class_3532.method_15363(cameraYaw + (multishot ? 0.02F : 0.0F), -0.07F, 0.07F);
         fovPulse = Math.min(1.0F, fovPulse + (multishot ? 0.34F : 0.18F) * scale);
      }
   }

   public static void bowReleased(class_1799 stack) {
      if (isEnabled() && enabled("bowEnabled")) {
         if (enabled("bowRelease")) {
            float scale = value("strength") * value("bowIntensity") * (enabled("reduceMotion") ? 0.45F : 1.0F);
            cameraPitch = Math.min(0.08F, cameraPitch + 0.009F * scale);
            fovPulse = Math.min(1.0F, fovPulse + 0.08F * scale);
            playSound("Bow release", 0.55F * class_3532.method_15363(scale, 0.0F, 1.5F));
            if (com.ilyu2.kinetica.CombatState.hasEnchantment(stack, class_1893.field_9126)) {
               playSound("Flame", 0.28F);
            }

            if (com.ilyu2.kinetica.CombatState.hasEnchantment(stack, class_1893.field_9125)) {
               playSound("Infinity", 0.24F);
            }
         }
      }
   }

   public static void sonicImpact() {
      if (isEnabled() && enabled("sonicEnabled") && enabled("sonicImpact")) {
         slashProgress = Math.max(slashProgress, 0.45F);
         slashDecayRate = 6.0F;
         slashColor = 11135487;
         fovPulse = Math.min(1.0F, fovPulse + 0.2F * value("sonicIntensity"));
      }
   }

   public static boolean canPlaySonicFlyby() {
      return isEnabled() && enabled("crossbowEnabled") && enabled("sonicEnabled") && enabled("sonicFlyby");
   }

   public static int slashColor() {
      return slashColor;
   }

   public static String colorMode() {
      return colorMode;
   }

   public static void cycleColorMode() {
      String var0 = colorMode;

      colorMode = switch (var0) {
         case "Per enchantment" -> "Custom";
         case "Custom" -> "Team-based";
         default -> "Per enchantment";
      };
   }

   public static String customColor() {
      return customColor;
   }

   public static String particleSlashStyle() {
      return particleSlashStyle;
   }

   public static void cycleParticleSlashStyle() {
      String var0 = particleSlashStyle;

      particleSlashStyle = switch (var0) {
         case "Replace ribbon" -> "Ribbon + particles";
         case "Ribbon + particles" -> "Particles only on core";
         default -> "Replace ribbon";
      };
   }

   public static void applySlashPreset(boolean highVisibility) {
      setValue("slashBrightness", highVisibility ? 1.5F : 0.65F);
      setValue("coreThickness", highVisibility ? 48.0F : 22.0F);
      setValue("glowWidth", highVisibility ? 110.0F : 55.0F);
      setValue("arcSize", highVisibility ? 1.7F : 1.1F);
      setValue("worldSlashDuration", highVisibility ? 0.5F : 0.4F);
      setValue("slashOpacity", highVisibility ? 0.95F : 0.55F);
      setValue("distanceBoost", highVisibility ? 0.25F : 0.1F);
      setValue("minimumAlpha", highVisibility ? 0.35F : 0.12F);
   }

   public static void setCustomColor(String value) {
      if (value != null && value.matches("#?[0-9a-fA-F]{6}")) {
         customColor = value.startsWith("#") ? value : "#" + value;
      }
   }

   public static float slashScale() {
      return slashScale;
   }

   public static float slashAngle() {
      return slashAngle;
   }

   public static boolean slashFromLeft() {
      return nextSlashLeft;
   }

   private static int profileColor(com.ilyu2.kinetica.SwordPvpState.Profile profile, class_1309 target) {
      if (colorMode.equals("Custom")) {
         try {
            return Integer.parseInt(customColor.replace("#", ""), 16);
         } catch (NumberFormatException var3) {
            return 15267071;
         }
      } else {
         if (colorMode.equals("Team-based") && target != null) {
            int teamColor = target.method_22861();
            if (teamColor != 16777215) {
               return teamColor;
            }
         }

         if (!enabled("colorByProfile")) {
            return 15267071;
         } else {
            return switch (profile) {
               case SHARPNESS -> 16120575;
               case FIRE_ASPECT -> 16751170;
               case KNOCKBACK -> 11135487;
               case SWEEPING -> 14086655;
               case SMITE -> 16769658;
               case BANE -> 9165685;
               default -> 14477038;
            };
         }
      }
   }

   private static String readHexColor(String value) {
      return value != null && value.matches("#?[0-9a-fA-F]{6}") ? (value.startsWith("#") ? value : "#" + value) : "#E8F4FF";
   }

   static {
      reset();
   }

   @Environment(EnvType.CLIENT)
   public static enum Profile {
      PLAIN,
      SHARPNESS,
      FIRE_ASPECT,
      KNOCKBACK,
      SWEEPING,
      SMITE,
      BANE;
   }

   @Environment(EnvType.CLIENT)
   public record SliderSpec(String page, String key, String label, String description, float defaultValue, float minimum, float maximum) {
   }

   @Environment(EnvType.CLIENT)
   public record ToggleSpec(String page, String key, String label, String description, boolean defaultValue) {
   }
}
