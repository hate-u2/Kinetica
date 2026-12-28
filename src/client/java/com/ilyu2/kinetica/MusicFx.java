package com.ilyu2.kinetica;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3fc;

// Music: this code makes the effects follow whatever you're listening to
public final class MusicFx {
    // your music settings, saved with the other effect settings
    static boolean enabled, edges = true, bars = true, title = true, ring = true, boost = true, camera = true, rainbow;
    static float intensity = 1, sensitivity = 1;
    static final List<String> MODES = List.of("Any beat", "Kicks", "Snares", "Hi-hats", "Drum kit");
    static final List<String> STYLES = List.of("Ring", "Gusts", "Shards", "All");
    static String mode = "Kicks", style = "Ring";
    static boolean bassRing = true;
    static float bassSize = 1;
    private static volatile float bass, charge, releasePower;   // loudness of the low end, and how long it has held
    private static volatile long releaseAt;
    private static float bassPeak = 0.02f;
    private static final float[] WAVE = new float[48];
    private static int waveStep;

    private static Process helper;
    private static boolean failed, hooked;
    private static volatile String song = "", status = "Off";
    private static volatile long beatAt, heardAt;
    private static volatile float energy;
    private static volatile int beats;
    private static final float[] HISTORY = new float[24];
    private static final Band ALL = new Band(), KICK = new Band(), SNARE = new Band(), HAT = new Band();
    private static volatile boolean drums = true;           // old Windows can't hear kicks, snares or hats
    private static final Queue<Integer> HITS = new java.util.concurrent.ConcurrentLinkedQueue<>();   // hits waiting to show up
    private static final List<Burst> BURSTS = new ArrayList<>();
    private static final int RING = 0, GUSTS = 1, SHARDS = 2, ARROWS = 3;

    private record Burst(int shape, double x, double y, double z, long born) { }

    // catches sudden jumps in one part of the sound
    private static final class Band {
        float average, loudest = 0.02f, last; long hitAt;
        boolean hear(float level, float floor, long now, long gap) {
            loudest = Math.max(Math.max(0.01f, floor), Math.max(level, loudest * 0.998f));
            float n = level / loudest;
            boolean hit = level > 0.003f && n > average + 0.33f - 0.14f * sensitivity && n > last && now - hitAt > gap;
            if (hit) hitAt = now;
            average += (n - average) * 0.08f;
            last = n;
            return hit;
        }
    }

    static void load(Properties p) {
        Lyrics.load(p);
        enabled = Boolean.parseBoolean(p.getProperty("music"));
        rainbow = Boolean.parseBoolean(p.getProperty("musicRainbow"));
        edges = KineticaFx.bool(p, "musicEdges"); bars = KineticaFx.bool(p, "musicBars"); title = KineticaFx.bool(p, "musicTitle");
        ring = KineticaFx.bool(p, "musicRing"); boost = KineticaFx.bool(p, "musicBoost"); camera = KineticaFx.bool(p, "musicCamera");
        mode = pick(MODES, p.getProperty("musicMode"), "Kicks"); style = pick(STYLES, p.getProperty("musicStyle"), "Ring");
        bassRing = KineticaFx.bool(p, "musicBassRing"); 
        bassSize = KineticaFx.num(p, "musicBassSize");
        intensity = KineticaFx.num(p, "musicIntensity"); sensitivity = KineticaFx.num(p, "musicSensitivity");
    }
    static void save(Properties p) {
        Lyrics.save(p);
        p.setProperty("music", "" + enabled); p.setProperty("musicRainbow", "" + rainbow);
        p.setProperty("musicEdges", "" + edges); p.setProperty("musicBars", "" + bars); p.setProperty("musicTitle", "" + title);
        p.setProperty("musicRing", "" + ring); p.setProperty("musicBoost", "" + boost); p.setProperty("musicCamera", "" + camera);
        p.setProperty("musicBassRing", "" + bassRing);
        p.setProperty("musicBassSize", "" + bassSize);
        p.setProperty("musicMode", mode); p.setProperty("musicStyle", style);
        p.setProperty("musicIntensity", "" + intensity); p.setProperty("musicSensitivity", "" + sensitivity);
    }

    private static String pick(List<String> list, String value, String fallback) {
        return value != null && list.contains(value) ? value : fallback;
    }

    // Music helper
    // this starts and stops the little PowerShell helper that listens

    // turns the helper on or off to match your setting
    static void update() {
        if (!enabled) { stop(); failed = false; status = "Off"; return; }
        if (helper == null && !failed) start();
    }

