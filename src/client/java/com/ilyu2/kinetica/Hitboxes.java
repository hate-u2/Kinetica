package com.ilyu2.kinetica;

import java.util.Properties;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

// Hitboxes: draws boxes around other players and nothing else
public final class Hitboxes {
    // your hitbox settings, saved with the other effect settings
    static boolean enabled, music;
    static String color = "#FFFFFF";
    public static boolean drawing;      // stops the music effects from changing your own colour
    private static KeyMapping key;

    static void init() {
        key = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.kinetica.hitboxes",
            InputConstants.Type.KEYBOARD, InputConstants.KEY_H,
            new KeyMapping.Category(Identifier.fromNamespaceAndPath("kinetica", "main"))));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (key.consumeClick()) { enabled = !enabled; KineticaFx.saveConfig(); }
        });
        WorldRenderEvents.BEFORE_DEBUG_RENDER.register(Hitboxes::render);
    }

    private static void render(WorldRenderContext ctx) {
        Minecraft mc = Minecraft.getInstance();
        // servers that hide debug info hide these too, same as the normal hitboxes
        if (!enabled || CombatState.panic || mc.level == null || mc.showOnlyReducedInfo() || ctx.consumers() == null) return;
        Vec3 cam = mc.gameRenderer.mainCamera().position();
        PoseStack matrices = ctx.matrices() != null ? ctx.matrices() : new PoseStack();
        PoseStack.Pose entry = matrices.last();
        VertexConsumer buf = ctx.consumers().getBuffer(RenderTypes.debugQuads());
        float delta = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);

        boolean beat = music && MusicFx.enabled;
        int rgb = beat ? java.awt.Color.HSBtoRGB(MusicFx.beatCount() * 0.13f, 0.6f, 1) : Integer.parseInt(color.substring(1), 16);
        float width = beat ? 1.5f + 2 * MusicFx.beat() : 1.5f;      // thicker on the beat

        drawing = true;
        for (AbstractClientPlayer player : mc.level.players()) {
            if (player.isInvisible() || player.isSpectator()) continue;      // never shows hidden players
            Vec3 now = player.position(), smooth = player.getPosition(delta);
            AABB box = player.getBoundingBox();
            double dx = smooth.x - now.x - cam.x;
            double dy = smooth.y - now.y - cam.y;
            double dz = smooth.z - now.z - cam.z;
            float x1 = (float) (box.minX + dx), y1 = (float) (box.minY + dy), z1 = (float) (box.minZ + dz);
            float x2 = (float) (box.maxX + dx), y2 = (float) (box.maxY + dy), z2 = (float) (box.maxZ + dz);
            // skip your own box when the camera is inside it
            if (player == mc.player && x1 < 0 && x2 > 0 && y1 < 0 && y2 > 0 && z1 < 0 && z2 > 0) continue;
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
    private static void line(VertexConsumer buf, PoseStack.Pose entry, float x1, float y1, float z1,
                             float x2, float y2, float z2, int rgb, float width) {
        KineticaClient.drawWorldLine(buf, entry.pose(), entry, x1, y1, z1, x2, y2, z2,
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
