package com.beyonders.fx;

import com.beyonders.util.Txt;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.TextDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.AxisAngle4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * Display entity effects. Everything spawned here grows in, shrinks out and removes itself.
 * They are never saved to disk and carry the "beyondersFX" tag so leftovers are wiped on start.
 */
public final class Disp {

    public static final String TAG = "beyondersFX";

    private Disp() {}

    private static <T extends Display> void prep(T d) {
        d.addScoreboardTag(TAG);
        d.setPersistent(false);
        d.setBrightness(new Display.Brightness(15, 15));
        d.setTeleportDuration(2);
    }

    private static Transformation tf(float tx, float ty, float tz, float sx, float sy, float sz) {
        return new Transformation(new Vector3f(tx, ty, tz), new AxisAngle4f(), new Vector3f(sx, sy, sz), new AxisAngle4f());
    }

    private static Transformation tf(Vector3f t, Quaternionf left, Vector3f s) {
        return new Transformation(t, left, s, new Quaternionf());
    }

    /** Animate to a transformation next tick. */
    public static void animate(Display d, Transformation to, int ticks) {
        Fx.later(1, () -> {
            if (!d.isValid()) return;
            d.setInterpolationDelay(0);
            d.setInterpolationDuration(ticks);
            d.setTransformation(to);
        });
    }

    /** Shrinks the display out before it dies, then removes it. */
    public static void life(Display d, int ticks) {
        int shrinkAt = Math.max(2, ticks - 6);
        Fx.later(shrinkAt, () -> {
            if (!d.isValid()) return;
            Transformation t = d.getTransformation();
            d.setInterpolationDelay(0);
            d.setInterpolationDuration(6);
            d.setTransformation(new Transformation(new Vector3f(0, 0, 0), t.getLeftRotation(), new Vector3f(0.01f, 0.01f, 0.01f), t.getRightRotation()));
        });
        Fx.later(ticks, () -> { if (d.isValid()) d.remove(); });
    }

    // ------------------------------------------ TEXT ------------------------------------------ //

    public static TextDisplay text(Location l, String text, float scale, int life) {
        TextDisplay d = l.getWorld().spawn(l, TextDisplay.class, t -> {
            prep(t);
            t.text(Txt.c(text));
            t.setBillboard(Display.Billboard.CENTER);
            t.setShadowed(false);
            t.setDefaultBackground(false);
            t.setBackgroundColor(Color.fromARGB(0, 0, 0, 0));
            t.setTransformation(tf(0, 0, 0, 0.05f, 0.05f, 0.05f));
        });
        animate(d, tf(0, 0, 0, scale, scale, scale), 4);
        life(d, life);
        return d;
    }

    // ------------------------------------------ BLOCKS ------------------------------------------ //

    /** A block box centered on l. */
    public static BlockDisplay block(Location l, Material m, float sx, float sy, float sz, int life) {
        return part(l, m, sx, sy, sz, -sx / 2, -sy / 2, -sz / 2, life);
    }

    /** A block box with a custom offset. Rotation comes from the location's yaw/pitch. */
    public static BlockDisplay part(Location l, Material m, float sx, float sy, float sz, float tx, float ty, float tz, int life) {
        BlockDisplay d = l.getWorld().spawn(l, BlockDisplay.class, b -> {
            prep(b);
            b.setBlock(m.createBlockData());
            b.setTransformation(tf(0, 0, 0, 0.01f, 0.01f, 0.01f));
        });
        animate(d, tf(tx, ty, tz, sx, sy, sz), 4);
        life(d, life);
        return d;
    }

    /** A block rotated randomly, like a shard of debris. */
    public static BlockDisplay shard(Location l, Material m, float size, int life) {
        BlockDisplay d = l.getWorld().spawn(l, BlockDisplay.class, b -> {
            prep(b);
            b.setBlock(m.createBlockData());
            b.setTransformation(tf(0, 0, 0, 0.01f, 0.01f, 0.01f));
        });
        Quaternionf q = new Quaternionf().rotateXYZ((float) Fx.rand(-1, 1), (float) Fx.rand(-1, 1), (float) Fx.rand(-1, 1));
        animate(d, tf(new Vector3f(-size / 2, -size / 2, -size / 2), q, new Vector3f(size, size, size)), 4);
        life(d, life);
        return d;
    }