    private static void start() {
        if (!System.getProperty("os.name", "").startsWith("Windows")) {
            failed = true; status = "Music only works on Windows"; return;
        }
        try {
            Path script = Files.createTempFile("kinetica-music", ".ps1");
            script.toFile().deleteOnExit();
            try (InputStream in = MusicFx.class.getResourceAsStream("/kinetica-music.ps1")) {
                Files.copy(in, script, StandardCopyOption.REPLACE_EXISTING);
            }
            Process process = new ProcessBuilder("powershell.exe", "-NoProfile", "-NonInteractive", "-ExecutionPolicy", "Bypass",
                    "-File", script.toString(), "-GamePid", "" + ProcessHandle.current().pid())
                    .redirectError(ProcessBuilder.Redirect.DISCARD).start();
            helper = process;
            drums = true;
            status = "Starting...";
            if (!hooked) { hooked = true; Runtime.getRuntime().addShutdownHook(new Thread(MusicFx::stop)); }
            Thread reader = new Thread(() -> read(process), "Kinetica music");
            reader.setDaemon(true);
            reader.start();
        } catch (Exception e) {
            failed = true; status = "Could not start PowerShell";
            System.out.println("[Kinetica] music helper failed: " + e);
        }
    }

    private static void stop() {
        Process process = helper;
        helper = null;
        if (process != null) process.destroy();
        song = ""; energy = 0; beatAt = 0; Arrays.fill(HISTORY, 0); HITS.clear();
        bass = charge = 0; releaseAt = 0; Arrays.fill(WAVE, 0);
        Lyrics.clear();
    }

