package com.ilyu2.kinetica;

import java.util.*;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.*;

// Cart PvP: effects for TNT minecarts and flaming arrows
public final class CartFx {
    // your Cart PvP settings, saved with the other effect settings
    static boolean boom = true, rails = true, cracks = true, sounds = true, shake = true;
    static boolean arrowTrail = true, marker = true;
    static float size = 1;

    private static final float LIFE = 1.4f;
    private static final Map<Integer, Cart> CARTS = new HashMap<>();
    private static final Map<Integer, ArrayDeque<class_243>> TRAILS = new HashMap<>();
    private static final List<Blast> BLASTS = new ArrayList<>();
    private static class_638 world;

    private record Cart(class_243 pos, long seen) { }
    private record Blast(class_243 pos, long born) {
        float age() { return (System.nanoTime() - born) / 1.0e9f; }
    }

    static void init() { ClientTickEvents.END_CLIENT_TICK.register(CartFx::tick); }

    // remembers where the carts and burning arrows are
    private static void tick(class_310 mc) {
        if (mc.field_1687 != world) {          // new world, forget the old one
            world = mc.field_1687;
            CARTS.clear(); TRAILS.clear(); BLASTS.clear();
        }
        if (world == null) return;
        long now = System.currentTimeMillis();
        Set<Integer> burning = new HashSet<>();
        for (class_1297 e : world.method_18112()) {
            if (e instanceof class_1701) CARTS.put(e.method_5628(), new Cart(e.method_73189(), now));
            if (arrowTrail && e instanceof class_1665 && e.method_5809()) {
                ArrayDeque<class_243> trail = TRAILS.computeIfAbsent(e.method_5628(), id -> new ArrayDeque<>());
                class_243 p = e.method_73189();
                if (trail.isEmpty() || KineticaFx.dist(trail.peekLast(), p) > 0.2) {
                    trail.addLast(p);
                    burning.add(e.method_5628());
                    if (trail.size() > 8) trail.removeFirst();
                }
            }
        }
        // trails shrink away once the arrow stops
        for (Iterator<Map.Entry<Integer, ArrayDeque<class_243>>> it = TRAILS.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<Integer, ArrayDeque<class_243>> t = it.next();
            if (!burning.contains(t.getKey())) t.getValue().pollFirst();
            if (t.getValue().isEmpty()) it.remove();
        }
        // kept for a moment, since the cart can vanish before its explosion reaches you
        CARTS.values().removeIf(c -> now - c.seen() > 1000);
    }

    // an explosion only counts if a TNT cart was right there
    public static void explosion(class_243 at) {
        if (CombatState.panic || CombatState.visualStrength() <= 0 || world == null) return;
        if (!CARTS.values().removeIf(c -> KineticaFx.dist(c.pos(), at) < 3)) return;
        if (BLASTS.size() >= 6) BLASTS.remove(0);
        BLASTS.add(new Blast(at, System.nanoTime()));
        if (sounds) {      // deep boom, cracking rock and snapping metal
            sound(world, at, "entity.generic.explode", 4, 0.55f);
            sound(world, at, "block.deepslate.break", 3, 0.5f);
            sound(world, at, "block.chain.break", 2, 0.6f);
        }
    }

    private static void sound(class_638 w, class_243 at, String name, float volume, float pitch) {
        w.method_8486(at.field_1352, at.field_1351, at.field_1350,
            class_3414.method_47908(class_2960.method_60655("minecraft", name)),
            class_3419.values()[4], volume, pitch, false);      // 4 is the Blocks volume slider
    }

    // the ground shakes, stronger when you're close
    static float fov() {
        class_310 mc = class_310.method_1551();
        if (!shake || mc.field_1724 == null) return 0;
        float total = 0;
        for (Blast b : BLASTS) {
            float t = b.age() / 0.8f;
            double near = 1 - KineticaFx.dist(mc.field_1724.method_73189(), b.pos) / 20;
            if (t < 1 && near > 0) total += (float) (Math.sin(b.age() * 55) * 5 * (1 - t) * (1 - t) * near);
        }
        return total;
    }

