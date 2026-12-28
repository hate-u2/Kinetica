package com.ilyu2.kinetica;

import java.util.*;
import java.util.concurrent.ConcurrentLinkedQueue;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

// Sky: your own sky colour, finisher ripples and music ripples, all in one place so they never clash
public final class SkyFx {
    // your sky settings, saved with the other effect settings
    static boolean custom, rainbow, reacts;
    static String color = "#C58CFF";
    static float strength = 0.6f;

    private static final int FINISH = 0, KICK = 1, SNARE = 2, HAT = 3;
    private static final float SWEEP = 1.8f;
    private static final List<Ripple> RIPPLES = new ArrayList<>();
    private static final Queue<Integer> BEATS = new ConcurrentLinkedQueue<>();   // the music thread drops hits in here
    private static Object world;
    private static float hue = 0.75f;
    private static long lastFrame;
    private static int snares, hats;

    private record Ripple(int kind, double dx, double dy, double dz, Vec3 spot, int color, long born, float life) {
        float age() { return (System.nanoTime() - born) / 1.0e9f; }
    }

    private static boolean music() { return MusicFx.enabled && !CombatState.panic; }
    private static boolean rainbowSky() { return rainbow && MusicFx.rainbow && music(); }

    // the colour of your whole sky right now, or -1 when you have none
    private static int base() {
        if (rainbowSky()) return java.awt.Color.HSBtoRGB(hue, 0.6f, 1) & 0xFFFFFF;
        String hex = MotionBlur.hex(color);
        return custom && !hex.isEmpty() ? Integer.parseInt(hex.substring(1), 16) : -1;
    }

    private static int far(int a, int b) {
        return Math.abs((a >> 16 & 255) - (b >> 16 & 255)) + Math.abs((a >> 8 & 255) - (b >> 8 & 255))
            + Math.abs((a & 255) - (b & 255));
    }

    // a ripple in the same colour as your sky would be invisible, so pick another Kinetica colour
    private static int apart(int wanted, int own) {
        int sky = base();
        if (sky < 0 || far(wanted, sky) > 130) return wanted;
        for (int other : new int[] {own, 0xFFD452, 0x73E1FF, 0xC58CFF, 0xFF8A2A, 0xFFECD2})
            if (far(other, sky) > 180) return other;
        return 0xFFFFFF;
    }

    static void finisher(Vec3 at, int own) {
        String hex = MotionBlur.hex(Finishers.skyColor);
        int tint = apart(hex.isEmpty() ? own : Integer.parseInt(hex.substring(1), 16), own);
        if (RIPPLES.stream().filter(r -> r.kind() == FINISH).count() >= 2)
            for (Iterator<Ripple> it = RIPPLES.iterator(); it.hasNext(); )
                if (it.next().kind() == FINISH) { it.remove(); break; }
        RIPPLES.add(new Ripple(FINISH, 0, 1, 0, at, tint, System.nanoTime(), Finishers.skyHold));
    }

    // uses whatever you picked under "Listen to", because only those hits get sent here
    static void beat(int shape) { if (reacts && BEATS.size() < 6) BEATS.add(shape); }

