package com.ilyu2.kinetica;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.*;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.*;
import org.joml.Vector3fc;

// Lyrics: the words to your song, lit up in time with it
public final class Lyrics {
    // your lyric settings, saved with the other music settings
    static boolean enabled, nextLine = true;
    static final List<String> PLACES = List.of("Bottom", "Top", "Left");
    static final List<String> TIMING = List.of("-1s", "-0.5s", "On time", "+0.5s", "+1s");
    static String place = "Bottom", timing = "On time", color = "#C58CFF";
    static float size = 1, worldSize = 1;
    static final List<String> VIEWS = List.of("World", "Both");
    static String view = "World";
    static boolean threeD;
    private static final List<Spot> SPOTS = new ArrayList<>();      // lines hanging in the world, newest last
    private static class_638 spotWorld;
    private static int placedCount;

    private static final class Spot {
        final long at; final String text;
        double x, y, z; long born, ended;      // ended is 0 while it's being sung
        double ahead, right, high;             // its spot in your view while it's locked
        Spot(long at, String text) { this.at = at; this.text = text; }
    }

    private static volatile List<LyricText.Line> lines = List.of();
    private static volatile String status = "Waiting for a song", song = "";
    private static long position, length, heard;      // where the song is, and when we were told
    private static boolean playing;
    private static HttpClient web;

    // the helper calls this twice a second
    static synchronized void now(long pos, long duration, boolean isPlaying, String artist, String title) {
        position = pos; length = duration; playing = isPlaying; heard = System.nanoTime();
        if (!enabled) return;
        String[] name = LyricText.clean(artist, title);
        if (name[0].isEmpty() || name[1].isEmpty() || duration <= 0) {
            clear();
            status = name[1].isEmpty() ? "Waiting for a song" : "Your player doesn't share enough to find lyrics";
            return;
        }
        String key = name[0] + "\n" + name[1] + "\n" + duration / 1000;
        if (!key.equals(song)) { song = key; fetch(key, name[0], name[1], duration / 1000.0); }
    }

