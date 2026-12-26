package com.ilyu2.kinetica;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.*;
import org.joml.Matrix4f;
import org.joml.Vector3fc;

// Totem & Wind: the code for totem pops and wind charges
public final class KineticaFx implements ClientModInitializer {
    static final List<Fx> ACTIVE = new ArrayList<>();
    private static final float POP_LIFE = 0.65f, BURST_LIFE = 0.5f;

    // your Totem & Wind settings, saved in config/kinetica-fx.properties
    static boolean totemEffect = true, windEffect = true, popFlash = true;
    static boolean swordFx = true;                   // extra weapon effects, check SwordFx
    static float swordFxSize = 1;
    static boolean advancedMenu;                     // remembers which menu mode you had open
    static float novaSize = 1, windFov = 1, windLines = 1;
    // counts what you've set off since launch, the tab shows it
    static int seenPops, seenBursts;
    private static final List<double[]> RECENT = new ArrayList<>();      // type, spot and time of recent events
    private static final Map<Integer, class_243> WIND_CHARGES = new HashMap<>();
    private static final Map<Integer, Integer> HURT = new HashMap<>();   // how long ago each player or mob got hurt
    private static final Map<Integer, Float> DROP_AT_ATTACK = new HashMap<>();
    private static double peakY = -1.0e9;
    private static float drop;
    static int previewDelay;
    static boolean previewTotem;

    // screen pulses run on a timer so they can't get stuck
    private static long popAt, windAt;
    private static float popPower, windPower;

    static final class Fx {
        final double x, y, z; final long born = System.nanoTime();
        final int type; final boolean self;
        Fx(int type, double x, double y, double z, boolean self) {
            this.type = type; this.x = x; this.y = y; this.z = z; this.self = self;
        }
        float age() { return (System.nanoTime() - born) / 1.0e9f; }
    }
    static final int POP = 0, BURST = 1;

    @Override
    public void onInitializeClient() {
        loadConfig();
        Hitboxes.init();
        CartFx.init();
        Badge.init();
        UpdateCheck.init();
        if (!CombatState.setupComplete) showEverything();
        ClientTickEvents.END_CLIENT_TICK.register(KineticaFx::tick);
        WorldRenderEvents.BEFORE_DEBUG_RENDER.register(KineticaFx::renderWorld);
        HudElementRegistry.addLast(class_2960.method_60655("kinetica", "supernova_overlay"), (g, t) -> renderHud(g));
    }

    // new players start with the extra effects on, so they see what you made
    static void showEverything() {
        for (String key : new String[] {"killFlourish", "lowHealth", "perfectCue", "slashEnabled",
                "showTakenHits", "comboEnabled", "sonicPower", "glow"})
            SwordPvpState.setEnabled(key, true);
        CombatState.settingsShockwaveGlow = 0.85f;
        CombatState.worldShockwaveFadingTrail = true;
        CombatState.worldShockwaveMotionBlur = true;
        CombatState.enhancedExplosionSounds = true;
        CombatState.showMeter = true;
    }

