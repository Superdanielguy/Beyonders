package com.beyonders.pathways;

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
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

import static org.bukkit.potion.PotionEffectType.*;

/** ♆ Red Priest: hunters, provokers, pyromaniacs and conquerors. */
public final class RedPriest {

    private RedPriest() {}

    static void fireball(com.beyonders.ability.CastCtx c, Location start, Vector dir, double dmg, double r) {
        c.projectile(start, dir, 1.5, 35, 0.7, false,
                l -> { Fx.p(l, Particle.FLAME, 3, 0.1, 0.02); Fx.dust(l, c.c1, c.c3, 1.4f); Fx.p(l, Particle.SMOKE, 1, 0.05, 0.01); },
                (l, t) -> {
                    Fx.p(l, Particle.LAVA, 6, 0.3, 0.1);
                    Fx.burst(l, c.c1, c.c3, 12, r);
                    for (LivingEntity e : c.hitAll(l, r, dmg)) c.fire(e, 4);
                    c.sound(l, "entity.generic.explode:0.5:1.4, entity.blaze.hurt:0.6:0.8");
                });
    }

    public static Pathway build() {
        Pathway w = new Pathway("redpriest", "Red Priest", "♆",
                Fx.rgb(255, 70, 40), Fx.rgb(70, 10, 5), Fx.rgb(255, 200, 120),
                Material.CAMPFIRE, Material.BLAZE_POWDER, Acting.KILL_ANY,
                "Hunters and pyromaniacs. War, fire and conquest.");

        w.seq(9, "Hunter",
                Passive.of("Hunter's eyes: Night Vision and +1 attack damage.").eff(NIGHT_VISION, 0).attr(Attribute.ATTACK_DAMAGE, 1),
                "Trap", 20, 10,
                "Set a hidden trap at your feet for 30 seconds. The first enemy to step on it takes 5 damage and is rooted for 2 seconds.",
                c -> {
                    Location at = c.feet();
                    BlockDisplay t1 = Disp.block(at.clone().add(0, 0.03, 0), Material.TRIPWIRE_HOOK, 0.6f, 0.05f, 0.6f, 600);
                    c.sound("block.tripwire.attach:1:1, block.chain.place:1:1.2");
                    Fx.repeat(150, 4, i -> {
                        if (!t1.isValid()) throw new Fx.Stop();
                        if (i % 5 == 0) Fx.ring(at.clone().add(0, 0.05, 0), 0.6, 6, c.c1, c.c2, 0.6f);
                        for (LivingEntity e : c.enemies(at, 1.3)) {
                            c.hit(e, 5);
                            c.stun(e, 2);
                            Disp.spikes(at, Material.IRON_BARS, 6, 0.6, 1f, 0.12f, 20);
                            c.sound(at, "block.chain.break:1:0.6, entity.player.hurt_sweet_berry_bush:1:0.8");
                            t1.remove();
                            throw new Fx.Stop();
                        }
                    });
                    return true;
                });

        w.seq(8, "Provoker",
                Passive.of("You draw anger and laugh at it: +2 armor.").attr(Attribute.ARMOR, 2),
                "Provoke", 25, 15,
                "Taunt every enemy within 12 blocks. Monsters target you, and everyone gets Weakness and Glowing while you get Resistance.",
                c -> {
                    for (LivingEntity t : c.enemies(c.feet(), 12)) {
                        if (t instanceof org.bukkit.entity.Mob m) m.setTarget(c.p);
                        c.eff(t, WEAKNESS, 6, 0);
                        c.eff(t, GLOWING, 6, 0);
                        c.marker(t, "!");
                    }
                    c.self(RESISTANCE, 6, 0);
                    c.wave(c.feet(), 12);
                    c.sound("entity.ravager.roar:0.6:1.6, entity.pillager.celebrate:1:0.8");
                    return true;
                });

        w.seq(7, "Pyromaniac",
                Passive.of("Fire is your friend: fire and lava cannot hurt you.").flag(Flag.FIRE_IMMUNE),
                "Fireball Barrage", 15, 25,
                "Throw 3 fireballs in a spread. 4 damage each in a small blast, and they set targets alight.",
                c -> {
                    for (int i = -1; i <= 1; i++) {
                        Vector d = c.dir().rotateAroundY(Math.toRadians(i * 8));
                        int k = i;
                        Fx.later((i + 1) * 3, () -> fireball(c, c.eye().add(d.clone().multiply(0.6)).subtract(0, 0.2, 0), d, 4, 2));
                    }
                    c.sound("entity.blaze.shoot:1:0.8, entity.ghast.shoot:0.6:1.2");
                    return true;
                });

        w.seq(6, "Conspirer",
                Passive.of("Always a plan B: 10% chance to dodge.").flag(Flag.DODGE, 0.1),
                "Flame Clone", 40, 35,
                "Leave a clone of flame where you stand and dash away. After 3 seconds the clone explodes for 8 damage.",
                c -> {
                    Location at = c.feet();
                    ArmorStand d = c.decoy(at, 3.2);
                    for (LivingEntity t : c.enemies(at, 15)) if (t instanceof org.bukkit.entity.Mob m) m.setTarget(null);
                    c.p.setVelocity(c.flat().multiply(-1.4).setY(0.4));
                    c.state("nofall", 3);
                    Fx.repeat(12, 5, i -> { if (d.isValid()) Fx.p(d.getLocation().add(0, 1, 0), Particle.FLAME, 6, 0.3, 0.6, 0.3, 0.02); });
                    Fx.later(60, () -> {
                        Location l = at.clone().add(0, 1, 0);
                        Fx.burst(l, c.c1, c.c3, 24, 3);
                        Fx.p(l, Particle.EXPLOSION, 2, 0.3, 0);
                        Fx.p(l, Particle.FLAME, 40, 1, 0.2);
                        for (LivingEntity t : c.hitAll(l, 4, 8)) c.fire(t, 5);
                        c.sound(l, "entity.generic.explode:1:0.8");
                    });
                    c.sound("entity.blaze.ambient:1:1.2, entity.illusioner.mirror_move:1:0.8");
                    return true;
                });

        w.seq(5, "Reaper",
                Passive.of("A reaper's swing: 20% more melee damage.").flag(Flag.MELEE_BONUS, 0.2),
                "Reap", 20, 40,
                "Swing a blade of fire in a wide arc. 8 damage to everything in front of you within 5 blocks.",
                c -> {
                    Location at = c.chest();
                    Vector f = c.flat();
                    Fx.arc(at, c.feet().getYaw(), 4.5, 180, -15, c.c3, c.c1);
                    Fx.arc(at, c.feet().getYaw(), 3.5, 180, -15, c.c1, c.c2);
                    for (LivingEntity t : c.enemies(at, 5)) {
                        Vector to = t.getLocation().toVector().subtract(c.feet().toVector()).setY(0).normalize();
                        if (to.dot(f) < 0) continue;
                        c.hit(t, 8);
                        c.fire(t, 4);
                        c.knock(t, c.feet(), 0.8, 0.3);
                    }
                    c.sound("entity.player.attack.sweep:1:0.5, item.firecharge.use:1:0.8");
                    return true;
                });

        w.seq(4, "Iron-blooded Knight",
                Passive.of("Iron blood: +4 armor and Resistance I.").attr(Attribute.ARMOR, 4).eff(RESISTANCE, 0),
                "Steel Army", 90, 60,
                "Call 2 iron soldiers that fight for you for 30 seconds.",
                c -> {
                    c.summon(EntityType.IRON_GOLEM, 2, 30, c.front(2), m -> m.setCustomName(c.hex + "Iron Soldier"));
                    c.sigil(c.feet(), 3);
                    c.sound("entity.iron_golem.repair:1:0.6, block.anvil.land:0.6:0.8");
                    return true;
                });

        w.seq(3, "War Bishop",
                Passive.of("War is holy: Strength I.").eff(STRENGTH, 0),
                "War Banner", 70, 65,
                "Plant a war banner for 15 seconds. Allies within 10 blocks get Strength II, Speed and Resistance; enemies are weakened.",
                c -> {
                    Location at = c.feet();
                    BlockDisplay pole = Disp.block(at.clone().add(0, 1.6, 0), Material.DARK_OAK_LOG, 0.15f, 3.2f, 0.15f, 300);
                    BlockDisplay flag = Disp.block(at.clone().add(0.5, 2.6, 0), Material.RED_WOOL, 1f, 0.8f, 0.05f, 300);
                    Disp.glow(flag, c.c1);
                    c.sound("item.armor.equip_chain:1:0.6, event.raid.horn:0.4:1");
                    c.zone(at, 10, 15,
                            i -> { Fx.ring(at.clone().add(0, 0.1, 0), 10, 50, c.c1, c.c2, 1.3f); Fx.p(at.clone().add(0, 3.4, 0), Particle.FLAME, 2, 0.2, 0.01); },
                            e -> c.eff(e, WEAKNESS, 2, 0),
                            a -> { c.eff(a, STRENGTH, 2, 1); c.eff(a, SPEED, 2, 0); c.eff(a, RESISTANCE, 2, 0); });
                    return true;
                });

        w.seq(2, "Weather Warlock",
                Passive.of("The heat of battle: +4 hearts.").hearts(4),
                "Firestorm", 90, 85,
                "Call a firestorm 12 blocks wide for 8 seconds. Fireballs rain down, 3 damage each, and everything inside burns.",
                c -> {
                    Location at = c.aimGround(30);
                    c.sound(at, "entity.blaze.ambient:1:0.5, block.fire.ambient:1:0.6, entity.ghast.warn:0.4:0.6");
                    c.zone(at, 12, 8,
                            i -> {
                                Fx.p(at.clone().add(0, 8, 0), Particle.LARGE_SMOKE, 20, 10, 1, 10, 0);
                                for (int k = 0; k < 2; k++) {
                                    Location top = at.clone().add(Fx.rand(-12, 12), 14, Fx.rand(-12, 12));
                                    fireball(c, top, new Vector(Fx.rand(-0.2, 0.2), -1, Fx.rand(-0.2, 0.2)), 3, 2);
                                }
                            },
                            e -> c.fire(e, 2),
                            null);
                    return true;
                });

        w.seq(1, "Conqueror",
                Passive.of("You were born to conquer: Strength I and +2 armor toughness.").eff(STRENGTH, 0).attr(Attribute.ARMOR_TOUGHNESS, 2),
                "Conquest", 90, 100,
                "Claim the battlefield within 15 blocks. Enemies are stripped of good effects, slowed and take 12 damage. You gain Absorption for each one.",
                c -> {
                    Location at = c.feet();
                    int n = 0;
                    for (LivingEntity t : c.enemies(at, 15)) {
                        c.strip(t);
                        c.eff(t, SLOWNESS, 5, 1);
                        c.hit(t, 12);
                        Fx.line(c.chest(), t.getLocation().add(0, 1, 0), 0.4, c.c3, c.c1, 1f);
                        n++;
                    }
                    c.self(ABSORPTION, 15, Math.min(4, n));
                    Fx.pillar(at, 8, 2, c.c3, c.c1);
                    c.nova(at, 15, 12, t -> {});
                    c.sound("event.raid.horn:1:0.8, entity.ravager.roar:1:0.6");
                    return true;
                });

        w.seq(0, "Red Priest",
                Passive.of("High priest of war: survive one killing blow every 5 minutes, fire can't hurt you, 30% more melee damage.")
                        .flag(Flag.UNDYING).flag(Flag.FIRE_IMMUNE).flag(Flag.MELEE_BONUS, 0.3),
                "Crimson Apocalypse", 300, 150,
                "Set the world on fire. A ring of flame 25 blocks wide explodes outward three times, 12 damage each wave, and burns everything it touches.",
                c -> {
                    Location at = c.feet();
                    c.glyph(at.clone().add(0, 5, 0), "♆", 5f, 80);
                    c.sound("entity.ender_dragon.growl:1:0.5, entity.blaze.shoot:1:0.5");
                    for (int k = 0; k < 3; k++) {
                        Fx.later(k * 25, () -> {
                            c.nova(at, 25, 16, t -> { c.hit(t, 12); c.fire(t, 6); c.launch(t, 0.6); });
                            Fx.repeat(16, 1, i -> {
                                double r = 25.0 * (i + 1) / 16;
                                for (int a = 0; a < 20; a++) {
                                    double an = Math.PI * 2 * a / 20 + i * 0.2;
                                    Fx.p(at.clone().add(Math.cos(an) * r, 0.3, Math.sin(an) * r), Particle.FLAME, 2, 0.2, 0.05);
                                }
                            });
                            c.sound(at, "entity.generic.explode:1:0.6, item.firecharge.use:1:0.5");
                        });
                    }
                    return true;
                });

        return w;
    }
}
