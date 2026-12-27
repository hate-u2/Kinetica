package com.ilyu2.kinetica;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.*;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3fc;

// Lyrics: the words to your song, lit up in time with it
public final class Lyrics {
    // your lyric settings, saved with the other music settings
    static boolean enabled, nextLine = true;
    static final List<String> PLACES = List.of("Bottom", "Top", "Left");
    static final List<String> TIMING = List.of("-1s", "-0.5s", "On time", "+0.5s", "+1s");
    static String place = "Bottom", timing = "On time", color = "#C58CFF";
    static float size = 1, worldSize = 1, spread = 1;
    static final float NEAREST = 3, FARTHEST = 24;
    static float distance = 6;      // blocks
    static final List<String> VIEWS = List.of("World", "Both");
    static String view = "World";
    static boolean threeD;
    private static final List<Spot> SPOTS = new ArrayList<>();      // lines hanging in the world, newest last
    private static ClientLevel spotWorld;
    private static int placedCount;

    private static final class Spot {
        final long at; final String text;
        double x, y, z; long born, ended;      // ended is 0 while it's being sung
        int side;                              // -1 left, 1 right
        float far;                             // the distance it was hung at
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
        spot.side = placedCount++ % 2 == 0 ? -1 : 1;      // left, right, so they don't stack
        spot.born = System.nanoTime();
    }

    // holds the line in the same place in your view, no matter how you move or look
    private static void lock(Spot spot, Minecraft mc, Vec3 cam) {
        Camera eye = mc.gameRenderer.getMainCamera();
        Vector3fc front = eye.forwardVector(), up = eye.upVector(), left = eye.leftVector();
        // read every frame, so the sliders change the current line right away
        spot.far = distance;
        double turn = Math.toRadians(18 * spread) * spot.side;
        double ahead = Math.cos(turn) * distance, right = Math.sin(turn) * distance;
        double high = (spot.side < 0 ? 0.7 : 1.3) * (1 + spread) / 2 * distance / 6;      // above eye height
        spot.x = cam.x + front.x() * ahead + up.x() * high - left.x() * right;
        spot.y = cam.y + front.y() * ahead + up.y() * high - left.y() * right;
        spot.z = cam.z + front.z() * ahead + up.z() * high - left.z() * right;
    }

    // every line gets its own spot in the world and stays there
    static synchronized void world(WorldRenderContext ctx, PoseStack matrices, Vec3 cam) {
        Minecraft mc = Minecraft.getInstance();
        if (!threeD || spotWorld != mc.level) { SPOTS.clear(); spotWorld = mc.level; }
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

        Font font = mc.font;
        float beat = MusicFx.beat() * Math.min(1.5f, MusicFx.intensity);
        int main = MusicFx.tint(Integer.parseInt(color.substring(1), 16));
        Vector3fc side = mc.gameRenderer.getMainCamera().leftVector(), up = mc.gameRenderer.getMainCamera().upVector();

        // glowing lines first, text has to be drawn after them
        for (Spot o : SPOTS) {
            float x = (float) (o.x - cam.x), y = (float) (o.y - cam.y), z = (float) (o.z - cam.z);
            if (o != live) continue;
            float scale = scale(o, font, x, y, z);
            float half = font.width(o.text) * scale / 2, out = half + 4 * scale + 0.15f * beat, tall = 5 * scale;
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
            float x = (float) (o.x - cam.x), y = (float) (o.y - cam.y), z = (float) (o.z - cam.z);
            int wide = font.width(o.text);
            float start = -wide / 2f;
            face(matrices, mc, x, y, z, scale(o, font, x, y, z) * (o == live ? 1 + 0.06f * beat : 0.8f));
            if (o == live) {
                int cut = Math.round(o.text.length() * now.sung());
                if (cut > 0 && cut < o.text.length() && Character.isLowSurrogate(o.text.charAt(cut))) cut++;   // don't split emoji
                String done = o.text.substring(0, cut);
                text(ctx, matrices, font, done, start, -4, 0xFF000000 | main);
                text(ctx, matrices, font, o.text.substring(cut), start + font.width(done), -4, 0xC0FFFFFF);
                if (!now.next().isEmpty()) text(ctx, matrices, font, now.next(), -font.width(now.next()) / 2f, 10, 0x80000000 | main);
            } else {      // old lines fade out where they are
                int alpha = Math.round(180 * Math.min(1, (3 - (time - o.ended) / 1.0e9f) / 1.5f));      // holds, then fades
                if (alpha > 8) text(ctx, matrices, font, o.text, start, -4, alpha << 24 | main);
            }
            matrices.popPose();
        }
    }
    // full size from where it was hung, grows if you walk away so you can still read it
    private static float scale(Spot o, Font font, float x, float y, float z) {
        float away = (float) Math.sqrt(x * x + y * y + z * z);
        float base = Math.min(0.016f + 0.044f * worldSize, 10f * Math.max(1, worldSize) / Math.max(1, spread) / Math.max(1, font.width(o.text)));
        float pop = Math.min(1, 0.6f + (System.nanoTime() - o.born) / 3.0e8f);
        return base * KineticaFx.clamp(away / o.far, 0.4f, 8) * pop;
    }
    private static void face(PoseStack matrices, Minecraft mc, float x, float y, float z, float scale) {
        matrices.pushPose();
        matrices.translate(x, y, z);
        matrices.mulPose(mc.gameRenderer.getMainCamera().rotation());
        matrices.scale(scale, -scale, scale);
    }
    private static void text(WorldRenderContext ctx, PoseStack matrices, Font font, String words, float x, float y, int argb) {
        if (words.isEmpty()) return;
        font.drawInBatch(words, x, y, argb, true, matrices.last().pose(), ctx.consumers(),
            Font.DisplayMode.values()[1], 0, 0xF000F0);      // 1 is see-through, so walls don't eat your lyrics
    }

