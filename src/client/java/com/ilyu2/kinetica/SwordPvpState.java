package com.ilyu2.kinetica;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.phys.Vec3;

public final class SwordPvpState {
    public static final List<String> PAGES = List.of("General", "Sword", "Axe", "Shield", "Bow", "Crossbow", "Slashes", "Visuals", "Audio");
    public static final List<String> SOUND_SLOTS = List.of(
        "Sword plain", "Sword full charge", "Sword flick", "Sword crit", "Sharpness", "Fire Aspect",
        "Knockback", "Sweeping Edge", "Smite", "Bane", "Looting kill", "Axe slam",
        "Shield block", "Shield parry", "Bow draw", "Bow full charge", "Bow release", "Flame", "Infinity", "Crossbow loaded",
        "Crossbow fire", "Quick Charge", "Sonic crack", "Sonic flyby", "Kill flourish", "Perfect timing"
    );
    public static final List<String> SOUND_CHOICES = List.of(
        "None", "minecraft:entity.player.attack.sweep", "minecraft:entity.player.attack.strong", "minecraft:entity.player.attack.weak",
        "minecraft:entity.player.attack.crit", "minecraft:entity.player.attack.knockback", "minecraft:block.amethyst_block.chime",
        "minecraft:item.firecharge.use", "minecraft:block.beacon.activate", "minecraft:entity.spider.hurt",
        "minecraft:entity.experience_orb.pickup", "minecraft:block.anvil.land", "minecraft:item.shield.break",
        "minecraft:block.glass.break", "minecraft:item.shield.block", "minecraft:item.break",
        "minecraft:item.crossbow.loading_middle", "minecraft:item.crossbow.loading_start",
        "minecraft:item.crossbow.loading_end", "minecraft:entity.arrow.shoot", "minecraft:entity.arrow.hit_player",
        "minecraft:entity.player.levelup", "minecraft:item.elytra.flying",
        "minecraft:item.crossbow.shoot", "minecraft:entity.firework_rocket.blast",
        "minecraft:entity.warden.sonic_boom", "minecraft:entity.generic.explode",
        "minecraft:block.note_block.chime", "minecraft:block.amethyst_block.resonate"
    );

