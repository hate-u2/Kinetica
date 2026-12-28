package com.ilyu2.kinetica;

import java.util.*;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.protocol.game.ClientboundDamageEventPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3fc;

// Finishers: a short sign-off when you get the kill, one for each way of getting it
public final class Finishers {
    static final int CRYSTAL = 0, ANCHOR = 1, CART = 2, MACE = 3, SPEAR = 4, SWORD = 5, AXE = 6, BOW = 7;
    static final String[] NAMES = {"Crystal", "Anchor", "Cart", "Mace", "Spear", "Sword", "Axe", "Bow"};

    // your finisher settings, saved with the other effect settings
    static boolean enabled = true, sounds = true, corners = true;
    static final boolean[] TYPES = {true, true, true, true, true, true, true, true};
    static float size = 1;
    static boolean sky;                  // experimental, off until you turn it on
    static String skyColor = "";         // empty uses the finisher's own colour
    static float skyHold = 7;            // seconds the colour stays, 5 to 10
    static final List<String> STRIKES = List.of("Off", "My kills", "Every death");
    static String lightning = "Off";
    private static int boltId = -700000;

    private static final float LIFE = 0.75f, ECHO_LIFE = 0.35f;
    private static final long MEMORY = 2500;      // how long a hit still counts, for fall and fire kills
    private static final Map<Integer, Mark> MARKS = new HashMap<>();
    private static final Map<Integer, Long> DONE = new HashMap<>();
    private static final List<Finish> ACTIVE = new ArrayList<>();
    private static ClientLevel world;
    private static Vec3 anchorAt;
    private static long anchorUsed, cornersAt;
    private static int lastBeat;

    private record Mark(int type, int color, long at) { }
    private static final class Finish {
        final int type, color; final Vec3 pos; final double nx, nz; final long born = System.nanoTime();
        long echoAt;
        Finish(int type, int color, Vec3 pos, double nx, double nz) {
            this.type = type; this.color = color; this.pos = pos; this.nx = nx; this.nz = nz;
        }
        float age() { return (System.nanoTime() - born) / 1.0e9f; }
    }

