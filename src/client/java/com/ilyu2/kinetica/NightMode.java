package com.ilyu2.kinetica;

import java.util.Properties;

// Night toggle: your sky stays at midnight, the server doesn't change
public final class NightMode {
    public static boolean enabled;

    static void load(Properties p) { enabled = Boolean.parseBoolean(p.getProperty("permanentNight")); }
    static void save(Properties p) { p.setProperty("permanentNight", "" + enabled); }
}
