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
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.Holder;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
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
    private static final Map<Integer, Vec3> WIND_CHARGES = new HashMap<>();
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
        Finishers.init();
        Badge.init();
        UpdateCheck.init();
        if (!CombatState.setupComplete) showEverything();
        ClientTickEvents.END_CLIENT_TICK.register(KineticaFx::tick);
        WorldRenderEvents.BEFORE_DEBUG_RENDER.register(KineticaFx::renderWorld);
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("kinetica", "supernova_overlay"), (g, t) -> renderHud(g));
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
            Finishers.load(p);
            SkyFx.load(p);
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
        Finishers.save(p);
        SkyFx.save(p);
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

    public static void totemPop(Entity e) {
        Minecraft mc = Minecraft.getInstance();
        if (CombatState.panic || totemStrength() <= 0 || !(e instanceof Player) || mc.player == null) return;
        if (seen(POP, e.position(), 0.6)) return;
        seenPops++;
        System.out.println("[Kinetica] totem pop detected (entity " + e.getId() + ")");
        pop(e.position(), e == mc.player);
    }

    // checks if we already caught this one
    private static boolean seen(int type, Vec3 p, double radius) {
        long now = System.currentTimeMillis();
        RECENT.removeIf(r -> now - r[4] > 500);
        for (double[] r : RECENT)
            if (r[0] == type && Math.abs(r[1] - p.x) < radius && Math.abs(r[2] - p.y) < radius
                    && Math.abs(r[3] - p.z) < radius) return true;
        RECENT.add(new double[] {type, p.x, p.y, p.z, now});
        return false;
    }

    // some practice servers fake a pop with only the sound
    public static void sound(ClientboundSoundPacket packet) {
        if (!String.valueOf(packet.getSound().value().location()).equals("minecraft:item.totem.use")) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || CombatState.panic || totemStrength() <= 0) return;
        Vec3 p = new Vec3(packet.getX(), packet.getY(), packet.getZ());
        if (seen(POP, p, 2.5)) return;
        seenPops++;
        pop(p, dist(p, mc.player.position()) < 1.5);
    }

    public static void damaged(int entityId) { HURT.put(entityId, 0); }

    static void pop(Vec3 p, boolean self) {
        Minecraft mc = Minecraft.getInstance();
        add(new Fx(POP, p.x, p.y, p.z, self));
        // your own pop already has the totem flash and zoom
        if (self) return;
        float near = clamp(1 - (float) dist(p, mc.player.position()) / 24f, 0, 1);
        popPower = Math.max(near * Math.min(1f, totemStrength()), popPower * pulse(popAt));
        popAt = System.nanoTime();
    }

    public static void explosion(Vec3 c, Holder<SoundEvent> entry) {
        explosion(c, String.valueOf(entry.value().location()));
    }

    static void explosion(Vec3 c, String soundId) {
        Minecraft mc = Minecraft.getInstance();
        if (CombatState.panic || !windEffect || mc.player == null) return;
        if (!soundId.contains("wind_burst")) return;
        Vec3 me = mc.player.position();
        double d = dist(c, me);
        if (d > 64 || seen(BURST, c, 2.5)) return;
        seenBursts++;
        System.out.println("[Kinetica] wind burst detected, " + (int) d + " blocks away");
        add(new Fx(BURST, c.x, c.y, c.z, d < 3.5));
        if (d < 3.5) {   // you got launched!
            windPower = 1;
            windAt = System.nanoTime();
        }
    }

    static void tick(Minecraft mc) {
        MusicFx.update();
        if (mc.player == null || mc.level == null) {
            SwordFx.clear(); ACTIVE.clear(); WIND_CHARGES.clear(); HURT.clear(); DROP_AT_ATTACK.clear(); RECENT.clear();
            popPower = windPower = 0;
            return;
        }
        if (mc.isPaused()) return;
        Vec3 p = mc.player.position();
        if (previewDelay > 0 && --previewDelay == 0) {
            Vec3 look = mc.player.getLookAngle();
            double len = Math.max(0.01, Math.hypot(look.x, look.z));
            double off = previewTotem ? 5 : 1;
            Vec3 at = new Vec3(p.x + look.x / len * off, p.y,
                    p.z + look.z / len * off);
            RECENT.clear();
            if (previewTotem) { if (totemStrength() > 0) pop(at, false); }
            else explosion(at, "minecraft:entity.wind_charge.wind_burst");
        }
        trackWindCharges(mc);
        confirmHiddenHealthHits(mc, p);
    }

    // backup check: if a wind charge disappears, it burst
    private static void trackWindCharges(Minecraft mc) {
        Map<Integer, Vec3> alive = new HashMap<>();
        for (Entity e : mc.level.entitiesForRendering())
            if (String.valueOf(e.getType()).contains("wind_charge")) alive.put(e.getId(), e.position());
        for (Map.Entry<Integer, Vec3> old : WIND_CHARGES.entrySet())
            if (!alive.containsKey(old.getKey())) explosion(old.getValue(), "wind_burst");
        WIND_CHARGES.clear();
        WIND_CHARGES.putAll(alive);
    }

    // hidden health fix
    // Kinetica spots your hits by watching the target's health drop
    // some servers hide health, so when the server says you hurt them
    // and no drop shows up, we guess one
    @SuppressWarnings("unchecked")
    private static void confirmHiddenHealthHits(Minecraft mc, Vec3 me) {
        peakY = mc.player.onGround() ? me.y : Math.max(peakY, me.y);
        drop = (float) Math.max(0, peakY - me.y);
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
                for (Entity e : mc.level.entitiesForRendering()) {
                    if (e.getId() == id && e instanceof LivingEntity) {
                        float fall = DROP_AT_ATTACK.getOrDefault(id, 0f);
                        float bonus = fall <= 1.5f ? 0 : fall <= 3 ? 4 * fall : fall <= 8 ? 12 + 2 * (fall - 3) : 22 + fall - 8;
                        health.put(id, ((LivingEntity) e).getHealth() + 6 + bonus);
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
    static double dist(Vec3 a, Vec3 b) {
        double x = a.x - b.x, y = a.y - b.y, z = a.z - b.z;
        return Math.sqrt(x * x + y * y + z * z);
    }
    // starts at 1, fades out, hits 0 after a second
    static float pulse(long start) {
        float t = (System.nanoTime() - start) / 1.0e9f;
        return start == 0 || t >= 1 ? 0 : (float) Math.exp(-5 * t);
    }

    // World effects
    // this draws the effects in the world

    private static VertexConsumer buf;
    private static Matrix4f mat;
    private static PoseStack.Pose entry;

    static void renderWorld(WorldRenderContext ctx) {
        ACTIVE.removeIf(f -> f.age() > (f.type == POP ? POP_LIFE : BURST_LIFE));
        Minecraft mc = Minecraft.getInstance();
        boolean sword = SwordFx.hasEffects(), carts = CartFx.hasEffects(), words = Lyrics.inWorld(), finishers = Finishers.hasEffects(), skies = SkyFx.hasEffects();
        if ((ACTIVE.isEmpty() && !sword && !carts && !finishers && !skies && !words && !MusicFx.ringActive() && !MusicFx.bassActive()) || CombatState.visualStrength() <= 0 || mc.player == null) return;
        Vec3 cam = mc.gameRenderer.getMainCamera().position();
        Vector3fc left = mc.gameRenderer.getMainCamera().leftVector();
        if (ctx.consumers() == null) return;
        // Fabric sometimes gives no matrix stack here, a blank one works fine
        PoseStack matrices = ctx.matrices() != null ? ctx.matrices() : new PoseStack();
        entry = matrices.last();
        mat = entry.pose();
        buf = ctx.consumers().getBuffer(RenderTypes.debugQuads());
        float strength = Math.min(1, CombatState.visualStrength());
        for (Fx f : ACTIVE) {
            float x = (float) (f.x - cam.x), y = (float) (f.y - cam.y), z = (float) (f.z - cam.z);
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
        SkyFx.render(cam, strength);      // first, so everything else draws over it
        SwordFx.render(cam);
        CartFx.render(cam);
        Finishers.render(cam);
        MusicFx.renderRing(mc.player.position(), cam, strength);
        MusicFx.renderBass(mc.player.position(), cam, strength);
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

    // one corner of a flat see-through quad, used by the sky ripple
    static void vertex(float[] p, int color, int alpha) {
        buf.addVertex(mat, p[0], p[1], p[2]).setColor(color >> 16 & 255, color >> 8 & 255, color & 255, alpha);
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

    static void renderHud(GuiGraphics ctx) {
        Minecraft mc = Minecraft.getInstance();
        if (CombatState.panic || mc.player == null) return;
        MusicFx.hud(ctx, ctx.guiWidth(), ctx.guiHeight());
        SwordFx.hud(ctx, ctx.guiWidth(), ctx.guiHeight());
        if (!CombatState.screenRipples) return;
        float strength = CombatState.visualStrength() * CombatState.settingsHud;
        int w = ctx.guiWidth(), h = ctx.guiHeight();
        if (totemEffect && popFlash) corners(ctx, w, h, pulse(popAt) * popPower * strength);
        corners(ctx, w, h, Finishers.cornerPulse() * CombatState.settingsHud);
        if (windEffect) arrows(ctx, w, h, pulse(windAt) * windPower * strength * windLines);
    }
    // enemy pop: gold corners around your crosshair
    static void corners(GuiGraphics ctx, int w, int h, float pulse) {
        if (pulse <= 0.035f) return;
        int color = (int) clamp(pulse * 235, 0, 235) << 24 | 0xFFD452;
        int d = 14 + (int) (pulse * pulse * Math.min(w, h) * 0.12f), len = 8;
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sy = -1; sy <= 1; sy += 2) {
                int x = w / 2 + sx * d, y = h / 2 + sy * d;
                ctx.fill(Math.min(x, x - sx * len), y - 1, Math.max(x, x - sx * len), y + 1, color);
                ctx.fill(x - 1, Math.min(y, y - sy * len), x + 1, Math.max(y, y - sy * len), color);
            }
        }
    }
    // wind launch: little arrows float past your crosshair
    static void arrows(GuiGraphics ctx, int w, int h, float pulse) {
        if (pulse <= 0.035f) return;
        int rise = (int) ((1 - Math.min(1, pulse)) * h * 0.16f);
        for (int i = 0; i < 3; i++) {
            int color = (int) clamp(pulse * (220 - i * 55), 0, 220) << 24 | 0xB4F0FF;
            int top = h / 2 + 22 + i * 10 - rise;
            for (int j = 0; j < 10; j++) {
                ctx.fill(w / 2 - j - 1, top + j / 2, w / 2 - j, top + j / 2 + 2, color);
                ctx.fill(w / 2 + j, top + j / 2, w / 2 + j + 1, top + j / 2 + 2, color);
            }
        }
    }
}
