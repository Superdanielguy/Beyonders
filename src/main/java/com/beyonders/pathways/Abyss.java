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
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

import static org.bukkit.potion.PotionEffectType.*;

/** ⛧ Abyss: criminals, serial killers, devils and filth. */
public final class Abyss {

    private Abyss() {}

    public static Pathway build() {
        Color filth = Fx.rgb(70, 50, 20);
        Pathway w = new Pathway("abyss", "Abyss", "⛧",
                Fx.rgb(190, 40, 20), Fx.rgb(25, 5, 5), Fx.rgb(255, 200, 60),
                Material.CRIMSON_NYLIUM, Material.FERMENTED_SPIDER_EYE, Acting.KILL_PLAYER,
                "Criminals and devils. Desire, butchery and the filth of the abyss.");

        w.seq(9, "Criminal",
                Passive.of("Cold-blooded: +1 attack damage and 5% faster.").attr(Attribute.ATTACK_DAMAGE, 1).speed(0.05),
                "Ambush", 20, 10,
                "Hide for 5 seconds. Your first hit out of hiding deals 8 extra damage.",
                c -> {
                    c.hide(5);
                    c.self(INVISIBILITY, 5, 0);
                    c.state("arcane", 6);
                    Fx.p(c.chest(), Particle.LARGE_SMOKE, 16, 0.3, 0.6, 0.3, 0.02);
                    c.sound("entity.illusioner.mirror_move:0.8:0.6, block.sculk_sensor.clicking:1:0.6");
                    return true;
                });

        w.seq(8, "Unwinged Angel",
                Passive.of("Fallen, not broken: no fall damage under 10 blocks.").flag(Flag.FALL_REDUCE, 0.6),
                "Corrupt Wings", 15, 15,
                "Spread wings of corruption and leap into the air. You glide down slowly for 6 seconds.",
                c -> {
                    c.p.setVelocity(c.flat().multiply(0.8).setY(1.3));
                    c.self(SLOW_FALLING, 6, 0);
                    c.state("nofall", 7);
                    Fx.repeat(12, 5, i -> {
                        if (!c.p.isOnline()) throw new Fx.Stop();
                        Fx.wings(c.chest(), c.feet().getYaw(), c.c1, c.c2, 1f);
                    });
                    c.sound("entity.ender_dragon.flap:1:1.2, entity.phantom.flap:1:0.6");
                    return true;
                });

        w.seq(7, "Serial Killer",
                Passive.of("A killer's instinct: 15% more melee damage.").flag(Flag.MELEE_BONUS, 0.15),
                "Butcher", 25, 20,
                "Sharpen your hunger. Your next 3 hits deal bonus damage and cause bleeding.",
                c -> {
                    c.counter("butcher", 3);
                    Fx.p(c.chest().add(c.right().multiply(0.4)), Particle.DAMAGE_INDICATOR, 6, 0.2, 0.1);
                    c.glyph(c.eye().add(0, 0.8, 0), "&4&l✂", 1.3f, 24);
                    c.sound("item.axe.scrape:1:0.6, entity.player.attack.crit:0.6:0.6");
                    return true;
                });

        w.seq(6, "Devil",
                Passive.of("Hellborn: fire and lava cannot hurt you.").flag(Flag.FIRE_IMMUNE),
                "Devil's Fire", 15, 30,
                "Breathe devil's fire in a cone 8 blocks long for 2 seconds. 2 damage a tick-burst and everything burns.",
                c -> {
                    c.sound("entity.blaze.shoot:1:0.5, entity.ghast.shoot:0.6:0.5");
                    Fx.repeat(8, 5, i -> {
                        if (!c.p.isOnline()) throw new Fx.Stop();
                        Vector d = c.dir();
                        for (int s = 1; s <= 8; s++) {
                            Location q = c.eye().add(d.clone().multiply(s));
                            Fx.p(q, Particle.FLAME, 3, s * 0.08, 0.02);
                            if (s % 2 == 0) Fx.dust(q, c.c1, c.c2, 1.5f);
                        }
                        for (LivingEntity t : c.enemies(c.ahead(4), 4.5)) {
                            Vector to = t.getLocation().toVector().subtract(c.feet().toVector()).normalize();
                            if (to.dot(c.dir()) < 0.6) continue;
                            c.hit(t, 2);
                            c.fire(t, 4);
                        }
                    });
                    return true;
                });

        w.seq(5, "Desire Apostle",
                Passive.of("Desire feeds you: heal 10% of melee damage dealt.").flag(Flag.LIFESTEAL, 0.1),
                "Desire", 40, 40,
                "Fill a target within 20 blocks with desire. A monster turns on its friends; a player is pulled toward you and loses their good effects.",
                c -> {
                    LivingEntity t = c.aim(20);
                    if (t == null) return c.fail("No target.");
                    if (t instanceof org.bukkit.entity.Mob m && !(t instanceof Player)) c.charm(m, 15);
                    else { c.strip(t); c.pull(t, c.feet(), 1.4); c.eff(t, NAUSEA, 4, 0); }
                    Fx.helix(c.chest(), t.getLocation().add(0, 1, 0), 0.3, 3, c.c1, c.c3, 1f);
                    c.marker(t, "⛧");
                    c.sound("entity.evoker.prepare_wololo:1:0.6, entity.witch.celebrate:0.6:0.6");
                    return true;
                });

        w.seq(4, "Demon",
                Passive.of("Demonic flesh: +4 hearts and +2 armor.").hearts(4).attr(Attribute.ARMOR, 2),
                "Demon Form", 80, 55,
                "Take your demon form for 15 seconds. Bigger, Strength II, Resistance, and enemies within 4 blocks burn.",
                c -> {
                    c.grow(0.35, 15);
                    c.self(STRENGTH, 15, 1);
                    c.self(RESISTANCE, 15, 0);
                    c.glyph(c.eye().add(0, 1, 0), "⛧", 2f, 30);
                    c.sound("entity.ravager.roar:1:0.5, entity.blaze.ambient:1:0.5");
                    Fx.repeat(30, 10, i -> {
                        if (!c.p.isOnline() || c.p.isDead()) throw new Fx.Stop();
                        Fx.p(c.chest(), Particle.FLAME, 8, 0.4, 0.8, 0.4, 0.02);
                        Fx.ring(c.feet().add(0, 0.1, 0), 4, 24, c.c1, c.c2, 1.2f);
                        if (i % 2 == 0) for (LivingEntity t : c.enemies(c.feet(), 4)) c.fire(t, 3);
                    });
                    return true;
                });

        w.seq(3, "Blatherer",
                Passive.of("Your words corrupt: Strength I.").eff(STRENGTH, 0),
                "Corrupted Words", 50, 60,
                "Speak a corrupted word. Enemies within 12 blocks take 9 damage, are silenced for 4 seconds and weakened.",
                c -> {
                    String[] words = {"ⴱ", "ⵣ", "ⵥ", "ⴳ", "ⵀ"};
                    for (LivingEntity t : c.enemies(c.feet(), 12)) {
                        c.hit(t, 9);
                        c.silence(t, 4);
                        c.eff(t, WEAKNESS, 6, 1);
                        Disp.text(t.getLocation().add(0, t.getHeight() + 0.5, 0), c.hex + "&l" + words[(int) Fx.rand(0, words.length - 0.01)], 1.2f, 30);
                    }
                    c.nova(c.feet(), 12, 10, t -> {});
                    c.sound("entity.warden.sonic_charge:0.6:0.6, entity.evoker.prepare_summon:1:0.5");
                    return true;
                });

        w.seq(2, "Bloody Archduke",
                Passive.of("Blood royalty: Regeneration I and heal 15% of melee damage.").eff(REGENERATION, 0).flag(Flag.LIFESTEAL, 0.15),
                "Blood Rain", 90, 85,
                "Bring a rain of blood 14 blocks wide for 10 seconds. Enemies take 3 damage a second and you heal 1 for each.",
                c -> {
                    Location at = c.feet();
                    c.sound("weather.rain.above:1:0.5, entity.wither.ambient:0.4:0.8");
                    c.zone(at, 14, 10,
                            i -> {
                                for (int k = 0; k < 20; k++) {
                                    Location d = at.clone().add(Fx.rand(-14, 14), Fx.rand(2, 10), Fx.rand(-14, 14));
                                    Fx.dust(d, c.c1, c.c2, 1.2f);
                                    Fx.dust(d.clone().add(0, -0.5, 0), c.c1, c.c2, 0.9f);
                                }
                                Fx.p(at.clone().add(0, 8, 0), Particle.DRIPPING_LAVA, 20, 12, 1, 12, 0);
                            },
                            e -> { c.hit(e, 3); c.heal(c.p, 1); },
                            null);
                    return true;
                });

        w.seq(1, "Filthy Monarch",
                Passive.of("King of filth: Resistance I and +4 armor toughness.").eff(RESISTANCE, 0).attr(Attribute.ARMOR_TOUGHNESS, 4),
                "Filth Tide", 90, 100,
                "Send a tide of filth 20 blocks forward. 14 damage, Poison, Wither and Nausea to everything it touches.",
                c -> {
                    Vector f = c.flat();
                    Location base = c.feet().add(0, 0.5, 0);
                    java.util.Set<java.util.UUID> hit = new java.util.HashSet<>();
                    c.sound("block.mud.break:1:0.5, entity.slime.squish:1:0.5, block.sculk.spread:1:0.5");
                    Fx.repeat(20, 1, i -> {
                        Location q = base.clone().add(f.clone().multiply(i + 1));
                        for (int k = -3; k <= 3; k++) {
                            Location s = q.clone().add(c.right().multiply(k));
                            Fx.dust(s, filth, c.c2, 2f);
                            Fx.blockBits(s, Material.MUD, 2, 0.2);
                        }
                        for (LivingEntity t : c.enemies(q, 3.5)) {
                            if (!hit.add(t.getUniqueId())) continue;
                            c.hit(t, 14);
                            c.eff(t, POISON, 5, 1);
                            c.eff(t, WITHER, 5, 0);
                            c.eff(t, NAUSEA, 6, 0);
                        }
                    });
                    return true;
                });

        w.seq(0, "Abyss",
                Passive.of("The bottomless abyss: survive one killing blow every 5 minutes, fire can't hurt you, 30% more melee damage.")
                        .flag(Flag.UNDYING).flag(Flag.FIRE_IMMUNE).flag(Flag.MELEE_BONUS, 0.3),
                "Abyssal Maw", 300, 150,
                "Open the abyss where you look (30 blocks). For 8 seconds it drags enemies within 15 blocks toward its center and deals 5 damage a second.",
                c -> {
                    Location at = c.aimGround(30);
                    BlockDisplay hole = Disp.block(at.clone().add(0, 0.02, 0), Material.BLACK_CONCRETE, 8, 0.04f, 8, 160);
                    Disp.glow(hole, c.c1);
                    Disp.spikes(at, Material.CRIMSON_HYPHAE, 16, 4.5, 2.5f, 0.4f, 160);
                    c.glyph(at.clone().add(0, 5, 0), "⛧", 4f, 160);
                    c.sound(at, "entity.warden.emerge:1:0.5, ambient.basalt_deltas.mood:1:0.5, entity.ender_dragon.growl:0.5:0.5");
                    c.zone(at, 15, 8,
                            i -> {
                                Fx.spiral(at, 6, 0.5, 30, 2, c.c1, c.c2, 1.6f);
                                Fx.p(at.clone().add(0, 0.5, 0), Particle.FLAME, 10, 3, 0.2, 3, 0.02);
                                for (LivingEntity e : c.enemies(at, 15)) c.pull(e, at, 0.45);
                            },
                            e -> { c.hit(e, 5); c.fire(e, 2); },
                            null);
                    return true;
                });

        return w;
    }
}
