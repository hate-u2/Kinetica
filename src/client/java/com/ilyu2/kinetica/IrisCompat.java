package com.ilyu2.kinetica;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

// Iris shader packs only draw the pipelines they know about, and ours (debug quads) isn't one of them
// this tells Iris to draw it with the pack's "basic" program
// uses reflection so Kinetica still builds and runs without Iris
final class IrisCompat {
    private static final Logger LOG = LoggerFactory.getLogger("kinetica");

    static void init() {
        if (!FabricLoader.getInstance().isModLoaded("iris")) return;
        try {
            Class<?> api = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
            Class<?> program = Class.forName("net.irisshaders.iris.api.v0.IrisProgram");
            Object basic = program.getField("BASIC").get(null);
            api.getMethod("assignPipeline", RenderPipeline.class, program)
                .invoke(api.getMethod("getInstance").invoke(null), RenderTypes.debugQuads().pipeline(), basic);
        } catch (ReflectiveOperationException | LinkageError e) {
            // also lands here if another mod already assigned this pipeline, which is fine
            LOG.warn("Could not register Kinetica's effects with Iris", e);
        }
    }
}