    static boolean hasEffects() {
        BLASTS.removeIf(b -> b.age() > LIFE);
        return !BLASTS.isEmpty() || (arrowTrail && !TRAILS.isEmpty()) || (marker && !CARTS.isEmpty());
    }

    static void render(class_243 cam) {
        float strength = Math.min(1, CombatState.visualStrength());
        float s = KineticaFx.clamp(size, 0.25f, 2);
        for (Blast b : BLASTS) {
            float x = (float) (b.pos().field_1352 - cam.field_1352), y = (float) (b.pos().field_1351 - cam.field_1351);
            float z = (float) (b.pos().field_1350 - cam.field_1350);
            Random r = new Random(b.born());      // same shapes every frame
            float t = Math.min(1, b.age() / LIFE), fade = (1 - t * t) * strength;
            if (boom) {
                flash(x, y + 0.6f, z, b.age(), s, strength, r);
                rings(x, y + 0.1f, z, t, s, fade);
                plume(x, y, z, t, s, fade);
                burst(x, y + 0.8f, z, t, s, fade);
                embers(x, y + 0.4f, z, b.age(), s, fade, r);
            }
            if (cracks) cracks(x, y + 0.05f, z, t, s, fade, r);
            if (rails) shards(x, y + 0.3f, z, b.age(), s, strength, r);
        }
        if (arrowTrail) for (ArrayDeque<class_243> trail : TRAILS.values()) fireTrail(trail, cam, strength);
        if (marker) {
            long now = System.currentTimeMillis();
            float beat = (now % 700) / 700f;
            for (Cart c : CARTS.values()) {
                if (now - c.seen() > 150) continue;     // gone already
                diamond((float) (c.pos().field_1352 - cam.field_1352), (float) (c.pos().field_1351 - cam.field_1351) + 0.05f,
                    (float) (c.pos().field_1350 - cam.field_1350), 0.7f + 0.35f * beat, (1 - beat) * strength);
            }
        }
    }

    // white hot star that punches out first
    private static void flash(float x, float y, float z, float age, float s, float strength, Random r) {
        float t = age / 0.3f;
        if (t >= 1) return;
        float reach = 4.5f * s * (1 - (float) Math.pow(1 - t, 3)), fade = (1 - t) * strength;
        for (int i = 0; i < 40; i++) {
            float up = r.nextFloat() * 1.6f - 0.5f, flat = (float) Math.sqrt(Math.max(0, 1 - up * up * 0.6f));
            double a = r.nextDouble() * Math.PI * 2;
            float dx = (float) Math.cos(a) * flat, dz = (float) Math.sin(a) * flat;
            float far = reach * (0.55f + r.nextFloat() * 0.45f), near = far * t;
            KineticaFx.glowLine(x + dx * near, y + up * near, z + dz * near, x + dx * far, y + up * far, z + dz * far,
                i % 3 == 0 ? 0xFFFFFF : 0xFFD978, fade, 5 - 3 * t);
        }
    }

    // two shockwaves roll along the floor, the second one a bit late
    private static void rings(float x, float y, float z, float t, float s, float fade) {
        for (int ring = 0; ring < 2; ring++) {
            float u = (t - ring * 0.12f) * 1.8f;
            if (u <= 0 || u >= 1) continue;
            float radius = (7 - ring * 2) * s * (1 - (float) Math.pow(1 - u, 3));
            circle(x, y + ring * 0.5f, z, radius, ring == 0 ? 0xFFB347 : 0xFF5A1F, (1 - u) * fade * 1.4f, 6 - 4 * u);
        }
    }
    private static void circle(float x, float y, float z, float radius, int color, float fade, float width) {
        float px = x + radius, pz = z;
        for (int i = 1; i <= 40; i++) {
            double a = i * Math.PI / 20;
            float nx = x + (float) Math.cos(a) * radius, nz = z + (float) Math.sin(a) * radius;
            KineticaFx.glowLine(px, y, pz, nx, y, nz, color, fade, width);
            px = nx; pz = nz;
        }
    }

