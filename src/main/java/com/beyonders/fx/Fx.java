package com.beyonders.fx;

import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Vector;

import java.util.concurrent.ThreadLocalRandom;
import java.util.function.IntConsumer;

/** Particle and sound library. Every shape takes two colors: a bright one and a dark one. */
public final class Fx {

    private static Plugin plugin;

    private Fx() {}

    public static void init(Plugin p) { plugin = p; }
    public static Plugin plugin() { return plugin; }

    // ------------------------------------------ COLOR ------------------------------------------ //

    public static Color rgb(int r, int g, int b) {
        return Color.fromRGB(cl(r), cl(g), cl(b));
    }

    private static int cl(int v) { return Math.max(0, Math.min(255, v)); }

    public static Color mix(Color a, Color b, double f) {
        f = Math.max(0, Math.min(1, f));
        return rgb((int) (a.getRed() + (b.getRed() - a.getRed()) * f),
                (int) (a.getGreen() + (b.getGreen() - a.getGreen()) * f),
                (int) (a.getBlue() + (b.getBlue() - a.getBlue()) * f));
    }

    public static Color lift(Color c, double f) { return mix(c, Color.WHITE, f); }

    public static double rand(double a, double b) { return a + ThreadLocalRandom.current().nextDouble() * (b - a); }

    public static boolean chance(double c) { return ThreadLocalRandom.current().nextDouble() < c; }

    // ------------------------------------------ SCHEDULING ------------------------------------------ //

    /** Throw inside a repeat step to stop it quietly. */
    public static final class Stop extends RuntimeException {
        public Stop() { super(null, null, false, false); }
    }

    /** Runs step(0..times-1), one step every period ticks. */
    public static BukkitTask repeat(int times, int period, IntConsumer step) {
        return new BukkitRunnable() {
            int i = 0;
            @Override public void run() {
                if (i >= times) { cancel(); return; }
                try {
                    step.accept(i);
                } catch (Stop s) {
                    cancel();
                } catch (Exception ex) {
                    cancel();
                    plugin.getLogger().warning("FX error: " + ex);
                }
                i++;
            }
        }.runTaskTimer(plugin, 0L, Math.max(1, period));
    }

    public static BukkitTask later(int ticks, Runnable r) {
        return Bukkit.getScheduler().runTaskLater(plugin, r, Math.max(0, ticks));
    }

    // ------------------------------------------ BASICS ------------------------------------------ //

    public static void dust(Location l, Color c, float size) {
        l.getWorld().spawnParticle(Particle.DUST, l, 1, 0, 0, 0, 0, new Particle.DustOptions(c, size));
    }

    public static void dust(Location l, Color a, Color b, float size) {
        l.getWorld().spawnParticle(Particle.DUST_COLOR_TRANSITION, l, 1, 0, 0, 0, 0, new Particle.DustTransition(a, b, size));
    }

    public static void p(Location l, Particle type, int n, double spread, double speed) {
        l.getWorld().spawnParticle(type, l, n, spread, spread, spread, speed);
    }

    public static void p(Location l, Particle type, int n, double ox, double oy, double oz, double speed) {
        l.getWorld().spawnParticle(type, l, n, ox, oy, oz, speed);
    }

    /** Shoots particles in a direction (count 0 trick). */
    public static void shoot(Location l, Particle type, Vector dir, double speed) {
        l.getWorld().spawnParticle(type, l, 0, dir.getX(), dir.getY(), dir.getZ(), speed);
    }

    public static void blockBits(Location l, Material m, int n, double spread) {
        if (!m.isBlock()) return;
        l.getWorld().spawnParticle(Particle.BLOCK, l, n, spread, spread * 0.5, spread, 0.1, m.createBlockData());
    }

    /** A colored streak flying from a to b over some ticks. */
    public static void streak(Location a, Location b, Color c, int ticks) {
        if (a.getWorld() != b.getWorld()) return;
        a.getWorld().spawnParticle(Particle.TRAIL, a, 1, 0, 0, 0, 0, new Particle.Trail(b, c, Math.max(1, ticks)));
    }

    // ------------------------------------------ SOUND ------------------------------------------ //

    public static void sound(Location l, String key, float vol, float pitch) {
        l.getWorld().playSound(l, key, vol, pitch);
    }

