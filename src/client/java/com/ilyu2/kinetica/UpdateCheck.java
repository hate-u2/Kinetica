package com.ilyu2.kinetica;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;

// Update notice: asks Modrinth once per launch and shows a popup on the title screen
public final class UpdateCheck {
    private static final String URL = "https://api.modrinth.com/v2/project/kinetica-hateu2/version"
            + "?loaders=%5B%22fabric%22%5D&game_versions=%5B%2226.3%22%5D";
    private static final Pattern VERSION = Pattern.compile(
            "\"version_number\"\\s*:\\s*\"[^\"0-9]*([0-9]+(?:\\.[0-9]+)*)");
    private static volatile String newer;   // set when Modrinth has something newer
    private static boolean shown;

    static void init() {
        String current;
        try (var in = UpdateCheck.class.getResourceAsStream("/kinetica-version.txt")) {
            if (in == null) return;
            current = new String(in.readAllBytes(), StandardCharsets.UTF_8).trim();
        } catch (java.io.IOException e) { return; }

        HttpRequest request = HttpRequest.newBuilder(URI.create(URL))
                .timeout(Duration.ofSeconds(8))
                .header("User-Agent", "hate-u2/Kinetica/" + current)
                .build();
        HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build()
                .sendAsync(request, HttpResponse.BodyHandlers.ofString())
                .thenAccept(response -> {
                    if (response.statusCode() == 200) newer = newest(response.body(), current);
                })
                .exceptionally(error -> {
                    System.out.println("[Kinetica] update check failed: " + error);
                    return null;
                });

        ClientTickEvents.END_CLIENT_TICK.register(UpdateCheck::tick);
    }

    // highest version in the reply that beats ours, or null
    static String newest(String json, String current) {
        String best = current, found = null;
        Matcher m = VERSION.matcher(json);
        while (m.find())
            if (compare(m.group(1), best) > 0) best = found = m.group(1);
        return found;
    }

    // number by number, so 5.0.14 beats 5.0.9
    static int compare(String a, String b) {
        String[] x = a.split("\\."), y = b.split("\\.");
        for (int i = 0; i < Math.max(x.length, y.length); i++) {
            int c = new java.math.BigInteger(i < x.length ? x[i] : "0")
                    .compareTo(new java.math.BigInteger(i < y.length ? y[i] : "0"));
            if (c != 0) return c;
        }
        return 0;
    }

    private static void tick(Minecraft mc) {
        if (shown || newer == null || mc.gui.overlay() != null || !(mc.gui.screen() instanceof TitleScreen)) return;
        shown = true;
        SystemToast.add(mc.gui.toastManager(), SystemToast.SystemToastId.PACK_LOAD_FAILURE,
                Component.literal("Kinetica update available"),
                Component.literal("Version " + newer + " is on Modrinth"));
    }
}
