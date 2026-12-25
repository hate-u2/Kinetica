package com.ilyu2.kinetica;

import net.minecraft.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

// Sword PvP: extra effects so every weapon looks different
public final class SwordFx {
    private static final int SLASH = 0, CRIT = 1, THRUST = 2, CLEAVE = 3, GUARD = 4;
    private static final List<Hit> HITS = new ArrayList<>();
    private static final Random RNG = new Random();
    private static long bowAt, crossAt;
    private static float lastDraw;
    private static boolean multi;

    private static final class Hit {
        final int type, combo, color; final boolean kill; final long born = System.nanoTime(), seed = RNG.nextLong();
        final double x, y, z, nx, nz;   // points from the effect back to you
        Hit(int type, double x, double y, double z, double nx, double nz, int combo, int color, boolean kill) {
            this.type = type; this.x = x; this.y = y; this.z = z; this.nx = nx; this.nz = nz;
            this.combo = combo; this.color = color; this.kill = kill;
        }
        float life() { return kill ? 0.8f : type == CLEAVE ? 0.55f : 0.4f; }
        float age() { return (System.nanoTime() - born) / 1.0e9f; }
    }

    private static boolean on() { return KineticaFx.swordFx && !CombatState.panic && SwordPvpState.isEnabled(); }
    static boolean hasEffects() { HITS.removeIf(h -> h.age() > h.life()); return !HITS.isEmpty(); }
    private static void add(Hit h) { if (HITS.size() >= 8) HITS.remove(0); HITS.add(h); }

    // Sword PvP events
    // these run when you hit, block or shoot

    public static void melee(class_1309 target, boolean critical, boolean sprinting, boolean axe) {
        class_310 mc = class_310.method_1551();
        if (!on() || mc.field_1724 == null) return;
        class_243 t = target.method_73189(), me = mc.field_1724.method_73189();
        double dx = me.field_1352 - t.field_1352, dz = me.field_1350 - t.field_1350, len = Math.max(0.01, Math.hypot(dx, dz));
        int type = axe ? CLEAVE : critical ? CRIT : sprinting ? THRUST : SLASH;
        add(new Hit(type, t.field_1352, t.field_1351, t.field_1350, dx / len, dz / len,
                Math.min(8, SwordPvpState.comboCount()), SwordPvpState.slashColor(),
                target.method_29504() || target.method_6032() <= 0));
    }

    public static void block() {
        class_310 mc = class_310.method_1551();
        if (!on() || mc.field_1724 == null) return;
        class_243 p = mc.field_1724.method_73189(), look = mc.field_1724.method_5720();
        double len = Math.max(0.01, Math.hypot(look.field_1352, look.field_1350));
        double fx = look.field_1352 / len, fz = look.field_1350 / len;
        add(new Hit(GUARD, p.field_1352 + fx * 1.5, p.field_1351 + 0.35, p.field_1350 + fz * 1.5, -fx, -fz, 0, 0xA9E9FF, false));
    }

    public static void bowShot() {
        if (on() && SwordPvpState.enabled("bowEnabled") && lastDraw > 0.15f) bowAt = System.nanoTime();
        lastDraw = 0;
    }

    public static void crossbowShot(boolean multishot) {
        if (on()) { crossAt = System.nanoTime(); multi = multishot; }
    }

    static void clear() { HITS.clear(); bowAt = crossAt = 0; lastDraw = 0; }

    // Sword PvP world
    // the effect around the player