    public static final List<SliderSpec> SLIDERS = List.of(
        new SliderSpec("General", "strength", "Mode strength", "Sets the overall response. Low values stay subtle; high values make all Sword PvP effects stronger.", 1.0f, 0.0f, 2.0f),
        new SliderSpec("General", "chargeThreshold", "Full-charge threshold", "Sets the attack cooldown needed for a full slash. Low values count more attacks as charged; high values require a near-full cooldown.", 0.9f, 0.5f, 1.0f),
        new SliderSpec("General", "comboWindow", "Combo window", "Sets how long hits can be apart and still count as a combo. Low values reset quickly; high values allow longer gaps.", 2.0f, 0.5f, 5.0f),
        new SliderSpec("Sword", "swordIntensity", "Sword intensity", "Sets sword camera, slash, and sound strength. Low values are light; high values feel sharper.", 1.0f, 0.0f, 2.0f),
        new SliderSpec("Sword", "swordDuration", "Slash duration", "Sets how long the slash stays visible. Low values are quick; high values linger longer.", 0.5f, 0.4f, 1.5f),
        new SliderSpec("Sword", "swordLength", "Slash length", "Sets the width of the slash. Low values make a short flick; high values make a broad arc.", 0.65f, 0.2f, 1.0f),
        new SliderSpec("Sword", "swordThickness", "Slash thickness", "Sets the stroke thickness. Low values are fine lines; high values are bold.", 0.5f, 0.15f, 1.0f),
        new SliderSpec("Sword", "profilePlain", "Plain profile strength", "Sets unenchanted sword feedback. Low values are restrained; high values are stronger.", 0.7f, 0.0f, 2.0f),
        new SliderSpec("Sword", "profileSharpness", "Sharpness profile strength", "Sets Sharpness feedback. Low values are subtle; high values are crisp and forceful.", 1.0f, 0.0f, 2.0f),
        new SliderSpec("Sword", "profileFire", "Fire Aspect profile strength", "Sets Fire Aspect feedback. Low values are warm accents; high values are brighter.", 1.0f, 0.0f, 2.0f),
        new SliderSpec("Sword", "profileKnockback", "Knockback profile strength", "Sets Knockback feedback. Low values are small; high values give a stronger shove.", 1.0f, 0.0f, 2.0f),
        new SliderSpec("Sword", "profileSweep", "Sweeping Edge profile strength", "Sets Sweeping Edge feedback. Low values are narrow; high values make broader arcs.", 1.1f, 0.0f, 2.0f),
        new SliderSpec("Sword", "profileSmite", "Smite profile strength", "Sets Smite feedback. Low values are soft; high values make the gold flash more visible.", 1.0f, 0.0f, 2.0f),
        new SliderSpec("Sword", "profileBane", "Bane profile strength", "Sets Bane of Arthropods feedback. Low values are subtle; high values make the venom tint stronger.", 1.0f, 0.0f, 2.0f),
        new SliderSpec("Axe", "axeIntensity", "Axe intensity", "Sets axe impact strength. Low values are controlled; high values are heavier.", 1.0f, 0.0f, 2.0f),
        new SliderSpec("Axe", "axeMultiplier", "Axe weight", "Scales axe feedback over sword feedback. Low values are lighter; high values are heavier.", 1.35f, 0.5f, 2.5f),
        new SliderSpec("Axe", "axeDuration", "Axe slam duration", "Sets how long the overhead slash remains. Low values are brief; high values linger.", 0.55f, 0.4f, 1.5f),
        new SliderSpec("Shield", "shieldIntensity", "Shield intensity", "Sets block and parry response strength. Low values are soft; high values are more forceful.", 1.0f, 0.0f, 2.0f),
        new SliderSpec("Shield", "parryWindow", "Parry window", "Sets the client-side time window after raising a shield. Low values are strict; high values are forgiving.", 5.0f, 1.0f, 10.0f),
        new SliderSpec("Bow", "bowIntensity", "Bow intensity", "Sets bow draw and release feedback. Low values are subtle; high values are more pronounced.", 1.0f, 0.0f, 2.0f),
        new SliderSpec("Bow", "bowTrailLength", "Arrow trail length", "Sets how long arrow streaks appear. Low values fade quickly; high values leave longer streaks.", 0.35f, 0.1f, 1.0f),
        new SliderSpec("Crossbow", "crossbowIntensity", "Crossbow intensity", "Sets crossbow recoil and cue strength. Low values are light; high values are stronger.", 1.0f, 0.0f, 2.0f),
        new SliderSpec("Crossbow", "sonicIntensity", "Sonic boom strength", "Sets the piercing shot response. Low values are subtle; high values are stronger.", 1.0f, 0.0f, 2.0f),
        new SliderSpec("Crossbow", "sonicRange", "Sonic boom range", "Sets how far a sonic shot can trigger its flyby cue. Low values are close; high values reach farther.", 24.0f, 6.0f, 48.0f),
        new SliderSpec("Crossbow", "sonicDelay", "Sonic cue distance", "Sets the distance a sonic shot travels before its second cue. Low values play sooner; high values wait longer.", 6.0f, 2.0f, 16.0f),
        new SliderSpec("Slashes", "slashBrightness", "Brightness / glow strength", "Sets how bright the world slash appears. Values above 100% make the glow wider and stronger.", 1.5f, 0.0f, 2.5f),
        new SliderSpec("Slashes", "coreThickness", "Core thickness", "Sets the width of the bright center line. Higher values make the slash easier to see.", 48.0f, 8.0f, 100.0f),
        new SliderSpec("Slashes", "glowWidth", "Glow width", "Sets the width of the colored edge around the slash.", 110.0f, 20.0f, 220.0f),
        new SliderSpec("Slashes", "arcSize", "Arc size", "Sets the size of the slash around the target in blocks.", 1.7f, 0.8f, 3.0f),
        new SliderSpec("Slashes", "worldSlashDuration", "World slash duration", "Sets how long the world slash sweeps and fades. The minimum keeps it visible for about eight ticks.", 0.5f, 0.4f, 1.5f),
        new SliderSpec("Slashes", "distanceBoost", "Distance boost", "Makes distant target slashes slightly larger so they stay visible.", 0.25f, 0.0f, 1.0f),
        new SliderSpec("Slashes", "minimumAlpha", "Minimum visible alpha", "Sets the lowest alpha used while the slash is fading.", 0.35f, 0.0f, 0.8f),
        new SliderSpec("Visuals", "slashOpacity", "Slash opacity", "Sets slash visibility. Low values are faint; high values are brighter.", 0.95f, 0.1f, 1.0f),
        new SliderSpec("Visuals", "hitStop", "Hit-stop feel", "Sets a brief camera and FOV emphasis on full-charge hits. Low values are subtle; high values are stronger. Gameplay never pauses.", 0.35f, 0.0f, 1.0f)
    );