    static void loadConfig() {
        try {
            Path file = configFile();
            if (!Files.exists(file)) { saveConfig(); return; }
            Properties p = new Properties();
            try (Reader r = Files.newBufferedReader(file)) { p.load(r); }
            totemEffect = bool(p, "totemEffect"); windEffect = bool(p, "windEffect"); popFlash = bool(p, "popFlash");
            advancedMenu = Boolean.parseBoolean(p.getProperty("advancedMenu"));
            swordFx = bool(p, "swordFx"); swordFxSize = num(p, "swordFxSize");
            novaSize = num(p, "novaSize"); windFov = num(p, "windFov"); windLines = num(p, "windLines");
            MusicFx.load(p);
            MotionBlur.load(p);
            Hitboxes.load(p);
            CartFx.load(p);
            Badge.load(p);
            NightMode.load(p);
        } catch (Exception ignored) { }
    }
    static void saveConfig() {
        Properties p = new Properties();
        p.setProperty("totemEffect", "" + totemEffect); p.setProperty("windEffect", "" + windEffect);
        p.setProperty("popFlash", "" + popFlash); p.setProperty("novaSize", "" + novaSize);
        p.setProperty("windFov", "" + windFov); p.setProperty("windLines", "" + windLines); p.setProperty("advancedMenu", "" + advancedMenu);
        p.setProperty("swordFx", "" + swordFx); p.setProperty("swordFxSize", "" + swordFxSize);
        MusicFx.save(p);
        MotionBlur.save(p);
        Hitboxes.save(p);
        CartFx.save(p);
        Badge.save(p);
        NightMode.save(p);
        try (Writer w = Files.newBufferedWriter(configFile())) { p.store(w, "Kinetica totem and wind effects"); }
        catch (IOException ignored) { }
    }
    static Path configFile() { return FabricLoader.getInstance().getConfigDir().resolve("kinetica-fx.properties"); }
    static boolean bool(Properties p, String k) { return Boolean.parseBoolean(p.getProperty(k, "true")); }
    static float num(Properties p, String k) {
        try { return clamp(Float.parseFloat(p.getProperty(k, "1").trim()), 0, 2); }
        catch (NumberFormatException e) { return 1; }
    }
    static void preview(boolean totem) { previewTotem = totem; previewDelay = 6; }
    static float totemStrength() { return totemEffect ? CombatState.settingsTotem : 0; }
    static float clamp(float v, float a, float b) { return v < a ? a : Math.min(v, b); }

    // Events
    // this part notices pops, bursts and hits

    public static void totemPop(class_1297 e) {
        class_310 mc = class_310.method_1551();
        if (CombatState.panic || totemStrength() <= 0 || !(e instanceof class_1657) || mc.field_1724 == null) return;
        if (seen(POP, e.method_73189(), 0.6)) return;
        seenPops++;
        System.out.println("[Kinetica] totem pop detected (entity " + e.method_5628() + ")");
        pop(e.method_73189(), e == mc.field_1724);
    }

    // checks if we already caught this one
    private static boolean seen(int type, class_243 p, double radius) {
        long now = System.currentTimeMillis();
        RECENT.removeIf(r -> now - r[4] > 500);
        for (double[] r : RECENT)
            if (r[0] == type && Math.abs(r[1] - p.field_1352) < radius && Math.abs(r[2] - p.field_1351) < radius
                    && Math.abs(r[3] - p.field_1350) < radius) return true;
        RECENT.add(new double[] {type, p.field_1352, p.field_1351, p.field_1350, now});
        return false;
    }

    // some practice servers fake a pop with only the sound
    public static void sound(class_2767 packet) {
        if (!String.valueOf(packet.method_11894().comp_349().comp_3319()).equals("minecraft:item.totem.use")) return;
        class_310 mc = class_310.method_1551();
        if (mc.field_1724 == null || CombatState.panic || totemStrength() <= 0) return;
        class_243 p = new class_243(packet.method_11890(), packet.method_11889(), packet.method_11893());
        if (seen(POP, p, 2.5)) return;
        seenPops++;
        pop(p, dist(p, mc.field_1724.method_73189()) < 1.5);
    }

    public static void damaged(int entityId) { HURT.put(entityId, 0); }

    static void pop(class_243 p, boolean self) {
        class_310 mc = class_310.method_1551();
        add(new Fx(POP, p.field_1352, p.field_1351, p.field_1350, self));
        // your own pop already has the totem flash and zoom
        if (self) return;
        float near = clamp(1 - (float) dist(p, mc.field_1724.method_73189()) / 24f, 0, 1);
        popPower = Math.max(near * Math.min(1f, totemStrength()), popPower * pulse(popAt));
        popAt = System.nanoTime();
    }

