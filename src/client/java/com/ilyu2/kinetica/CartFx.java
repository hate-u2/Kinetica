package com.ilyu2.kinetica;

import java.util.*;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.vehicle.minecart.MinecartTNT;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3fc;

// Cart PvP: effects for TNT minecarts and flaming arrows
public final class CartFx {
    // your Cart PvP settings, saved with the other effect settings
    static boolean boom = true, rails = true, cracks = true, sounds = true, shake = true;
    static boolean arrowTrail = true, marker = true;
    static float size = 1;

    // same short life as the totem pop, so it punches and gets out of the way
    private static final float LIFE = 0.6f, ECHO_LIFE = 0.35f;
    private static final Map<Integer, Cart> CARTS = new HashMap<>();
    private static final Map<Integer, ArrayDeque<Vec3>> TRAILS = new HashMap<>();
    private static final List<Blast> BLASTS = new ArrayList<>();
    private static ClientLevel world;
    private static int lastBeat;
    private static long pulseAt;          // when the last beat started running down the arrows

    private record Cart(Vec3 pos, long seen) { }
    private static final class Blast {
        final Vec3 pos; final boolean crystal; final long born = System.nanoTime();
        long echoAt;                      // set by the next beat after the blast
        Blast(Vec3 pos, boolean crystal) { this.pos = pos; this.crystal = crystal; }
        float age() { return (System.nanoTime() - born) / 1.0e9f; }
        boolean done() {
            return age() > LIFE && (echoAt == 0 || (System.nanoTime() - echoAt) / 1.0e9f > ECHO_LIFE);
        }
    }

    static void init() { ClientTickEvents.END_CLIENT_TICK.register(CartFx::tick); }

    // remembers where the carts and burning arrows are
    private static void tick(Minecraft mc) {
        if (mc.level != world) {          // new world, forget the old one
            world = mc.level;
            CARTS.clear(); TRAILS.clear(); BLASTS.clear();
            pulseAt = 0;
        }
        if (world == null) return;
        long now = System.currentTimeMillis();
        Set<Integer> burning = new HashSet<>();
        for (Entity e : world.entitiesForRendering()) {
            if (e instanceof MinecartTNT) CARTS.put(e.getId(), new Cart(e.position(), now));
            if (arrowTrail && e instanceof AbstractArrow && e.isOnFire()) {
                ArrayDeque<Vec3> trail = TRAILS.computeIfAbsent(e.getId(), id -> new ArrayDeque<>());
                Vec3 p = e.position();
                if (trail.isEmpty() || KineticaFx.dist(trail.peekLast(), p) > 0.2) {
                    trail.addLast(p);
                    burning.add(e.getId());
                    if (trail.size() > 7) trail.removeFirst();
                }
            }
        }
        // trails shrink away once the arrow stops
        for (Iterator<Map.Entry<Integer, ArrayDeque<Vec3>>> it = TRAILS.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<Integer, ArrayDeque<Vec3>> t = it.next();
            if (!burning.contains(t.getKey())) t.getValue().pollFirst();
            if (t.getValue().isEmpty()) it.remove();
        }
        // kept for a moment, since the cart can vanish before its explosion reaches you
        CARTS.values().removeIf(c -> now - c.seen() > 1000);
    }

    // an explosion only counts if a TNT cart was right there
    public static void explosion(Vec3 at) {
        if (CombatState.panic || CombatState.visualStrength() <= 0 || world == null) return;
        if (!CARTS.values().removeIf(c -> KineticaFx.dist(c.pos(), at) < 3)) return;
        // if a crystal is there too, Kinetica already kicks the camera, so don't stack it
        boolean crystal = KineticaClient.matchesCrystalBlast(at);
        if (BLASTS.size() >= 4) BLASTS.remove(0);
        BLASTS.add(new Blast(at, crystal));
        if (!crystal && shake) kick(at);
        if (sounds) {      // the game already plays the boom, this only adds the crunch of rail
            sound(world, at, "block.deepslate.break", 1.2f, 0.6f);
            sound(world, at, "block.chain.break", 0.9f, 0.8f);
        }
    }

