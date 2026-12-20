package com.beyonders.pathways;

import com.beyonders.ability.CastCtx;
import com.beyonders.fx.Disp;
import com.beyonders.fx.Fx;
import com.beyonders.path.Acting;
import com.beyonders.path.Flag;
import com.beyonders.path.Pathway;
import com.beyonders.path.Passive;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

import java.util.List;

import static org.bukkit.potion.PotionEffectType.*;

/** ◈ Door: walls, portals, stars and space itself. */
public final class Door {

    private Door() {}

    /** A glowing door frame standing at base, facing yaw. */
    static void door(CastCtx c, Location base, float yaw, int life) {
        Location o = base.clone();
        o.setYaw(yaw);
        o.setPitch(0);
        Disp.glow(Disp.part(o, Material.STRIPPED_WARPED_STEM, 0.12f, 2.2f, 0.12f, -0.66f, 0, -0.06f, life), c.c1);
        Disp.glow(Disp.part(o, Material.STRIPPED_WARPED_STEM, 0.12f, 2.2f, 0.12f, 0.54f, 0, -0.06f, life), c.c1);
        Disp.glow(Disp.part(o, Material.STRIPPED_WARPED_STEM, 1.32f, 0.12f, 0.12f, -0.66f, 2.2f, -0.06f, life), c.c1);
        Disp.part(o, Material.LIGHT_BLUE_STAINED_GLASS, 1.08f, 2.1f, 0.03f, -0.54f, 0.05f, -0.015f, life);
        Fx.hoop(base.clone().add(0, 1.1, 0), new Vector(-Math.sin(Math.toRadians(yaw)), 0, Math.cos(Math.toRadians(yaw))), 1.1, 22, c.c3, c.c1, 1.2f);
        Fx.p(base.clone().add(0, 1.1, 0), Particle.REVERSE_PORTAL, 30, 0.4, 0.8, 0.4, 0.05);
    }