    public static void explosion(class_243 c, class_6880<class_3414> entry) {
        explosion(c, String.valueOf(entry.comp_349().comp_3319()));
    }

    static void explosion(class_243 c, String soundId) {
        class_310 mc = class_310.method_1551();
        if (CombatState.panic || !windEffect || mc.field_1724 == null) return;
        if (!soundId.contains("wind_burst")) return;
        class_243 me = mc.field_1724.method_73189();
        double d = dist(c, me);
        if (d > 64 || seen(BURST, c, 2.5)) return;
        seenBursts++;
        System.out.println("[Kinetica] wind burst detected, " + (int) d + " blocks away");
        add(new Fx(BURST, c.field_1352, c.field_1351, c.field_1350, d < 3.5));
        if (d < 3.5) {   // you got launched!
            windPower = 1;
            windAt = System.nanoTime();
        }
    }

    static void tick(class_310 mc) {
        MusicFx.update();
        if (mc.field_1724 == null || mc.field_1687 == null) {
            SwordFx.clear(); ACTIVE.clear(); WIND_CHARGES.clear(); HURT.clear(); DROP_AT_ATTACK.clear(); RECENT.clear();
            popPower = windPower = 0;
            return;
        }
        if (mc.method_1493()) return;
        class_243 p = mc.field_1724.method_73189();
        if (previewDelay > 0 && --previewDelay == 0) {
            class_243 look = mc.field_1724.method_5720();
            double len = Math.max(0.01, Math.hypot(look.field_1352, look.field_1350));
            double off = previewTotem ? 5 : 1;
            class_243 at = new class_243(p.field_1352 + look.field_1352 / len * off, p.field_1351,
                    p.field_1350 + look.field_1350 / len * off);
            RECENT.clear();
            if (previewTotem) { if (totemStrength() > 0) pop(at, false); }
            else explosion(at, "minecraft:entity.wind_charge.wind_burst");
        }
        trackWindCharges(mc);
        confirmHiddenHealthHits(mc, p);
    }

    // backup check: if a wind charge disappears, it burst
    private static void trackWindCharges(class_310 mc) {
        Map<Integer, class_243> alive = new HashMap<>();
        for (class_1297 e : mc.field_1687.method_18112())
            if (String.valueOf(e.method_5864()).contains("wind_charge")) alive.put(e.method_5628(), e.method_73189());
        for (Map.Entry<Integer, class_243> old : WIND_CHARGES.entrySet())
            if (!alive.containsKey(old.getKey())) explosion(old.getValue(), "wind_burst");
        WIND_CHARGES.clear();
        WIND_CHARGES.putAll(alive);
    }

    // hidden health fix
    // Kinetica spots your hits by watching the target's health drop
    // some servers hide health, so when the server says you hurt them
    // and no drop shows up, we guess one
    @SuppressWarnings("unchecked")
    private static void confirmHiddenHealthHits(class_310 mc, class_243 me) {
        peakY = mc.field_1724.method_24828() ? me.field_1351 : Math.max(peakY, me.field_1351);
        drop = (float) Math.max(0, peakY - me.field_1351);
        try {
            Map<Integer, Object> pending = (Map<Integer, Object>) field("PENDING_ATTACKS");
            Map<Integer, Float> health = (Map<Integer, Float>) field("HEALTH");
            for (Integer id : pending.keySet()) DROP_AT_ATTACK.putIfAbsent(id, drop);
            DROP_AT_ATTACK.keySet().retainAll(pending.keySet());
            Iterator<Map.Entry<Integer, Integer>> it = HURT.entrySet().iterator();
            while (it.hasNext()) {
                Map.Entry<Integer, Integer> hurt = it.next();
                int id = hurt.getKey();
                if (!pending.containsKey(id)) { it.remove(); continue; }
                hurt.setValue(hurt.getValue() + 1);
                if (hurt.getValue() < 3) continue;          // give the real health update a chance first
                for (class_1297 e : mc.field_1687.method_18112()) {
                    if (e.method_5628() == id && e instanceof class_1309) {
                        float fall = DROP_AT_ATTACK.getOrDefault(id, 0f);
                        float bonus = fall <= 1.5f ? 0 : fall <= 3 ? 4 * fall : fall <= 8 ? 12 + 2 * (fall - 3) : 22 + fall - 8;
                        health.put(id, ((class_1309) e).method_6032() + 6 + bonus);
                    }
                }
                it.remove();
            }
        } catch (ReflectiveOperationException ignored) { }
    }
    private static Object field(String name) throws ReflectiveOperationException {
        java.lang.reflect.Field f = KineticaClient.class.getDeclaredField(name);
        f.setAccessible(true);
        return f.get(null);
    }