    // streams shoot up the middle, then roll over into a mushroom top
    private static void plume(float x, float y, float z, float t, float s, float fade) {
        float head = 1 - (float) Math.pow(1 - Math.min(1, t * 1.7f), 3), tail = t * t;
        for (int arm = 0; arm < 10; arm++) {
            float high = (arm % 2 == 0 ? 3.4f : 2.8f) * s, roll = (arm % 2 == 0 ? 1.5f : 1.1f) * s;
            float px = 0, py = 0, pz = 0;
            for (int j = 0; j <= 20; j++) {
                float u = tail + (head - tail) * j / 20f;
                double a = arm * Math.PI / 5 + u * 0.9;          // a slight twist, like the gusts
                float out = 0.35f * s, up = high * Math.min(1, u / 0.45f);
                if (u > 0.45f) {                                  // curl out, over and back under
                    double curl = (u - 0.45f) / 0.55f * Math.PI * 1.5;
                    out += roll * (1 - (float) Math.cos(curl));
                    up += roll * 0.7f * (float) Math.sin(curl);
                }
                float nx = x + (float) Math.cos(a) * out, ny = y + up + t * s, nz = z + (float) Math.sin(a) * out;
                if (j > 0) KineticaFx.glowLine(px, py, pz, nx, ny, nz, cooling(t + (1 - u) * 0.15f),
                    fade * (0.3f + 0.7f * j / 20f), 1 + 2.5f * j / 20f);
                px = nx; py = ny; pz = nz;
            }
        }
    }

    // arrowheads blast outward in a ball
    private static void burst(float x, float y, float z, float t, float s, float fade) {
        float travel = (1 - (float) Math.pow(1 - t, 3)) * 4.2f * s;
        for (int i = 0; i < 26; i++) {
            double a = i * 2.39996, up = 1 - 2 * (i + 0.5) / 26, flat = Math.sqrt(1 - up * up);
            float dx = (float) (Math.cos(a) * flat), dy = (float) up * 0.75f, dz = (float) (Math.sin(a) * flat);
            float far = travel * (i % 2 == 0 ? 1 : 0.7f), back = far - 0.5f * s * (1 - t * 0.5f);
            float wx = (float) -Math.sin(a) * 0.22f * s, wz = (float) Math.cos(a) * 0.22f * s;
            float tx = x + dx * far, ty = y + dy * far, tz = z + dz * far;
            for (int side = -1; side <= 1; side += 2)
                KineticaFx.glowLine(x + dx * back + wx * side, y + dy * back, z + dz * back + wz * side,
                    tx, ty, tz, cooling(t + 0.1f), fade, 2.5f);
        }
    }

    // cream, gold, orange, then deep red
    private static int cooling(float t) {
        return t < 0.2f ? 0xFFECD2 : t < 0.45f ? 0xFFD452 : t < 0.7f ? 0xFF8A2A : 0xD0401A;
    }

    // sparks fly out and drop
    private static void embers(float x, float y, float z, float age, float s, float fade, Random r) {
        for (int i = 0; i < 50; i++) {
            double a = r.nextDouble() * Math.PI * 2, speed = (2 + r.nextDouble() * 6) * s;
            double up = (2 + r.nextDouble() * 7) * s;
            float vx = (float) (Math.cos(a) * speed), vz = (float) (Math.sin(a) * speed);
            float before = Math.max(0, age - 0.06f);
            KineticaFx.glowLine(x + vx * before, y + (float) (up * before - 7 * before * before), z + vz * before,
                x + vx * age, y + (float) (up * age - 7 * age * age), z + vz * age,
                i % 2 == 0 ? 0xFFC23D : 0xFF6A1F, fade, 2);
        }
    }