    /** "entity.warden.sonic_boom:1:0.6, block.beacon.activate:0.8:1.4" */
    public static void sounds(Location l, String spec) {
        for (String part : spec.split(",")) {
            String[] s = part.trim().split(":");
            if (s.length == 0 || s[0].isBlank()) continue;
            float v = s.length > 1 ? Float.parseFloat(s[1]) : 1f;
            float p = s.length > 2 ? Float.parseFloat(s[2]) : 1f;
            sound(l, s[0], v, p);
        }
    }

    // ------------------------------------------ SHAPES ------------------------------------------ //

    public static void ring(Location c, double r, int pts, Color a, Color b, float s) {
        double off = rand(0, Math.PI * 2);
        for (int i = 0; i < pts; i++) {
            double ang = off + Math.PI * 2 * i / pts;
            dust(c.clone().add(Math.cos(ang) * r, 0, Math.sin(ang) * r), a, b, (float) (s * rand(0.85, 1.15)));
        }
    }

    /** A ring standing up, facing a direction (hoops, portals, shockwaves in the air). */
    public static void hoop(Location c, Vector facing, double r, int pts, Color a, Color b, float s) {
        Vector f = facing.clone().normalize();
        Vector up = Math.abs(f.getY()) > 0.95 ? new Vector(1, 0, 0) : new Vector(0, 1, 0);
        Vector u = f.clone().crossProduct(up).normalize();
        Vector v = f.clone().crossProduct(u).normalize();
        double off = rand(0, Math.PI * 2);
        for (int i = 0; i < pts; i++) {
            double ang = off + Math.PI * 2 * i / pts;
            Vector o = u.clone().multiply(Math.cos(ang) * r).add(v.clone().multiply(Math.sin(ang) * r));
            dust(c.clone().add(o), a, b, (float) (s * rand(0.85, 1.15)));
        }
    }

    public static void sphere(Location c, double r, int pts, Color a, Color b, float s) {
        double golden = Math.PI * (3 - Math.sqrt(5));
        double spin = rand(0, Math.PI * 2);
        for (int i = 0; i < pts; i++) {
            double y = 1 - (i / (double) (pts - 1)) * 2;
            double rad = Math.sqrt(1 - y * y);
            double th = golden * i + spin;
            dust(c.clone().add(Math.cos(th) * rad * r, y * r, Math.sin(th) * rad * r), a, b, s);
        }
    }

    /** Upper half of a sphere. */
    public static void dome(Location c, double r, int pts, Color a, Color b, float s) {
        double golden = Math.PI * (3 - Math.sqrt(5));
        double spin = rand(0, Math.PI * 2);
        for (int i = 0; i < pts; i++) {
            double y = i / (double) pts;
            double rad = Math.sqrt(1 - y * y);
            double th = golden * i + spin;
            dust(c.clone().add(Math.cos(th) * rad * r, y * r, Math.sin(th) * rad * r), a, b, s);
        }
    }

    public static void line(Location a, Location b, double gap, Color c1, Color c2, float s) {
        if (a.getWorld() != b.getWorld()) return;
        Vector d = b.toVector().subtract(a.toVector());
        double len = d.length();
        if (len < 0.01) return;
        int n = (int) Math.max(1, len / gap);
        d.multiply(1.0 / n);
        Location q = a.clone();
        for (int i = 0; i <= n; i++) {
            dust(q, mix(c1, c2, i / (double) n), c2, s);
            q.add(d);
        }
    }

    public static void helix(Location a, Location b, double r, double turns, Color c1, Color c2, float s) {
        if (a.getWorld() != b.getWorld()) return;
        Vector d = b.toVector().subtract(a.toVector());
        double len = d.length();
        if (len < 0.01) return;
        Vector f = d.clone().normalize();
        Vector up = Math.abs(f.getY()) > 0.95 ? new Vector(1, 0, 0) : new Vector(0, 1, 0);
        Vector u = f.clone().crossProduct(up).normalize();
        Vector v = f.clone().crossProduct(u).normalize();
        int n = (int) (len * 5);
        for (int i = 0; i <= n; i++) {
            double t = i / (double) n;
            double ang = t * turns * Math.PI * 2;
            for (int strand = 0; strand < 2; strand++) {
                double an = ang + strand * Math.PI;
                Vector o = u.clone().multiply(Math.cos(an) * r).add(v.clone().multiply(Math.sin(an) * r));
                Location q = a.clone().add(f.clone().multiply(len * t)).add(o);
                dust(q, strand == 0 ? c1 : mix(c1, c2, 0.5), c2, s);
            }
        }
    }

