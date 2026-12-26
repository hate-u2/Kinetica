package com.ilyu2.kinetica;

import java.io.*;
import java.net.URI;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.*;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.*;

// Badge: shows the Kinetica icon next to players who are also using Kinetica
public final class Badge {
    static boolean enabled = true;
    private static final long PING_EVERY = 240_000, ASK_EVERY = 120_000;
    private static final Pattern ID = Pattern.compile("\"([0-9a-f]{32})\"");
    private static final Set<UUID> USERS = ConcurrentHashMap.newKeySet();
    private static final Set<UUID> KNOWN = new HashSet<>();       // players already seen on the tab list
    private static String server = "";
    private static HttpClient http;
    private static Object connection;
    private static long nextPing, nextAsk, recheck;

    static void init() {
        server = readServer();
        ClientTickEvents.END_CLIENT_TICK.register(Badge::tick);
    }

    // the address lives in kinetica-badge-url.txt inside the mod
    private static String readServer() {
        try (InputStream in = Badge.class.getResourceAsStream("/kinetica-badge-url.txt")) {
            if (in == null) return "";
            for (String line : new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\n")) {
                line = line.trim();
                if (line.startsWith("https://")) return line.replaceAll("/+$", "");
            }
        } catch (IOException ignored) { }
        return "";
    }

    private static void tick(class_310 mc) {
        class_634 net = mc.method_1562();
        if (!enabled || server.isEmpty() || net == null) {       // off means nothing gets sent at all
            connection = null; USERS.clear(); KNOWN.clear();
            return;
        }
        long now = System.currentTimeMillis();
        if (net != connection) {          // just joined
            connection = net; KNOWN.clear(); nextAsk = now + 3000; recheck = now + 20_000;
        }
        if (now >= nextPing) { nextPing = now + PING_EVERY; ping(mc); }

        List<UUID> online = new ArrayList<>();
        for (class_640 entry : net.method_45732()) online.add(entry.method_2966().id());
        if (KNOWN.addAll(online)) {       // someone new: ask soon, and once more in case their ping was late
            nextAsk = Math.min(nextAsk, now + 3000); recheck = now + 20_000;
        }
        if (now >= nextAsk || (recheck != 0 && now >= recheck)) {
            if (now >= recheck) recheck = 0;
            nextAsk = now + ASK_EVERY;
            ask(online);
        }
    }

    private static void ping(class_310 mc) {
        UUID id = mc.method_1548().method_44717();
        class_7853 keys = mc.method_43590();
        if (id == null || keys == null) return;
        keys.method_46522().thenAcceptAsync(found -> found.ifPresent(pair -> {
            try {
                class_7428.class_7443 data = pair.comp_742().comp_767();
                String host = URI.create(server).getAuthority();
                post("/ping", pingBody(host, id, pair.comp_741(), data.comp_770(), data.comp_769().toEpochMilli(),
                        data.comp_771(), System.currentTimeMillis()));
            } catch (GeneralSecurityException e) {
                System.out.println("[Kinetica] badge sign-in failed: " + e);
            }
        }));
    }

    // proves which account this is without ever sending your login token
    static String pingBody(String host, UUID id, PrivateKey key, PublicKey publicKey, long expiresAt, byte[] keySignature,
            long time) throws GeneralSecurityException {
        String uuid = plain(id);
        Signature signer = Signature.getInstance("SHA256withRSA");
        signer.initSign(key);
        signer.update(("kinetica-badge-v1\n" + host + "\n" + uuid + "\n" + time).getBytes(StandardCharsets.UTF_8));
        Base64.Encoder base64 = Base64.getEncoder();
        return "{\"uuid\":\"" + uuid + "\",\"publicKey\":\"" + base64.encodeToString(publicKey.getEncoded())
                + "\",\"keySignature\":\"" + base64.encodeToString(keySignature)
                + "\",\"signature\":\"" + base64.encodeToString(signer.sign())
                + "\",\"expiresAt\":" + expiresAt + ",\"time\":" + time + "}";
    }

    private static void ask(List<UUID> online) {
        if (online.isEmpty()) return;
        StringJoiner ids = new StringJoiner("\",\"", "{\"uuids\":[\"", "\"]}");
        for (UUID id : online.subList(0, Math.min(200, online.size()))) ids.add(plain(id));
        Object asked = connection;
        post("/lookup", ids.toString()).thenAccept(response -> {
            if (response.statusCode() != 200 || asked != connection) return;
            Set<UUID> found = new HashSet<>();
            for (Matcher m = ID.matcher(response.body()); m.find(); ) found.add(dashed(m.group(1)));
            USERS.retainAll(found);
            USERS.addAll(found);
        });
    }

    private static java.util.concurrent.CompletableFuture<HttpResponse<String>> post(String path, String body) {
        if (http == null) http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
        HttpRequest request = HttpRequest.newBuilder(URI.create(server + path)).timeout(Duration.ofSeconds(8))
                .header("Content-Type", "application/json").POST(HttpRequest.BodyPublishers.ofString(body)).build();
        return http.sendAsync(request, HttpResponse.BodyHandlers.ofString());
    }

    private static String plain(UUID id) { return id.toString().replace("-", ""); }
    private static UUID dashed(String s) {
        return UUID.fromString(s.substring(0, 8) + "-" + s.substring(8, 12) + "-" + s.substring(12, 16) + "-"
                + s.substring(16, 20) + "-" + s.substring(20));
    }

    // puts the icon in front of a name, you always see your own
    public static class_2561 decorate(UUID id, class_2561 name) {
        if (!enabled || name == null || !(USERS.contains(id) || isMe(id))) return name;
        class_2583 icon = class_2583.field_24360
                .method_27704(new class_11719.class_11721(class_2960.method_60655("kinetica", "badge")))
                .method_36139(0xFFFFFF);       // keep the icon's own colours on coloured names
        return class_2561.method_43473()
                .method_10852(class_2561.method_43470("\uE000").method_10862(icon))
                .method_10852(class_2561.method_43470(" "))
                .method_10852(name);
    }
    private static boolean isMe(UUID id) {
        class_310 mc = class_310.method_1551();
        return mc.field_1724 != null && id.equals(mc.field_1724.method_5667());
    }

    static void load(Properties p) { enabled = KineticaFx.bool(p, "badge"); }
    static void save(Properties p) { p.setProperty("badge", "" + enabled); }
}