    // Helpers
    // small stuff the other parts use

    static void add(Fx f) { if (ACTIVE.size() >= 8) ACTIVE.remove(0); ACTIVE.add(f); }
    static double dist(class_243 a, class_243 b) {
        double x = a.field_1352 - b.field_1352, y = a.field_1351 - b.field_1351, z = a.field_1350 - b.field_1350;
        return Math.sqrt(x * x + y * y + z * z);
    }
    // starts at 1, fades out, hits 0 after a second
    static float pulse(long start) {
        float t = (System.nanoTime() - start) / 1.0e9f;
        return start == 0 || t >= 1 ? 0 : (float) Math.exp(-5 * t);
    }

    // World effects
    // this draws the effects in the world

    private static class_4588 buf;
    private static Matrix4f mat;
    private static class_4587.class_4665 entry;

    static void renderWorld(WorldRenderContext ctx) {
        ACTIVE.removeIf(f -> f.age() > (f.type == POP ? POP_LIFE : BURST_LIFE));
        class_310 mc = class_310.method_1551();
        boolean sword = SwordFx.hasEffects(), carts = CartFx.hasEffects(), words = Lyrics.inWorld();
        if ((ACTIVE.isEmpty() && !sword && !carts && !words && !MusicFx.ringActive()) || CombatState.visualStrength() <= 0 || mc.field_1724 == null) return;
        class_243 cam = mc.field_1773.method_19418().method_71156();
        Vector3fc left = mc.field_1773.method_19418().method_35689();
        if (ctx.consumers() == null) return;
        // Fabric sometimes gives no matrix stack here, a blank one works fine
        class_4587 matrices = ctx.matrices() != null ? ctx.matrices() : new class_4587();
        entry = matrices.method_23760();
        mat = entry.method_23761();
        buf = ctx.consumers().method_73477(class_12249.method_76023());
        float strength = Math.min(1, CombatState.visualStrength());
        for (Fx f : ACTIVE) {
            float x = (float) (f.x - cam.field_1352), y = (float) (f.y - cam.field_1351), z = (float) (f.z - cam.field_1350);
            if (f.type == POP) {
                float t = f.age() / POP_LIFE, fade = (1 - t * t) * strength, size = clamp(novaSize, 0.25f, 2f);
                if (!f.self) wings(x, y + 1.25f, z, left, t, size, fade);
                shards(x, y + 1, z, t, size, fade);
            } else {
                float t = f.age() / BURST_LIFE, fade = (1 - t) * strength;
                gusts(x, y + 0.1f, z, t, fade);
                updraft(x, y, z, left, t, fade);
            }
        }
        SwordFx.render(cam);
        CartFx.render(cam);
        MusicFx.renderRing(mc.field_1724.method_73189(), cam, strength);
        if (words && !CombatState.panic) Lyrics.world(ctx, matrices, cam);      // last, it draws text
    }