    /** Jagged lightning between two points. */
    public static void bolt(Location a, Location b, Color c1, Color c2) {
        if (a.getWorld() != b.getWorld()) return;
        int segs = 7;
        Location prev = a.clone();
        Vector d = b.toVector().subtract(a.toVector());
        for (int i = 1; i <= segs; i++) {
            Location next = a.clone().add(d.clone().multiply(i / (double) segs));
            if (i < segs) next.add(rand(-0.5, 0.5), rand(-0.5, 0.5), rand(-0.5, 0.5));
            line(prev, next, 0.18, Color.WHITE, c1, 0.9f);
            line(prev, next, 0.35, c1, c2, 1.5f);
            prev = next;
        }
        p(b, Particle.ELECTRIC_SPARK, 12, 0.3, 0.2);
    }

    /** Streaks flying out in every direction. */
    public static void burst(Location l, Color c1, Color c2, int n, double range) {
        for (int i = 0; i < n; i++) {
            Vector v = Vector.getRandom().subtract(new Vector(0.5, 0.5, 0.5)).normalize().multiply(range * rand(0.4, 1));
            streak(l, l.clone().add(v), i % 3 == 0 ? lift(c1, 0.5) : (i % 3 == 1 ? c1 : c2), (int) rand(6, 12));
        }
        for (int i = 0; i < n / 2; i++) {
            Vector v = Vector.getRandom().subtract(new Vector(0.5, 0.5, 0.5)).normalize().multiply(rand(0.2, range * 0.5));
            dust(l.clone().add(v), c1, c2, (float) rand(1, 2));
        }
    }

    /** Magic circle on the ground: ring + star polygon. */
    public static void sigil(Location c, double r, int sides, double rot, Color c1, Color c2) {
        ring(c, r, (int) (r * 14), c1, c2, 1.1f);
        ring(c, r * 0.82, (int) (r * 10), c2, c1, 0.8f);
        Location[] v = new Location[sides];
        for (int i = 0; i < sides; i++) {
            double ang = Math.toRadians(rot) + Math.PI * 2 * i / sides;
            v[i] = c.clone().add(Math.cos(ang) * r * 0.82, 0, Math.sin(ang) * r * 0.82);
        }
        int step = sides >= 5 ? 2 : 1;
        for (int i = 0; i < sides; i++) line(v[i], v[(i + step) % sides], 0.25, c1, c2, 0.9f);
    }

    /** Jagged ground cracks with block debris. */
    public static void crack(Location c, double r, int arms, Color c1, Color c2) {
        Block below = c.clone().add(0, -0.5, 0).getBlock();
        Material m = below.getType().isSolid() ? below.getType() : Material.STONE;
        for (int i = 0; i < arms; i++) {
            double ang = rand(0, Math.PI * 2);
            Location prev = c.clone().add(0, 0.05, 0);
            int segs = 4;
            for (int s = 1; s <= segs; s++) {
                double dist = r * s / segs;
                ang += rand(-0.4, 0.4);
                Location next = c.clone().add(Math.cos(ang) * dist, 0.05, Math.sin(ang) * dist);
                line(prev, next, 0.2, c1, c2, (float) (1.4 - s * 0.2));
                prev = next;
            }
            blockBits(prev, m, 6, 0.2);
        }
        blockBits(c.clone().add(0, 0.2, 0), m, 25, r * 0.4);
    }

    public static void pillar(Location base, double h, double r, Color c1, Color c2) {
        for (double y = 0; y < h; y += 0.5) {
            double rr = r * (1 - y / (h * 1.6));
            ring(base.clone().add(0, y, 0), rr, (int) Math.max(6, rr * 10), mix(c1, Color.WHITE, 0.3), c2, 1.2f);
        }
        p(base.clone().add(0, h / 2, 0), Particle.END_ROD, 12, r * 0.3, h * 0.4, r * 0.3, 0.02);
    }

