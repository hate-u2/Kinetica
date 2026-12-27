package com.ilyu2.kinetica;

import java.lang.reflect.Method;
import net.fabricmc.loader.api.FabricLoader;

// asks Iris whether a shader pack is on
// uses reflection so Kinetica still builds and runs without Iris
final class IrisCompat {
    private static final Method IN_USE;
    private static final Object API;

    static {
        Method inUse = null;
        Object api = null;
        if (FabricLoader.getInstance().isModLoaded("iris")) {
            try {
                Class<?> type = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
                api = type.getMethod("getInstance").invoke(null);
                inUse = type.getMethod("isShaderPackInUse");
            } catch (ReflectiveOperationException | LinkageError e) {
                org.slf4j.LoggerFactory.getLogger("kinetica").warn("Could not reach the Iris API", e);
            }
        }
        IN_USE = inUse;
        API = api;
    }

    static boolean shadersOn() {
        if (IN_USE == null) return false;
        try {
            return (Boolean) IN_USE.invoke(API);
        } catch (ReflectiveOperationException e) {
            return false;
        }
    }
}
