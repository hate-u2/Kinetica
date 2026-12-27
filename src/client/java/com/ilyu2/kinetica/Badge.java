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
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.multiplayer.ProfileKeyPairManager;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.ProfilePublicKey;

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
    private static volatile long nextPing;
    private static long nextAsk, recheck;
    private static volatile int pingFails;
    private static volatile String lastLookup = "";      // so the log only says something when it changes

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

    private static void tick(Minecraft mc) {
        ClientPacketListener net = mc.getConnection();
        if (server.isEmpty() || net == null) {
            connection = null; USERS.clear(); KNOWN.clear();
            return;
        }
        long now = System.currentTimeMillis();
        if (net != connection) {          // just joined
            connection = net; KNOWN.clear(); nextAsk = now + 3000; recheck = now + 20_000;
        }
        // always sign in, so others can see your badge even when you hide badges
        if (now >= nextPing) { nextPing = now + PING_EVERY; ping(mc); }
        if (!enabled) {                   // hidden: no need to send the tab list
            connection = null; USERS.clear(); KNOWN.clear();
            return;
        }

        List<UUID> online = new ArrayList<>();
        for (PlayerInfo entry : net.getListedOnlinePlayers()) online.add(entry.getProfile().id());
        if (KNOWN.addAll(online)) {       // someone new: ask soon, and once more in case their ping was late
            nextAsk = Math.min(nextAsk, now + 3000); recheck = now + 20_000;
        }
        if (now >= nextAsk || (recheck != 0 && now >= recheck)) {
            if (now >= recheck) recheck = 0;
            nextAsk = now + ASK_EVERY;
            for (int from = 0; from < Math.min(1000, online.size()); from += 200)     // 200 at a time on big servers
                ask(List.copyOf(online.subList(from, Math.min(from + 200, online.size()))));
        }
    }

    private static void ping(Minecraft mc) {
        UUID id = mc.getUser().getProfileId();
        ProfileKeyPairManager keys = profileKeys(mc);
        if (id == null || keys == null) { retryPing("no account id or profile keys"); return; }
        keys.prepareKeyPair().thenAcceptAsync(found -> found.ifPresentOrElse(pair -> {
            try {
                ProfilePublicKey.Data data = pair.publicKey().data();
                String host = URI.create(server).getAuthority();
                post("/ping", pingBody(host, id, pair.privateKey(), data.key(), data.expiresAt().toEpochMilli(),
                        data.keySignature(), System.currentTimeMillis())).whenComplete((response, error) -> {
                    if (error != null) retryPing("could not reach server: " + error);
                    else if (response.statusCode() / 100 != 2) retryPing("HTTP " + response.statusCode() + " " + response.body());
                    else {
                        if (pingFails != 0) log("ping works again");
                        pingFails = 0;
                    }
                });
            } catch (GeneralSecurityException e) {
                retryPing("sign-in failed: " + e);
            }
        }, () -> retryPing("this launcher/account has no profile keys")));
    }

    // No Chat Reports makes the normal getter return no keys, so read the field itself.
    // This is only for the badge sign-in, chat signing is left as it is.
    private static ProfileKeyPairManager profileKeys(Minecraft mc) {
        try {
            for (java.lang.reflect.Field field : Minecraft.class.getDeclaredFields()) {
                if (field.getType() != ProfileKeyPairManager.class) continue;
                field.setAccessible(true);
                return (ProfileKeyPairManager) field.get(mc);
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            log("could not read profile keys: " + e);
        }
        return mc.getProfileKeyPairManager();
    }

    private static void retryPing(String why) {
        // 30s, 1m, 2m, then every 4m, so a broken setup doesn't fill your log
        long wait = Math.min(PING_EVERY, 30_000L << Math.min(3, pingFails++));
        nextPing = System.currentTimeMillis() + wait;
        if (pingFails <= 4) log("ping failed, retrying in " + wait / 1000 + "s: " + why);
    }

    private static void log(String text) { System.out.println("[Kinetica] badge " + text); }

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
        for (UUID id : online) ids.add(plain(id));
        Object asked = connection;
        post("/lookup", ids.toString()).whenComplete((response, error) -> {
            if (error != null) { lookupProblem("could not reach server: " + error); return; }
            if (response.statusCode() != 200) { lookupProblem("HTTP " + response.statusCode() + " " + response.body()); return; }
            if (asked != connection) return;
            lastLookup = "";
            Set<UUID> found = new HashSet<>();
            for (Matcher m = ID.matcher(response.body()); m.find(); ) found.add(dashed(m.group(1)));
            for (UUID id : online) if (!found.contains(id)) USERS.remove(id);   // only forget the ones we asked about
            USERS.addAll(found);
        });
    }

    private static void lookupProblem(String why) {
        if (!why.equals(lastLookup)) log("lookup failed: " + why);
        lastLookup = why;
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
    public static Component decorate(UUID id, Component name) {
        if (!enabled || name == null || !(USERS.contains(id) || isMe(id))) return name;
        return Component.empty()
                .append(icon())
                .append(Component.literal(" "))
                .append(name);
    }
    static Component icon() {
        Style style = Style.EMPTY
                .withFont(new FontDescription.Resource(Identifier.fromNamespaceAndPath("kinetica", "badge")))
                .withColor(0xFFFFFF);       // keep the icon's own colours on coloured text
        return Component.literal("\uE000").setStyle(style);
    }

    // "Kinetica <version>" with the icon, shown in the settings menu whatever the toggle says
    static Component title() {
        String version = "";
        try (InputStream in = Badge.class.getResourceAsStream("/kinetica-version.txt")) {
            if (in != null) version = new String(in.readAllBytes(), StandardCharsets.UTF_8).trim();
        } catch (IOException ignored) { }
        return Component.literal("Kinetica " + version + " ").append(icon());
    }

    private static boolean isMe(UUID id) {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && id.equals(mc.player.getUUID());
    }

    static void load(Properties p) { enabled = KineticaFx.bool(p, "badge"); }
    static void save(Properties p) { p.setProperty("badge", "" + enabled); }
}