    public static void spiral(Location base, double r, double h, int pts, double turns, Color c1, Color c2, float s) {
        for (int i = 0; i < pts; i++) {
            double t = i / (double) pts;
            double ang = t * turns * Math.PI * 2;
            for (int k = 0; k < 2; k++) {
                double an = ang + k * Math.PI;
                dust(base.clone().add(Math.cos(an) * r * (1 - t * 0.4), t * h, Math.sin(an) * r * (1 - t * 0.4)),
                        k == 0 ? c1 : lift(c1, 0.4), c2, s);
            }
        }
    }

    /** Slash arc in front of a point. yaw in degrees (Minecraft), tilt rolls the arc. */
    public static void arc(Location center, float yaw, double r, double spanDeg, double tiltDeg, Color c1, Color c2) {
        double yr = Math.toRadians(yaw);
        Vector fwd = new Vector(-Math.sin(yr), 0, Math.cos(yr));
        Vector right = new Vector(-Math.cos(yr), 0, -Math.sin(yr));
        double tilt = Math.toRadians(tiltDeg);
        int pts = (int) (spanDeg / 4);
        for (int i = 0; i <= pts; i++) {
            double a = Math.toRadians(-spanDeg / 2 + spanDeg * i / pts);
            double side = Math.sin(a) * r;
            double fw = Math.cos(a) * r;
            Vector o = fwd.clone().multiply(fw).add(right.clone().multiply(side * Math.cos(tilt))).add(new Vector(0, side * Math.sin(tilt), 0));
            double edge = 1 - Math.abs(i / (double) pts - 0.5) * 2;
            dust(center.clone().add(o), lift(c1, 0.5 * edge), c2, (float) (0.6 + edge * 1.2));
            if (i % 3 == 0) dust(center.clone().add(o.clone().multiply(0.85)), c1, c2, (float) (0.5 + edge * 0.8));
        }
    }

    /** Wings behind a location (back of the chest). yaw = the entity's yaw. */
    public static void wings(Location chest, float yaw, Color c1, Color c2, float s) {
        double yr = Math.toRadians(yaw);
        Vector back = new Vector(Math.sin(yr), 0, -Math.cos(yr)).multiply(0.35);
        Vector right = new Vector(-Math.cos(yr), 0, -Math.sin(yr));
        Location root = chest.clone().add(back);
        for (int side = -1; side <= 1; side += 2) {
            for (int feather = 0; feather < 5; feather++) {
                double fl = 0.6 + feather * 0.35;
                for (int k = 0; k <= 8; k++) {
                    double t = k / 8.0;
                    double x = t * fl * 2.2;
                    double y = Math.sin(t * Math.PI * 0.9) * 0.9 - feather * 0.18 * t + 0.3;
                    Location q = root.clone().add(right.clone().multiply(side * x)).add(0, y, 0).add(back.clone().multiply(t * 0.8));
                    dust(q, feather == 0 ? lift(c1, 0.5) : c1, c2, (float) (s * (1.1 - t * 0.5)));
                }
            }
        }
    }

    /** Ring that grows over time. */
    public static void shockwave(Location c, double maxR, int ticks, Color c1, Color c2) {
        repeat(ticks, 1, i -> {
            double r = maxR * (i + 1) / ticks;
            ring(c, r, (int) (8 + r * 7), mix(lift(c1, 0.4), c1, i / (double) ticks), c2, (float) (1.8 - i * 0.8 / ticks));
            if (i % 2 == 0) ring(c.clone().add(0, 0.3, 0), r * 0.9, (int) (6 + r * 4), c2, c2, 0.8f);
        });
    }

    /** Big hit flash. */
    public static void flash(Location l, Color c1, Color c2) {
        p(l, Particle.FIREWORK, 10, 0.1, 0.15);
        burst(l, c1, c2, 14, 2.2);
        p(l, Particle.END_ROD, 8, 0.2, 0.12);
    }

    /** Screen shake for players near c. */
    public static void shake(Location c, double r, Entity except, int times) {
        repeat(times, 3, i -> {
            for (Player p : c.getWorld().getPlayers()) {
                if (p == except || p.getLocation().distanceSquared(c) > r * r) continue;
                p.playHurtAnimation((float) (i * 150 % 360));
            }
        });
    }

    public static World w(Location l) { return l.getWorld(); }
}
