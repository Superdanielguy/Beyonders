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
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

import static org.bukkit.potion.PotionEffectType.*;

/** ☾ Darkness: night, sleep, nightmares and misfortune. */
public final class Darkness {

    private Darkness() {}

    public static Pathway build() {
        Color moon = Fx.rgb(220, 30, 50);
        Pathway w = new Pathway("darkness", "Darkness", "☾",
                Fx.rgb(110, 80, 200), Fx.rgb(12, 8, 35), Fx.rgb(200, 190, 255),
                Material.BLACK_CANDLE, Material.PHANTOM_MEMBRANE, Acting.NIGHT,
                "Sleepless ones and nightwatchers. Night, dreams and horror.");

        w.seq(9, "Sleepless",
                Passive.of("The night is yours: Night Vision, and Strength and Speed after dark.").eff(NIGHT_VISION, 0).flag(Flag.NIGHT_POWER),
                "Night's Rush", 15, 10,
                "Rush forward through the dark. 3 damage to everything you pass; twice the distance at night.",
                c -> {
                    double str = com.beyonders.core.BeyonderService.isNight(c.p) ? 2.2 : 1.4;
                    c.dash(c.flat().multiply(str).setY(0.2), 10, 1.4,
                            l -> { Fx.dust(l, c.c1, c.c2, 1.4f); Fx.p(l, Particle.SMOKE, 2, 0.2, 0.01); },
                            t -> c.hit(t, 3));
                    c.sound("entity.phantom.flap:1:1.2, entity.phantom.swoop:0.6:1.4");
                    return true;
                });

        w.seq(8, "Midnight Poet",
                Passive.of("Poetry of the night: Hero of the Village I.").eff(HERO_OF_THE_VILLAGE, 0),
                "Lullaby", 30, 20,
                "Sing a lullaby. Enemies within 8 blocks get Slowness III and Weakness, and monsters forget you for a moment.",
                c -> {
                    for (LivingEntity t : c.enemies(c.feet(), 8)) {
                        c.eff(t, SLOWNESS, 4, 2);
                        c.eff(t, WEAKNESS, 4, 0);
                        if (t instanceof org.bukkit.entity.Mob m) m.setTarget(null);
                        Disp.drift(Disp.text(t.getLocation().add(0, t.getHeight() + 0.3, 0), "&f&oᶻᶻ", 0.8f, 30), new Vector(0, 0.6, 0), 30);
                    }
                    Fx.repeat(8, 3, i -> {
                        Fx.p(c.eye().add(0, 0.6, 0), Particle.NOTE, 2, 0.5, 0.3, 0.5, 0.6);
                        Fx.ring(c.feet().add(0, 0.2, 0), 1 + i, 20, c.c3, c.c1, 1f);
                    });
                    c.sound("block.note_block.chime:1:0.6, block.note_block.chime:1:0.75, block.note_block.chime:1:0.9");
                    return true;
                });

        w.seq(7, "Nightmare",
                Passive.of("You never truly sleep: blindness and darkness can't touch you.").flag(Flag.DARK_RESIST),
                "Nightmare", 30, 25,
                "Pull a target within 20 blocks into a nightmare. 6 damage, Blindness and Darkness, and they are frozen for 2 seconds.",
                c -> {
                    LivingEntity t = c.aim(20);
                    if (t == null) return c.fail("No target.");
                    c.hit(t, 6);
                    c.eff(t, BLINDNESS, 3, 0);
                    c.eff(t, DARKNESS, 6, 0);
                    c.stun(t, 2);
                    Location l = t.getLocation();
                    Fx.repeat(8, 2, i -> Fx.sphere(l.clone().add(0, 1, 0), 2.5 - i * 0.25, 30, c.c2, c.c1, 1.6f));
                    Disp.text(l.clone().add(0, 2.8, 0), "&5&l☠", 1.6f, 30);
                    c.sound(l, "entity.phantom.ambient:1:0.5, entity.warden.ambient:0.5:1");
                    return true;
                });

        w.seq(6, "Soul Assurer",
                Passive.of("A calm soul: Regeneration I at night.").flag(Flag.NIGHT_POWER).attr(Attribute.ARMOR, 2),
                "Soothe", 40, 35,
                "Soothe yourself and allies within 10 blocks. Heal 8, cleanse bad effects and Regeneration for 6 seconds.",
                c -> {
                    for (Player a : c.allies(c.feet(), 10, true)) {
                        c.heal(a, 8);
                        c.cleanse(a);
                        c.eff(a, REGENERATION, 6, 0);
                        Fx.spiral(a.getLocation(), 0.8, 2, 20, 2, c.c3, c.c1, 1f);
                    }
                    c.sound("block.amethyst_block.resonate:1:0.8, block.beacon.ambient:1:1.4");
                    return true;
                });

        w.seq(5, "Spirit Warlock",
                Passive.of("Spirits obey you: undead leave you alone.").flag(Flag.UNDEAD_FRIEND),
                "Summon Wraiths", 60, 45,
                "Call 2 wraiths from the dark that hunt for you for 20 seconds.",
                c -> {
                    c.summon(EntityType.PHANTOM, 2, 20, c.feet().add(0, 3, 0), m -> m.setCustomName(c.hex + "Wraith"));
                    c.sound("entity.phantom.ambient:1:0.6, particle.soul_escape:1:0.5");
                    return true;
                });

        w.seq(4, "Nightwatcher",
                Passive.of("Crimson night: +2 hearts.").hearts(2),
                "Crimson Moon", 90, 55,
                "Turn the sky to a crimson night for everyone within 40 blocks for 20 seconds. You get Strength II and Speed; enemies get Weakness.",
                c -> {
                    Location at = c.feet();
                    var near = c.world().getPlayers().stream().filter(o -> o.getLocation().distanceSquared(at) < 1600).toList();
                    for (Player o : near) o.setPlayerTime(18000, false);
                    c.self(STRENGTH, 20, 1);
                    c.self(SPEED, 20, 0);
                    for (LivingEntity t : c.enemies(at, 40)) c.eff(t, WEAKNESS, 20, 0);
                    Location sky = at.clone().add(0, 20, 0);
                    BlockDisplay m = Disp.block(sky, Material.REDSTONE_BLOCK, 4, 4, 0.3f, 400);
                    Disp.glow(m, moon);
                    Fx.repeat(40, 10, i -> {
                        Fx.ring(sky, 3.6, 30, moon, c.c2, 2f);
                        for (int k = 0; k < 6; k++) Fx.dust(at.clone().add(Fx.rand(-15, 15), Fx.rand(1, 6), Fx.rand(-15, 15)), moon, c.c2, 1.6f);
                    });
                    Fx.later(400, () -> { for (Player o : near) if (o.isOnline()) o.resetPlayerTime(); });
                    c.sound("ambient.crimson_forest.mood:1:0.6, entity.wither.ambient:0.4:0.5");
                    return true;
                });

        w.seq(3, "Horror Bishop",
                Passive.of("Terror walks with you: Strength I.").eff(STRENGTH, 0),
                "Horror", 60, 60,
                "Show your true horror. Enemies within 12 blocks take 8 damage, flee from you and are Weakened and Slowed for 6 seconds.",
                c -> {
                    Location at = c.feet();
                    for (LivingEntity t : c.enemies(at, 12)) {
                        c.hit(t, 8);
                        c.knock(t, at, 1.6, 0.4);
                        c.eff(t, WEAKNESS, 6, 1);
                        c.eff(t, SLOWNESS, 6, 1);
                        c.eff(t, DARKNESS, 6, 0);
                    }
                    c.glyph(c.eye().add(0, 1, 0), "&5&l☠", 3f, 30);
                    c.nova(at, 12, 10, t -> {});
                    c.sound("entity.warden.roar:1:0.8, entity.ghast.scream:0.6:0.5");
                    return true;
                });

        w.seq(2, "Servant of Concealment",
                Passive.of("Hidden in the night: 15% chance to dodge.").flag(Flag.DODGE, 0.15),
                "Concealment", 80, 80,
                "Vanish from the world for 10 seconds. You are invisible and unseen, and your hits out of it deal extra damage.",
                c -> {
                    c.hide(10);
                    c.self(INVISIBILITY, 10, 0);
                    c.self(SPEED, 10, 1);
                    c.counter("weakpoint", 1);
                    c.state("arcane", 10);
                    Fx.sphere(c.chest(), 1.4, 40, c.c2, c.c1, 1.6f);
                    Fx.p(c.chest(), Particle.LARGE_SMOKE, 30, 0.4, 0.8, 0.4, 0.02);
                    c.sound("entity.illusioner.mirror_move:1:0.5, block.beacon.deactivate:1:0.6");
                    return true;
                });

        w.seq(1, "Knight of Misfortune",
                Passive.of("Bad luck follows others: +2 armor toughness and Resistance I.").attr(Attribute.ARMOR_TOUGHNESS, 2).eff(RESISTANCE, 0),
                "Misfortune Lance", 40, 90,
                "Throw a lance of misfortune 40 blocks. It pierces and deals 14 damage, and each target hit is cursed with Wither and Unluck.",
                c -> {
                    Location st = c.eye().subtract(0, 0.2, 0);
                    BlockDisplay lance = Disp.beam(st, c.dir(), Material.CRYING_OBSIDIAN, 0.18f, 3f, 40);
                    Disp.glow(lance, c.c1);
                    c.projectile(st, c.dir(), 2.5, 40, 0.9, true,
                            l -> { Disp.moveTo(lance, l, 1); Fx.dust(l, c.c1, c.c2, 1.3f); Fx.p(l, Particle.REVERSE_PORTAL, 2, 0.05, 0); },
                            (l, t) -> {
                                if (t == null) { if (lance.isValid()) lance.remove(); Fx.burst(l, c.c1, c.c2, 14, 2); return; }
                                c.hit(t, 14);
                                c.eff(t, WITHER, 4, 1);
                                c.eff(t, UNLUCK, 20, 2);
                                Fx.burst(l, c.c1, c.c2, 10, 1.4);
                            });
                    c.sound("item.trident.throw:1:0.5, entity.wither.shoot:0.6:0.8");
                    return true;
                });

        w.seq(0, "Darkness",
                Passive.of("You are the night: survive one killing blow every 5 minutes, and night empowers you.")
                        .flag(Flag.UNDYING).flag(Flag.NIGHT_POWER).flag(Flag.DARK_RESIST),
                "Eternal Night", 300, 150,
                "Bring eternal night 30 blocks wide for 15 seconds. Enemies are blinded, slowed and take 3 damage a second; you and allies get Strength and Regeneration.",
                c -> {
                    Location at = c.feet();
                    var near = c.world().getPlayers().stream().filter(o -> o.getLocation().distanceSquared(at) < 3600).toList();
                    for (Player o : near) o.setPlayerTime(18000, false);
                    Fx.later(300, () -> { for (Player o : near) if (o.isOnline()) o.resetPlayerTime(); });
                    c.glyph(at.clone().add(0, 6, 0), "☾", 6f, 300);
                    c.sound("ambient.soul_sand_valley.mood:1:0.5, entity.warden.emerge:1:0.6, block.beacon.deactivate:1:0.5");
                    c.zone(at, 30, 15,
                            i -> {
                                Fx.p(at.clone().add(0, 3, 0), Particle.LARGE_SMOKE, 30, 20, 2, 20, 0);
                                Fx.ring(at.clone().add(0, 0.2, 0), 30, 120, c.c2, c.c1, 2f);
                                for (int k = 0; k < 8; k++) Disp.text(at.clone().add(Fx.rand(-25, 25), Fx.rand(6, 14), Fx.rand(-25, 25)), "&f✦", 0.6f, 20);
                            },
                            e -> { c.eff(e, BLINDNESS, 2, 0); c.eff(e, SLOWNESS, 2, 1); c.hit(e, 3); },
                            a -> { c.eff(a, STRENGTH, 2, 1); c.eff(a, REGENERATION, 2, 0); });
                    return true;
                });

        return w;
    }
}