    public static final List<ToggleSpec> TOGGLES = List.of(
        new ToggleSpec("General", "enabled", "Master toggle", "Turns all Sword PvP effects on or off.", true),
        new ToggleSpec("General", "syncProfiles", "Sync profiles", "Uses Mode strength for weapon and enchantment profile sliders. Axe weight remains separate.", false),
        new ToggleSpec("General", "reduceMotion", "Reduce flashing and motion", "Softens camera movement and flashes. On is calmer; off uses the configured intensity.", false),
        new ToggleSpec("General", "killFlourish", "Kill flourish", "Adds a short visual cue on a confirmed kill. On enables it; off disables it.", false),
        new ToggleSpec("General", "lowHealth", "Low-health duel boost", "Raises visual intensity when you are low on health. On enables it; off disables it.", false),
        new ToggleSpec("General", "perfectCue", "Perfect timing cue", "Plays a quiet cue on a full-cooldown hit. On enables it; off disables it.", false),
        new ToggleSpec("Sword", "swordEnabled", "Sword effects", "Enables sword-specific slash and camera effects.", true),
        new ToggleSpec("Sword", "slashEnabled", "Slash streak", "Draws an optional screen-space streak after a confirmed sword hit.", false),
        new ToggleSpec("Sword", "slashAlternate", "Alternate slash direction", "Alternates the slash direction on consecutive hits.", true),
        new ToggleSpec("Sword", "critEnabled", "Critical slash", "Uses a vertical slash for a confirmed critical hit.", true),
        new ToggleSpec("Sword", "sprintThrust", "Sprint thrust", "Uses a thin thrust streak on sprinting hits.", true),
        new ToggleSpec("Sword", "sweepArc", "Sweep crescent", "Widens the slash for a sweeping attack.", true),
        new ToggleSpec("Sword", "showTakenHits", "Show hits you take", "Adds a red directional response when you take damage.", false),
        new ToggleSpec("Sword", "cutLine", "Impact cut line", "Shows a short line at the screen center after a confirmed hit.", true),
        new ToggleSpec("Sword", "hitStopEnabled", "Hit-stop feel", "Adds a short visual emphasis without freezing game ticks.", true),
        new ToggleSpec("Sword", "comboEnabled", "Combo counter", "Shows the current short combo count after confirmed hits.", false),
        new ToggleSpec("Axe", "axeEnabled", "Axe effects", "Enables the heavier axe slash and camera response.", true),
        new ToggleSpec("Shield", "shieldEnabled", "Shield effects", "Enables shield block and parry feedback.", true),
        new ToggleSpec("Shield", "shieldBlock", "Block feedback", "Shows feedback when you block an incoming hit with a shield.", true),
        new ToggleSpec("Shield", "shieldParry", "Parry feedback", "Adds a sharper response when a shield block happens soon after raising it.", true),
        new ToggleSpec("Bow", "bowEnabled", "Bow effects", "Enables bow draw, release, and arrow feedback.", true),
        new ToggleSpec("Bow", "bowDraw", "Draw response", "Adds a gentle FOV and audio cue while drawing a bow.", true),
        new ToggleSpec("Bow", "bowRelease", "Release response", "Adds a small recoil cue when releasing a bow.", true),
        new ToggleSpec("Bow", "bowTrail", "Arrow streak", "Draws a non-particle streak behind visible arrows.", true),
        new ToggleSpec("Crossbow", "crossbowEnabled", "Crossbow effects", "Enables crossbow load, fire, and projectile feedback.", true),
        new ToggleSpec("Crossbow", "crossbowLoad", "Loaded cue", "Plays a sound when a crossbow becomes loaded.", true),
        new ToggleSpec("Crossbow", "quickCharge", "Quick Charge cue", "Adds short loading clicks while drawing a Quick Charge crossbow.", true),
        new ToggleSpec("Crossbow", "multiShot", "Multishot recoil", "Adds a stronger recoil cue when firing a Multishot crossbow.", true),
        new ToggleSpec("Crossbow", "sonicEnabled", "Piercing sonic boom", "Adds a sonic crack and flyby response for Piercing crossbow shots.", true),
        new ToggleSpec("Crossbow", "sonicFlyby", "Sonic travel cue", "Plays a delayed cue after a sonic shot travels a short distance.", true),
        new ToggleSpec("Crossbow", "sonicImpact", "Sonic ground impact", "Adds a brief screen ripple when a sonic arrow lands on a block.", true),
        new ToggleSpec("Crossbow", "sonicPower", "Sonic boom on Power", "Also uses sonic feedback for a fully drawn Power bow shot.", false),
        new ToggleSpec("Slashes", "slashOutline", "Slash outline", "Adds a dark edge to help the slash stand out against bright backgrounds.", true),
        new ToggleSpec("Slashes", "followTarget", "Follow target", "Keeps the slash attached to the target while it fades.", true),
        new ToggleSpec("Slashes", "worldSlashEnabled", "World slash", "Draws the confirmed-hit slash in the world around the target.", true),
        new ToggleSpec("Visuals", "glow", "Slash glow", "Adds a soft edge glow around slash streaks.", false),
        new ToggleSpec("Visuals", "colorByProfile", "Enchantment colors", "Colors slash streaks by the detected enchantment profile.", true),
        new ToggleSpec("Audio", "layerVanilla", "Layer sounds over vanilla", "Plays the configured sound cue alongside vanilla sounds. Turn off to mute extra attack cues.", true)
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
    private static float slashScale = 1.0f;
    private static float slashAngle = -22.0f;
    private static float cameraPitch;
    private static float cameraYaw;
    private static float fovPulse;
    private static boolean nextSlashLeft = true;
    private static int slashColor = 0xE8F4FF;
    private static String colorMode = "Per enchantment";
    private static String customColor = "#E8F4FF";
    private static String particleSlashStyle = "Replace ribbon";
    private static float bowDrawProgress;
    private static float slashDecayRate = 6.0f;
    private static float shieldFlash;
    private static long lastShieldFeedbackAt;
    private static long parryRaisedAt;
    private static boolean wasBlocking;

    private SwordPvpState() {
    }

    public static float value(String key) {
        return SLIDER_VALUES.getOrDefault(key, 0.0f);
    }

    public static void setValue(String key, float value) {
        SliderSpec spec = sliderSpec(key);
        if (spec != null) {
            SLIDER_VALUES.put(key, Mth.clamp(value, spec.minimum(), spec.maximum()));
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

    public static SliderSpec sliderSpec(String key) {
        return SLIDERS.stream().filter(spec -> spec.key().equals(key)).findFirst().orElse(null);
    }

    public static ToggleSpec toggleSpec(String key) {
        return TOGGLES.stream().filter(spec -> spec.key().equals(key)).findFirst().orElse(null);
    }

    public static boolean isEnabled() {
        return enabled("enabled") && !CombatState.panic;
    }

    public static void save(Properties properties) {
        for (SliderSpec spec : SLIDERS) {
            properties.setProperty("swordPvp." + spec.key(), Float.toString(value(spec.key())));
        }
        for (ToggleSpec spec : TOGGLES) {
            properties.setProperty("swordPvp." + spec.key(), Boolean.toString(enabled(spec.key())));
        }
        properties.setProperty("swordPvp.selectedSoundSlot", selectedSoundSlot);
        properties.setProperty("swordPvp.slashColor", Integer.toHexString(slashColor));
        properties.setProperty("swordPvp.colorMode", colorMode);
        properties.setProperty("swordPvp.customColor", customColor);
        properties.setProperty("swordPvp.particleSlashStyle", particleSlashStyle);
        for (String slot : SOUND_SLOTS) {
            properties.setProperty("swordPvp.sound." + slot, SOUND_VALUES.getOrDefault(slot, defaultSound(slot)));
            properties.setProperty("swordPvp.volume." + slot, Float.toString(SOUND_VOLUMES.getOrDefault(slot, 0.45f)));
            properties.setProperty("swordPvp.pitch." + slot, Float.toString(SOUND_PITCHES.getOrDefault(slot, 1.0f)));
        }
    }

    public static void load(Properties properties) {
        for (SliderSpec spec : SLIDERS) {
            String raw = properties.getProperty("swordPvp." + spec.key());
            try {
                SLIDER_VALUES.put(spec.key(), raw == null ? spec.defaultValue() : Mth.clamp(Float.parseFloat(raw), spec.minimum(), spec.maximum()));
            } catch (NumberFormatException exception) {
                SLIDER_VALUES.put(spec.key(), spec.defaultValue());
            }
        }
        for (ToggleSpec spec : TOGGLES) {
            TOGGLE_VALUES.put(spec.key(), Boolean.parseBoolean(properties.getProperty("swordPvp." + spec.key(), Boolean.toString(spec.defaultValue()))));
        }
        selectedSoundSlot = properties.getProperty("swordPvp.selectedSoundSlot", SOUND_SLOTS.get(0));
        if (!SOUND_SLOTS.contains(selectedSoundSlot)) {
            selectedSoundSlot = SOUND_SLOTS.get(0);
        }
        try {
            slashColor = Integer.parseUnsignedInt(properties.getProperty("swordPvp.slashColor", "e8f4ff"), 16);
        } catch (NumberFormatException exception) {
            slashColor = 0xE8F4FF;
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
            SOUND_VOLUMES.put(slot, readFloat(properties, "swordPvp.volume." + slot, 0.45f, 0.0f, 1.0f));
            SOUND_PITCHES.put(slot, readFloat(properties, "swordPvp.pitch." + slot, 1.0f, 0.5f, 2.0f));
        }
    }

    public static void reset() {
        for (SliderSpec spec : SLIDERS) {
            SLIDER_VALUES.put(spec.key(), spec.defaultValue());
        }
        for (ToggleSpec spec : TOGGLES) {
            TOGGLE_VALUES.put(spec.key(), spec.defaultValue());
        }
        for (String slot : SOUND_SLOTS) {
            SOUND_VALUES.put(slot, defaultSound(slot));
            SOUND_VOLUMES.put(slot, 0.45f);
            SOUND_PITCHES.put(slot, 1.0f);
        }
        selectedSoundSlot = SOUND_SLOTS.get(0);
        colorMode = "Per enchantment";
        customColor = "#E8F4FF";
        particleSlashStyle = "Replace ribbon";
        slashColor = 0xE8F4FF;
    }

    private static float readFloat(Properties properties, String key, float fallback, float minimum, float maximum) {
        try {
            return Mth.clamp(Float.parseFloat(properties.getProperty(key, Float.toString(fallback))), minimum, maximum);
        } catch (NumberFormatException exception) {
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
        SOUND_VOLUMES.put(selectedSoundSlot, Mth.clamp(value, 0.0f, 1.0f));
    }

    public static float selectedSoundVolume() {
        return SOUND_VOLUMES.getOrDefault(selectedSoundSlot, 0.45f);
    }

    public static void setSelectedSoundPitch(float value) {
        SOUND_PITCHES.put(selectedSoundSlot, Mth.clamp(value, 0.5f, 2.0f));
    }

    public static float selectedSoundPitch() {
        return SOUND_PITCHES.getOrDefault(selectedSoundSlot, 1.0f);
    }

    public static float soundVolume(String slot) {
        return SOUND_VOLUMES.getOrDefault(slot, 0.45f);
    }

    public static void playSound(String slot, float scale) {
        playSound(slot, scale, 1.0f);
    }

    public static void playSound(String slot, float scale, float pitchMultiplier) {
        if (!isEnabled() || !enabled("layerVanilla") || CombatState.settingsAudio <= 0.0f || Minecraft.getInstance().player == null || Minecraft.getInstance().level == null) {
            return;
        }
        String id = SOUND_VALUES.getOrDefault(slot, defaultSound(slot));
        if (id.equals("None")) {
            return;
        }
        var parsed = net.minecraft.resources.Identifier.tryParse(id);
        if (parsed == null) {
            return;
        }
        var event = net.minecraft.core.registries.BuiltInRegistries.SOUND_EVENT.get(parsed)
            .map(holder -> holder.value()).orElse(null);
        if (event == null) {
            return;
        }
        var player = Minecraft.getInstance().player;
        Minecraft.getInstance().level.playLocalSound(player.getX(), player.getY(), player.getZ(), event,
            net.minecraft.sounds.SoundSource.PLAYERS,
            Mth.clamp(soundVolume(slot) * scale * CombatState.settingsAudio, 0.0f, 1.0f),
            Mth.clamp(SOUND_PITCHES.getOrDefault(slot, 1.0f) * pitchMultiplier, 0.5f, 2.0f), false);
    }

    public static Profile profileForStack(ItemStack stack) {
        if (stack.isEmpty()) {
            return Profile.PLAIN;
        }
        if (CombatState.hasEnchantment(stack, Enchantments.FIRE_ASPECT)) return Profile.FIRE_ASPECT;
        if (CombatState.hasEnchantment(stack, Enchantments.KNOCKBACK)) return Profile.KNOCKBACK;
        if (CombatState.hasEnchantment(stack, Enchantments.SWEEPING_EDGE)) return Profile.SWEEPING;
        if (CombatState.hasEnchantment(stack, Enchantments.SHARPNESS)) return Profile.SHARPNESS;
        if (CombatState.hasEnchantment(stack, Enchantments.SMITE)) return Profile.SMITE;
        if (CombatState.hasEnchantment(stack, Enchantments.BANE_OF_ARTHROPODS)) return Profile.BANE;
        return Profile.PLAIN;
    }

    public static void hit(ItemStack stack, net.minecraft.world.entity.LivingEntity target, float damage, float direction, float charge, boolean axe, boolean critical, boolean sprinting, boolean killed) {
        if (!isEnabled() || axe && !enabled("axeEnabled") || !axe && !enabled("swordEnabled")) {
            return;
        }
        long now = System.currentTimeMillis();
        comboCount = now - lastHitAt <= (long)(value("comboWindow") * 1000.0f) ? comboCount + 1 : 1;
        lastHitAt = now;
        Profile profile = profileForStack(stack);
        String profileKey = switch (profile) {
            case SHARPNESS -> "profileSharpness";
            case FIRE_ASPECT -> "profileFire";
            case KNOCKBACK -> "profileKnockback";
            case SWEEPING -> "profileSweep";
            case SMITE -> "profileSmite";
            case BANE -> "profileBane";
            default -> "profilePlain";
        };
        float weaponIntensity = enabled("syncProfiles") ? 1.0f : value(axe ? "axeIntensity" : "swordIntensity");
        float profileIntensity = enabled("syncProfiles") ? 1.0f : value(profileKey);
        float factor = value("strength") * weaponIntensity * profileIntensity;
        if (axe && !enabled("syncProfiles")) factor *= value("axeMultiplier");
        if (enabled("lowHealth") && Minecraft.getInstance().player != null
            && (Minecraft.getInstance().player.getHealth() / Math.max(1.0f, Minecraft.getInstance().player.getMaxHealth()) < 0.35f
                || target.getHealth() / Math.max(1.0f, target.getMaxHealth()) < 0.35f)) {
            factor *= 1.2f;
        }
        float motion = enabled("reduceMotion") ? 0.4f : 1.0f;
        float impact = Mth.clamp(factor * (0.25f + damage / 18.0f) * motion, 0.0f, 2.0f);
        float fullCharge = charge >= value("chargeThreshold") ? 1.0f : Math.max(0.35f, charge);
        slashProgress = 1.0f;
        slashDecayRate = (enabled("reduceMotion") ? 1.5f : 1.0f)
            / Math.max(0.08f, value(axe ? "axeDuration" : "swordDuration"));
        slashScale = Mth.clamp((0.55f + charge * 0.65f) * weaponIntensity * profileIntensity
            * value("strength") * (axe && !enabled("syncProfiles") ? 1.15f * value("axeMultiplier") : 1.0f) * value("swordLength")
            * (profile == Profile.SWEEPING && enabled("sweepArc") ? 1.35f : 1.0f)
            * (sprinting && enabled("sprintThrust") ? 0.7f : 1.0f), 0.2f, 2.0f);
        slashAngle = critical && enabled("critEnabled") ? 90.0f : sprinting && enabled("sprintThrust") ? 0.0f : (nextSlashLeft ? -22.0f : 22.0f);
        slashColor = profileColor(profile, target);
        cameraPitch = Math.min(0.08f, cameraPitch + impact * (axe ? 0.035f : 0.018f) * fullCharge);
        cameraYaw = Mth.clamp(cameraYaw + direction * impact * 0.035f, -0.07f, 0.07f);
        fovPulse = Math.min(1.0f, fovPulse + impact * (fullCharge > 0.9f ? 0.26f : 0.1f));
        if (enabled("hitStopEnabled") && fullCharge > 0.9f) {
            cameraPitch = Math.min(0.08f, cameraPitch + value("hitStop") * 0.015f * motion);
            fovPulse = Math.min(1.0f, fovPulse + value("hitStop") * 0.12f);
        }
        float soundScale = 0.7f * Mth.clamp(factor, 0.25f, 1.4f);
        if (enabled("perfectCue") && fullCharge > 0.9f) {
            playSound("Perfect timing", 0.24f * soundScale);
        } else if (profile == Profile.FIRE_ASPECT) {
            playSound("Fire Aspect", soundScale);
        } else if (profile == Profile.KNOCKBACK) {
            playSound("Knockback", soundScale);
        } else if (profile == Profile.SWEEPING) {
            playSound("Sweeping Edge", soundScale);
        } else if (profile == Profile.SMITE) {
            playSound("Smite", soundScale);
        } else if (profile == Profile.BANE) {
            playSound("Bane", soundScale);
        } else if (profile == Profile.SHARPNESS) {
            playSound("Sharpness", soundScale);
        } else {
            playSound(fullCharge > 0.9f ? "Sword full charge" : "Sword flick", soundScale);
        }
        if (critical) playSound("Sword crit", 0.6f * soundScale);
        if (axe) playSound("Axe slam", 0.65f * soundScale);
        if (killed && enabled("killFlourish")) {
            slashColor = 0xFFE6A3;
            slashScale = Math.min(2.0f, slashScale * 1.2f);
            fovPulse = Math.min(1.0f, fovPulse + 0.12f);
            playSound("Kill flourish", 0.4f);
        }
        if (killed && CombatState.hasEnchantment(stack, Enchantments.LOOTING)) playSound("Looting kill", 0.35f);
        if (enabled("comboEnabled") && comboCount > 1) {
            slashProgress = Math.min(1.0f, slashProgress + 0.1f);
        }
        if (enabled("slashAlternate")) nextSlashLeft = !nextSlashLeft;
    }

    public static void tick(float delta) {
        slashProgress = Math.max(0.0f, slashProgress - delta * slashDecayRate);
        cameraPitch *= (float)Math.exp(-9.0f * delta);
        cameraYaw *= (float)Math.exp(-9.0f * delta);
        fovPulse *= (float)Math.exp(-7.0f * delta);
        bowDrawProgress = Math.max(0.0f, bowDrawProgress - delta * 2.0f);
        shieldFlash *= (float)Math.exp(-8.0f * delta);
        if (lastHitAt > 0L && System.currentTimeMillis() - lastHitAt > (long)(value("comboWindow") * 1000.0f)) {
            comboCount = 0;
        }
        var player = Minecraft.getInstance().player;
        boolean blocking = player != null && player.isBlocking();
        if (blocking && !wasBlocking) {
            parryRaisedAt = System.currentTimeMillis();
        }
        wasBlocking = blocking;
    }

    public static void resetTransient() {
        slashProgress = 0.0f;
        slashDecayRate = 6.0f;
        cameraPitch = 0.0f;
        cameraYaw = 0.0f;
        fovPulse = 0.0f;
        bowDrawProgress = 0.0f;
        shieldFlash = 0.0f;
        wasBlocking = false;
        parryRaisedAt = 0L;
        lastShieldFeedbackAt = 0L;
        lastHitAt = 0L;
        comboCount = 0;
        nextSlashLeft = true;
    }

    public static void incomingDamage(float amount, float direction) {
        var player = Minecraft.getInstance().player;
        if (!isEnabled() || player == null) {
            return;
        }
        float scale = enabled("reduceMotion") ? 0.4f : 1.0f;
        if (enabled("showTakenHits")) {
            slashProgress = 0.45f;
            slashDecayRate = 6.0f;
            slashColor = 0xE84B4B;
            cameraPitch = Math.min(0.08f, cameraPitch + amount * 0.001f * value("strength") * scale);
            cameraYaw = Mth.clamp(cameraYaw + direction * 0.012f * scale, -0.07f, 0.07f);
        }
    }

    public static void shieldBlockSound() {
        var player = Minecraft.getInstance().player;
        if (isEnabled() && enabled("shieldEnabled") && enabled("shieldBlock") && player != null && player.isBlocking()) {
            applyShieldFeedback(2.0f, 0.0f);
        }
    }

    private static void applyShieldFeedback(float amount, float direction) {
        var player = Minecraft.getInstance().player;
        if (player == null || !player.isBlocking()) return;
        long now = System.currentTimeMillis();
        if (now - lastShieldFeedbackAt < 120L) return;
        lastShieldFeedbackAt = now;
        float scale = enabled("reduceMotion") ? 0.4f : 1.0f;
        shieldFlash = Math.min(1.0f, shieldFlash + 0.45f * value("shieldIntensity"));
        cameraPitch = Math.min(0.08f, cameraPitch + amount * 0.002f * value("shieldIntensity") * scale);
        cameraYaw = Mth.clamp(cameraYaw + direction * 0.018f * scale, -0.07f, 0.07f);
        boolean parry = enabled("shieldParry") && now - parryRaisedAt <= (long)(value("parryWindow") * 50.0f);
        fovPulse = Math.min(1.0f, fovPulse + (parry ? 0.35f : 0.12f) * value("shieldIntensity"));
        playSound(parry ? "Shield parry" : "Shield block", parry ? 0.8f : 0.65f);
    }

    public static float cameraPitch() {
        return isEnabled() ? cameraPitch : 0.0f;
    }

    public static float cameraYaw() {
        return isEnabled() ? cameraYaw : 0.0f;
    }

    public static float fovOffset() {
        float drawOffset = enabled("bowEnabled") && enabled("bowDraw") ? -bowDrawProgress * value("bowIntensity") * 2.0f : 0.0f;
        return isEnabled() ? -fovPulse * value("strength") * (enabled("reduceMotion") ? 1.2f : 3.2f) + drawOffset : 0.0f;
    }

    public static int comboCount() {
        return comboCount;
    }

    public static float slashProgress() {
        return slashProgress;
    }

    public static void updateBowDraw(float progress) {
        bowDrawProgress = enabled("reduceMotion") ? progress * 0.5f : progress;
    }

    public static float bowDrawProgress() {
        return isEnabled() && enabled("bowEnabled") && enabled("bowDraw") ? bowDrawProgress : 0.0f;
    }

    public static float shieldFlash() {
        return isEnabled() && enabled("shieldEnabled") ? shieldFlash : 0.0f;
    }

    public static void crossbowFired(boolean multishot) {
        if (!isEnabled() || !enabled("crossbowEnabled")) return;
        float scale = value("strength") * value("crossbowIntensity") * (enabled("reduceMotion") ? 0.45f : 1.0f);
        cameraPitch = Math.min(0.08f, cameraPitch + (multishot ? 0.028f : 0.016f) * scale);
        cameraYaw = Mth.clamp(cameraYaw + (multishot ? 0.02f : 0.0f), -0.07f, 0.07f);
        fovPulse = Math.min(1.0f, fovPulse + (multishot ? 0.34f : 0.18f) * scale);
    }

    public static void bowReleased(ItemStack stack) {
        if (!isEnabled() || !enabled("bowEnabled")) return;
        if (enabled("bowRelease")) {
            float scale = value("strength") * value("bowIntensity") * (enabled("reduceMotion") ? 0.45f : 1.0f);
            cameraPitch = Math.min(0.08f, cameraPitch + 0.009f * scale);
            fovPulse = Math.min(1.0f, fovPulse + 0.08f * scale);
            playSound("Bow release", 0.55f * Mth.clamp(scale, 0.0f, 1.5f));
            if (CombatState.hasEnchantment(stack, Enchantments.FLAME)) {
                playSound("Flame", 0.28f);
            }
            if (CombatState.hasEnchantment(stack, Enchantments.INFINITY)) {
                playSound("Infinity", 0.24f);
            }
        }
    }

    public static void sonicImpact() {
        if (!isEnabled() || !enabled("sonicEnabled") || !enabled("sonicImpact")) return;
        slashProgress = Math.max(slashProgress, 0.45f);
        slashDecayRate = 6.0f;
        slashColor = 0xA9E9FF;
        fovPulse = Math.min(1.0f, fovPulse + 0.2f * value("sonicIntensity"));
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
        colorMode = switch (colorMode) {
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
        particleSlashStyle = switch (particleSlashStyle) {
            case "Replace ribbon" -> "Ribbon + particles";
            case "Ribbon + particles" -> "Particles only on core";
            default -> "Replace ribbon";
        };
    }

    public static void applySlashPreset(boolean highVisibility) {
        setValue("slashBrightness", highVisibility ? 1.5f : 0.65f);
        setValue("coreThickness", highVisibility ? 48.0f : 22.0f);
        setValue("glowWidth", highVisibility ? 110.0f : 55.0f);
        setValue("arcSize", highVisibility ? 1.7f : 1.1f);
        setValue("worldSlashDuration", highVisibility ? 0.5f : 0.4f);
        setValue("slashOpacity", highVisibility ? 0.95f : 0.55f);
        setValue("distanceBoost", highVisibility ? 0.25f : 0.1f);
        setValue("minimumAlpha", highVisibility ? 0.35f : 0.12f);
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

    private static int profileColor(Profile profile, net.minecraft.world.entity.LivingEntity target) {
        if (colorMode.equals("Custom")) {
            try {
                return Integer.parseInt(customColor.replace("#", ""), 16);
            } catch (NumberFormatException ignored) {
                return 0xE8F4FF;
            }
        }
        if (colorMode.equals("Team-based") && target != null) {
            int teamColor = target.getTeamColor();
            if (teamColor != 0xFFFFFF) return teamColor;
        }
        if (!enabled("colorByProfile")) return 0xE8F4FF;
        return switch (profile) {
            case FIRE_ASPECT -> 0xFF9A42;
            case KNOCKBACK -> 0xA9E9FF;
            case SWEEPING -> 0xD6F1FF;
            case SMITE -> 0xFFE27A;
            case BANE -> 0x8BDB75;
            case SHARPNESS -> 0xF5FAFF;
            default -> 0xDCE6EE;
        };
    }

    private static String readHexColor(String value) {
        return value != null && value.matches("#?[0-9a-fA-F]{6}") ? (value.startsWith("#") ? value : "#" + value) : "#E8F4FF";
    }

    public record SliderSpec(String page, String key, String label, String description, float defaultValue, float minimum, float maximum) {
    }

    public record ToggleSpec(String page, String key, String label, String description, boolean defaultValue) {
    }

    public enum Profile {
        PLAIN, SHARPNESS, FIRE_ASPECT, KNOCKBACK, SWEEPING, SMITE, BANE
    }

    static {
        reset();
    }
}