    public static Pathway build() {
        Pathway w = new Pathway("door", "Door", "◈",
                Fx.rgb(110, 210, 255), Fx.rgb(24, 46, 110), Fx.rgb(255, 255, 255),
                Material.ENDER_EYE, Material.ENDER_PEARL, Acting.TRAVEL,
                "Apprentices and travelers. Doors through walls and across the stars.");

        w.seq(9, "Apprentice",
                Passive.of("A traveler's legs: 10% faster.").speed(0.1),
                "Door Opening", 6, 8,
                "Knock on a wall up to 6 blocks thick and a door opens. You step through to the other side.",
                c -> {
                    Location e = c.eye();
                    Vector d = c.dir().multiply(0.25);
                    boolean wall = false;
                    Location dest = null;
                    Location face = null;
                    for (int i = 0; i < 44; i++) {
                        e.add(d);
                        boolean solid = e.getBlock().getType().isSolid();
                        if (solid && !wall) { wall = true; face = e.clone().subtract(d); }
                        else if (!solid && wall) {
                            dest = c.safe(e.clone().subtract(0, 1.5, 0));
                            if (dest != null) break;
                        }
                        if (!wall && i > 12) break;
                    }
                    if (!wall) return c.fail("No wall in front of you.");
                    if (dest == null) return c.fail("The wall is too thick.");
                    door(c, c.ground(face.clone().subtract(0, 1.2, 0)), c.feet().getYaw(), 30);
                    c.sound("block.wooden_door.open:1:0.7, block.portal.travel:0.15:1.8, entity.enderman.teleport:0.6:1.4");
                    dest.setYaw(c.feet().getYaw());
                    dest.setPitch(c.feet().getPitch());
                    Location to = dest;
                    Fx.later(4, () -> {
                        c.p.teleport(to);
                        door(c, to, to.getYaw() + 180, 24);
                        c.sound(to, "block.wooden_door.close:1:0.8");
                    });
                    return true;
                });

        w.seq(8, "Trickmaster",
                Passive.of("Sleight of hand: 5% faster and a 5% chance to slip out of hits.").speed(0.05).flag(Flag.DODGE, 0.05),
                "Flash", 15, 15,
                "Snap your fingers where you look (up to 20 blocks). A blinding flash: 3 damage, Blindness and Slowness.",
                c -> {
                    Location at = c.aimGround(20).add(0, 1, 0);
                    Fx.sphere(at, 1.6, 40, c.c3, c.c1, 1.6f);
                    Fx.flash(at, c.c3, c.c1);
                    Fx.p(at, Particle.END_ROD, 30, 0.2, 0.35);
                    c.sound(at, "entity.firework_rocket.blast:1:1.6, block.amethyst_block.break:1:1.8");
                    for (LivingEntity t : c.hitAll(at, 4, 3)) {
                        c.eff(t, BLINDNESS, 3, 0);
                        c.eff(t, SLOWNESS, 2, 0);
                    }
                    return true;
                });

        w.seq(7, "Astrologer",
                Passive.of("Read the stars: Night Vision and +2 Luck.").eff(NIGHT_VISION, 0).attr(Attribute.LUCK, 2),
                "Star Reading", 40, 25,
                "Read the stars. Every enemy within 40 blocks glows for 10 seconds.",
                c -> {
                    Location top = c.feet().add(0, 3, 0);
                    Location prev = null;
                    for (int i = 0; i < 7; i++) {
                        Location st = top.clone().add(Fx.rand(-2.5, 2.5), Fx.rand(0, 1.5), Fx.rand(-2.5, 2.5));
                        Disp.text(st, "&f&l✦", 0.8f, 50);
                        if (prev != null) Fx.line(prev, st, 0.2, c.c3, c.c1, 0.7f);
                        prev = st;
                    }
                    int n = 0;
                    for (LivingEntity t : c.enemies(c.feet(), 40)) {
                        c.eff(t, GLOWING, 10, 0);
                        c.marker(t, "✦");
                        n++;
                    }
                    c.bar(c.hex + "&l✦ " + n + " &7revealed.");
                    c.sound("block.amethyst_block.chime:1:1.4, block.beacon.power_select:0.6:1.8");
                    return true;
                });

        w.seq(6, "Scribe",
                Passive.of("A scribe never forgets: +25% experience.").flag(Flag.XP_BOOST, 0.25),
                "Record", 60, 40,
                "Write down the last ability that hit you and cast it back as your own.",
                c -> {
                    var rec = com.beyonders.path.Pathways.ability(c.d.lastHitBy);
                    if (rec == null) return c.fail("Nothing recorded. Get hit by an ability first.");
                    Disp.orbit(c.p, Material.PAPER, 5, 0.9, 1.2, 0.4f, 24, 15);
                    c.glyph(c.eye().add(0, 0.9, 0), "✎", 1.4f, 24);
                    c.sound("item.book.page_turn:1:0.8, entity.villager.work_cartographer:1:1.2");
                    c.bar(c.hex + "&l✎ " + com.beyonders.util.Txt.small(rec.name));
                    return c.plugin().abilities().cast(c.p, rec, true);
                });

        w.seq(5, "Traveler",
                Passive.of("Travel-worn: you can fall 6 more blocks safely.").attr(Attribute.SAFE_FALL_DISTANCE, 6),
                "Travel", 20, 35,
                "Open a door where you stand and step out where you look, up to 60 blocks away.",
                c -> {
                    Location to = c.safe(c.ground(c.aimAt(60)));
                    if (to == null) return c.fail("No room on the other side.");
                    to.setYaw(c.feet().getYaw());
                    to.setPitch(c.feet().getPitch());
                    door(c, c.front(0.8), c.feet().getYaw(), 30);
                    c.sound("block.portal.trigger:0.2:1.6, entity.enderman.teleport:1:0.8");
                    Fx.later(5, () -> {
                        Fx.helix(c.chest(), to.clone().add(0, 1, 0), 0.5, 4, c.c1, c.c3, 1f);
                        c.p.teleport(to);
                        c.d.set("nofall", 3);
                        door(c, to, to.getYaw() + 180, 24);
                        c.sound(to, "entity.enderman.teleport:1:1.1, block.amethyst_block.chime:1:1.4");
                    });
                    return true;
                });

        w.seq(4, "Secrets Sorcerer",
                Passive.of("Your doors hide you: 10% chance to dodge hits.").flag(Flag.DODGE, 0.1),
                "Spatial Exile", 40, 50,
                "Open a door under a target within 25 blocks. They are thrown into a pocket of space, then dropped back hard. 8 damage, Darkness.",
                c -> {
                    LivingEntity t = c.aim(25);
                    if (t == null) return c.fail("No target.");
                    Location at = t.getLocation();
                    door(c, at.clone().add(0, 0.05, 0), at.getYaw(), 40);
                    Fx.ring(at.clone().add(0, 0.1, 0), 1.4, 24, c.c1, c.c2, 1.5f);
                    c.eff(t, LEVITATION, 1.5, 3);
                    c.eff(t, DARKNESS, 4, 0);
                    c.hit(t, 4);
                    c.sound(at, "block.portal.trigger:0.3:1.4, entity.shulker.shoot:1:0.6");
                    Fx.later(32, () -> {
                        if (!t.isValid()) return;
                        t.removePotionEffect(LEVITATION);
                        t.setVelocity(new Vector(0, -2.6, 0));
                        Fx.hoop(t.getLocation().add(0, 1, 0), new Vector(0, 1, 0), 1.2, 20, c.c3, c.c1, 1.3f);
                        Fx.later(8, () -> {
                            if (!t.isValid()) return;
                            c.hit(t, 4);
                            Fx.crack(t.getLocation(), 2.5, 6, c.c1, c.c2);
                            c.sound(t.getLocation(), "entity.generic.big_fall:1:0.6");
                        });
                    });
                    return true;
                });

        w.seq(3, "Wanderer",
                Passive.of("The road is home: 15% faster.").speed(0.15),
                "Star Gate", 90, 70,
                "Open a star gate. You and every ally within 6 blocks travel to where you look, up to 120 blocks away.",
                c -> {
                    Location to = c.safe(c.ground(c.aimAt(120)));
                    if (to == null) return c.fail("No room on the other side.");
                    List<Player> group = c.allies(c.feet(), 6, true);
                    Location at = c.feet();
                    Fx.sigil(at.clone().add(0, 0.05, 0), 6, 8, 0, c.c1, c.c2);
                    c.sound("block.end_portal.spawn:0.6:1.4, block.beacon.activate:0.8:1.6");
                    Fx.repeat(20, 1, i -> Fx.ring(at.clone().add(0, i * 0.15, 0), 6 - i * 0.2, 30, c.c3, c.c1, 1.2f));
                    Fx.later(20, () -> {
                        for (Player a : group) {
                            Location dst = c.safe(to.clone().add(Fx.rand(-2, 2), 0, Fx.rand(-2, 2)));
                            if (dst == null) dst = to;
                            dst.setYaw(a.getLocation().getYaw());
                            a.teleport(dst);
                            a.setFallDistance(0);
                        }
                        Fx.pillar(to, 6, 2, c.c3, c.c1);
                        Fx.burst(to.clone().add(0, 1, 0), c.c1, c.c3, 24, 3);
                        c.sound(to, "entity.enderman.teleport:1:0.6, block.amethyst_block.chime:1:1.2");
                    });
                    return true;
                });

        w.seq(2, "Planeswalker",
                Passive.of("Space holds you: no fall damage.").flag(Flag.NO_FALL),
                "Spatial Cut", 30, 70,
                "Slice space itself in a 14 block line. Everything in it takes 9 damage and is thrown aside.",
                c -> {
                    Location start = c.eye().subtract(0, 0.2, 0);
                    Location end = c.beam(14, 1.2, true, l -> {
                        Fx.dust(l, c.c3, c.c1, 1.4f);
                        Fx.p(l, Particle.REVERSE_PORTAL, 2, 0.05, 0.02);
                    }, t -> {
                        c.hit(t, 9);
                        c.knock(t, t.getLocation().add(c.right()), 1.1, 0.35);
                    });
                    Disp.glow(Disp.beam(start, c.dir(), Material.BLACK_STAINED_GLASS, 0.06f, (float) start.distance(end), 14), c.c3);
                    Fx.line(start, end, 0.15, org.bukkit.Color.WHITE, c.c1, 0.8f);
                    c.sound("entity.player.attack.sweep:1:0.5, block.glass.break:1:0.6, entity.warden.sonic_boom:0.3:2");
                    return true;
                });

        w.seq(1, "Key of Stars",
                Passive.of("A key to every door: Resistance I and +4 armor.").eff(RESISTANCE, 0).attr(Attribute.ARMOR, 4),
                "Starfall Gate", 90, 100,
                "Open a gate to the stars above where you look. 14 falling stars, 4 damage each.",
                c -> {
                    Location at = c.aimGround(40);
                    Location sky = at.clone().add(0, 12, 0);
                    Fx.repeat(30, 2, i -> {
                        Fx.ring(sky, 5, 40, c.c3, c.c1, 1.6f);
                        Fx.ring(sky, 3.5, 30, c.c1, c.c2, 1.2f);
                        Fx.p(sky, Particle.END_ROD, 6, 4, 0.2, 4, 0.01);
                    });
                    c.rain(at, 6, 14, 40, Material.SEA_LANTERN, 4, 2);
                    c.sound(at, "block.end_portal.spawn:0.5:1.8, block.beacon.power_select:1:0.6");
                    return true;
                });

        w.seq(0, "Door",
                Passive.of("Unbound by space: Speed II, no fall damage and a 15% chance to dodge.")
                        .eff(SPEED, 1).flag(Flag.NO_FALL).flag(Flag.DODGE, 0.15),
                "Door to Everywhere", 240, 150,
                "For 15 seconds every door is open. Each time you sneak you blink 15 blocks forward, hurting enemies at both ends for 4.",
                c -> {
                    boolean[] was = {true};
                    c.sound("block.end_portal.spawn:1:1, block.beacon.activate:1:1.6");
                    c.glyph(c.eye().add(0, 1, 0), "◈", 2.4f, 40);
                    Fx.repeat(75, 4, i -> {
                        if (!c.p.isOnline() || c.p.isDead()) throw new Fx.Stop();
                        if (i % 2 == 0) Fx.ring(c.feet().add(0, 0.1, 0), 1, 14, c.c1, c.c2, 1f);
                        boolean s = c.p.isSneaking();
                        if (s && !was[0]) {
                            Location from = c.feet();
                            door(c, from, from.getYaw(), 16);
                            Location to = c.blink(15);
                            door(c, to, to.getYaw() + 180, 16);
                            Fx.helix(from.clone().add(0, 1, 0), to.clone().add(0, 1, 0), 0.4, 3, c.c1, c.c3, 0.9f);
                            c.hitAll(from, 3, 4);
                            c.hitAll(to, 3, 4);
                            c.sound(to, "entity.enderman.teleport:1:1.4");
                        }
                        was[0] = s;
                    });
                    return true;
                });

        return w;
    }
}