    static void init() {
        ClientTickEvents.END_CLIENT_TICK.register(Finishers::tick);
        // backup for servers that send no attacker with their damage
        AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            attacked(entity);
            return InteractionResult.PASS;
        });
        // anchor blasts carry no attacker, so remember which one you clicked
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            if (player == Minecraft.getInstance().player && level.getBlockState(hit.getBlockPos()).is(Blocks.RESPAWN_ANCHOR)) {
                anchorAt = Vec3.atCenterOf(hit.getBlockPos());
                anchorUsed = System.currentTimeMillis();
            }
            return InteractionResult.PASS;
        });
    }

    // Who got the kill

    private static void attacked(Entity target) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !(target instanceof Player) || target == mc.player) return;
        int type = heldType(mc.player);
        if (type >= 0) mark(target.getId(), type);
    }

    private static int heldType(Player me) {
        var stack = me.getMainHandItem();
        String name = String.valueOf(stack.getItem());
        if (name.endsWith("mace")) return MACE;
        if (name.endsWith("_spear")) return SPEAR;
        if (name.endsWith("_sword")) return SWORD;
        return stack.getItem() instanceof AxeItem ? AXE : -1;
    }

    // the server says what hurt them and who did it
    public static void damaged(ClientboundDamageEventPacket packet) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || packet.entityId() == mc.player.getId()) return;
        Entity victim = mc.level.getEntity(packet.entityId());
        if (!(victim instanceof Player)) return;
        String kind = packet.sourceType().getRegisteredName();
        boolean mine = packet.sourceCauseId() == mc.player.getId();
        if (kind.endsWith("bad_respawn_point")) {
            if (System.currentTimeMillis() - anchorUsed < 1500 && anchorAt != null
                    && KineticaFx.dist(anchorAt, victim.position()) < 9) mark(victim.getId(), ANCHOR);
            else MARKS.remove(victim.getId());
            return;
        }
        if (!mine) {                // someone else hit them, so it isn't yours any more
            if (packet.sourceCauseId() >= 0) MARKS.remove(victim.getId());
            return;
        }
        Entity direct = mc.level.getEntity(packet.sourceDirectId());
        String thing = direct == null ? "" : String.valueOf(direct.getType());
        int type = -1;
        if (kind.endsWith("mace_smash")) type = MACE;
        else if (kind.endsWith("spear")) type = SPEAR;
        else if (kind.endsWith("player_attack")) type = heldType(mc.player);
        else if (kind.endsWith("arrow") || kind.endsWith("trident") || kind.endsWith("fireworks")) type = BOW;
        else if (kind.endsWith("explosion")) {
            if (thing.contains("tnt_minecart")) type = CART;
            else if (thing.contains("end_crystal") || KineticaClient.matchesCrystalBlast(victim.position())) type = CRYSTAL;
            else type = CART;
        }
        if (type >= 0) mark(victim.getId(), type);
    }

    private static void mark(int id, int type) {
        int color = switch (type) {
            case CRYSTAL -> 0xFFECD2;
            case ANCHOR -> 0xFF8E36;
            case CART -> 0xFF8A2A;
            case MACE -> switch (CombatState.activeMaceProfile) {      // same colours as your mace hits
                case DENSITY -> 0xFFAE52;
                case BREACH -> 0x82E2FF;
                default -> 0xF6EEE0;
            };
            case SPEAR -> 0x73E1FF;
            case SWORD -> SwordPvpState.slashColor();
            case AXE -> 0xFF9A4D;
            default -> 0xFFD452;
        };
        MARKS.put(id, new Mark(type, color, System.currentTimeMillis()));
    }

    // entity event 3 is the death message
    public static void died(Entity e) {
        Minecraft mc = Minecraft.getInstance();
        if (!(e instanceof Player) || e == mc.player || mc.player == null) return;
        long now = System.currentTimeMillis();
        if (DONE.containsKey(e.getId())) return;
        Mark m = MARKS.remove(e.getId());
        boolean mine = m != null && now - m.at() <= MEMORY;
        DONE.put(e.getId(), now);
        if (lightning.equals("Every death") || mine && lightning.equals("My kills")) strike(e.position());
        if (mine) start(m.type(), m.color(), e.position());
    }

    // the old UHC bolt: only you see and hear it, no fire and no damage
    static void strike(Vec3 at) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || CombatState.panic) return;
        LightningBolt bolt = new LightningBolt(EntityType.LIGHTNING_BOLT, mc.level);
        bolt.setId(boltId--);            // negative so it never clashes with a real entity
        bolt.setPos(at.x, at.y, at.z);
        bolt.setVisualOnly(true);
        mc.level.addEntity(bolt);
    }

    private static void tick(Minecraft mc) {
        if (mc.level != world) {
            world = mc.level;
            MARKS.clear(); DONE.clear(); ACTIVE.clear();
            cornersAt = 0;
        }
        if (world == null) return;
        long now = System.currentTimeMillis();
        // some servers skip the death message, so health is checked too
        Set<Integer> dead = new HashSet<>();
        for (Player p : world.players())
            if (p.isDeadOrDying()) {
                dead.add(p.getId());
                if (lightning.equals("Every death") || MARKS.containsKey(p.getId())) died(p);
            }
        DONE.entrySet().removeIf(d -> now - d.getValue() > 3000 && !dead.contains(d.getKey()));
        MARKS.values().removeIf(m -> now - m.at() > MEMORY);
    }

    private static void start(int type, int color, Vec3 at) {
        Minecraft mc = Minecraft.getInstance();
        if (!enabled || !TYPES[type] || CombatState.panic || CombatState.visualStrength() <= 0 || mc.player == null) return;
        Vec3 me = mc.player.position();
        double dx = me.x - at.x, dz = me.z - at.z, len = Math.max(0.01, Math.hypot(dx, dz));
        if (ACTIVE.size() >= 4) ACTIVE.remove(0);
        ACTIVE.add(new Finish(type, color, at, dx / len, dz / len));
        cornersAt = System.nanoTime();
        if (sky) SkyFx.finisher(at, color);
        if (sounds && mc.level != null) {
            sound(mc.level, at, "block.amethyst_block.chime", 1.2f, 0.7f + type * 0.05f);
            sound(mc.level, at, "block.beacon.deactivate", 0.6f, 1.8f);
        }
    }

    private static void sound(ClientLevel w, Vec3 at, String name, float volume, float pitch) {
        w.playLocalSound(at.x, at.y, at.z,
            SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath("minecraft", name)),
            SoundSource.PLAYERS, volume, pitch, false);
    }

    static void previewStrike() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        Vec3 look = mc.player.getLookAngle(), p = mc.player.position();
        double len = Math.max(0.01, Math.hypot(look.x, look.z));
        strike(new Vec3(p.x + look.x / len * 6, p.y, p.z + look.z / len * 6));
    }

    static void preview(int type) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        Vec3 look = mc.player.getLookAngle(), p = mc.player.position();
        double len = Math.max(0.01, Math.hypot(look.x, look.z));
        mark(-1, type);
        start(type, MARKS.remove(-1).color(), new Vec3(p.x + look.x / len * 5, p.y, p.z + look.z / len * 5));
    }

    // watches for new beats, this runs every frame
    static boolean hasEffects() {
        int count = MusicFx.beatCount();
        if (count != lastBeat) {
            lastBeat = count;
            if (MusicFx.beat() > 0)
                for (Finish f : ACTIVE)      // answers on the next beat, once
                    if (f.echoAt == 0 && f.age() > 0.12f && f.age() < LIFE) f.echoAt = System.nanoTime();
        }
        ACTIVE.removeIf(f -> f.age() > LIFE && (f.echoAt == 0 || (System.nanoTime() - f.echoAt) / 1.0e9f > ECHO_LIFE));
        return !ACTIVE.isEmpty();
    }

    // Drawing

    static void render(Vec3 cam) {
        float strength = Math.min(1, CombatState.visualStrength());
        float s = KineticaFx.clamp(size, 0.25f, 2);
        Camera camera = Minecraft.getInstance().gameRenderer.getMainCamera();
        Vector3fc left = camera.leftVector(), up = camera.upVector();
        for (Finish f : ACTIVE) {
            float x = (float) (f.pos.x - cam.x), y = (float) (f.pos.y - cam.y), z = (float) (f.pos.z - cam.z);
            float t = f.age() / LIFE;
            if (t < 1) {
                float fade = (1 - t * t) * strength;
                float nx = (float) f.nx, nz = (float) f.nz;
                switch (f.type) {
                    case CRYSTAL -> crystal(x, y, z, left, up, t, s, fade);
                    case ANCHOR -> anchor(x, y + 0.08f, z, t, s, fade);
                    case CART -> cart(x, y, z, left, up, t, s, fade);
                    case MACE -> mace(x, y, z, nx, nz, t, s, fade, f.color);
                    case SPEAR -> spear(x, y + 1.05f, z, nx, nz, t, s, fade, f.color);
                    case SWORD -> sword(x, y, z, nx, nz, t, s, fade, f.color);
                    case AXE -> axe(x, y, z, nx, nz, t, s, fade, f.color);
                    default -> bow(x, y + 1.05f, z, left, up, t, s, fade);
                }
            }
            if (f.echoAt != 0) {
                float e = (System.nanoTime() - f.echoAt) / 1.0e9f / ECHO_LIFE;
                if (e < 1) flat(x, y + 0.08f, z, (1.4f + 2.4f * ease(e)) * s, f.color, (1 - e) * 0.8f * strength, 3 - 2 * e);
            }
        }
    }

    // crystal: the shockwave pulls in, then a crystal frame rises and breaks into pieces
    private static void crystal(float x, float y, float z, Vector3fc left, Vector3fc up, float t, float s, float fade) {
        float c = y + 1.1f;
        if (t < 0.25f) {
            facing(x, c, z, left, up, (2.6f - 2.4f * ease(t / 0.25f)) * s, 0xFFECD2, fade, 3);
        } else {
            float b = (t - 0.25f) / 0.75f;
            facing(x, c, z, left, up, (0.2f + 2.8f * ease(b)) * s, 0xFFECD2, fade * (1 - b), 3);
            KineticaFx.shards(x, c + b, z, b, s, fade);
        }
        float rise = c + 1.3f * ease(t) * s, r = 0.55f * s, h = 0.85f * s;
        for (int i = 0; i < 4; i++) {
            double a = t * 6 + i * Math.PI / 2, n = a + Math.PI / 2;
            float ax = x + (float) Math.cos(a) * r, az = z + (float) Math.sin(a) * r;
            float bx = x + (float) Math.cos(n) * r, bz = z + (float) Math.sin(n) * r;
            KineticaFx.glowLine(ax, rise, az, bx, rise, bz, 0xFFD452, fade, 2);
            KineticaFx.glowLine(ax, rise, az, x, rise + h, z, 0xFFECD2, fade, 2.5f);
            KineticaFx.glowLine(ax, rise, az, x, rise - h, z, 0xFFECD2, fade, 2.5f);
        }
    }

    // anchor: its flat orange rings, with the eight ticks standing up into pillars
    private static void anchor(float x, float y, float z, float t, float s, float fade) {
        float radius = (0.35f + 3 * ease(t)) * s;
        flat(x, y, z, radius, 0xFF8E36, fade, 4);
        flat(x, y + 0.035f, z, radius * 0.72f, 0xFFDA83, fade * 0.5f, 2);
        float tall = 2.6f * ease(t * 1.6f) * s, base = tall * t;
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4;
            float px = x + (float) Math.cos(a) * 1.1f * s, pz = z + (float) Math.sin(a) * 1.1f * s;
            KineticaFx.glowLine(px, y + base, pz, px, y + tall, pz, i % 2 == 0 ? 0xFFC266 : 0xFF8E36, fade, 3.5f);
        }
    }

    // cart: fire punch, and rail chevrons climbing out of it
    private static void cart(float x, float y, float z, Vector3fc left, Vector3fc up, float t, float s, float fade) {
        facing(x, y + 0.8f, z, left, up, (0.3f + 2.9f * ease(t * 1.25f)) * s, 0xFF8A2A, fade * (1 - t), 3);
        flat(x, y + 0.08f, z, (0.35f + 2.6f * ease(t)) * s, 0xFFD452, fade, 3);
        for (int i = 0; i < 3; i++) {
            float k = KineticaFx.clamp(t * 1.6f - i * 0.18f, 0, 1);
            if (k <= 0) continue;
            float h = y + 0.5f + 2.6f * ease(k) * s, w = (0.8f - i * 0.15f) * s;
            float ax = left.x() * w, az = left.z() * w;
            KineticaFx.glowLine(x - ax, h - 0.45f * s, z - az, x, h, z, i == 0 ? 0xFFECD2 : 0xFFD452, fade, 3.5f);
            KineticaFx.glowLine(x, h, z, x + ax, h - 0.45f * s, z + az, i == 0 ? 0xFFECD2 : 0xFFD452, fade, 3.5f);
        }
    }

    // mace: one heavy streak drops from above and the ground splits
    private static void mace(float x, float y, float z, float nx, float nz, float t, float s, float fade, int color) {
        float drop = Math.min(1, t * 5), head = y + 4.5f * s * (1 - drop * drop);
        for (int i = -1; i <= 1; i++) {
            float ox = -nz * i * 0.22f * s, oz = nx * i * 0.22f * s;
            KineticaFx.glowLine(x + ox, head + (2 - Math.abs(i) * 0.6f) * s * (1 - t), z + oz, x + ox, head, z + oz,
                i == 0 ? 0xFFFFFF : color, fade, i == 0 ? 6 : 3);
        }
        if (drop < 1) return;
        float b = (t - 0.2f) / 0.8f;
        flat(x, y + 0.08f, z, (0.3f + 3.2f * ease(b)) * s, color, fade, 4);
        flat(x, y + 0.1f, z, (0.2f + 2 * ease(b)) * s, 0xFFFFFF, fade * 0.5f, 2);
        cracks(x, y + 0.06f, z, Math.min(1, b * 3) * s, 8, color, fade);
    }

    // spear: a lance goes straight through, leaving rings along it
    private static void spear(float x, float y, float z, float nx, float nz, float t, float s, float fade, int color) {
        float head = (2.4f - 5 * ease(t * 1.8f)) * s, tail = head + 2.2f * s * (1 - t);
        KineticaFx.glowLine(x + nx * tail, y, z + nz * tail, x + nx * head, y, z + nz * head, 0xFFFFFF, fade, 5);
        for (int side = -1; side <= 1; side += 2)
            KineticaFx.glowLine(x + nx * (head + 0.5f * s) - nz * side * 0.3f * s, y, z + nz * (head + 0.5f * s) + nx * side * 0.3f * s,
                x + nx * head, y, z + nz * head, color, fade, 3.5f);
        for (int i = 0; i < 3; i++) {
            float k = KineticaFx.clamp(t * 2 - i * 0.25f, 0, 1);
            if (k <= 0) continue;
            float d = (0.7f - i * 0.8f) * s, radius = (0.2f + (1.3f - i * 0.2f) * ease(k)) * s;
            // rings stand across the thrust
            facing(x + nx * d, y, z + nz * d, -nz, 0, nx, 0, 1, 0, radius, color, fade * (1 - k * 0.6f), 3);
        }
    }

    // sword: two crossed slashes, then blades of light shoot up
    private static void sword(float x, float y, float z, float nx, float nz, float t, float s, float fade, int color) {
        float draw = Math.min(1, t * 4), fx = x + nx * 0.4f, fz = z + nz * 0.4f;
        for (int side = -1; side <= 1; side += 2) {
            float u1 = side * 1.2f * s, u2 = u1 - side * 2.4f * s * draw, v1 = 2.3f * s, v2 = v1 - 2.2f * s * draw;
            KineticaFx.glowLine(fx - nz * u1, y + v1, fz + nx * u1, fx - nz * u2, y + v2, fz + nx * u2,
                side < 0 ? color : 0xFFFFFF, fade * (1 - t), side < 0 ? 6 : 3.5f);
        }
        flat(x, y + 0.08f, z, (0.3f + 2 * ease(t)) * s, color, fade, 3);
        for (int i = 0; i < 9; i++) {
            double a = i * Math.PI * 2 / 9;
            float px = x + (float) Math.cos(a) * 0.65f * s, pz = z + (float) Math.sin(a) * 0.65f * s;
            float base = y + t * (1.5f + (i * 5 % 9) * 0.2f) * s, len = (0.4f + (i * 4 % 9) * 0.08f) * s;
            KineticaFx.glowLine(px, base, pz, px, base + len, pz, i % 2 == 0 ? color : 0xFFD452, fade, 4);
        }
    }

    // axe: a big chop that splits the ground in two
    private static void axe(float x, float y, float z, float nx, float nz, float t, float s, float fade, int color) {
        float drop = Math.min(1, t * 5), fx = x + nx * 0.4f, fz = z + nz * 0.4f;
        for (int i = -1; i <= 1; i++) {
            float u = i * 0.18f * s, top = y + (3.2f - Math.abs(i) * 0.3f) * s;
            KineticaFx.glowLine(fx - nz * u, top, fz + nx * u, fx - nz * u * 0.3f, top - 3.1f * s * drop, fz + nx * u * 0.3f,
                i == 0 ? 0xFFFFFF : color, fade * (1 - t * 0.5f), i == 0 ? 6 : 3);
        }
        if (drop < 1) return;
        float reach = Math.min(1, (t - 0.2f) * 3) * 2.6f * s;
        for (int end = -1; end <= 1; end += 2)       // the split runs along your aim
            KineticaFx.glowLine(x, y + 0.08f, z, x + nx * reach * end, y + 0.08f, z + nz * reach * end, color, fade, 5);
        cracks(x, y + 0.06f, z, reach / 2.6f, 6, color, fade);
        KineticaFx.shards(x, y + 0.3f, z, (t - 0.2f) / 0.8f, 0.6f * s, fade);
    }

    // bow: a reticle snaps shut on them, then gold arrow marks burst out
    private static void bow(float x, float y, float z, Vector3fc left, Vector3fc up, float t, float s, float fade) {
        float shut = ease(t * 3.5f);
        facing(x, y, z, left, up, (2.2f - 1.7f * shut) * s, 0xFFD452, fade * (1 - t), 2.5f);
        float burst = t < 0.28f ? 0 : ease((t - 0.28f) / 0.72f);
        for (int i = 0; i < 4; i++) {
            double a = i * Math.PI / 2 + Math.PI / 4;
            float c = (float) Math.cos(a), n = (float) Math.sin(a);
            float tip = (2.2f - 1.9f * shut + 1.8f * burst) * s, back = tip + 0.45f * s;
            for (int wing = -1; wing <= 1; wing += 2) {
                float wc = c * back - n * wing * 0.25f * s, wn = n * back + c * wing * 0.25f * s;
                KineticaFx.glowLine(x + left.x() * wc + up.x() * wn, y + left.y() * wc + up.y() * wn, z + left.z() * wc + up.z() * wn,
                    x + (left.x() * c + up.x() * n) * tip, y + (left.y() * c + up.y() * n) * tip, z + (left.z() * c + up.z() * n) * tip,
                    0xFFECD2, fade, 3);
            }
        }
        if (burst > 0) KineticaFx.shards(x, y, z, burst, 0.7f * s, fade);
    }

    private static void cracks(float x, float y, float z, float reach, int count, int color, float fade) {
        for (int i = 0; i < count; i++) {
            double a = i * Math.PI * 2 / count + 0.4;
            float pu = 0, pd = 0;
            for (int j = 1; j <= 4; j++) {
                double bend = a + (j % 2 == 0 ? 0.35 : -0.35);
                float u = pu + (float) Math.cos(bend) * 0.45f * reach, d = pd + (float) Math.sin(bend) * 0.45f * reach;
                KineticaFx.glowLine(x + pu, y, z + pd, x + u, y, z + d, color, fade, 4 - j * 0.6f);
                pu = u; pd = d;
            }
        }
    }

    private static void flat(float x, float y, float z, float radius, int color, float fade, float width) {
        facing(x, y, z, 1, 0, 0, 0, 0, 1, radius, color, fade, width);
    }

    private static void facing(float x, float y, float z, Vector3fc left, Vector3fc up, float radius, int color,
            float fade, float width) {
        facing(x, y, z, left.x(), left.y(), left.z(), up.x(), up.y(), up.z(), radius, color, fade, width);
    }

    // a ring spread across two directions
    private static void facing(float x, float y, float z, float ax, float ay, float az, float bx, float by, float bz,
            float radius, int color, float fade, float width) {
        float px = x + ax * radius, py = y + ay * radius, pz = z + az * radius;
        for (int i = 1; i <= 40; i++) {
            double a = i * Math.PI / 20;
            float c = (float) Math.cos(a) * radius, n = (float) Math.sin(a) * radius;
            float qx = x + ax * c + bx * n, qy = y + ay * c + by * n, qz = z + az * c + bz * n;
            KineticaFx.glowLine(px, py, pz, qx, qy, qz, color, fade, width);
            px = qx; py = qy; pz = qz;
        }
    }

    // fast at the start, soft at the end
    private static float ease(float t) { float u = 1 - KineticaFx.clamp(t, 0, 1); return 1 - u * u * u; }

    // the same gold corners an enemy pop gives
    static float cornerPulse() { return corners && enabled ? KineticaFx.pulse(cornersAt) * Math.min(1, CombatState.visualStrength()) : 0; }

    static void load(Properties p) {
        enabled = KineticaFx.bool(p, "finishers"); sounds = KineticaFx.bool(p, "finisherSound");
        corners = KineticaFx.bool(p, "finisherCorners");
        sky = Boolean.parseBoolean(p.getProperty("finisherSky"));
        skyColor = MotionBlur.hex(p.getProperty("finisherSkyColor"));
        try { skyHold = KineticaFx.clamp(Float.parseFloat(p.getProperty("finisherSkyHold", "7")), 5, 10); }
        catch (NumberFormatException e) { skyHold = 7; }
        lightning = STRIKES.contains(p.getProperty("finisherLightning", "Off")) ? p.getProperty("finisherLightning", "Off") : "Off";
        size = KineticaFx.num(p, "finisherSize");
        for (int i = 0; i < NAMES.length; i++) TYPES[i] = KineticaFx.bool(p, "finisher" + NAMES[i]);
    }
    static void save(Properties p) {
        p.setProperty("finishers", "" + enabled); p.setProperty("finisherSound", "" + sounds);
        p.setProperty("finisherCorners", "" + corners);
        p.setProperty("finisherSky", "" + sky); p.setProperty("finisherSkyColor", skyColor);
        p.setProperty("finisherSkyHold", "" + skyHold); p.setProperty("finisherLightning", lightning); p.setProperty("finisherSize", "" + size);
        for (int i = 0; i < NAMES.length; i++) p.setProperty("finisher" + NAMES[i], "" + TYPES[i]);
    }
}
