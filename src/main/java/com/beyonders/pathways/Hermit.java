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
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

import java.util.concurrent.ThreadLocalRandom;

import static org.bukkit.potion.PotionEffectType.*;

/** ✶ Hermit: mystery pryers, scrolls, stars and sages. */
public final class Hermit {

    private Hermit() {}

    static void hexBolt(CastCtx c, double dmg) {
        c.shoot(1.4, 30, 0.7,
                l -> { Fx.dust(l, c.c1, c.c2, 1.2f); Fx.p(l, Particle.ENCHANT, 2, 0.1, 0.3); },
                (l, t) -> {
                    Fx.burst(l, c.c1, c.c3, 10, 1.4);
                    if (t != null) { c.hit(t, dmg); c.eff(t, SLOWNESS, 2, 0); }
                    c.sound(l, "entity.evoker.cast_spell:0.6:1.8");
                });
    }

    /** One random scroll spell. */
    static void scroll(CastCtx c, double scale) {
        ItemDisplay s = Disp.item(c.chest().add(c.flat().multiply(0.6)), Material.PAPER, 0.6f, 20);
        Disp.drift(s, new Vector(0, 0.6, 0), 14);
        Disp.spin(s, 360, 14);
        int roll = ThreadLocalRandom.current().nextInt(4);
        switch (roll) {
            case 0 -> { // fire
                c.shoot(1.5, 30, 0.7, l -> Fx.p(l, Particle.FLAME, 2, 0.05, 0.01),
                        (l, t) -> { for (LivingEntity e : c.hitAll(l, 2.5, 5 * scale)) c.fire(e, 4); Fx.p(l, Particle.FLAME, 30, 0.6, 0.05); });
                c.bar(c.hex + "&l✶ &6" + "Fire Scroll");
            }
            case 1 -> { // frost
                c.nova(c.feet(), 6, 8, t -> { c.hit(t, 3 * scale); c.eff(t, SLOWNESS, 4, 2); t.setFreezeTicks(140); });
                Fx.p(c.chest(), Particle.SNOWFLAKE, 40, 3, 0.5, 3, 0.05);
                c.bar(c.hex + "&l✶ &b" + "Frost Scroll");
            }
            case 2 -> { // lightning
                LivingEntity t = c.aim(30);
                Location at = t == null ? c.aimGround(30) : t.getLocation();
                c.lightning(at, 6 * scale, 2.5);
                c.bar(c.hex + "&l✶ &e" + "Lightning Scroll");
            }
            default -> { // healing
                for (Player a : c.allies(c.feet(), 8, true)) { c.heal(a, 6 * scale); c.eff(a, REGENERATION, 4, 0); }
                Fx.spiral(c.feet(), 1, 2, 30, 2, Fx.rgb(140, 255, 160), c.c3, 1f);
                c.bar(c.hex + "&l✶ &a" + "Healing Scroll");
            }
        }
        c.sound("item.book.page_turn:1:1.4, entity.evoker.cast_spell:0.6:1.4");
    }