    static void render(class_243 cam) {
        for (Hit h : HITS) {
            float t = h.age() / h.life(), fade = Math.min(1, CombatState.visualStrength()) * (1 - t * t);
            float s = Math.max(0.5f, Math.min(2, KineticaFx.swordFxSize));
            Pen pen = new Pen((float) (h.x - cam.field_1352), (float) (h.y - cam.field_1351), (float) (h.z - cam.field_1350),
                    (float) h.nx, (float) h.nz, s, fade);
            Random r = new Random(h.seed);
            float draw = Math.min(1, t * 4);                 // blades swipe in fast
            switch (h.type) {
                case SLASH -> {          // two crossed blades, with more sparks as your combo grows
                    float tilt = (r.nextFloat() - 0.5f) * 0.5f;
                    pen.blade(-0.8f, 1.6f + tilt, 0.8f, 0.5f - tilt, draw, h.color, 6);
                    pen.blade(0.7f, 1.5f - tilt, -0.7f, 0.7f + tilt, Math.max(0, draw * 1.4f - 0.4f), 0xFFFFFF, 3.5f);
                    pen.sparks(r, 5 + h.combo * 2, t, h.color);
                }
                case CRIT -> {           // crit: a gold star
                    float grow = 0.35f + 0.85f * draw;
                    for (int i = 0; i < 4; i++) {
                        float a = (float) (i * Math.PI / 2), c = (float) Math.cos(a), n = (float) Math.sin(a);
                        float tip = i % 2 == 1 ? 1.15f : 0.8f;
                        pen.seg(c * tip * grow, 1.1f + n * tip * grow, -n * 0.17f * grow, 1.1f + c * 0.17f * grow, 0xFFD452, 3);
                        pen.seg(c * tip * grow, 1.1f + n * tip * grow, n * 0.17f * grow, 1.1f - c * 0.17f * grow, 0xFFD452, 3);
                    }
                    pen.sparks(r, 12, t, 0xFFECD2);
                }
                case THRUST -> {         // sprint hit: streaks stab through the player
                    for (int i = 0; i < 7; i++) {
                        float u = (r.nextFloat() - 0.5f) * 1.1f, v = 0.6f + r.nextFloat();
                        float head = 0.9f - 2.6f * draw - r.nextFloat() * 0.4f;
                        pen.seg3(u, v, head + 1.1f * (1 - t), u * 1.15f, v, head, i % 2 == 0 ? h.color : 0xFFFFFF, 3);
                    }
                }
                case CLEAVE -> {         // axe: big chop, then the ground cracks
                    float drop = Math.min(1, t * 5);
                    for (int i = -1; i <= 1; i++)
                        pen.blade(i * 0.16f, 2.5f - Math.abs(i) * 0.2f, i * 0.05f, 2.5f - 2.45f * drop, 1,
                                i == 0 ? 0xFFFFFF : 0xFF9A4D, i == 0 ? 6 : 3);
                    if (drop >= 1) {
                        float reach = Math.min(1, (t - 0.2f) * 3);
                        for (int i = 0; i < 6; i++) {
                            double a = i * Math.PI / 3 + r.nextDouble() * 0.7;
                            float pu = 0, pd = 0;
                            for (int j = 1; j <= 4; j++) {
                                double bend = a + (j % 2 == 0 ? 0.35 : -0.35);
                                float u = pu + (float) Math.cos(bend) * 0.38f * reach, d = pd + (float) Math.sin(bend) * 0.38f * reach;
                                pen.seg3(pu, 0.06f, pd, u, 0.06f, d, j < 3 ? 0xFF9A4D : 0xFFD452, 4 - j * 0.6f);
                                pu = u; pd = d;
                            }
                        }
                    }
                }
                case GUARD -> {          // block: a little shield
                    float pop = 0.75f + 0.25f * draw;
                    for (float ring : new float[]{0.6f, 0.38f}) {
                        for (int i = 0; i < 6; i++) {
                            double a = i * Math.PI / 3 + Math.PI / 6, b = a + Math.PI / 3;
                            pen.seg((float) Math.cos(a) * ring * pop, 1.0f + (float) Math.sin(a) * ring * pop,
                                    (float) Math.cos(b) * ring * pop, 1.0f + (float) Math.sin(b) * ring * pop, h.color, ring > 0.5f ? 4 : 2);
                        }
                    }
                    pen.sparks(r, 10, t, 0xFFFFFF);
                }
            }
            if (h.kill) {                // kill: blades of light shoot up
                for (int i = 0; i < 9; i++) {
                    double a = i * Math.PI * 2 / 9;
                    float u = (float) Math.cos(a) * 0.65f, d = (float) Math.sin(a) * 0.65f;
                    float base = t * (1.5f + r.nextFloat() * 1.8f), len = 0.4f + r.nextFloat() * 0.7f;
                    pen.seg3(u, base, d, u, base + len, d, i % 2 == 0 ? h.color : 0xFFD452, 4);
                }
            }
        }
    }