    private static void hit(int shape) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        // drum kit: kicks roll down from the top, snares come from the sides, hats are small sparks of colour
        int kind = shape == 2 ? SNARE : shape == 3 ? HAT : KICK;
        double x = 0, y = 1, z = 0;
        Vec3 look = mc.player.getLookAngle();
        double facing = Math.atan2(look.z, look.x);
        if (kind == SNARE) {
            double a = facing + (snares++ % 2 == 0 ? 0.9 : -0.9);
            x = Math.cos(a) * 0.95; y = 0.31; z = Math.sin(a) * 0.95;
        } else if (kind == HAT) {
            double a = facing + (hats++ * 2.39996 % 2.6) - 1.3;
            x = Math.cos(a) * 0.75; y = 0.66; z = Math.sin(a) * 0.75;
        }
        int own = kind == SNARE ? 0xFFECD2 : kind == HAT ? 0x73E1FF : 0xC58CFF;
        int tint = apart(rainbowSky() ? java.awt.Color.HSBtoRGB(hue + 0.4f, 0.6f, 1) & 0xFFFFFF : own, own);
        if (RIPPLES.size() >= 6) RIPPLES.remove(0);
        RIPPLES.add(new Ripple(kind, x, y, z, null, tint, System.nanoTime(), kind == HAT ? 0.45f : 0.9f));
    }

    // runs every frame
    static boolean hasEffects() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != world) { world = mc.level; RIPPLES.clear(); BEATS.clear(); }
        long now = System.nanoTime();
        float step = Math.min(0.1f, (now - lastFrame) / 1.0e9f);
        lastFrame = now;
        // the rainbow glides to the next colour on each beat instead of snapping
        float gap = (MusicFx.beatCount() * 0.13f - hue) % 1;
        if (gap < 0) gap += 1;
        hue = (hue + gap * Math.min(1, step * 4)) % 1;
        for (Integer next; (next = BEATS.poll()) != null; )
            if (reacts && music()) hit(next);
        RIPPLES.removeIf(r -> r.age() > r.life());
        return !CombatState.panic && (base() >= 0 || !RIPPLES.isEmpty());
    }

    static void render(Vec3 cam, float visual) {
        if (CombatState.panic) return;
        float radius = Math.max(96, Minecraft.getInstance().options.getEffectiveRenderDistance() * 16 * 1.7f);
        int sky = base();
        // each layer sits a little closer than the one before, so they always stack the same way
        if (sky >= 0) {
            float tint = KineticaFx.clamp(strength, 0.1f, 1) * 0.75f * visual;
            dome(0, 1, 0, radius * 1.04f, sky, 12, 32, angle -> tint);
        }
        for (Ripple r : RIPPLES) {
            float secs = r.age();
            if (r.kind() == FINISH) {
                // starts in the sky above where they died
                double x = r.spot().x - cam.x, y = r.spot().y + 30 - cam.y, z = r.spot().z - cam.z;
                double len = Math.max(0.01, Math.sqrt(x * x + y * y + z * z));
                dome(x / len, y / len, z / len, radius, r.color(), 48, 48,
                    angle -> finishAlpha(angle, secs, r.life()) * visual);
            } else {
                float t = secs / r.life();
                float reach = r.kind() == KICK ? 2.2f : r.kind() == SNARE ? 1.3f : 0.45f;
                float power = (r.kind() == HAT ? 0.25f : 0.4f) * (1 - t) * Math.min(1, t * 6)
                    * Math.min(1, MusicFx.intensity) * visual;
                float front = reach * (1 - (1 - t) * (1 - t));
                dome(r.dx(), r.dy(), r.dz(), radius * 1.02f, r.color(), 32, 40, angle -> {
                    float a = (angle - front) / 0.12f, b = (angle - front + 0.35f) / 0.1f;
                    return (float) (Math.exp(-a * a) + 0.5 * Math.exp(-b * b)) * power;
                });
            }
        }
    }

    // waves sweep the sky first, then the colour stays with a slow ripple in it until it fades
    private static float finishAlpha(float angle, float secs, float hold) {
        float sweep = Math.min(1, secs / SWEEP), u = 1 - sweep, front = (1 - u * u * u) * 4.2f, waves = 0;
        for (int i = 0; i < 3; i++) {
            float off = (angle - (front - i * 0.55f)) / 0.13f;
            waves += (float) Math.exp(-off * off) * (1 - i * 0.3f);
        }
        float reached = KineticaFx.clamp((front - angle) / 0.4f, 0, 1);
        float wash = reached * (0.4f + 0.07f * (float) Math.sin(angle * 9 - secs * 3));
        float in = Math.min(1, secs * 4), out = KineticaFx.clamp((hold - secs) / 1.5f, 0, 1);
        return Math.min(0.7f, waves * 0.6f * (1 - sweep * sweep * sweep) + wash) * in * out;
    }

    private interface Alpha { float at(float angle); }

    // a dome just past the loaded world, so hills and builds stay in front and only the sky changes
    // cx cy cz is where it starts, and alpha says how strong it is this far (in radians) from there
    private static void dome(double cx, double cy, double cz, float radius, int color, int bands, int slices, Alpha shade) {
        double flat = Math.hypot(cx, cz);
        double ax = flat < 0.001 ? 1 : -cz / flat, az = flat < 0.001 ? 0 : cx / flat;
        double bx = cy * az, by = cz * ax - cx * az, bz = -cy * ax;
        float[][] last = null;
        int lastAlpha = 0;
        for (int i = 0; i <= bands; i++) {
            double angle = Math.PI * i / bands;
            float[][] ring = new float[slices + 1][];
            double c = Math.cos(angle) * radius, n = Math.sin(angle) * radius;
            for (int j = 0; j <= slices; j++) {
                double turn = Math.PI * 2 * j / slices, u = Math.cos(turn) * n, v = Math.sin(turn) * n;
                ring[j] = new float[] {(float) (cx * c + ax * u + bx * v), (float) (cy * c + by * v),
                    (float) (cz * c + az * u + bz * v)};
            }
            int alpha = (int) (KineticaFx.clamp(shade.at((float) angle), 0, 1) * 255);
            if (last != null && (alpha > 2 || lastAlpha > 2))
                for (int j = 0; j < slices; j++) {
                    KineticaFx.vertex(last[j], color, lastAlpha);
                    KineticaFx.vertex(last[j + 1], color, lastAlpha);
                    KineticaFx.vertex(ring[j + 1], color, alpha);
                    KineticaFx.vertex(ring[j], color, alpha);
                }
            last = ring;
            lastAlpha = alpha;
        }
    }

    static void load(Properties p) {
        custom = Boolean.parseBoolean(p.getProperty("skyCustom"));
        rainbow = Boolean.parseBoolean(p.getProperty("skyRainbow"));
        reacts = Boolean.parseBoolean(p.getProperty("skyReacts"));
        color = MotionBlur.hex(p.getProperty("skyColor", "#C58CFF"));
        strength = p.containsKey("skyStrength") ? KineticaFx.num(p, "skyStrength") : 0.6f;
    }
    static void save(Properties p) {
        p.setProperty("skyCustom", "" + custom); p.setProperty("skyRainbow", "" + rainbow);
        p.setProperty("skyReacts", "" + reacts); p.setProperty("skyColor", color);
        p.setProperty("skyStrength", "" + strength);
    }
}