    public static Pathway build() {
        Pathway w = new Pathway("hermit", "Hermit", "✶",
                Fx.rgb(140, 110, 255), Fx.rgb(25, 15, 70), Fx.rgb(190, 240, 255),
                Material.LECTERN, Material.LAPIS_LAZULI, Acting.XP,
                "Mystery pryers and scroll professors. Arcane knowledge and the stars.");

        w.seq(9, "Mystery Pryer",
                Passive.of("Your eyes pry: Spirit Vision.").flag(Flag.SPIRIT_VISION),
                "Spirit Eye", 30, 10,
                "Open your spirit eye. Enemies within 25 blocks glow, and you get Night Vision and Speed for 10 seconds.",
                c -> {
                    for (LivingEntity t : c.enemies(c.feet(), 25)) c.eff(t, GLOWING, 10, 0);
                    c.self(NIGHT_VISION, 15, 0);
                    c.self(SPEED, 10, 0);
                    c.glyph(c.eye().add(0, 0.8, 0), "👁", 1.4f, 30);
                    Fx.hoop(c.eye(), c.dir(), 0.6, 16, c.c3, c.c1, 1f);
                    c.sound("block.amethyst_block.chime:1:1.2, block.enchantment_table.use:0.6:1.6");
                    return true;
                });

        w.seq(8, "Melee Scholar",
                Passive.of("A scholar's fists: 15% more melee damage.").flag(Flag.MELEE_BONUS, 0.15),
                "Arcane Strike", 18, 15,
                "Charge your fists with mystery for 8 seconds. Each hit deals 8 extra damage.",
                c -> {
                    c.state("arcane", 8);
                    Fx.repeat(16, 10, i -> {
                        if (!c.p.isOnline()) throw new Fx.Stop();
                        Location h = c.chest().add(c.right().multiply(0.4)).add(c.flat().multiply(0.3));
                        Fx.dust(h, c.c1, c.c3, 1f);
                        Fx.p(h, Particle.ENCHANT, 3, 0.1, 0.5);
                    });
                    c.sound("block.enchantment_table.use:1:1.2, item.armor.equip_leather:1:1.4");
                    return true;
                });

        w.seq(7, "Warlock",
                Passive.of("Mystic sight: Night Vision.").eff(NIGHT_VISION, 0),
                "Hex Bolt", 6, 10,
                "Fire a hex bolt. 5 damage and Slowness.",
                c -> {
                    hexBolt(c, 5);
                    c.sound("entity.evoker.cast_spell:1:1.2");
                    return true;
                });

        w.seq(6, "Scroll Professor",
                Passive.of("A library in your head: +25% experience.").flag(Flag.XP_BOOST, 0.25),
                "Scroll", 15, 30,
                "Read a random scroll: fire, frost, lightning or healing.",
                c -> { scroll(c, 1); return true; });

        w.seq(5, "Constellations Master",
                Passive.of("Guided by the stars: Luck +3 and 5% faster.").attr(Attribute.LUCK, 3).speed(0.05),
                "Constellation", 45, 45,
                "Draw a constellation above where you look (30 blocks). After a moment, starlight falls on it: 9 damage within 4 blocks.",
                c -> {
                    Location at = c.aimGround(30);
                    Location sky = at.clone().add(0, 6, 0);
                    Location[] stars = new Location[6];
                    for (int i = 0; i < 6; i++) {
                        double a = Math.PI * 2 * i / 6;
                        stars[i] = sky.clone().add(Math.cos(a) * 3, Fx.rand(-0.5, 0.5), Math.sin(a) * 3);
                        Disp.text(stars[i], "&f&l✦", 1f, 40);
                    }
                    Fx.repeat(6, 4, i -> { for (int k = 0; k < 6; k++) Fx.line(stars[k], stars[(k + 2) % 6], 0.3, c.c3, c.c1, 0.8f); });
                    Fx.later(24, () -> {
                        for (Location s : stars) Fx.streak(s, at, c.c3, 10);
                        Fx.later(8, () -> {
                            c.nova(at, 4, 6, t -> c.hit(t, 9));
                            Fx.flash(at.clone().add(0, 0.5, 0), c.c3, c.c1);
                            c.sound(at, "block.amethyst_block.break:1:0.6, entity.firework_rocket.twinkle:1:1");
                        });
                    });
                    c.sound("block.beacon.power_select:1:1.6, block.amethyst_block.chime:1:0.8");
                    return true;
                });

        w.seq(4, "Mysticologist",
                Passive.of("Mystic wards: +3 armor.").attr(Attribute.ARMOR, 3),
                "Mystic Barrier", 60, 55,
                "Raise a barrier 6 blocks wide for 10 seconds. Enemies are pushed out; allies inside get Resistance II and projectiles are stopped.",
                c -> {
                    Location at = c.feet();
                    c.sound("block.beacon.activate:1:1.2, block.respawn_anchor.charge:1:1.4");
                    c.zone(at, 6, 10,
                            i -> {
                                Fx.dome(at, 6, 70, c.c3, c.c1, 1.3f);
                                for (var e : at.getWorld().getNearbyEntities(at, 6, 6, 6)) if (e instanceof org.bukkit.entity.Projectile pr && pr.getShooter() != c.p) { Fx.burst(pr.getLocation(), c.c1, c.c3, 6, 0.6); pr.remove(); }
                                for (LivingEntity e : c.enemies(at, 6)) c.knock(e, at, 0.6, 0.2);
                            },
                            null,
                            a -> c.eff(a, RESISTANCE, 2, 1));
                    return true;
                });

        w.seq(3, "Clairvoyant",
                Passive.of("You see through all: Danger Sense and 10% chance to dodge.").flag(Flag.DANGER_SENSE).flag(Flag.DODGE, 0.1),
                "Clairvoyance", 60, 60,
                "See the fight ahead for 10 seconds. The next 3 hits against you miss, and every enemy within 40 blocks glows.",
                c -> {
                    c.counter("premonition", 3);
                    c.state("foresight", 10);
                    for (LivingEntity t : c.enemies(c.feet(), 40)) c.eff(t, GLOWING, 10, 0);
                    Fx.repeat(5, 3, i -> Fx.sphere(c.chest(), 1 + i * 2, 50, c.c3, c.c1, 1f));
                    c.sound("block.end_portal_frame.fill:1:1.4, block.beacon.power_select:1:1.6");
                    return true;
                });

        w.seq(2, "Sage",
                Passive.of("Wisdom of ages: Regeneration I and +25% experience.").eff(REGENERATION, 0).flag(Flag.XP_BOOST, 0.25),
                "Sage's Judgement", 80, 90,
                "Pass judgement on a target within 30 blocks. 16 damage, silenced and slowed for 5 seconds.",
                c -> {
                    LivingEntity t = c.aim(30);
                    if (t == null) return c.fail("No target.");
                    Location at = t.getLocation();
                    c.sigil(at, 3);
                    Fx.later(10, () -> {
                        if (!t.isValid()) return;
                        Fx.pillar(at, 10, 1.4, c.c3, c.c1);
                        c.hit(t, 16);
                        c.silence(t, 5);
                        c.eff(t, SLOWNESS, 5, 2);
                        c.sound(at, "block.beacon.deactivate:1:1.6, entity.evoker.cast_spell:1:0.5");
                    });
                    return true;
                });

        w.seq(1, "Knowledge Emperor",
                Passive.of("All knowledge serves you: Strength I and Resistance I.").eff(STRENGTH, 0).eff(RESISTANCE, 0),
                "Infinite Scrolls", 100, 100,
                "Read 6 scrolls in a row, each 50% stronger than a normal scroll.",
                c -> {
                    for (int i = 0; i < 6; i++) Fx.later(i * 8, () -> scroll(c, 1.5));
                    return true;
                });

        w.seq(0, "Hermit",
                Passive.of("Keeper of mysteries: survive one killing blow every 5 minutes, +50% experience, Spirit Vision.")
                        .flag(Flag.UNDYING).flag(Flag.XP_BOOST, 0.5).flag(Flag.SPIRIT_VISION),
                "Starry Abyss", 300, 150,
                "Open a starry abyss 25 blocks wide for 12 seconds. Stars fall on enemies, 5 damage each second, and their abilities are silenced.",
                c -> {
                    Location at = c.feet();
                    c.glyph(at.clone().add(0, 6, 0), "✶", 5f, 240);
                    c.sound("block.end_portal.spawn:1:1.2, block.beacon.activate:1:0.6");
                    c.zone(at, 25, 12,
                            i -> {
                                for (int k = 0; k < 6; k++) Disp.text(at.clone().add(Fx.rand(-20, 20), Fx.rand(6, 14), Fx.rand(-20, 20)), "&f&l✦", 0.8f, 20);
                                Fx.ring(at.clone().add(0, 0.2, 0), 25, 120, c.c1, c.c2, 2f);
                            },
                            e -> {
                                Location top = e.getLocation().add(Fx.rand(-2, 2), 10, Fx.rand(-2, 2));
                                Fx.streak(top, e.getLocation().add(0, 1, 0), c.c3, 8);
                                c.hit(e, 5);
                                c.silence(e, 1.5);
                            },
                            null);
                    return true;
                });

        return w;
    }
}