    static void hud(GuiGraphics g, int w, int h) {
        Now now = current();
        if (now == null || (threeD && view.equals("World"))) return;
        Font font = Minecraft.getInstance().font;
        float beat = MusicFx.beat() * Math.min(1.5f, MusicFx.intensity);
        int main = MusicFx.tint(Integer.parseInt(color.substring(1), 16));
        float scale = (0.9f + 2.0f * size) * (1 + 0.08f * beat);
        int wide = Math.max(1, font.width(now.text()));
        scale = Math.min(scale, w * (place.equals("Left") ? 0.4f : 0.8f) / wide);      // long lines shrink to fit
        float x = place.equals("Left") ? 14 + wide * scale / 2 : w / 2f;
        float y = place.equals("Top") ? 36 : place.equals("Left") ? h * 0.4f : h - 92 - 9 * scale;

        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(scale, scale);
        int left = -wide / 2;
        g.drawCenteredString(font, now.text(), 0, 0, 0x90FFFFFF);      // waiting to be sung
        int edge = left + Math.round(wide * now.sung());
        g.enableScissor(left - 1, -2, edge, 11);
        g.drawCenteredString(font, now.text(), 0, 0, 0xFF000000 | main);
        g.disableScissor();
        {      // arrowheads on both sides kick out on the beat
            int out = wide / 2 + 7 + Math.round(3 * beat);
            for (int row = 0; row < 7; row++) {
                int tip = 3 - Math.abs(row - 3), c = 0xFF000000 | main;
                g.fill(-out - tip - 2, row + 1, -out - tip, row + 2, c);
                g.fill(out + tip, row + 1, out + tip + 2, row + 2, c);
            }
        }
        // a thin bar fills as the line plays
        g.fill(left, 11, -left, 12, 0x40000000 | main);
        g.fill(left, 11, edge, 12, 0xFF000000 | main);
        g.pose().popMatrix();

        if (!now.next().isEmpty()) {
            float small = Math.min(scale * 0.7f, w * 0.4f / Math.max(1, font.width(now.next())));
            float nx = place.equals("Left") ? 14 + font.width(now.next()) * small / 2 : w / 2f;
            g.pose().pushMatrix();
            g.pose().translate(nx, y + 15 * scale);
            g.pose().scale(small, small);
            g.drawCenteredString(font, now.next(), 0, 0, 0x80000000 | main);
            g.pose().popMatrix();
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
        spread = KineticaFx.clamp(KineticaFx.num(p, "lyricsSpread"), 0, 2);
        try { distance = KineticaFx.clamp(Float.parseFloat(p.getProperty("lyricsDistance", "6").trim()), NEAREST, FARTHEST); }
        catch (NumberFormatException e) { distance = 6; }
        saved = p.getProperty("lyricsView", "");
        view = VIEWS.contains(saved) ? saved : "World";
        threeD = p.containsKey("lyrics3d") ? Boolean.parseBoolean(p.getProperty("lyrics3d")) : VIEWS.contains(saved);
    }
    static void save(Properties p) {
        p.setProperty("lyrics", "" + enabled); p.setProperty("lyricsNext", "" + nextLine);
        p.setProperty("lyricsPlace", place); p.setProperty("lyricsTiming", timing);
        p.setProperty("lyricsColor", color); p.setProperty("lyricsSize", "" + size);
        p.setProperty("lyricsView", view); p.setProperty("lyrics3d", "" + threeD); p.setProperty("lyricsWorldSize", "" + worldSize);
        p.setProperty("lyricsSpread", "" + spread); p.setProperty("lyricsDistance", "" + distance);
    }
}
