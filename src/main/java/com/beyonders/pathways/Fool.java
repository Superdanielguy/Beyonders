package com.beyonders.pathways;

import com.beyonders.fx.Disp;
import com.beyonders.fx.Fx;
import com.beyonders.path.Acting;
import com.beyonders.path.Flag;
import com.beyonders.path.Passive;
import com.beyonders.path.Pathway;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

import java.util.List;

import static org.bukkit.potion.PotionEffectType.*;

/** ✧ Fool: divination, paper, puppets and the gray fog. */
public final class Fool {

    private Fool() {}

    public static Pathway build() {
        Color fog = Fx.rgb(200, 200, 215);
        Pathway w = new Pathway("fool", "Fool", "✧",
                Fx.rgb(185, 163, 255), Fx.rgb(52, 40, 92), Fx.rgb(255, 236, 190),
                Material.PAPER, Material.PAPER, Acting.CAST_SEEN,
                "Seers, clowns and puppet masters. Trickery and divination.");

        w.seq(9, "Seer",
                Passive.of("Spirit Vision shows invisible things near you. You feel it when someone stares at you.")
                        .flag(Flag.SPIRIT_VISION).flag(Flag.DANGER_SENSE),
                "Divination", 30, 15,
                "Flip a coin to the spirit world. It points you to the nearest enemy player and tells you how far they are.",
                c -> {
                    Player best = null;
                    double bd = 800 * 800;
                    for (Player o : c.world().getPlayers()) {
                        if (o == c.p || !c.enemy(o)) continue;
                        double dd = o.getLocation().distanceSquared(c.feet());
                        if (dd < bd) { bd = dd; best = o; }
                    }
                    Location hand = c.chest().add(c.flat().multiply(0.6));
                    ItemDisplay coin = Disp.item(hand, Material.GOLD_NUGGET, 0.55f, 34);
                    Disp.drift(coin, new Vector(0, 1.1, 0), 14);
                    Disp.spin(coin, 720, 14);
                    c.sound("entity.illusioner.prepare_mirror:0.8:1.4, block.amethyst_block.chime:1:1.2, item.book.page_turn:0.6:1.5");
                    c.sigil(c.feet(), 1.6);
                    Player t = best;
                    Fx.later(16, () -> {
                        if (t == null) { c.bar("&7The spirit world is silent. &8· &7No one near."); return; }
                        Vector dir = t.getLocation().toVector().subtract(c.feet().toVector());
                        int dist = (int) dir.length();
                        dir.setY(0).normalize();
                        Location s = c.chest();
                        for (int i = 1; i <= 14; i++) Fx.dust(s.clone().add(dir.clone().multiply(i * 0.55)), c.c1, c.c2, 1.5f - i * 0.07f);
                        Fx.burst(s.clone().add(dir.clone().multiply(8)), c.c1, c.c3, 8, 1);
                        c.glyph(c.chest().add(0, 1.4, 0).add(dir.clone().multiply(1.2)), "➹", 1.4f, 40);
                        c.bar(c.hex + "&l✧ " + t.getName() + " &8· &7" + dist + "m");
                        c.sound("block.note_block.chime:1:1.6");
                    });
                    return true;
                });

        w.seq(8, "Clown",
                Passive.of("A clown's balance: 10% faster, half fall damage, and a small chance to slip out of hits.")
                        .speed(0.1).flag(Flag.FALL_REDUCE, 0.5).flag(Flag.DODGE, 0.08),
                "Paper Daggers", 8, 10,
                "Flick five paper cards, hard as steel, in a fan. 2.5 damage each.",
                c -> {
                    for (int k = -2; k <= 2; k++) {
                        Vector v = c.dir().rotateAroundY(Math.toRadians(k * 7));
                        Location st = c.eye().add(v.clone().multiply(0.8)).subtract(0, 0.25, 0);
                        ItemDisplay card = Disp.item(st, Material.PAPER, 0.45f, 30);
                        c.projectile(st, v, 1.7, 24, 0.5, false,
                                l -> { Disp.moveTo(card, l, 1); Fx.dust(l, c.c3, c.c1, 0.5f); },
                                (l, t) -> {
                                    if (card.isValid()) card.remove();
                                    Fx.p(l, Particle.POOF, 2, 0.05, 0.02);
                                    if (t != null) { c.hit(t, 2.5); Fx.p(l, Particle.CRIT, 6, 0.1, 0.2); }
                                });
                    }
                    c.sound("entity.player.attack.sweep:0.8:1.7, item.book.page_turn:1:1.8, entity.breeze.shoot:0.4:1.8");
                    return true;
                });

        w.seq(7, "Magician",
                Passive.of("Fire Resistance. Flames bend around a magician.")
                        .eff(FIRE_RESISTANCE, 0),
                "Paper Substitute", 40, 25,
                "Fold a paper double for 10 seconds. The next hit you take lands on the paper and you reappear 7 blocks back.",
                c -> {
                    c.state("substitute", 10);
                    Disp.orbit(c.p, Material.PAPER, 6, 0.9, 1.1, 0.4f, 200, 10);
                    c.sound("item.book.page_turn:1:1.2, entity.illusioner.prepare_mirror:0.8:1.2, block.enchantment_table.use:0.6:1.6");
                    c.ring(c.feet().add(0, 0.1, 0), 1.2);
                    Fx.spiral(c.feet(), 1, 2.2, 30, 2, c.c3, c.c1, 1f);
                    return true;
                });

        w.seq(6, "Faceless",
                Passive.of("A body without a fixed shape: Jump Boost I and 30% less fall damage.")
                        .eff(JUMP_BOOST, 0).flag(Flag.FALL_REDUCE, 0.3),
                "Faceless", 60, 35,
                "Your face slides away. Enemies cannot see you for 8 seconds and you move with Speed II.",
                c -> {
                    Location h = c.eye().add(c.flat().multiply(0.5));
                    var mask = Disp.text(h, "&f&l☺", 1.6f, 26);
                    Fx.later(8, () -> { if (mask.isValid()) mask.text(com.beyonders.util.Txt.c(c.hex + "&l?")); });
                    Disp.drift(mask, new Vector(0, 0.8, 0), 20);
                    Fx.p(c.chest(), Particle.LARGE_SMOKE, 20, 0.3, 0.6, 0.3, 0.02);
                    Fx.burst(c.chest(), fog, c.c2, 14, 1.8);
                    c.hide(8);
                    c.self(INVISIBILITY, 8, 0);
                    c.self(SPEED, 8, 1);
                    c.sound("entity.illusioner.mirror_move:1:0.8, block.wool.break:1:0.6, entity.allay.item_thrown:0.6:0.8");
                    return true;
                });

        w.seq(5, "Marionettist",
                Passive.of("Spirit Body Threads: you can always see invisible things near you, and your will is heavier. +2 armor.")
                        .flag(Flag.SPIRIT_VISION).attr(Attribute.ARMOR, 2),
                "Marionette Strings", 35, 40,
                "Hook the spirit threads of a target within 20 blocks. Yank them in front of you and hang them there for 3 seconds. 4 damage and Weakness II.",
                c -> {
                    LivingEntity t = c.aim(20);
                    if (t == null) return c.fail("No target.");
                    c.sound("block.chain.place:1:1.6, entity.illusioner.cast_spell:0.8:1.4, block.tripwire.attach:1:0.6");
                    Fx.repeat(6, 1, i -> {
                        for (int k = -1; k <= 1; k++) {
                            Location hand = c.chest().add(c.right().multiply(k * 0.3)).add(c.flat().multiply(0.4));
                            Fx.line(hand, t.getLocation().add(0, t.getHeight() * 0.7, 0), 0.35, c.c3, c.c1, 0.5f);
                        }
                    });
                    Fx.later(6, () -> {
                        if (!t.isValid()) return;
                        c.teleport(t, c.front(2.5));
                        c.stun(t, 3);
                        c.hit(t, 4);
                        c.eff(t, WEAKNESS, 5, 1);
                        c.marker(t, "♟");
                        Fx.burst(t.getLocation().add(0, 1, 0), c.c1, c.c2, 10, 1.4);
                        Fx.repeat(20, 3, i -> {
                            if (!t.isValid()) throw new Fx.Stop();
                            Location head = t.getLocation().add(0, t.getHeight(), 0);
                            for (int k = 0; k < 4; k++) {
                                double a = Math.PI / 2 * k + i * 0.2;
                                Fx.line(head.clone().add(Math.cos(a) * 0.3, 0, Math.sin(a) * 0.3), head.clone().add(Math.cos(a) * 0.6, 3, Math.sin(a) * 0.6), 0.4, c.c3, c.c1, 0.5f);
                            }
                        });
                    });
                    return true;
                });

        w.seq(4, "Bizarro Sorcerer",
                Passive.of("Bizarre vitality: Regeneration I at all times.")
                        .eff(REGENERATION, 0),
                "Grafting", 25, 45,
                "Graft your position onto a target within 25 blocks. You swap places, they reel with Nausea and take 5 damage.",
                c -> {
                    LivingEntity t = c.aim(25);
                    if (t == null) return c.fail("No target.");
                    Location a = c.feet(), b = t.getLocation();
                    Fx.hoop(a.clone().add(0, 1, 0), c.dir(), 1.1, 18, c.c1, c.c2, 1.3f);
                    Fx.hoop(b.clone().add(0, 1, 0), c.dir(), 1.1, 18, c.c1, c.c2, 1.3f);
                    Fx.helix(a.clone().add(0, 1, 0), b.clone().add(0, 1, 0), 0.4, 3, c.c1, c.c3, 1f);
                    Location ta = a.clone(); ta.setYaw(t.getLocation().getYaw()); ta.setPitch(t.getLocation().getPitch());
                    Location pb = b.clone(); pb.setYaw(a.getYaw()); pb.setPitch(a.getPitch());
                    t.teleport(ta);
                    c.p.teleport(pb);
                    c.hit(t, 5);
                    c.eff(t, NAUSEA, 4, 0);
                    c.eff(t, BLINDNESS, 1.5, 0);
                    c.sound("entity.enderman.teleport:1:0.7, entity.illusioner.mirror_move:1:0.6");
                    c.sound(b, "entity.enderman.teleport:1:0.7");
                    return true;
                });

        w.seq(3, "Scholar of Yore",
                Passive.of("History remembers you: Resistance I and +2 armor.")
                        .eff(RESISTANCE, 0).attr(Attribute.ARMOR, 2),
                "Historical Projection", 60, 60,
                "Pull 3 projections out of the gray fog of history. They fight for you for 20 seconds.",
                c -> {
                    Location at = c.front(2);
                    Fx.sphere(at.clone().add(0, 1, 0), 2.2, 60, fog, c.c2, 1.4f);
                    Fx.p(at.clone().add(0, 1, 0), Particle.CLOUD, 30, 1, 0.8, 1, 0.02);
                    c.summon(EntityType.VEX, 3, 20, at, m -> {
                        m.customName(com.beyonders.util.Txt.c(c.hex + "Projection"));
                        m.setGlowing(true);
                    });
                    c.sound("entity.evoker.prepare_summon:1:0.7, ambient.soul_sand_valley.additions:1:0.8, block.beacon.power_select:0.6:0.6");
                    return true;
                });

        w.seq(2, "Miracle Invoker",
                Passive.of("Miracles follow you: +4 Luck and you can never be blinded.")
                        .attr(Attribute.LUCK, 4).flag(Flag.DARK_RESIST),
                "Miracle", 120, 90,
                "Ask for a miracle. You and allies within 12 blocks are healed fully, cleansed, and get Resistance III and 4 extra hearts.",
                c -> {
                    Location at = c.feet();
                    c.sound("block.beacon.activate:1:1.4, item.totem.use:0.5:1.4, block.amethyst_block.resonate:1:0.8");
                    c.glyph(at.clone().add(0, 3.2, 0), "✧", 3.2f, 50);
                    Fx.repeat(20, 2, i -> Fx.dome(at, 4 + i * 0.4, 40, c.c3, c.c1, 1.2f));
                    for (Player a : c.allies(at, 12, true)) {
                        c.heal(a, 40);
                        c.cleanse(a);
                        c.eff(a, RESISTANCE, 6, 2);
                        c.eff(a, ABSORPTION, 20, 1);
                        Fx.pillar(a.getLocation(), 4, 0.9, c.c3, c.c1);
                    }
                    return true;
                });

        w.seq(1, "Attendant of Mysteries",
                Passive.of("Your body is made of spirit worms. +3 armor toughness and Strength I.")
                        .attr(Attribute.ARMOR_TOUGHNESS, 3).eff(STRENGTH, 0),
                "Spirit Worms", 45, 100,
                "Release a swarm of spirit worms that hunt up to 12 enemies within 20 blocks. 3 damage and Weakness each.",
                c -> {
                    List<LivingEntity> ts = c.enemies(c.feet(), 20);
                    if (ts.isEmpty()) return c.fail("Nothing to hunt.");
                    c.sound("entity.silverfish.ambient:1:0.6, block.sculk.spread:1:0.8, entity.illusioner.cast_spell:0.8:0.8");
                    for (int i = 0; i < 12; i++) {
                        LivingEntity t = ts.get(i % ts.size());
                        Location st = c.chest().add(Fx.rand(-0.5, 0.5), Fx.rand(-0.2, 0.6), Fx.rand(-0.5, 0.5));
                        int delay = i * 2;
                        Fx.later(delay, () -> c.homing(st, t, 0.9, 50,
                                l -> { Fx.dust(l, c.c1, c.c2, 0.7f); if (Fx.chance(0.3)) Fx.dust(l, c.c3, c.c1, 0.4f); },
                                (l, hitT) -> {
                                    Fx.burst(l, c.c1, c.c2, 6, 1);
                                    if (hitT != null) { c.hit(hitT, 3); c.eff(hitT, WEAKNESS, 4, 0); }
                                }));
                    }
                    return true;
                });

        w.seq(0, "Fool",
                Passive.of("The Lord above the gray fog: you survive one killing blow every 5 minutes and see all that hides.")
                        .flag(Flag.UNDYING).flag(Flag.SPIRIT_VISION).flag(Flag.DANGER_SENSE),
                "Above the Gray Fog", 300, 150,
                "Drown 18 blocks around you in the gray fog for 12 seconds. Enemies are blinded, slowed, silenced and take 2 damage a second. Allies get Regeneration II and Strength.",
                c -> {
                    Location at = c.feet();
                    c.sound("ambient.basalt_deltas.mood:1:0.5, block.beacon.activate:1:0.5, entity.warden.emerge:0.6:1.4, block.conduit.activate:1:0.6");
                    c.glyph(at.clone().add(0, 4, 0), "✧", 5f, 240);
                    Disp.circle(at.clone().add(0, 0.2, 0), Material.WHITE_STAINED_GLASS, 22, 18, 0.5f, 240);
                    c.zone(at, 18, 12,
                            i -> {
                                Fx.p(at.clone().add(0, 1.5, 0), Particle.CLOUD, 40, 9, 1.2, 9, 0.01);
                                for (int k = 0; k < 30; k++) Fx.dust(at.clone().add(Fx.rand(-18, 18), Fx.rand(0.2, 3), Fx.rand(-18, 18)), fog, c.c2, 2.4f);
                                if (i % 4 == 0) Fx.sigil(at.clone().add(0, 0.05, 0), 6, 7, i * 5, c.c1, c.c2);
                            },
                            e -> {
                                c.eff(e, BLINDNESS, 2, 0);
                                c.eff(e, SLOWNESS, 2, 1);
                                c.silence(e, 1.2);
                                c.hit(e, 2);
                            },
                            a -> {
                                c.eff(a, REGENERATION, 2, 1);
                                c.eff(a, STRENGTH, 2, 0);
                            });
                    return true;
                });

        return w;
    }
}
