package com.beyonders.pathways;

import com.beyonders.ability.CastCtx;
import com.beyonders.fx.Disp;
import com.beyonders.fx.Fx;
import com.beyonders.path.Acting;
import com.beyonders.path.Flag;
import com.beyonders.path.Passive;
import com.beyonders.path.Pathway;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.LivingEntity;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.bukkit.potion.PotionEffectType.*;

/** ⚡ Tyrant: sea, wind, storm and thunder. */
public final class Tyrant {

    private Tyrant() {}

    static void splash(CastCtx c, Location l, int n) {
        Fx.p(l, Particle.SPLASH, n * 3, 0.4, 0.3, 0.4, 0.2);
        Fx.p(l, Particle.BUBBLE_POP, n, 0.3, 0.2, 0.3, 0.05);
        Fx.p(l, Particle.FALLING_WATER, n, 0.4, 0.2, 0.4, 0);
    }

    public static Pathway build() {
        Pathway w = new Pathway("tyrant", "Tyrant", "⚡",
                Fx.rgb(60, 160, 255), Fx.rgb(10, 30, 90), Fx.rgb(210, 240, 255),
                Material.TRIDENT, Material.PRISMARINE_SHARD, Acting.WATER,
                "Sailors and sea kings. Water, wind, storms and lightning.");

        w.seq(9, "Sailor",
                Passive.of("Child of the sea: Water Breathing and Dolphin's Grace.").eff(WATER_BREATHING, 0).eff(DOLPHINS_GRACE, 0),
                "Riptide Surge", 10, 10,
                "Surge forward on a wave. 3 damage to everything you pass through.",
                c -> {
                    c.dash(c.dir().multiply(1.6).setY(Math.max(0.25, c.dir().getY() * 1.6)), 10, 1.4,
                            l -> { splash(c, l, 2); Fx.dust(l, c.c1, c.c2, 1.4f); },
                            t -> { c.hit(t, 3); c.knock(t, c.feet(), 0.6, 0.3); });
                    c.sound("item.trident.riptide_1:1:1, entity.player.splash:0.8:1.2");
                    return true;
                });

        w.seq(8, "Folk of Rage",
                Passive.of("Anger of the deep: Strength while under half health.").flag(Flag.RAGE),
                "Rage", 40, 20,
                "Let the sea's anger out. Strength II and Speed for 10 seconds.",
                c -> {
                    c.self(STRENGTH, 10, 1);
                    c.self(SPEED, 10, 0);
                    c.wave(c.feet(), 5);
                    Fx.p(c.chest(), Particle.ANGRY_VILLAGER, 5, 0.4, 0);
                    splash(c, c.chest(), 6);
                    c.sound("entity.ravager.roar:1:1.4, entity.elder_guardian.curse:0.4:1.6");
                    return true;
                });

        w.seq(7, "Seafarer",
                Passive.of("Sea legs: +1 attack damage.").attr(Attribute.ATTACK_DAMAGE, 1),
                "Water Whip", 12, 15,
                "Lash a whip of water 12 blocks. 5 damage and the target is pulled to you.",
                c -> {
                    Location s = c.chest().add(c.flat().multiply(0.5));
                    Location e = c.beam(12, 0.7, false, l -> {
                        Fx.dust(l, c.c1, c.c3, 1.2f);
                        Fx.p(l, Particle.FALLING_WATER, 1, 0.05, 0);
                    }, t -> {
                        c.hit(t, 5);
                        c.pull(t, c.feet(), 1.4);
                    });
                    Fx.helix(s, e, 0.25, 4, c.c1, c.c3, 0.9f);
                    splash(c, e, 4);
                    c.sound("entity.player.splash.high_speed:1:1.4, entity.fishing_bobber.retrieve:1:0.6");
                    return true;
                });

        w.seq(6, "Wind-blessed",
                Passive.of("The wind catches you: no fall damage.").flag(Flag.NO_FALL),
                "Gale", 15, 20,
                "Blast a gale in front of you. Enemies within 8 blocks are thrown far back for 3 damage, and you are lifted up.",
                c -> {
                    Vector f = c.dir();
                    for (LivingEntity t : c.enemies(c.chest(), 8)) {
                        Vector to = t.getLocation().toVector().subtract(c.feet().toVector()).normalize();
                        if (to.dot(f) < 0.4) continue;
                        c.hit(t, 3);
                        t.setVelocity(f.clone().multiply(2.2).setY(0.6));
                    }
                    c.p.setVelocity(c.p.getVelocity().setY(1));
                    for (int i = 0; i < 6; i++) Fx.p(c.ahead(1 + i), Particle.GUST, 1, 0.3 * i, 0);
                    for (int i = 1; i < 8; i++) Fx.hoop(c.ahead(i), f, 0.3 + i * 0.25, 10 + i * 2, c.c3, c.c1, 0.9f);
                    c.sound("entity.breeze.wind_burst:1:0.8, entity.wind_charge.wind_burst:1:0.6");
                    return true;
                });

        w.seq(5, "Ocean Songster",
                Passive.of("Your voice carries over water: +2 armor.").attr(Attribute.ARMOR, 2),
                "Siren Song", 40, 45,
                "Sing the sea's song for 5 seconds. Enemies within 12 blocks are slowed, sick and take 2 damage a second.",
                c -> {
                    Location at = c.feet();
                    c.sound("block.conduit.ambient:1:1.4, block.note_block.flute:1:0.8, block.note_block.flute:1:1.2");
                    c.zone(at, 12, 5,
                            i -> {
                                Fx.p(c.eye().add(0, 0.5, 0), Particle.NOTE, 3, 0.5, 0.3, 0.5, 1);
                                Fx.ring(at.clone().add(0, 0.3 + (i % 4) * 0.4, 0), 2 + (i % 4) * 2.5, 30, c.c1, c.c2, 1.1f);
                            },
                            e -> { c.eff(e, SLOWNESS, 2, 1); c.eff(e, NAUSEA, 3, 0); c.hit(e, 2); },
                            null);
                    return true;
                });

        w.seq(4, "Cataclysmic Interrer",
                Passive.of("Storm-hardened: Resistance I.").eff(RESISTANCE, 0),
                "Tsunami", 45, 60,
                "Raise a wall of water 7 wide that rolls 20 blocks forward. 8 damage and everything is carried with it.",
                c -> {
                    Vector f = c.flat();
                    Vector side = c.right();
                    Location base = c.feet().add(f.clone().multiply(1.5));
                    List<BlockDisplay> wall = new ArrayList<>();
                    for (int k = -3; k <= 3; k++) {
                        Location q = base.clone().add(side.clone().multiply(k));
                        q.setDirection(f);
                        wall.add(Disp.part(q, Material.BLUE_STAINED_GLASS, 1.05f, 3.2f - Math.abs(k) * 0.3f, 0.8f, -0.52f, 0, -0.4f, 30));
                        wall.add(Disp.part(q, Material.LIGHT_BLUE_STAINED_GLASS, 1.05f, 0.5f, 0.9f, -0.52f, 3.2f - Math.abs(k) * 0.3f, -0.45f, 30));
                    }
                    Set<UUID> hit = new HashSet<>();
                    c.sound("ambient.underwater.enter:1:0.6, entity.generic.splash:1:0.5, weather.rain.above:1:0.6");
                    Fx.repeat(20, 1, i -> {
                        Vector step = f.clone().multiply(1);
                        for (BlockDisplay b : wall) Disp.moveTo(b, b.getLocation().add(step), 1);
                        Location front = base.clone().add(f.clone().multiply(i + 1));
                        for (int k = -3; k <= 3; k++) splash(c, front.clone().add(side.clone().multiply(k)).add(0, 1, 0), 1);
                        for (LivingEntity t : c.enemies(front.clone().add(0, 1, 0), 4)) {
                            if (hit.add(t.getUniqueId())) c.hit(t, 8);
                            t.setVelocity(f.clone().multiply(1.1).setY(0.25));
                        }
                    });
                    return true;
                });

        w.seq(3, "Sea King",
                Passive.of("Lightning knows its king: lightning cannot hurt you.").flag(Flag.LIGHTNING_IMMUNE),
                "Lightning Spear", 25, 60,
                "Hurl a spear of the sea. Where it lands, lightning strikes for 10 damage within 3 blocks.",
                c -> {
                    Location st = c.eye().add(c.dir().multiply(0.8)).subtract(0, 0.2, 0);
                    ItemDisplay spear = Disp.item(st, Material.TRIDENT, 1.4f, 60);
                    Disp.glow(spear, c.c1);
                    Location face = st.clone();
                    face.setDirection(c.dir());
                    spear.setRotation(face.getYaw(), face.getPitch());
                    c.projectile(st, c.dir(), 2, 40, 0.8, false,
                            l -> { Disp.moveTo(spear, l, 1); Fx.dust(l, c.c3, c.c1, 1.1f); Fx.p(l, Particle.ELECTRIC_SPARK, 1, 0.05, 0); },
                            (l, t) -> {
                                if (spear.isValid()) spear.remove();
                                c.lightning(l, 10, 3);
                                Fx.bolt(l.clone().add(0, 12, 0), l, c.c3, c.c1);
                                Fx.burst(l, c.c3, c.c1, 18, 2.5);
                                c.sound(l, "item.trident.thunder:1:1");
                            });
                    c.sound("item.trident.throw:1:0.6, entity.lightning_bolt.thunder:0.2:2");
                    return true;
                });

        w.seq(2, "Calamity",
                Passive.of("The storm's heart: Strength I.").eff(STRENGTH, 0),
                "Storm", 100, 90,
                "Call a storm 15 blocks wide for 12 seconds. Every second lightning strikes an enemy inside for 5 damage.",
                c -> {
                    Location at = c.feet();
                    c.sound("weather.rain.above:1:0.6, entity.lightning_bolt.thunder:0.6:0.8");
                    c.zone(at, 15, 12,
                            i -> {
                                Location sky = at.clone().add(0, 14, 0);
                                Fx.p(sky, Particle.CLOUD, 30, 12, 0.5, 12, 0);
                                Fx.p(sky, Particle.CAMPFIRE_COSY_SMOKE, 8, 10, 0.5, 10, 0);
                                for (int k = 0; k < 20; k++) {
                                    Location d = at.clone().add(Fx.rand(-15, 15), Fx.rand(2, 12), Fx.rand(-15, 15));
                                    Fx.streak(d, d.clone().add(0, -3, 0), c.c3, 6);
                                }
                            },
                            null, null);
                    Fx.repeat(12, 20, i -> {
                        LivingEntity t = c.nearest(at, 15);
                        List<LivingEntity> all = c.enemies(at, 15);
                        if (!all.isEmpty()) t = all.get((int) (Math.random() * all.size()));
                        if (t == null) return;
                        Location l = t.getLocation();
                        Fx.bolt(l.clone().add(Fx.rand(-2, 2), 14, Fx.rand(-2, 2)), l, c.c3, c.c1);
                        c.lightning(l, 5, 1.5);
                    });
                    return true;
                });

        w.seq(1, "Thunder God",
                Passive.of("Thunder is your footstep: Speed I.").eff(SPEED, 0),
                "Thunder Rain", 90, 100,
                "Bring down 20 bolts of lightning in 3 seconds around where you look. 6 damage each.",
                c -> {
                    Location at = c.aimGround(40);
                    c.sound(at, "entity.lightning_bolt.thunder:1:0.6");
                    Fx.repeat(20, 3, i -> {
                        Location l = c.ground(at.clone().add(Fx.rand(-12, 12), 4, Fx.rand(-12, 12)));
                        Fx.bolt(l.clone().add(0, 16, 0), l, c.c3, c.c1);
                        c.lightning(l, 6, 2.5);
                        Fx.crack(l, 1.5, 4, c.c1, c.c2);
                    });
                    return true;
                });

        w.seq(0, "Tyrant",
                Passive.of("Lord of seas and skies: survive one killing blow every 5 minutes, breathe water, and lightning cannot hurt you.")
                        .flag(Flag.UNDYING).flag(Flag.LIGHTNING_IMMUNE).eff(WATER_BREATHING, 0),
                "Wrath of the Sea", 300, 150,
                "Become the storm for 20 seconds. You grow, you fly, and every 2 seconds lightning strikes the nearest enemy within 25 blocks for 12 damage.",
                c -> {
                    c.grow(0.6, 20);
                    c.fly(20);
                    c.self(RESISTANCE, 20, 1);
                    c.glyph(c.eye().add(0, 1.4, 0), "⚡", 3f, 40);
                    c.sound("entity.lightning_bolt.thunder:1:0.5, entity.elder_guardian.curse:1:0.6, block.beacon.activate:1:0.6");
                    Fx.repeat(40, 10, i -> {
                        if (!c.p.isOnline() || c.p.isDead()) throw new Fx.Stop();
                        Fx.ring(c.feet().add(0, 0.2, 0), 2.5, 24, c.c3, c.c1, 1.4f);
                        Fx.p(c.chest(), Particle.ELECTRIC_SPARK, 12, 0.6, 0.8, 0.6, 0.1);
                        if (i % 2 == 0) {
                            LivingEntity t = c.nearest(c.feet(), 25);
                            if (t != null) {
                                Fx.bolt(c.chest(), t.getLocation().add(0, 1, 0), c.c3, c.c1);
                                c.lightning(t.getLocation(), 12, 2);
                            }
                        }
                    });
                    return true;
                });

        return w;
    }
}