    // totem pop: gold wings open behind the player
    static void wings(float x, float y, float z, Vector3fc side, float t, float size, float fade) {
        float open = 1 - (float) Math.pow(1 - clamp(t / 0.35f, 0, 1), 3);
        float lift = y + t * 0.6f;
        for (int wing = -1; wing <= 1; wing += 2) {
            for (int i = 0; i < 6; i++) {          // six feathers, longest on top
                float len = (2.3f - i * 0.27f) * size * (0.35f + 0.65f * open);
                double angle = (1.05 - i * 0.32) * open - 0.5 * (1 - open);
                float px = x, py = lift - i * 0.07f, pz = z;
                for (int j = 1; j <= 6; j++) {     // feathers curl up at the tip
                    float u = j / 6f, out = wing * (0.15f + (float) Math.cos(angle) * len * u);
                    float nx = x + side.x() * out, nz = z + side.z() * out;
                    float ny = lift - i * 0.07f + (float) Math.sin(angle) * len * u + 0.35f * len * u * u;
                    glowLine(px, py, pz, nx, ny, nz, i % 2 == 0 ? 0xFFD452 : 0xFFECD2, fade * (1 - u * 0.4f), 3.5f - u * 2);
                    px = nx; py = ny; pz = nz;
                }
            }
        }
    }

    // little gold pieces fly out when the totem breaks
    static void shards(float x, float y, float z, float t, float size, float fade) {
        float travel = (1 - (1 - t) * (1 - t)) * 2.6f * size;
        for (int i = 0; i < 16; i++) {
            double a = i * 2.39996, up = 1 - 2 * (i + 0.5) / 16, flat = Math.sqrt(1 - up * up);
            float cx = x + (float) (Math.cos(a) * flat) * travel;
            float cy = y + (float) up * travel * 0.8f - t * t * 1.4f;
            float cz = z + (float) (Math.sin(a) * flat) * travel;
            double spin = t * 11 + i;
            float h = 0.17f * size, wx = (float) Math.cos(spin) * h * 0.5f, wz = (float) Math.sin(spin) * h * 0.5f;
            int color = i % 3 == 0 ? 0xFFECD2 : 0xFFD452;
            glowLine(cx, cy + h, cz, cx + wx, cy, cz + wz, color, fade, 2);
            glowLine(cx + wx, cy, cz + wz, cx, cy - h, cz, color, fade, 2);
            glowLine(cx, cy - h, cz, cx - wx, cy, cz - wz, color, fade, 2);
            glowLine(cx - wx, cy, cz - wz, cx, cy + h, cz, color, fade, 2);
        }
    }

    // wind burst: swirly gusts around the spot on the ground
    static void gusts(float x, float y, float z, float t, float fade) {
        float head = 1 - (1 - t) * (1 - t), tail = t * t;
        for (int arm = 0; arm < 6; arm++) {
            float px = 0, pz = 0;
            for (int j = 0; j <= 16; j++) {
                float u = tail + (head - tail) * j / 16f;
                double a = arm * Math.PI / 3 + 2.6 * u * u * u;     // goes straight first, then curls
                float rad = 0.3f + 3.1f * (u - 0.3f * u * u * u);
                float nx = x + (float) Math.cos(a) * rad, nz = z + (float) Math.sin(a) * rad;
                if (j > 0) glowLine(px, y, pz, nx, y, nz, arm % 2 == 0 ? 0xB4F0FF : 0xFFECD2, fade * j / 16f, 1 + 2.5f * j / 16f);
                px = nx; pz = nz;
            }
        }
    }

    // wind burst: arrows point up where the air pushes you
    static void updraft(float x, float y, float z, Vector3fc side, float t, float fade) {
        for (int i = 0; i < 3; i++) {
            float k = clamp(t * 1.5f - i * 0.18f, 0, 1);
            if (k <= 0) continue;
            float h = y + 0.3f + 2.8f * (1 - (1 - k) * (1 - k)), w = 0.75f - i * 0.15f;
            float ax = side.x() * w, az = side.z() * w;
            glowLine(x - ax, h - 0.45f, z - az, x, h, z, 0xB4F0FF, fade * (1 - k * 0.5f), 3);
            glowLine(x, h, z, x + ax, h - 0.45f, z + az, 0xB4F0FF, fade * (1 - k * 0.5f), 3);
        }
    }