    /**
     * A long box pointing along dir from start (spears, beams, blades).
     * The display is rotated to face dir, so the box grows along its local +Z.
     */
    public static BlockDisplay beam(Location start, Vector dir, Material m, float w, float len, int life) {
        Location o = start.clone();
        o.setDirection(dir);
        return part(o, m, w, w, len, -w / 2, -w / 2, 0, life);
    }

    // ------------------------------------------ ITEMS ------------------------------------------ //

    public static ItemDisplay item(Location l, Material m, float scale, int life) {
        return item(l, new ItemStack(m), scale, life);
    }

    public static ItemDisplay item(Location l, ItemStack it, float scale, int life) {
        ItemDisplay d = l.getWorld().spawn(l, ItemDisplay.class, i -> {
            prep(i);
            i.setItemStack(it);
            i.setTransformation(tf(0, 0, 0, 0.01f, 0.01f, 0.01f));
        });
        animate(d, tf(0, 0, 0, scale, scale, scale), 4);
        life(d, life);
        return d;
    }

    // ------------------------------------------ MOTION ------------------------------------------ //

    /** Smoothly move a display by an offset over ticks (max 59). */
    public static void drift(Display d, Vector by, int ticks) {
        Fx.later(1, () -> {
            if (!d.isValid()) return;
            d.setTeleportDuration(Math.min(59, Math.max(1, ticks)));
            d.teleport(d.getLocation().add(by));
        });
    }

    public static void moveTo(Display d, Location to, int ticks) {
        if (!d.isValid()) return;
        d.setTeleportDuration(Math.min(59, Math.max(1, ticks)));
        Location t = to.clone();
        t.setYaw(d.getLocation().getYaw());
        t.setPitch(d.getLocation().getPitch());
        d.teleport(t);
    }

    /** Spin a display around Y by degrees over ticks. */
    public static void spin(Display d, float degrees, int ticks) {
        Fx.later(1, () -> {
            if (!d.isValid()) return;
            Transformation t = d.getTransformation();
            Quaternionf r = new Quaternionf(t.getRightRotation()).rotateY((float) Math.toRadians(degrees));
            d.setInterpolationDelay(0);
            d.setInterpolationDuration(ticks);
            d.setTransformation(new Transformation(t.getTranslation(), t.getLeftRotation(), t.getScale(), r));
        });
    }

    public static void glow(Display d, Color c) {
        d.setGlowing(true);
        d.setGlowColorOverride(c);
    }

    // ------------------------------------------ COMPOSITES ------------------------------------------ //

    /** Blocks placed in a circle. */
    public static List<BlockDisplay> circle(Location c, Material m, int n, double r, float size, int life) {
        List<BlockDisplay> out = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            double a = Math.PI * 2 * i / n;
            out.add(block(c.clone().add(Math.cos(a) * r, 0, Math.sin(a) * r), m, size, size, size, life));
        }
        return out;
    }

    /** Spikes bursting out of the ground in a ring. */
    public static void spikes(Location c, Material m, int n, double r, float h, float w, int life) {
        for (int i = 0; i < n; i++) {
            double a = Math.PI * 2 * i / n + Fx.rand(-0.2, 0.2);
            double rr = r * Fx.rand(0.5, 1);
            Location base = c.clone().add(Math.cos(a) * rr, -0.4, Math.sin(a) * rr);
            Vector up = new Vector(Math.cos(a) * 0.35, 1, Math.sin(a) * 0.35);
            beam(base, up, m, w, (float) (h * Fx.rand(0.6, 1.1)), life);
        }
    }

    /** Items orbiting an entity. */
    public static void orbit(Entity center, Material m, int n, double r, double h, float scale, int ticks, double degPerTick) {
        List<ItemDisplay> items = new ArrayList<>();
        for (int i = 0; i < n; i++) items.add(item(center.getLocation().add(0, h, 0), m, scale, ticks));
        Fx.repeat(ticks / 2, 2, t -> {
            if (!center.isValid()) return;
            for (int i = 0; i < items.size(); i++) {
                double a = Math.toRadians(t * 2 * degPerTick) + Math.PI * 2 * i / n;
                Location q = center.getLocation().add(Math.cos(a) * r, h + Math.sin(t * 0.3 + i) * 0.15, Math.sin(a) * r);
                moveTo(items.get(i), q, 2);
            }
        });
    }

    public static void cleanupAll() {
        for (World w : Bukkit.getWorlds()) {
            for (Entity e : w.getEntities()) {
                if (e.getScoreboardTags().contains(TAG)) e.remove();
            }
        }
    }
}