    // asks lrclib.net once for each new song
    private static void fetch(String key, String artist, String title, double seconds) {
        lines = List.of();
        status = "Looking for lyrics...";
        if (web == null) web = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
        String url = "https://lrclib.net/api/search?track_name=" + URLEncoder.encode(title, StandardCharsets.UTF_8)
                + "&artist_name=" + URLEncoder.encode(artist, StandardCharsets.UTF_8);
        HttpRequest request = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(15))
                .header("User-Agent", "Kinetica (https://github.com/hate-u2/Kinetica)").build();
        web.sendAsync(request, HttpResponse.BodyHandlers.ofString()).whenComplete((reply, error) -> {
            synchronized (Lyrics.class) {
                if (!key.equals(song)) return;      // you already skipped to another song
                if (error != null || reply.statusCode() != 200) { status = "Couldn't reach the lyrics site"; return; }
                String found = LyricText.pick(reply.body(), seconds);
                lines = found == null ? List.of() : LyricText.lines(found);
                status = lines.isEmpty() ? "No timed lyrics for this song" : "Lyrics found";
            }
        });
    }

    static synchronized void clear() { lines = List.of(); song = ""; SPOTS.clear(); status = "Waiting for a song"; }
    static String statusText() {
        if (!enabled) return "Lyrics off";
        return MusicFx.enabled ? status : "Turn Music on first";
    }

    private record Now(String text, float sung, String next, long at) { }

    // the line being sung right now, or null when there's nothing to show
    private static Now current() {
        List<LyricText.Line> all = lines;
        if (!enabled || all.isEmpty()) return null;
        long at, told;
        synchronized (Lyrics.class) {
            told = System.nanoTime() - heard;
            at = position + (playing ? told / 1_000_000 : 0);
        }
        if (told > 5_000_000_000L) return null;      // the helper went quiet
        at += (TIMING.indexOf(timing) - 2) * 500L;      // + shows the words sooner

        int i = -1;
        while (i + 1 < all.size() && all.get(i + 1).at() <= at) i++;
        if (i < 0 || all.get(i).text().isEmpty()) return null;      // intro or a break
        LyricText.Line line = all.get(i);
        long end = i + 1 < all.size() ? all.get(i + 1).at() : line.at() + 5000;
        // words light up left to right, long gaps don't slow them down
        float sung = KineticaFx.clamp((at - line.at()) / (float) Math.min(end - line.at(), 6000), 0, 1);
        return new Now(line.text(), sung, nextLine && i + 1 < all.size() ? all.get(i + 1).text() : "", line.at());
    }

    static boolean inWorld() { return MusicFx.enabled && threeD && (!SPOTS.isEmpty() || current() != null); }

    // picks a spot a little ahead of you, up and to one side
    private static void place(Spot spot) {
        double turn = Math.toRadians(placedCount++ % 2 == 0 ? -18 : 18);      // left, right, so they don't stack
        spot.ahead = Math.cos(turn) * 6;
        spot.right = Math.sin(turn) * 6;
        spot.high = turn < 0 ? 0.7 : 1.3;      // above eye height
        spot.born = System.nanoTime();
    }

    // holds the line in the same place in your view, no matter how you move or look
    private static void lock(Spot spot, class_310 mc, class_243 cam) {
        class_4184 eye = mc.field_1773.method_19418();
        Vector3fc front = eye.method_19335(), up = eye.method_19336(), left = eye.method_35689();
        spot.x = cam.field_1352 + front.x() * spot.ahead + up.x() * spot.high - left.x() * spot.right;
        spot.y = cam.field_1351 + front.y() * spot.ahead + up.y() * spot.high - left.y() * spot.right;
        spot.z = cam.field_1350 + front.z() * spot.ahead + up.z() * spot.high - left.z() * spot.right;
    }

    // every line gets its own spot in the world and stays there
    static synchronized void world(WorldRenderContext ctx, class_4587 matrices, class_243 cam) {
        class_310 mc = class_310.method_1551();
        if (!threeD || spotWorld != mc.field_1687) { SPOTS.clear(); spotWorld = mc.field_1687; }
        if (!threeD) return;
        Now now = current();
        long time = System.nanoTime();
        Spot live = SPOTS.isEmpty() ? null : SPOTS.get(SPOTS.size() - 1);
        if (live != null && live.ended != 0) live = null;
        if (live != null && (now == null || now.at() != live.at)) { live.ended = time; live = null; }
        if (live == null && now != null) {
            live = new Spot(now.at(), now.text());
            place(live);
            SPOTS.add(live);
        }
        // once the line is done it stops being locked and stays where it last was
        if (live != null) lock(live, mc, cam);
        SPOTS.removeIf(o -> o.ended != 0 && time - o.ended > 3_000_000_000L);
        while (SPOTS.size() > 4) SPOTS.remove(0);

        class_327 font = mc.field_1772;
        float beat = MusicFx.beat() * Math.min(1.5f, MusicFx.intensity);
        int main = MusicFx.tint(Integer.parseInt(color.substring(1), 16));
        Vector3fc side = mc.field_1773.method_19418().method_35689(), up = mc.field_1773.method_19418().method_19336();

        // glowing lines first, text has to be drawn after them
        for (Spot o : SPOTS) {
            float x = (float) (o.x - cam.field_1352), y = (float) (o.y - cam.field_1351), z = (float) (o.z - cam.field_1350);
            if (o != live) continue;
            float scale = scale(o, font, x, y, z);
            float half = font.method_1727(o.text) * scale / 2, out = half + 4 * scale + 0.15f * beat, tall = 5 * scale;
            for (int dir = -1; dir <= 1; dir += 2) {
                float tipX = x + side.x() * (out + tall) * dir, tipY = y + side.y() * (out + tall) * dir, tipZ = z + side.z() * (out + tall) * dir;
                for (int half2 = -1; half2 <= 1; half2 += 2)
                    KineticaFx.glowLine(x + side.x() * out * dir + up.x() * tall * half2, y + side.y() * out * dir + up.y() * tall * half2,
                            z + side.z() * out * dir + up.z() * tall * half2, tipX, tipY, tipZ, main, 1, 3);
            }
            // underline fills as the line is sung, side points left so it starts at +half
            float low = -7 * scale, end = half - 2 * half * now.sung();
            KineticaFx.glowLine(x + side.x() * half + up.x() * low, y + side.y() * half + up.y() * low, z + side.z() * half + up.z() * low,
                    x + side.x() * end + up.x() * low, y + side.y() * end + up.y() * low, z + side.z() * end + up.z() * low, main, 1, 2.5f);
        }

        for (Spot o : SPOTS) {
            float x = (float) (o.x - cam.field_1352), y = (float) (o.y - cam.field_1351), z = (float) (o.z - cam.field_1350);
            int wide = font.method_1727(o.text);
            float start = -wide / 2f;
            face(matrices, mc, x, y, z, scale(o, font, x, y, z) * (o == live ? 1 + 0.06f * beat : 0.8f));
            if (o == live) {
                int cut = Math.round(o.text.length() * now.sung());
                if (cut > 0 && cut < o.text.length() && Character.isLowSurrogate(o.text.charAt(cut))) cut++;   // don't split emoji
                String done = o.text.substring(0, cut);
                text(ctx, matrices, font, done, start, -4, 0xFF000000 | main);
                text(ctx, matrices, font, o.text.substring(cut), start + font.method_1727(done), -4, 0xC0FFFFFF);
                if (!now.next().isEmpty()) text(ctx, matrices, font, now.next(), -font.method_1727(now.next()) / 2f, 10, 0x80000000 | main);
            } else {      // old lines fade out where they are
                int alpha = Math.round(180 * Math.min(1, (3 - (time - o.ended) / 1.0e9f) / 1.5f));      // holds, then fades
                if (alpha > 8) text(ctx, matrices, font, o.text, start, -4, alpha << 24 | main);
            }
            matrices.method_22909();
        }
    }
    // grows with distance, so it reads the same near or far
    private static float scale(Spot o, class_327 font, float x, float y, float z) {
        float away = (float) Math.sqrt(x * x + y * y + z * z);
        float base = Math.min(0.016f + 0.044f * worldSize, 10f * Math.max(1, worldSize) / Math.max(1, font.method_1727(o.text)));
        float pop = Math.min(1, 0.6f + (System.nanoTime() - o.born) / 3.0e8f);
        return base * KineticaFx.clamp(away / 6, 0.4f, 8) * pop;
    }
    private static void face(class_4587 matrices, class_310 mc, float x, float y, float z, float scale) {
        matrices.method_22903();
        matrices.method_46416(x, y, z);
        matrices.method_22907(mc.field_1773.method_19418().method_23767());
        matrices.method_22905(scale, -scale, scale);
    }
    private static void text(WorldRenderContext ctx, class_4587 matrices, class_327 font, String words, float x, float y, int argb) {
        if (words.isEmpty()) return;
        font.method_27521(words, x, y, argb, true, matrices.method_23760().method_23761(), ctx.consumers(),
            class_327.class_6415.values()[1], 0, 0xF000F0);      // 1 is see-through, so walls don't eat your lyrics
    }

    static void hud(class_332 g, int w, int h) {
        Now now = current();
        if (now == null || (threeD && view.equals("World"))) return;
        class_327 font = class_310.method_1551().field_1772;
        float beat = MusicFx.beat() * Math.min(1.5f, MusicFx.intensity);
        int main = MusicFx.tint(Integer.parseInt(color.substring(1), 16));
        float scale = (0.9f + 2.0f * size) * (1 + 0.08f * beat);
        int wide = Math.max(1, font.method_1727(now.text()));
        scale = Math.min(scale, w * (place.equals("Left") ? 0.4f : 0.8f) / wide);      // long lines shrink to fit
        float x = place.equals("Left") ? 14 + wide * scale / 2 : w / 2f;
        float y = place.equals("Top") ? 36 : place.equals("Left") ? h * 0.4f : h - 92 - 9 * scale;

        g.method_51448().pushMatrix();
        g.method_51448().translate(x, y);
        g.method_51448().scale(scale, scale);
        int left = -wide / 2;
        g.method_25300(font, now.text(), 0, 0, 0x90FFFFFF);      // waiting to be sung
        int edge = left + Math.round(wide * now.sung());
        g.method_44379(left - 1, -2, edge, 11);
        g.method_25300(font, now.text(), 0, 0, 0xFF000000 | main);
        g.method_44380();
        {      // arrowheads on both sides kick out on the beat
            int out = wide / 2 + 7 + Math.round(3 * beat);
            for (int row = 0; row < 7; row++) {
                int tip = 3 - Math.abs(row - 3), c = 0xFF000000 | main;
                g.method_25294(-out - tip - 2, row + 1, -out - tip, row + 2, c);
                g.method_25294(out + tip, row + 1, out + tip + 2, row + 2, c);
            }
        }
        // a thin bar fills as the line plays
        g.method_25294(left, 11, -left, 12, 0x40000000 | main);
        g.method_25294(left, 11, edge, 12, 0xFF000000 | main);
        g.method_51448().popMatrix();

        if (!now.next().isEmpty()) {
            float small = Math.min(scale * 0.7f, w * 0.4f / Math.max(1, font.method_1727(now.next())));
            float nx = place.equals("Left") ? 14 + font.method_1727(now.next()) * small / 2 : w / 2f;
            g.method_51448().pushMatrix();
            g.method_51448().translate(nx, y + 15 * scale);
            g.method_51448().scale(small, small);
            g.method_25300(font, now.next(), 0, 0, 0x80000000 | main);
            g.method_51448().popMatrix();
        }
    }

    static void load(Properties p) {
        enabled = Boolean.parseBoolean(p.getProperty("lyrics"));
        nextLine = KineticaFx.bool(p, "lyricsNext");
        String saved = p.getProperty("lyricsPlace", "");
        place = PLACES.contains(saved) ? saved : "Bottom";
        saved = p.getProperty("lyricsTiming", "");
        timing = TIMING.contains(saved) ? saved : "On time";
        saved = MotionBlur.hex(p.getProperty("lyricsColor"));
        color = saved.isEmpty() ? "#C58CFF" : saved;
        size = KineticaFx.clamp(KineticaFx.num(p, "lyricsSize"), 0, 2);
        worldSize = KineticaFx.clamp(KineticaFx.num(p, "lyricsWorldSize"), 0, 2);
        saved = p.getProperty("lyricsView", "");
        view = VIEWS.contains(saved) ? saved : "World";
        threeD = p.containsKey("lyrics3d") ? Boolean.parseBoolean(p.getProperty("lyrics3d")) : VIEWS.contains(saved);
    }
    static void save(Properties p) {
        p.setProperty("lyrics", "" + enabled); p.setProperty("lyricsNext", "" + nextLine);
        p.setProperty("lyricsPlace", place); p.setProperty("lyricsTiming", timing);
        p.setProperty("lyricsColor", color); p.setProperty("lyricsSize", "" + size);
        p.setProperty("lyricsView", view); p.setProperty("lyrics3d", "" + threeD); p.setProperty("lyricsWorldSize", "" + worldSize);
    }
}
