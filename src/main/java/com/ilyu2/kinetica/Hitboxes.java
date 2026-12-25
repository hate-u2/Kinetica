package com.ilyu2.kinetica;

import java.util.Properties;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.*;

// Hitboxes: draws boxes around other players and nothing else
public final class Hitboxes {
    // your hitbox settings, saved with the other effect settings
    static boolean enabled, music;
    static String color = "#FFFFFF";
    public static boolean drawing;      // stops the music effects from changing your own colour
    private static class_304 key;

    static void init() {
        key = KeyBindingHelper.registerKeyBinding(new class_304("key.kinetica.hitboxes",
            class_3675.class_307.field_1668, 72 /* H */,
            new class_304.class_11900(class_2960.method_60655("kinetica", "main"))));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (key.method_1436()) { enabled = !enabled; KineticaFx.saveConfig(); }
        });
        WorldRenderEvents.BEFORE_DEBUG_RENDER.register(Hitboxes::render);
    }

    private static void render(WorldRenderContext ctx) {
        class_310 mc = class_310.method_1551();
        // servers that hide debug info hide these too, same as the normal hitboxes
        if (!enabled || CombatState.panic || mc.field_1687 == null || mc.method_1555() || ctx.consumers() == null) return;
        class_243 cam = mc.field_1773.method_19418().method_71156();
        class_4587 matrices = ctx.matrices() != null ? ctx.matrices() : new class_4587();
        class_4587.class_4665 entry = matrices.method_23760();
        class_4588 buf = ctx.consumers().method_73477(class_12249.method_76023());
        float delta = mc.method_61966().method_60637(false);

        boolean beat = music && MusicFx.enabled;
        int rgb = beat ? java.awt.Color.HSBtoRGB(MusicFx.beatCount() * 0.13f, 0.6f, 1) : Integer.parseInt(color.substring(1), 16);
        float width = beat ? 1.5f + 2 * MusicFx.beat() : 1.5f;      // thicker on the beat

        drawing = true;
        for (class_742 player : mc.field_1687.method_18456()) {
            if (player.method_5767() || player.method_7325()) continue;      // never shows hidden players
            class_243 now = player.method_73189(), smooth = player.method_30950(delta);
            class_238 box = player.method_5829();
            double dx = smooth.field_1352 - now.field_1352 - cam.field_1352;
            double dy = smooth.field_1351 - now.field_1351 - cam.field_1351;
            double dz = smooth.field_1350 - now.field_1350 - cam.field_1350;
            float x1 = (float) (box.field_1323 + dx), y1 = (float) (box.field_1322 + dy), z1 = (float) (box.field_1321 + dz);
            float x2 = (float) (box.field_1320 + dx), y2 = (float) (box.field_1325 + dy), z2 = (float) (box.field_1324 + dz);
            // skip your own box when the camera is inside it
            if (player == mc.field_1724 && x1 < 0 && x2 > 0 && y1 < 0 && y2 > 0 && z1 < 0 && z2 > 0) continue;
            float[] xs = {x1, x2}, ys = {y1, y2}, zs = {z1, z2};
            for (int a = 0; a < 2; a++) {
                for (int b = 0; b < 2; b++) {
                    line(buf, entry, x1, ys[a], zs[b], x2, ys[a], zs[b], rgb, width);
                    line(buf, entry, xs[a], y1, zs[b], xs[a], y2, zs[b], rgb, width);
                    line(buf, entry, xs[a], ys[b], z1, xs[a], ys[b], z2, rgb, width);
                }
            }
        }
        drawing = false;
    }
    private static void line(class_4588 buf, class_4587.class_4665 entry, float x1, float y1, float z1,
                             float x2, float y2, float z2, int rgb, float width) {
        KineticaClient.drawWorldLine(buf, entry.method_23761(), entry, x1, y1, z1, x2, y2, z2,
            rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, 255, width);
    }

    static void load(Properties p) {
        enabled = Boolean.parseBoolean(p.getProperty("hitboxes"));
        music = Boolean.parseBoolean(p.getProperty("hitboxMusic"));
        String saved = MotionBlur.hex(p.getProperty("hitboxColor"));
        color = saved.isEmpty() ? "#FFFFFF" : saved;
    }
    static void save(Properties p) {
        p.setProperty("hitboxes", "" + enabled); p.setProperty("hitboxMusic", "" + music);
        p.setProperty("hitboxColor", color);
    }
}
