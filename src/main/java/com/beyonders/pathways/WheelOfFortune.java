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
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.potion.PotionEffect;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

import static org.bukkit.potion.PotionEffectType.*;

/** ☸ Wheel of Fortune: luck, calamity, chaos and fate. */
public final class WheelOfFortune {

    private WheelOfFortune() {}

    static void wheel(CastCtx c, Location at, int life) {
        TextDisplay t = c.glyph(at, "☸", 2.2f, life);
        Disp.spin(t, 720, life);
        Fx.hoop(at, c.dir(), 1, 24, c.c1, c.c3, 1.1f);
    }

    public static Pathway build() {
        Pathway w = new Pathway("wheeloffortune", "Wheel of Fortune", "☸",
                Fx.rgb(120, 255, 140), Fx.rgb(20, 70, 30), Fx.rgb(255, 230, 120),
                Material.EMERALD_BLOCK, Material.RABBIT_FOOT, Acting.FISH,
                "Monsters and lucky ones. Luck, calamity and the wheel of fate.");

        w.seq(9, "Monster",
                Passive.of("Lucky: +4 Luck and a 5% chance to dodge.").attr(Attribute.LUCK, 4).flag(Flag.DODGE, 0.05),
                "Premonition", 30, 10,
                "Feel what is coming. The next 2 hits against you in the next 20 seconds miss.",
                c -> {
                    c.counter("premonition", 2);
                    c.state("foresight", 20);
                    wheel(c, c.eye().add(0, 0.9, 0), 20);
                    c.sound("block.amethyst_block.chime:1:1.6, block.note_block.chime:1:1.8");
                    return true;
                });

        w.seq(8, "Robot",
                Passive.of("Precise as a machine: +1 attack damage.").attr(Attribute.ATTACK_DAMAGE, 1),
                "Calculated Strike", 12, 15,
                "Calculate the perfect hit. A target within 6 blocks takes 6 damage, with a 30% chance to take 12 instead.",
                c -> {
                    LivingEntity t = c.aim(6);
                    if (t == null) return c.fail("No target in reach.");
                    boolean crit = ThreadLocalRandom.current().nextDouble() < 0.3;
                    c.hit(t, crit ? 12 : 6);
                    Location h = t.getLocation().add(0, 1, 0);
                    Fx.p(h, crit ? Particle.ENCHANTED_HIT : Particle.CRIT, crit ? 30 : 12, 0.3, 0.3);
                    if (crit) Disp.text(h.clone().add(0, 1.2, 0), c.hex + "&l✦ CRIT", 1f, 20);
                    c.sound(crit ? "entity.player.attack.crit:1:0.8, block.note_block.bell:1:2" : "entity.player.attack.strong:1:1.2");
                    return true;
                });

        w.seq(7, "Lucky One",
                Passive.of("Fortune smiles: +4 Luck and +25% experience.").attr(Attribute.LUCK, 4).flag(Flag.XP_BOOST, 0.25),
                "Lucky Roll", 30, 20,
                "Roll the dice. You get a random buff for 15 seconds: Strength II, Speed III, Regeneration II, Resistance II or Absorption IV.",
                c -> {
                    int r = ThreadLocalRandom.current().nextInt(5);
                    String[] names = {"Strength", "Speed", "Regeneration", "Resistance", "Absorption"};
                    switch (r) {
                        case 0 -> c.self(STRENGTH, 15, 1);
                        case 1 -> c.self(SPEED, 15, 2);
                        case 2 -> c.self(REGENERATION, 15, 1);
                        case 3 -> c.self(RESISTANCE, 15, 1);
                        default -> c.self(ABSORPTION, 15, 3);
                    }
                    var die = Disp.text(c.eye().add(0, 0.9, 0), c.hex + "&l⚄", 1.6f, 30);
                    Disp.spin(die, 720, 14);
                    Fx.later(14, () -> {
                        Disp.text(c.eye().add(0, 1.5, 0), c.hex + "&l" + names[r], 0.9f, 30);
                        Fx.burst(c.eye().add(0, 0.9, 0), c.c1, c.c3, 10, 1);
                    });
                    c.sound("block.note_block.hat:1:1.4, block.note_block.hat:1:1.6, entity.player.levelup:0.5:1.6");
                    return true;
                });

        w.seq(6, "Calamity Priest",
                Passive.of("Calamity passes you by: 10% chance to dodge.").flag(Flag.DODGE, 0.1),
                "Calamity", 40, 35,
                "Call a calamity down on a target within 20 blocks: lightning, a sudden fall, or a blast of fire. 8 damage either way.",
                c -> {
                    LivingEntity t = c.aim(20);
                    if (t == null) return c.fail("No target.");
                    int r = ThreadLocalRandom.current().nextInt(3);
                    Location l = t.getLocation();
                    switch (r) {
                        case 0 -> { Fx.bolt(l.clone().add(0, 12, 0), l, c.c3, c.c1); c.lightning(l, 8, 1.5); }
                        case 1 -> { c.hit(t, 8); t.setVelocity(new Vector(0, 1.6, 0)); Fx.p(l, Particle.CLOUD, 20, 0.4, 0.1); }
                        default -> { c.hit(t, 8); c.fire(t, 5); Fx.p(l.clone().add(0, 1, 0), Particle.FLAME, 40, 0.6, 0.1); Fx.p(l, Particle.EXPLOSION, 1, 0, 0); }
                    }
                    c.marker(t, "☸");
                    c.sound(l, "block.bell.use:1:0.6, entity.generic.explode:0.4:1.4");
                    return true;
                });

        w.seq(5, "Winner",
                Passive.of("Winning is a habit: Strength while under half health.").flag(Flag.RAGE),
                "Winner's Streak", 40, 45,
                "Start a winning streak for 15 seconds. Each hit you land stacks more damage.",
                c -> {
                    c.state("winner", 15);
                    c.counter("winStack", 0);
                    Disp.orbit(c.p, Material.GOLD_NUGGET, 4, 0.8, 1.2, 0.35f, 300, 8);
                    c.sound("entity.player.levelup:1:1.2, block.note_block.bell:1:1.5");
                    return true;
                });

        w.seq(4, "Misfortune Mage",
                Passive.of("Bad luck is for others: +3 armor.").attr(Attribute.ARMOR, 3),
                "Misfortune Field", 60, 55,
                "Curse an area 8 blocks wide for 8 seconds. Enemies stumble (Slowness, Mining Fatigue, Unluck), and each second there is a 35% chance something bad hits them for 5.",
                c -> {
                    Location at = c.aimGround(20);
                    c.sigil(at, 8);
                    c.sound(at, "block.bell.use:1:0.5, entity.witch.ambient:1:0.6");
                    c.zone(at, 8, 8,
                            i -> { Fx.ring(at.clone().add(0, 0.1, 0), 8, 50, c.c1, c.c2, 1.2f); Fx.p(at.clone().add(0, 1, 0), Particle.WITCH, 6, 6, 0.5, 6, 0); },
                            e -> {
                                c.eff(e, SLOWNESS, 2, 1);
                                c.eff(e, MINING_FATIGUE, 2, 1);
                                c.eff(e, UNLUCK, 10, 2);
                                if (Fx.chance(0.35)) {
                                    c.hit(e, 5);
                                    Fx.p(e.getLocation().add(0, 1, 0), Particle.ANGRY_VILLAGER, 3, 0.3, 0);
                                    c.sound(e.getLocation(), "entity.item.break:1:0.6");
                                }
                            },
                            null);
                    return true;
                });

        w.seq(3, "Chaoswalker",
                Passive.of("Chaos favors you: 15% chance to dodge.").flag(Flag.DODGE, 0.15),
                "Chaos", 50, 60,
                "Scramble fate within 15 blocks. Enemies swap places with each other at random, are confused and take 6 damage.",
                c -> {
                    List<LivingEntity> ts = new ArrayList<>(c.enemies(c.feet(), 15));
                    if (ts.isEmpty()) return c.fail("No one to scramble.");
                    List<Location> spots = new ArrayList<>();
                    for (LivingEntity t : ts) spots.add(t.getLocation());
                    java.util.Collections.shuffle(spots);
                    for (int i = 0; i < ts.size(); i++) {
                        LivingEntity t = ts.get(i);
                        Location from = t.getLocation().add(0, 1, 0);
                        Location to = spots.get(i).clone();
                        to.setYaw((float) Fx.rand(0, 360));
                        Fx.line(from, to.clone().add(0, 1, 0), 0.4, c.c1, c.c3, 0.8f);
                        t.teleport(to);
                        c.hit(t, 6);
                        c.eff(t, NAUSEA, 5, 0);
                    }
                    wheel(c, c.eye().add(0, 1.2, 0), 30);
                    c.sound("entity.enderman.teleport:1:1.4, block.bell.use:1:1.4");
                    return true;
                });

        w.seq(2, "Fate Thief",
                Passive.of("You steal good fortune: heal 10% of melee damage dealt.").flag(Flag.LIFESTEAL, 0.1),
                "Fate Reversal", 80, 85,
                "Reverse a target's fate (25 blocks). Your bad effects become theirs and their good effects become yours. Then they take 10 damage.",
                c -> {
                    LivingEntity t = c.aim(25);
                    if (t == null) return c.fail("No target.");
                    List<PotionEffect> mine = new ArrayList<>();
                    for (PotionEffect e : c.p.getActivePotionEffects()) if (CastCtx.isBad(e.getType())) mine.add(e);
                    for (PotionEffect e : mine) c.p.removePotionEffect(e.getType());
                    Collection<PotionEffect> theirs = c.strip(t);
                    for (PotionEffect e : mine) t.addPotionEffect(e);
                    for (PotionEffect e : theirs) c.p.addPotionEffect(e);
                    c.hit(t, 10);
                    Fx.helix(c.chest(), t.getLocation().add(0, 1, 0), 0.5, 4, c.c1, c.c3, 1f);
                    wheel(c, t.getLocation().add(0, t.getHeight() + 0.8, 0), 30);
                    c.sound("block.bell.use:1:0.8, entity.illusioner.mirror_move:1:0.6");
                    return true;
                });

        w.seq(1, "Snake of Mercury",
                Passive.of("Fate coils around you: Resistance I and survive one killing blow every 5 minutes.").eff(RESISTANCE, 0).flag(Flag.UNDYING),
                "Fate Loop", 120, 100,
                "Mark this moment. In 8 seconds you are pulled back to where you stand now, with the health and hunger you have now.",
                c -> {
                    Location at = c.feet();
                    double hp = c.p.getHealth();
                    int food = c.p.getFoodLevel();
                    TextDisplay mark = c.glyph(at.clone().add(0, 2.4, 0), "☸", 1.6f, 160);
                    Disp.spin(mark, 1440, 160);
                    Fx.repeat(16, 10, i -> Fx.ring(at.clone().add(0, 0.1, 0), 1.2, 16, c.c1, c.c3, 1f));
                    c.sound("block.respawn_anchor.set_spawn:1:1.4, block.bell.use:1:1.6");
                    Fx.later(160, () -> {
                        if (!c.p.isOnline() || c.p.isDead()) return;
                        Fx.helix(c.chest(), at.clone().add(0, 1, 0), 0.5, 4, c.c1, c.c3, 1f);
                        c.p.teleport(at);
                        var mh = c.p.getAttribute(Attribute.MAX_HEALTH);
                        c.p.setHealth(Math.min(mh == null ? 20 : mh.getValue(), Math.max(c.p.getHealth(), hp)));
                        c.p.setFoodLevel(Math.max(c.p.getFoodLevel(), food));
                        c.p.setFireTicks(0);
                        Fx.burst(at.clone().add(0, 1, 0), c.c1, c.c3, 20, 2);
                        c.sound(at, "block.respawn_anchor.deplete:1:1.6, item.totem.use:0.3:1.6");
                    });
                    return true;
                });

        w.seq(0, "Wheel of Fortune",
                Passive.of("You turn the wheel: survive one killing blow every 5 minutes, 20% chance to dodge, +8 Luck.")
                        .flag(Flag.UNDYING).flag(Flag.DODGE, 0.2).attr(Attribute.LUCK, 8),
                "The Wheel Turns", 300, 150,
                "Turn the great wheel. Within 30 blocks, every enemy is struck by misfortune (14 damage and a random curse), and every ally by fortune (full heal and a random blessing).",
                c -> {
                    Location at = c.feet();
                    TextDisplay big = c.glyph(at.clone().add(0, 6, 0), "☸", 8f, 80);
                    Disp.spin(big, 1080, 60);
                    Fx.repeat(12, 2, i -> Fx.ring(at.clone().add(0, 0.2, 0), 30 - i * 2, 100, c.c1, c.c3, 1.8f));
                    c.sound("block.bell.use:1:0.5, block.bell.resonate:1:0.6, block.beacon.activate:1:0.8");
                    Fx.later(30, () -> {
                        var curses = List.of(WITHER, SLOWNESS, WEAKNESS, BLINDNESS, POISON, NAUSEA);
                        var gifts = List.of(STRENGTH, SPEED, REGENERATION, RESISTANCE, ABSORPTION, JUMP_BOOST);
                        for (LivingEntity t : c.enemies(at, 30)) {
                            c.hit(t, 14);
                            c.eff(t, curses.get(ThreadLocalRandom.current().nextInt(curses.size())), 10, 1);
                            Fx.bolt(t.getLocation().add(0, 10, 0), t.getLocation(), c.c3, c.c1);
                        }
                        for (Player a : c.allies(at, 30, true)) {
                            var mh = a.getAttribute(Attribute.MAX_HEALTH);
                            a.setHealth(mh == null ? 20 : mh.getValue());
                            c.eff(a, gifts.get(ThreadLocalRandom.current().nextInt(gifts.size())), 20, 1);
                            Fx.spiral(a.getLocation(), 1, 2.4, 30, 2, c.c1, c.c3, 1.1f);
                        }
                    });
                    return true;
                });

        return w;
    }
}
