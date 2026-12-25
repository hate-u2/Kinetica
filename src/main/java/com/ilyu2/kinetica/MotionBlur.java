package com.ilyu2.kinetica;

import java.util.List;
import java.util.Properties;
import java.util.Set;
import net.minecraft.*;

// Motion blur: smears your screen when you want it to
// runs in its own pass, so it doesn't take the slot the blast and health effects use
public final class MotionBlur {
    // your motion blur settings, saved with the other effect settings
    static boolean enabled, beatTrail, beatZoom;
    static float strength = 0.4f, clear = 0.3f;   // 0 to 1
    static final List<String> STYLES = List.of("Trail", "Light trails", "Zoom");
    static final List<String> WHEN = List.of("Always", "Turning", "Moving");
    static String style = "Trail", when = "Always";
    static String trail = "";                                  // your trail colour, empty means normal
    static final String[] PRESETS = {"", "", ""};

    private static class_1043 settings;      // a tiny picture that hands your settings to the shader
    private static long lastFrame;
    private static float motion, lastYaw, lastPitch;

    public static void render(class_9922 pool) {
        class_310 mc = class_310.method_1551();
        if (!enabled || CombatState.panic || mc.field_1687 == null || mc.field_1724 == null) return;
        send(mc);
        class_279 effect = mc.method_62887().method_62941(
            class_2960.method_60655("kinetica", "motion_blur"), Set.of(class_279.field_53104));
        if (effect != null) effect.method_1258(mc.method_1522(), pool);
    }

    // works out this frame's blur and writes it into the tiny picture
    private static void send(class_310 mc) {
        if (settings == null) {
            settings = new class_1043("kinetica motion blur", 3, 1, false);
            mc.method_1531().method_4616(
                class_2960.method_60655("kinetica", "textures/effect/motion_blur_settings.png"), settings);
        }
        long now = System.nanoTime();
        float passed = (now - lastFrame) / 1.0e9f;
        boolean fresh = passed > 0.25f;      // just switched on, so forget the old frame
        passed = KineticaFx.clamp(passed, 0.001f, 0.1f);
        lastFrame = now;

        float gain = strength * gain(mc, passed, fresh);
        float beat = MusicFx.beat() * Math.min(1.5f, MusicFx.intensity);
        boolean zooming = style.equals("Zoom");
        float keep = 0;
        if (!zooming && !fresh) {
            float at60 = Math.min(0.92f, gain * 0.85f + (beatTrail ? beat * 0.3f : 0));
            keep = (float) Math.pow(at60, passed * 60);   // same trail length at any FPS
        }
        float zoom = (zooming ? gain : 0) + (beatZoom ? beat * 0.6f : 0);
        int tint = tintColor();

        pixel(0, byteOf(keep), byteOf(zoom), byteOf(clear));
        pixel(1, tint >> 16 & 255, tint >> 8 & 255, tint & 255);
        pixel(2, style.equals("Light trails") ? 255 : 0, tint >= 0 ? 255 : 0, 0);
        settings.method_4524();
    }

    // 1 means full blur, lower when you hold still in Turning or Moving
    private static float gain(class_310 mc, float passed, boolean fresh) {
        float yaw = mc.field_1724.method_36454(), pitch = mc.field_1724.method_36455();
        double turned = Math.abs(Math.IEEEremainder(yaw - lastYaw, 360)) + Math.abs(pitch - lastPitch);
        lastYaw = yaw; lastPitch = pitch;
        if (when.equals("Always")) return 1;
        float target;
        if (when.equals("Turning")) target = fresh ? 0 : (float) (turned / passed / 180);
        else {
            class_243 v = mc.field_1724.method_18798();
            double up = Math.abs(v.field_1351) > 0.1 ? v.field_1351 : 0;   // standing still still has a little gravity
            target = (float) (Math.sqrt(v.field_1352 * v.field_1352 + up * up + v.field_1350 * v.field_1350) * 20 / 4);
        }
        motion += (KineticaFx.clamp(target, 0, 1) - motion) * Math.min(1, passed * 10);   // eases in and out
        return motion;
    }

    // -1 keeps the normal colours
    private static int tintColor() {
        return trail.isEmpty() ? -1 : Integer.parseInt(trail.substring(1), 16);
    }
    // turns "ff00aa" or "#ff00aa" into "#FF00AA", anything else into ""
    static String hex(String value) {
        if (value == null || !value.matches("#?[0-9a-fA-F]{6}")) return "";
        return "#" + value.substring(value.length() - 6).toUpperCase(java.util.Locale.ROOT);
    }
    private static int byteOf(float v) { return Math.round(KineticaFx.clamp(v, 0, 1) * 255); }
    private static void pixel(int x, int r, int g, int b) {
        settings.method_4525().method_61941(x, 0, 0xFF000000 | (r & 255) << 16 | (g & 255) << 8 | (b & 255));
    }

    static void load(Properties p) {
        enabled = Boolean.parseBoolean(p.getProperty("motionBlur"));
        beatTrail = Boolean.parseBoolean(p.getProperty("motionBlurBeat"));
        beatZoom = Boolean.parseBoolean(p.getProperty("motionBlurBeatZoom"));
        strength = part(p, "motionBlurStrength", 0.4f);
        clear = part(p, "motionBlurClear", 0.3f);
        style = pick(STYLES, p.getProperty("motionBlurStyle"));
        trail = hex(p.getProperty("motionBlurTrail"));
        for (int i = 0; i < PRESETS.length; i++) PRESETS[i] = hex(p.getProperty("motionBlurPreset" + (i + 1)));
        when = pick(WHEN, p.getProperty("motionBlurWhen"));
    }
    static void save(Properties p) {
        p.setProperty("motionBlur", "" + enabled);
        p.setProperty("motionBlurBeat", "" + beatTrail); p.setProperty("motionBlurBeatZoom", "" + beatZoom);
        p.setProperty("motionBlurStrength", "" + strength); p.setProperty("motionBlurClear", "" + clear);
        p.setProperty("motionBlurStyle", style); p.setProperty("motionBlurTrail", trail); p.setProperty("motionBlurWhen", when);
        for (int i = 0; i < PRESETS.length; i++) p.setProperty("motionBlurPreset" + (i + 1), PRESETS[i]);
    }
    private static float part(Properties p, String key, float fallback) {
        try { return KineticaFx.clamp(Float.parseFloat(p.getProperty(key, "" + fallback).trim()), 0, 1); }
        catch (NumberFormatException e) { return fallback; }
    }
    // the first one in the list is the default
    private static String pick(List<String> list, String value) {
        return value != null && list.contains(value) ? value : list.get(0);
    }
}