    // makes the effect face you
    private record Pen(float x, float y, float z, float nx, float nz, float s, float fade) {
        void seg3(float u1, float v1, float d1, float u2, float v2, float d2, int color, float width) {
            d1 += 0.3f; d2 += 0.3f;      // sit just in front of the player
            KineticaFx.glowLine(x + (-nz * u1 + nx * d1) * s, y + v1 * s, z + (nx * u1 + nz * d1) * s,
                    x + (-nz * u2 + nx * d2) * s, y + v2 * s, z + (nx * u2 + nz * d2) * s, color, fade, width);
        }
        void seg(float u1, float v1, float u2, float v2, int color, float width) { seg3(u1, v1, 0, u2, v2, 0, color, width); }
        // curved slash, thick in the middle and pointy at the ends
        void blade(float u1, float v1, float u2, float v2, float reveal, int color, float width) {
            float pu = u1, pv = v1;
            for (int i = 1; i <= 10; i++) {
                float k = i / 10f * reveal, bow = (float) Math.sin(k * Math.PI) * 0.14f;
                float u = u1 + (u2 - u1) * k + bow, v = v1 + (v2 - v1) * k + bow;
                seg(pu, pv, u, v, color, 0.6f + width * (float) Math.sin((i - 0.5) / 10 * Math.PI));
                pu = u; pv = v;
            }
        }
        void sparks(Random r, int count, float t, int color) {
            float out = 1 - (1 - t) * (1 - t);
            for (int i = 0; i < count; i++) {
                double a = r.nextDouble() * Math.PI * 2;
                float far = (0.5f + r.nextFloat()) * out, c = (float) Math.cos(a), n = (float) Math.sin(a);
                seg(c * far, 1.05f + n * far - t * t * 0.5f, c * (far + 0.18f), 1.05f + n * (far + 0.18f) - t * t * 0.5f, color, 2);
            }
        }
    }

    // Sword PvP screen
    // bow and crossbow effects on your screen

    static void hud(class_332 g, int w, int h) {
        if (!on()) return;
        int cx = w / 2, cy = h / 2;
        float draw = SwordPvpState.bowDrawProgress();
        if (draw > 0.02f) {              // marks close in while you charge your bow
            lastDraw = draw;
            int gap = 7 + (int) ((1 - draw) * 20), color = draw >= 0.99f ? 0xFFFFD452 : 0xC0FFFFFF;
            g.method_25294(cx - gap - 4, cy, cx - gap, cy + 1, color);
            g.method_25294(cx + gap + 1, cy, cx + gap + 5, cy + 1, color);
            g.method_25294(cx, cy - gap - 4, cx + 1, cy - gap, color);
            g.method_25294(cx, cy + gap + 1, cx + 1, cy + gap + 5, color);
        }
        float bow = since(bowAt, 0.3f);
        if (bow < 1) {                   // bow twang
            int color = (int) ((1 - bow) * 220) << 24 | 0xF2E6C9, spread = 9 + (int) (bow * 26);
            for (int y = -14; y <= 14; y++) {
                int x = spread + (int) (5 * Math.cos(y / 14.0 * Math.PI / 2) * Math.cos(bow * 18));
                g.method_25294(cx - x - 1, cy + y, cx - x + 1, cy + y + 1, color);
                g.method_25294(cx + x - 1, cy + y, cx + x + 1, cy + y + 1, color);
            }
        }
        float cross = since(crossAt, 0.28f);
        if (cross < 1) {                 // crossbow kick, one arrow mark per bolt
            int color = (int) ((1 - cross) * 230) << 24 | 0xA9E9FF, drop = 12 + (int) (cross * 24);
            for (int bolt = multi ? -1 : 0; bolt <= (multi ? 1 : 0); bolt++) {
                for (int i = 0; i < 9; i++) {
                    g.method_25294(cx + bolt * 24 - i - 1, cy + drop + i, cx + bolt * 24 - i + 1, cy + drop + i + 2, color);
                    g.method_25294(cx + bolt * 24 + i - 1, cy + drop + i, cx + bolt * 24 + i + 1, cy + drop + i + 2, color);
                }
            }
        }
    }
    private static float since(long start, float length) {
        return start == 0 ? 1 : Math.min(1, (System.nanoTime() - start) / 1.0e9f / length);
    }
}