    // thin line with a glow under it
    static void glowLine(float x1, float y1, float z1, float x2, float y2, float z2, int color, float fade, float width) {
        int alpha = (int) clamp(245 * fade, 0, 245), glow = (int) clamp(90 * fade * CombatState.settingsShockwaveGlow, 0, 200);
        if (alpha < 3) return;
        if (glow > 2) line(x1, y1, z1, x2, y2, z2, color, glow, width + 4);
        line(x1, y1, z1, x2, y2, z2, color, alpha, width);
    }
    static void line(float x1, float y1, float z1, float x2, float y2, float z2, int color, int alpha, float width) {
        KineticaClient.drawWorldLine(buf, mat, entry, x1, y1, z1, x2, y2, z2,
                color >> 16 & 255, color >> 8 & 255, color & 255, alpha, width);
    }

    // Camera and HUD
    // view zoom and the stuff on your screen

    // small zoom on a pop, wider view on a wind launch
    public static float fovOffset() {
        if (CombatState.panic) return 0;
        float pop = totemEffect ? -2.5f * pulse(popAt) * popPower : 0;
        // ease in so your view doesn't snap
        float rise = clamp((System.nanoTime() - windAt) / 5.0e7f, 0, 1);
        float wind = windEffect ? 5.5f * pulse(windAt) * rise * windPower * windFov : 0;
        return (pop + wind + MusicFx.fov()) * CombatState.settingsCamera * CombatState.performanceScale();
    }

    static void renderHud(class_332 ctx) {
        class_310 mc = class_310.method_1551();
        if (CombatState.panic || mc.field_1724 == null) return;
        MusicFx.hud(ctx, ctx.method_51421(), ctx.method_51443());
        SwordFx.hud(ctx, ctx.method_51421(), ctx.method_51443());
        if (!CombatState.screenRipples) return;
        float strength = CombatState.visualStrength() * CombatState.settingsHud;
        int w = ctx.method_51421(), h = ctx.method_51443();
        if (totemEffect && popFlash) corners(ctx, w, h, pulse(popAt) * popPower * strength);
        if (windEffect) arrows(ctx, w, h, pulse(windAt) * windPower * strength * windLines);
    }
    // enemy pop: gold corners around your crosshair
    static void corners(class_332 ctx, int w, int h, float pulse) {
        if (pulse <= 0.035f) return;
        int color = (int) clamp(pulse * 235, 0, 235) << 24 | 0xFFD452;
        int d = 14 + (int) (pulse * pulse * Math.min(w, h) * 0.12f), len = 8;
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sy = -1; sy <= 1; sy += 2) {
                int x = w / 2 + sx * d, y = h / 2 + sy * d;
                ctx.method_25294(Math.min(x, x - sx * len), y - 1, Math.max(x, x - sx * len), y + 1, color);
                ctx.method_25294(x - 1, Math.min(y, y - sy * len), x + 1, Math.max(y, y - sy * len), color);
            }
        }
    }
    // wind launch: little arrows float past your crosshair
    static void arrows(class_332 ctx, int w, int h, float pulse) {
        if (pulse <= 0.035f) return;
        int rise = (int) ((1 - Math.min(1, pulse)) * h * 0.16f);
        for (int i = 0; i < 3; i++) {
            int color = (int) clamp(pulse * (220 - i * 55), 0, 220) << 24 | 0xB4F0FF;
            int top = h / 2 + 22 + i * 10 - rise;
            for (int j = 0; j < 10; j++) {
                ctx.method_25294(w / 2 - j - 1, top + j / 2, w / 2 - j, top + j / 2 + 2, color);
                ctx.method_25294(w / 2 + j, top + j / 2, w / 2 + j + 1, top + j / 2 + 2, color);
            }
        }
    }
}