    private static void read(Process process) {
        try (BufferedReader in = new BufferedReader(new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
            for (String line; (line = in.readLine()) != null && helper == process; ) {
                try {
                    if (line.startsWith("B ")) {
                        String[] v = line.substring(2).split(" ");
                        if (v.length == 4) bands(Float.parseFloat(v[0]), Float.parseFloat(v[1]), Float.parseFloat(v[2]),
                                Float.parseFloat(v[3]), System.nanoTime());
                    }
                    else if (line.startsWith("L ")) { drums = false; hear(Float.parseFloat(line.substring(2)), System.nanoTime()); }
                    else if (line.startsWith("P ")) {
                        String[] v = line.split(" ");
                        if (v.length == 6) Lyrics.now(Long.parseLong(v[1]), Long.parseLong(v[2]), v[3].equals("1"), text(v[4]), text(v[5]));
                    }
                    else if (line.startsWith("T ")) song = new String(Base64.getDecoder().decode(line.substring(2).trim()), StandardCharsets.UTF_8);
                } catch (IllegalArgumentException ignored) { }
            }
        } catch (IOException ignored) { }
        if (helper == process) {   // the helper quit on its own, so don't keep restarting it
            helper = null; failed = true; energy = 0;
            status = "Helper stopped. Turn Music off and on to retry";
        }
    }

    // "-" stands for an empty name
    private static String text(String v) {
        return v.equals("-") ? "" : new String(Base64.getDecoder().decode(v), StandardCharsets.UTF_8);
    }

    // takes a tiny slice of sound and checks it for drums
    static void bands(float all, float kick, float snare, float hat, long now) {
        meter(all, now);
        float floor = ALL.loudest;
        low(kick, floor, now);
        boolean any = ALL.hear(all, 0, now, 260_000_000L);
        boolean k = KICK.hear(kick, floor * 0.2f, now, 200_000_000L);
        boolean sn = SNARE.hear(snare, floor * 0.1f, now, 200_000_000L);
        boolean h = HAT.hear(hat, floor * 0.04f, now, 100_000_000L);
        switch (mode) {
            case "Any beat" -> { if (any) hit(-1, now); }
            case "Kicks" -> { if (k) hit(-1, now); }
            case "Snares" -> { if (sn) hit(-1, now); }
            case "Hi-hats" -> { if (h) hit(-1, now); }
            default -> {          // drum kit gives every drum its own effect
                if (k) hit(RING, now);
                if (sn) { if (k) { HITS.add(SHARDS); SkyFx.beat(SHARDS); } else hit(SHARDS, now); }
                if (h) { HITS.add(ARROWS); SkyFx.beat(ARROWS); }
            }
        }
    }
    // follows the low end over time, called about 100 times a second
    private static void low(float level, float floor, long now) {
        bassPeak = Math.max(Math.max(0.01f, floor * 0.35f), Math.max(level, bassPeak * 0.999f));
        float n = level > 0.003f ? level / bassPeak : 0;
        bass += (n - bass) * (n > bass ? 0.35f : 0.06f);       // rises fast, lets go slowly
        if (bass > 0.35f) charge = Math.min(1, charge + 0.007f);    // about 1.5 seconds to fill
        else {
            if (charge > 0.45f && bass < 0.25f) { releasePower = charge; releaseAt = now; charge = 0; }
            charge = Math.max(0, charge - 0.02f);
        }
        if (++waveStep % 3 == 0) {
            System.arraycopy(WAVE, 1, WAVE, 0, WAVE.length - 1);
            WAVE[WAVE.length - 1] = bass;
        }
    }
    private static float released() { return releaseAt == 0 ? 1 : Math.min(1, (System.nanoTime() - releaseAt) / 7.0e8f); }
    static boolean bassActive() { return live() && bassRing && (bass > 0.05f || charge > 0.02f || released() < 1); }

    // a wave around your feet that shows the bass, grows while it holds and lets go when it stops
    static void renderBass(Vec3 me, Vec3 cam, float strength) {
        if (!bassActive()) return;
        float x = (float) (me.x - cam.x), y = (float) (me.y - cam.y) + 0.1f, z = (float) (me.z - cam.z);
        float held = charge, low = bass, size = KineticaFx.clamp(bassSize, 0.25f, 2);
        float time = (System.nanoTime() % 1_000_000_000_000L) / 1.0e9f;
        float fade = Math.min(1, 0.25f + low) * Math.min(1, intensity) * strength;
        for (int layer = 0; layer < 2; layer++) {
            float px = 0, py = 0, pz = 0;
            for (int i = 0; i <= 96; i++) {
                double a = i * Math.PI / 48;
                int step = i % 96;
                float heard = WAVE[step < 48 ? step : 95 - step];       // mirrored, so the ring has no seam
                float wobble = (float) Math.sin(a * 7 + time * (layer == 0 ? 5 : -4)) * held;
                float radius = 1.7f - layer * 0.35f + (heard * 0.5f + wobble * 0.16f) * size;
                float nx = x + (float) Math.cos(a) * radius, nz = z + (float) Math.sin(a) * radius;
                float ny = y + (heard * 0.35f + Math.abs(wobble) * 0.3f) * size;
                if (i > 0) KineticaFx.glowLine(px, py, pz, nx, ny, nz, layer == 0 ? 0xC58CFF : 0xFFECD2,
                    layer == 0 ? fade : fade * 0.5f, 2 + 2 * held);
                px = nx; py = ny; pz = nz;
            }
        }
        if (held > 0.3f) {          // long bass lifts little diamonds that circle you
            float rise = (held - 0.3f) / 0.7f;
            for (int i = 0; i < 8; i++) {
                double a = i * Math.PI / 4 + time * 1.6;
                float radius = 1.7f + 0.25f * low * size;
                float dx = x + (float) Math.cos(a) * radius, dz = z + (float) Math.sin(a) * radius;
                float dy = y + 0.2f + rise * 1.3f * size + 0.12f * (float) Math.sin(time * 4 + i);
                float h = (0.06f + 0.1f * low) * size;
                float wx = -(float) Math.sin(a) * h * 0.6f, wz = (float) Math.cos(a) * h * 0.6f;
                KineticaFx.glowLine(dx, dy + h, dz, dx + wx, dy, dz + wz, 0xFFECD2, fade * rise, 2);
                KineticaFx.glowLine(dx + wx, dy, dz + wz, dx, dy - h, dz, 0xC58CFF, fade * rise, 2);
                KineticaFx.glowLine(dx, dy - h, dz, dx - wx, dy, dz - wz, 0xC58CFF, fade * rise, 2);
                KineticaFx.glowLine(dx - wx, dy, dz - wz, dx, dy + h, dz, 0xFFECD2, fade * rise, 2);
                KineticaFx.glowLine(dx, y, dz, dx, dy - h, dz, 0xC58CFF, fade * rise * 0.3f, 1);
            }
        }
        float out = released();
        if (out < 1) circle(x, y, z, 1.7f + 4.5f * (1 - (1 - out) * (1 - out)) * releasePower, (1 - out) * releasePower * strength);
    }

    // old Windows only hears loudness, so every mode acts like Any beat
    static void hear(float level, long now) {
        meter(level, now);
        if (ALL.hear(level, 0.05f, now, 260_000_000L)) hit(-1, now);
    }
    private static void hit(int shape, long now) {
        beatAt = now; beats++;
        SkyFx.beat(shape);
        if (HITS.size() < 8) HITS.add(shape);
    }
    private static int bar;
    private static void meter(float level, long now) {
        energy = level > 0.003f ? Math.min(1, level / Math.max(0.01f, ALL.loudest)) : 0;
        if (level > 0.003f) heardAt = now;
        if (!drums || ++bar % 3 == 0) {
            System.arraycopy(HISTORY, 1, HISTORY, 0, HISTORY.length - 1);
            HISTORY[HISTORY.length - 1] = energy;
        }
        status = now - heardAt < 3_000_000_000L && heardAt != 0 ? "Hearing music" : "Waiting for sound";
        if (!drums && !mode.equals("Any beat")) status += " (drum modes need newer Windows)";
    }
    static int beatCount() { return beats; }

    static String statusText() {
        String s = song;
        return status + (s.isEmpty() ? "" : ": " + shorten(s));
    }
    private static String shorten(String s) { return s.length() > 48 ? s.substring(0, 45) + "..." : s; }

    // Effects
    // this plugs the music into your effects

    private static boolean live() { return enabled && !CombatState.panic; }
    // hits 1 on the beat, then fades to 0
    static float beat() {
        if (!live() || beatAt == 0) return 0;
        float t = (System.nanoTime() - beatAt) / 1.0e9f;
        return t >= 0.6f ? 0 : (float) Math.exp(-7 * t);
    }
    // makes the effect lines chunkier on the beat
    public static float lineBoost() { return live() && boost ? 1 + (0.9f * beat() + 0.3f * energy) * intensity : 1; }
    public static int tint(int color) {
        if (!live() || !rainbow || energy <= 0) return color;
        return java.awt.Color.HSBtoRGB(beats * 0.13f, 0.6f, 1) & 0xFFFFFF;
    }
    static float fov() { return camera ? 1.8f * beat() * intensity : 0; }
    static boolean ringActive() {
        BURSTS.removeIf(b -> System.nanoTime() - b.born() > 500_000_000L);
        return live() && ring && (!HITS.isEmpty() || !BURSTS.isEmpty());
    }

    // puts the effect around where you stood when the beat hit
    static void renderRing(Vec3 me, Vec3 cam, float strength) {
        if (!ringActive()) { HITS.clear(); return; }
        for (Integer next; (next = HITS.poll()) != null; ) {
            int shape = next >= 0 ? next : style.equals("All") ? beats % 3 : STYLES.indexOf(style);
            if (BURSTS.size() >= 8) BURSTS.remove(0);
            BURSTS.add(new Burst(shape, me.x, me.y, me.z, System.nanoTime()));
        }
        Vector3fc side = Minecraft.getInstance().gameRenderer.mainCamera().leftVector();
        for (Burst b : BURSTS) {
            float t = Math.min(1, (System.nanoTime() - b.born()) / 5.0e8f);
            float x = (float) (b.x() - cam.x), y = (float) (b.y() - cam.y), z = (float) (b.z() - cam.z);
            float fade = (1 - t) * Math.min(1, intensity) * strength;
            switch (b.shape()) {
                case GUSTS -> KineticaFx.gusts(x, y + 0.1f, z, t, fade);
                case SHARDS -> KineticaFx.shards(x, y + 1, z, t, 0.8f, fade);
                case ARROWS -> KineticaFx.updraft(x, y, z, side, t, fade * 0.6f);
                default -> circle(x, y + 0.08f, z, 0.6f + 3 * (1 - (1 - t) * (1 - t)), fade);
            }
        }
    }
    private static void circle(float x, float y, float z, float radius, float fade) {
        for (int i = 0; i < 32; i++) {
            double a = i * Math.PI / 16, b = (i + 1) * Math.PI / 16;
            KineticaFx.glowLine(x + (float) Math.cos(a) * radius, y, z + (float) Math.sin(a) * radius,
                    x + (float) Math.cos(b) * radius, y, z + (float) Math.sin(b) * radius, 0xC58CFF, fade, 2);
        }
    }

    static void hud(GuiGraphicsExtractor g, int w, int h) {
        if (!live()) return;
        Lyrics.hud(g, w, h);
        Minecraft mc = Minecraft.getInstance();
        int color = tint(0xC58CFF);
        float pulse = beat() * Math.min(1.5f, intensity);
        if (edges && pulse > 0.03f) {
            for (int i = 0; i < 6; i++) {
                int c = (int) KineticaFx.clamp(pulse * (110 - i * 18), 0, 180) << 24 | color;
                g.fill(i * 3, 0, i * 3 + 3, h, c);
                g.fill(w - i * 3 - 3, 0, w - i * 3, h, c);
            }
        }
        String s = song;
        if (title && !s.isEmpty()) g.centeredText(mc.font, "\u266b " + shorten(s), w / 2, 4, 0xFF000000 | color);
        if (bars && energy > 0) {
            int left = w / 2 - HISTORY.length * 2;
            for (int i = 0; i < HISTORY.length; i++) {
                int tall = 1 + (int) (HISTORY[i] * 12);
                g.fill(left + i * 4, 28 - tall, left + i * 4 + 3, 28, 0xC0000000 | color);
            }
        }
    }
}