    // the same camera kick and flash a crystal gives, so both feel like one mod
    private static void kick(Vec3 at) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        Vec3 me = mc.player.position(), look = mc.player.getLookAngle();
        double distance = KineticaFx.dist(me, at);
        if (distance > 32) return;
        float side = (float) ((at.x - me.x) * look.z - (at.z - me.z) * look.x);
        CombatState.blast((float) distance, 6, KineticaFx.clamp(side, -1, 1));
    }

    private static void sound(ClientLevel w, Vec3 at, String name, float volume, float pitch) {
        w.playLocalSound(at.x, at.y, at.z,
            SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath("minecraft", name)),
            SoundSource.values()[4], volume, pitch, false);      // 4 is the Blocks volume slider
    }

    // watches for new beats, this runs every frame
    static boolean hasEffects() {
        int count = MusicFx.beatCount();
        if (count != lastBeat) {
            lastBeat = count;
            if (MusicFx.beat() > 0) {
                pulseAt = System.nanoTime();
                for (Blast b : BLASTS)          // the blast answers on the next beat, once
                    if (b.echoAt == 0 && b.age() > 0.12f && b.age() < LIFE) b.echoAt = pulseAt;
            }
        }
        BLASTS.removeIf(Blast::done);
        return !BLASTS.isEmpty() || (arrowTrail && !TRAILS.isEmpty()) || (marker && !CARTS.isEmpty());
    }

    static void render(Vec3 cam) {
        float strength = Math.min(1, CombatState.visualStrength());
        float s = KineticaFx.clamp(size, 0.25f, 2);
        float beat = Math.min(1, MusicFx.beat() * MusicFx.intensity);
        Camera camera = Minecraft.getInstance().gameRenderer.getMainCamera();
        Vector3fc left = camera.leftVector(), up = camera.upVector();
        for (Blast b : BLASTS) {
            float x = (float) (b.pos.x - cam.x), y = (float) (b.pos.y - cam.y);
            float z = (float) (b.pos.z - cam.z);
            float t = b.age() / LIFE;
            if (t < 1) {
                float fade = (1 - t * t) * strength;
                if (boom) {
                    flash(x, y + 0.6f, z, left, up, b.age(), s, strength);
                    if (!b.crystal) punch(x, y + 0.6f, z, left, up, t, s, beat, fade);
                    KineticaFx.shards(x, y + 0.6f, z, t, s, fade);       // the totem pop pieces
                }
                if (cracks) groundRing(x, y + 0.08f, z, t, s, beat, fade);
                if (rails) rails(x, y + 0.3f, z, b.age(), s, strength);
            }
            if (b.echoAt != 0 && cracks) {
                float e = (System.nanoTime() - b.echoAt) / 1.0e9f / ECHO_LIFE;
                if (e < 1) flatRing(x, y + 0.08f, z, (1.6f + 2.4f * ease(e)) * s, 0xFFD452, (1 - e) * 0.8f * strength, 3 - 2 * e);
            }
        }
        if (arrowTrail) for (ArrayDeque<Vec3> trail : TRAILS.values()) fireTrail(trail, cam, left, strength);
        if (marker) {
            long now = System.currentTimeMillis();
            for (Cart c : CARTS.values()) {
                if (now - c.seen() > 150) continue;     // gone already
                telegraph((float) (c.pos().x - cam.x), (float) (c.pos().y - cam.y) + 0.08f,
                    (float) (c.pos().z - cam.z), now, beat, burningNear(c.pos()), strength);
            }
        }
    }

    // fast at the start, soft at the end
    private static float ease(float t) { float u = 1 - KineticaFx.clamp(t, 0, 1); return 1 - u * u * u; }

    // a tiny white star for the first moment of the hit
    private static void flash(float x, float y, float z, Vector3fc left, Vector3fc up, float age, float s, float strength) {
        float t = age / 0.14f;
        if (t >= 1) return;
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4 + 0.39;
            float c = (float) Math.cos(a), n = (float) Math.sin(a);
            float far = (i % 2 == 0 ? 1.7f : 1.1f) * s * (0.4f + 0.6f * ease(t)), near = far * (0.25f + 0.6f * t);
            float dx = left.x() * c + up.x() * n, dy = left.y() * c + up.y() * n, dz = left.z() * c + up.z() * n;
            KineticaFx.glowLine(x + dx * near, y + dy * near, z + dz * near, x + dx * far, y + dy * far, z + dz * far,
                0xFFECD2, (1 - t) * strength, 4 - 2 * t);
        }
    }

    // the crystal shockwave, in fire colours
    private static void punch(float x, float y, float z, Vector3fc left, Vector3fc up, float t, float s, float beat, float fade) {
        float radius = (0.3f + 2.9f * ease(t * 1.25f)) * s * (1 + 0.1f * beat);
        facingRing(x, y, z, left, up, radius, 0xFFECD2, fade, 3);
        facingRing(x, y, z, left, up, radius * 0.72f, 0xFF8A2A, fade * 0.6f, 1.5f);
        for (int i = 1; i <= 2; i++)         // short trail behind the edge
            facingRing(x, y, z, left, up, Math.max(0.2f, radius - 0.28f * i * s), 0xFFD452, fade * (0.35f - 0.12f * i), 3);
    }

    // the anchor shockwave: two flat rings and eight ticks
    private static void groundRing(float x, float y, float z, float t, float s, float beat, float fade) {
        float radius = (0.35f + 3 * ease(t)) * s * (1 + 0.12f * beat);
        flatRing(x, y, z, radius, 0xFF8E36, fade, 3.5f);
        flatRing(x, y + 0.035f, z, radius * 0.72f, 0xFFDA83, fade * 0.5f, 2);
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4;
            float c = (float) Math.cos(a), n = (float) Math.sin(a), in = radius * 0.78f, out = radius * (0.96f + 0.12f * beat);
            KineticaFx.glowLine(x + c * in, y, z + n * in, x + c * out, y, z + n * out, 0xFFC266, fade, 2.5f);
        }
    }

    private static void flatRing(float x, float y, float z, float radius, int color, float fade, float width) {
        for (int i = 0; i < 40; i++) {
            double a = i * Math.PI / 20, b = (i + 1) * Math.PI / 20;
            KineticaFx.glowLine(x + (float) Math.cos(a) * radius, y, z + (float) Math.sin(a) * radius,
                x + (float) Math.cos(b) * radius, y, z + (float) Math.sin(b) * radius, color, fade, width);
        }
    }

    // a ring that always faces you
    private static void facingRing(float x, float y, float z, Vector3fc left, Vector3fc up, float radius, int color,
            float fade, float width) {
        float px = x + left.x() * radius, py = y + left.y() * radius, pz = z + left.z() * radius;
        for (int i = 1; i <= 40; i++) {
            double a = i * Math.PI / 20;
            float c = (float) Math.cos(a) * radius, n = (float) Math.sin(a) * radius;
            float nx = x + left.x() * c + up.x() * n, ny = y + left.y() * c + up.y() * n, nz = z + left.z() * c + up.z() * n;
            KineticaFx.glowLine(px, py, pz, nx, ny, nz, color, fade, width);
            px = nx; py = ny; pz = nz;
        }
    }

    // four bits of rail hop out and are gone quickly
    private static void rails(float x, float y, float z, float age, float s, float strength) {
        float fade = (1 - age / 0.45f) * strength;
        if (fade <= 0) return;
        for (int i = 0; i < 4; i++) {
            double a = i * Math.PI / 2 + 0.6, spin = a + age * 12;
            float out = (0.3f + age * 4) * s;
            float cx = x + (float) Math.cos(a) * out, cz = z + (float) Math.sin(a) * out;
            float cy = y + (4.5f * age - 8 * age * age) * s;
            float ax = (float) Math.cos(spin) * 0.22f * s, az = (float) Math.sin(spin) * 0.22f * s;
            KineticaFx.glowLine(cx - ax, cy - az * 0.5f, cz - az, cx + ax, cy + az * 0.5f, cz + az, 0xD5DAE2, fade, 2.5f);
        }
    }

    // a clean comet: gold tail, hot tip, and a chevron that runs down it on every beat
    private static void fireTrail(ArrayDeque<Vec3> trail, Vec3 cam, Vector3fc side, float strength) {
        List<float[]> path = new ArrayList<>();
        for (Vec3 p : trail)
            path.add(new float[] {(float) (p.x - cam.x), (float) (p.y - cam.y),
                (float) (p.z - cam.z)});
        comet(path, side, strength, (System.nanoTime() - pulseAt) / 2.2e8f, System.currentTimeMillis() / 1000f);
    }

    private static void comet(List<float[]> path, Vector3fc side, float strength, float pulse, float time) {
        int last = path.size() - 1;
        if (last < 1) return;
        for (int i = 1; i <= last; i++) {
            float[] a = path.get(i - 1), b = path.get(i);
            if (close(b)) continue;
            float u = (float) i / last;
            KineticaFx.glowLine(a[0], a[1], a[2], b[0], b[1], b[2], u < 0.5f ? 0xFF6A1F : 0xFFB12E,
                strength * (0.1f + 0.9f * u), 0.8f + 3 * u * u);
        }
        float[] tip = path.get(last), before = path.get(last - 1);
        if (!close(tip)) {
            KineticaFx.glowLine(before[0], before[1], before[2], tip[0], tip[1], tip[2], 0xFFECD2, strength, 2);
            diamond(tip[0], tip[1], tip[2], side, 0.16f, 0xFFD452, strength);
        }
        // two little diamonds drift off the tail, like the totem pieces
        for (int k = 0; k < 2; k++) {
            float u = 1 - ((time * 2.2f + k * 0.5f) % 1);
            float[] p = along(path, u);
            if (!close(p)) diamond(p[0], p[1] - (1 - u) * 0.45f, p[2], side, 0.04f + 0.07f * u, 0xFF8A2A, strength * u);
        }
        if (pulse >= 0 && pulse < 1) {       // the beat
            float u = 1 - pulse * 0.85f;
            float[] p = along(path, u), ahead = along(path, Math.min(1, u + 0.12f)), behind = along(path, u - 0.12f);
            float dx = ahead[0] - behind[0], dy = ahead[1] - behind[1], dz = ahead[2] - behind[2];
            float length = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (length < 0.001f || close(p)) return;
            dx /= length; dy /= length; dz /= length;
            // the wings spread across your view, whichever way the arrow flies
            float sx = dy * p[2] - dz * p[1], sy = dz * p[0] - dx * p[2], sz = dx * p[1] - dy * p[0];
            float wide = (float) Math.sqrt(sx * sx + sy * sy + sz * sz);
            if (wide < 0.001f) { sx = side.x(); sy = side.y(); sz = side.z(); wide = 1; }
            float open = 0.25f + 0.3f * pulse, fade = (1 - pulse * pulse) * strength;
            for (int wing = -1; wing <= 1; wing += 2) {
                float w = open * wing / wide;
                KineticaFx.glowLine(p[0] - dx * open + sx * w, p[1] - dy * open + sy * w, p[2] - dz * open + sz * w,
                    p[0], p[1], p[2], 0xFFECD2, fade, 3);
            }
        }
    }

    // keeps your view clear right in front of your face
    private static boolean close(float[] p) { return p[0] * p[0] + p[1] * p[1] + p[2] * p[2] < 4; }

    // the point part of the way along the trail, 0 is the tail and 1 is the arrow
    private static float[] along(List<float[]> path, float u) {
        float at = KineticaFx.clamp(u, 0, 1) * (path.size() - 1);
        int i = Math.min((int) at, path.size() - 2);
        float f = at - i;
        float[] a = path.get(i), b = path.get(i + 1);
        return new float[] {a[0] + (b[0] - a[0]) * f, a[1] + (b[1] - a[1]) * f, a[2] + (b[2] - a[2]) * f};
    }

    private static void diamond(float x, float y, float z, Vector3fc side, float h, int color, float fade) {
        float wx = side.x() * h * 0.6f, wz = side.z() * h * 0.6f;
        KineticaFx.glowLine(x, y + h, z, x + wx, y, z + wz, color, fade, 1.5f);
        KineticaFx.glowLine(x + wx, y, z + wz, x, y - h, z, color, fade, 1.5f);
        KineticaFx.glowLine(x, y - h, z, x - wx, y, z - wz, color, fade, 1.5f);
        KineticaFx.glowLine(x - wx, y, z - wz, x, y + h, z, color, fade, 1.5f);
    }

    private static boolean burningNear(Vec3 cart) {
        for (ArrayDeque<Vec3> trail : TRAILS.values())
            if (!trail.isEmpty() && KineticaFx.dist(trail.peekLast(), cart) < 6) return true;
        return false;
    }

    // like the crystal telegraph: a quiet ring that nods to the beat and lights up when fire gets close
    private static void telegraph(float x, float y, float z, long now, float beat, boolean primed, float strength) {
        float wave = 0.5f + 0.5f * (float) Math.sin(now / (primed ? 60.0 : 400.0));
        float radius = 0.72f + 0.06f * wave + 0.18f * beat;
        float fade = Math.min(1, (primed ? 0.65f : 0.3f) + 0.2f * wave + 0.35f * beat) * strength;
        flatRing(x, y, z, radius, primed ? 0xFFD452 : 0xFFA64C, fade, primed ? 2.5f : 1.2f);
        for (int i = 0; i < 4; i++) {
            double a = i * Math.PI / 2;
            float c = (float) Math.cos(a), n = (float) Math.sin(a), in = radius * (primed ? 0.55f : 0.82f);
            KineticaFx.glowLine(x + c * in, y, z + n * in, x + c * radius, y, z + n * radius, 0xFFA64C, fade, 2);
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