    // the mine floor splits open and glows
    private static void cracks(float x, float y, float z, float t, float s, float fade, Random r) {
        float grow = Math.min(1, t * 5);
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4 + r.nextDouble() * 0.5;
            float px = x, pz = z;
            for (int j = 1; j <= 5; j++) {
                double bend = a + (r.nextDouble() - 0.5) * 1.3;
                float step = (0.4f + r.nextFloat() * 0.4f) * s * grow;
                float nx = px + (float) Math.cos(bend) * step, nz = pz + (float) Math.sin(bend) * step;
                KineticaFx.glowLine(px, y, pz, nx, y, nz, t < 0.4f ? 0xFFB02E : 0xB5270C, fade, 4.5f - j * 0.6f);
                px = nx; pz = nz;
            }
        }
    }

    // a few small bits of rail spin off and fade fast
    private static void shards(float x, float y, float z, float age, float s, float strength, Random r) {
        float fade = (1 - age / 0.7f) * strength;
        if (fade <= 0) return;
        for (int i = 0; i < 5; i++) {
            double a = r.nextDouble() * Math.PI * 2, spin = a + age * 14;
            float out = (float) (age * (3 + r.nextDouble() * 3)) * s;
            float cx = x + (float) Math.cos(a) * out, cz = z + (float) Math.sin(a) * out;
            float cy = y + (float) ((4 + r.nextDouble() * 3) * age - 7 * age * age) * s;
            float ax = (float) Math.cos(spin) * 0.25f * s, az = (float) Math.sin(spin) * 0.25f * s;
            KineticaFx.glowLine(cx - ax, cy - az * 0.5f, cz - az, cx + ax, cy + az * 0.5f, cz + az, 0xD5DAE2, fade, 2.5f);
        }
    }

    // a burning streak with twisting flames, arrowheads and falling embers
    private static void fireTrail(ArrayDeque<class_243> trail, class_243 cam, float strength) {
        // the arrow is fast, so fill in the gaps between ticks
        List<float[]> path = new ArrayList<>();
        class_243 last = null;
        for (class_243 p : trail) {
            float x = (float) (p.field_1352 - cam.field_1352), y = (float) (p.field_1351 - cam.field_1351);
            float z = (float) (p.field_1350 - cam.field_1350);
            if (last != null) {
                float[] from = path.get(path.size() - 1);
                int steps = Math.min(12, (int) Math.ceil(KineticaFx.dist(last, p) / 0.4));
                for (int i = 1; i < steps; i++) {
                    float u = (float) i / steps;
                    path.add(new float[] {from[0] + (x - from[0]) * u, from[1] + (y - from[1]) * u, from[2] + (z - from[2]) * u});
                }
            }
            path.add(new float[] {x, y, z});
            last = p;
        }
        int size = path.size();
        if (size < 2) return;
        double time = System.currentTimeMillis() / 90.0;
        float[] before = null;
        for (int i = 1; i < size; i++) {
            float[] a = path.get(i - 1), b = path.get(i);
            float u = (float) i / (size - 1), fade = strength * (0.15f + 0.85f * u);     // bright at the arrow
            float dx = b[0] - a[0], dy = b[1] - a[1], dz = b[2] - a[2];
            float length = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (length < 0.001f || b[0] * b[0] + b[1] * b[1] + b[2] * b[2] < 4) { before = null; continue; }   // keep your view clear
            dx /= length; dy /= length; dz /= length;
            float flat = (float) Math.sqrt(dx * dx + dz * dz);
            float sx = flat < 0.01f ? 1 : -dz / flat, sz = flat < 0.01f ? 0 : dx / flat;        // sideways
            float ux = -sz * dy, uy = sz * dx - sx * dz, uz = sx * dy;                          // up

            KineticaFx.glowLine(a[0], a[1], a[2], b[0], b[1], b[2], 0xFFB12E, fade, 1 + 3 * u);

            // two flames wind around it and spread out toward the tail
            float wide = 0.1f + 0.3f * (1 - u);
            float[] now = new float[6];
            for (int strand = 0; strand < 2; strand++) {
                double turn = i * 0.8 - time + strand * Math.PI;
                float c = (float) Math.cos(turn) * wide, n = (float) Math.sin(turn) * wide;
                now[strand * 3] = b[0] + sx * c + ux * n;
                now[strand * 3 + 1] = b[1] + uy * n;
                now[strand * 3 + 2] = b[2] + sz * c + uz * n;
                if (before != null) KineticaFx.glowLine(before[strand * 3], before[strand * 3 + 1], before[strand * 3 + 2],
                    now[strand * 3], now[strand * 3 + 1], now[strand * 3 + 2], 0xFF4A14, fade, 1 + 2 * u);
            }
            before = now;

            int back = size - 1 - i;       // how far behind the arrow we are
            if (back % 5 == 0) {           // arrowheads ride along the streak
                float open = 0.2f + 0.3f * u;
                for (int side = -1; side <= 1; side += 2)
                    KineticaFx.glowLine(b[0] - dx * open + sx * open * side, b[1] - dy * open, b[2] - dz * open + sz * open * side,
                        b[0], b[1], b[2], back % 10 == 0 ? 0xFFB12E : 0xFF4A14, fade, 2.5f);
            }
            if (back % 4 == 2) {           // little diamonds drop off behind
                double turn = back * 2.4;
                float out = 0.2f + 0.7f * (1 - u), h = 0.06f + 0.08f * u;
                float cx = b[0] + sx * (float) Math.cos(turn) * out, cz = b[2] + sz * (float) Math.cos(turn) * out;
                float cy = b[1] + (float) Math.sin(turn) * out - (1 - u) * (1 - u);
                float wx = (float) Math.cos(time + back) * h * 0.6f, wz = (float) Math.sin(time + back) * h * 0.6f;
                int color = back % 8 == 2 ? 0xFFB12E : 0xFF4A14;
                KineticaFx.glowLine(cx, cy + h, cz, cx + wx, cy, cz + wz, color, fade, 1.5f);
                KineticaFx.glowLine(cx + wx, cy, cz + wz, cx, cy - h, cz, color, fade, 1.5f);
                KineticaFx.glowLine(cx, cy - h, cz, cx - wx, cy, cz - wz, color, fade, 1.5f);
                KineticaFx.glowLine(cx - wx, cy, cz - wz, cx, cy + h, cz, color, fade, 1.5f);
            }
        }
    }

    // a warning diamond that pulses under each TNT cart
    private static void diamond(float x, float y, float z, float r, float fade) {
        float[] xs = {r, 0, -r, 0}, zs = {0, r, 0, -r};
        for (int i = 0; i < 4; i++) {
            int n = (i + 1) % 4;
            KineticaFx.glowLine(x + xs[i], y, z + zs[i], x + xs[n], y, z + zs[n], 0xFF2D2D, fade, 2.5f);
        }
    }

    static void load(Properties p) {
        boom = KineticaFx.bool(p, "cartBoom"); rails = KineticaFx.bool(p, "cartRails");
        cracks = KineticaFx.bool(p, "cartCracks"); sounds = KineticaFx.bool(p, "cartSound"); shake = KineticaFx.bool(p, "cartShake");
        arrowTrail = KineticaFx.bool(p, "cartArrowTrail"); marker = KineticaFx.bool(p, "cartMarker");
        size = KineticaFx.num(p, "cartSize");
    }
    static void save(Properties p) {
        p.setProperty("cartBoom", "" + boom); p.setProperty("cartRails", "" + rails);
        p.setProperty("cartCracks", "" + cracks); p.setProperty("cartSound", "" + sounds); p.setProperty("cartShake", "" + shake);
        p.setProperty("cartArrowTrail", "" + arrowTrail); p.setProperty("cartMarker", "" + marker);
        p.setProperty("cartSize", "" + size);
    }
}
