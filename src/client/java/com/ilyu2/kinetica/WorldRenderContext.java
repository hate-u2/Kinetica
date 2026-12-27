package com.ilyu2.kinetica;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.LevelRenderState;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

// 26.3 has no immediate drawing: shapes are recorded here, then handed to the game in one go
public final class WorldRenderContext {
    private final LevelRenderContext context;
    private final Map<RenderType, Recorder> shapes = new LinkedHashMap<>();

    boolean plain;      // true keeps the normal pipeline, so dark colours stay visible

    private WorldRenderContext(LevelRenderContext context) { this.context = context; }

    static void register(Consumer<WorldRenderContext> renderer) {
        LevelRenderEvents.COLLECT_SUBMITS.register(context -> {
            WorldRenderContext wrapped = new WorldRenderContext(context);
            renderer.accept(wrapped);
            wrapped.flush();
        });
    }

    public PoseStack matrices() { return context.poseStack(); }
    LevelRenderState worldState() { return context.levelState(); }
    SubmitNodeCollector commandQueue() { return context.submitNodeCollector(); }
    Buffers consumers() { return type -> shapes.computeIfAbsent(type, t -> new Recorder()); }

    private void flush() {
        shapes.forEach((type, recorder) -> {
            if (recorder.points.isEmpty()) return;
            // with a shader pack on, draw effects as lightning so the pack treats them as glowing
            boolean glow = !plain && type == RenderTypes.debugQuads() && IrisCompat.shadersOn();
            // points are already transformed, so they're submitted with an identity pose
            commandQueue().submitCustomGeometry(new PoseStack(), glow ? RenderTypes.lightning() : type, (pose, out) -> {
                for (Point p : recorder.points) out.addVertex(p.x, p.y, p.z).setColor(p.color);
                if (!glow) return;
                // lightning only shows one side of a quad, so add the back side too
                for (int i = recorder.points.size() - 1; i >= 0; i--) {
                    Point p = recorder.points.get(i);
                    out.addVertex(p.x, p.y, p.z).setColor(p.color);
                }
            });
        });
    }

    interface Buffers { VertexConsumer getBuffer(RenderType type); }

    private static final class Point {
        final float x, y, z;
        int color = -1;
        Point(float x, float y, float z) { this.x = x; this.y = y; this.z = z; }
    }

    // only position and colour are kept, which is all debugQuads uses
    private static final class Recorder implements VertexConsumer {
        final List<Point> points = new ArrayList<>();

        @Override public VertexConsumer addVertex(float x, float y, float z) { points.add(new Point(x, y, z)); return this; }
        @Override public VertexConsumer setColor(int argb) { points.get(points.size() - 1).color = argb; return this; }
        @Override public VertexConsumer setColor(int r, int g, int b, int a) {
            return setColor((a & 255) << 24 | (r & 255) << 16 | (g & 255) << 8 | (b & 255));
        }
        @Override public VertexConsumer setUv(float u, float v) { return this; }
        @Override public VertexConsumer setUv1(int u, int v) { return this; }
        @Override public VertexConsumer setUv2(int u, int v) { return this; }
        @Override public VertexConsumer setUv3(float u, float v) { return this; }
        @Override public VertexConsumer setNormal(float x, float y, float z) { return this; }
        @Override public VertexConsumer setLineWidth(float width) { return this; }
    }
}
