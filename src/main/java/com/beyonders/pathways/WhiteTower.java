package com.beyonders.pathways;

import com.beyonders.ability.CastCtx;
import com.beyonders.fx.Disp;
import com.beyonders.fx.Fx;
import com.beyonders.path.Ability;
import com.beyonders.path.Acting;
import com.beyonders.path.Flag;
import com.beyonders.path.Passive;
import com.beyonders.path.Pathway;
import com.beyonders.path.Pathways;
import com.beyonders.util.Txt;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

import static org.bukkit.potion.PotionEffectType.*;

/** ♜ White Tower: knowledge, analysis and borrowed techniques. */
public final class WhiteTower {

    private WhiteTower() {}

    /** Floating open books circling a point. */
    static void books(CastCtx c, Location at, int n, int life) {
        for (int i = 0; i < n; i++) {
            double a = Math.PI * 2 * i / n;
            ItemDisplay b = Disp.item(at.clone().add(Math.cos(a) * 1.2, 0, Math.sin(a) * 1.2), Material.ENCHANTED_BOOK, 0.5f, life);
            Disp.spin(b, 360, life);
        }
    }

    /** Casts a borrowed ability and says which one. */
    static boolean borrow(CastCtx c, Ability a) {
        if (a == null) return c.fail("Nothing to recall.");
        c.bar(c.hex + "&l♜ " + Txt.small("recalled") + " &8· " + a.path.hex + Txt.small(a.name));
        Disp.text(c.eye().add(0, 0.9, 0), a.path.hex + "&l" + Txt.small(a.name), 0.8f, 30);
        return c.plugin().abilities().cast(c.p, a, true) || true;
    }

    public static Pathway build() {
        Pathway w = new Pathway("whitetower", "White Tower", "♜",
                Fx.rgb(230, 240, 255), Fx.rgb(90, 110, 150), Fx.rgb(170, 200, 255),
                Material.BOOKSHELF, Material.BOOK, Acting.ENCHANT,
                "Readers and scholars. Knowledge turned into a weapon.");

        w.seq(9, "Reader",
                Passive.of("A quick study: +25% experience.").flag(Flag.XP_BOOST, 0.25),
                "Quick Study", 40, 15,
                "Study the fight for a moment. Haste II and Speed I for 15 seconds, and your next 3 hits find a weak point.",
                c -> {
                    c.self(HASTE, 15, 1);
                    c.self(SPEED, 15, 0);
                    c.counter("weakpoint", 3);
                    books(c, c.chest().add(0, 0.6, 0), 3, 30);
                    c.sound("item.book.page_turn:1:1.2, item.book.page_turn:1:0.9, block.enchantment_table.use:0.6:1.6");
                    return true;
                });

        w.seq(8, "Student of Ratiocination",
                Passive.of("Reason sees through tricks: Spirit Vision.").flag(Flag.SPIRIT_VISION),
                "Analyze", 20, 20,
                "Analyze a target within 25 blocks. They glow, take 25% more damage from you for 10 seconds, and their armor is lowered by 4.",
                c -> {
                    LivingEntity t = c.aim(25);
                    if (t == null) return c.fail("No target.");
                    c.mark(t, 10);
                    c.eff(t, GLOWING, 10, 0);
                    c.temp(t, Attribute.ARMOR, -4, 10);
                    Location h = t.getLocation().add(0, t.getHeight() * 0.5, 0);
                    Fx.hoop(h, c.dir(), 1.1, 24, c.c3, c.c1, 1f);
                    Fx.hoop(h, new Vector(0, 1, 0), 1.1, 24, c.c1, c.c2, 1f);
                    Fx.line(c.eye(), h, 0.4, c.c3, c.c1, 0.6f);
                    c.marker(t, "⌕");
                    c.sound("ui.cartography_table.take_result:1:1.4, block.note_block.bit:1:1.8");
                    return true;
                });

        w.seq(7, "Detective",
                Passive.of("You notice danger first: Danger Sense.").flag(Flag.DANGER_SENSE),
                "Evidence", 30, 25,
                "Find the evidence. Every enemy within 30 blocks glows for 12 seconds and you see a trail to each of them.",
                c -> {
                    int n = 0;
                    for (LivingEntity t : c.enemies(c.feet(), 30)) {
                        c.eff(t, GLOWING, 12, 0);
                        Fx.line(c.chest(), t.getLocation().add(0, 1, 0), 0.6, c.c3, c.c2, 0.7f);
                        n++;
                    }
                    c.wave(c.feet(), 8);
                    c.bar(c.hex + "&l⌕ " + n + " &7" + Txt.small("suspects found."));
                    c.sound("block.note_block.chime:1:1.4, item.spyglass.use:1:1");
                    return true;
                });

        w.seq(6, "Polymath",
                Passive.of("Many trades: +2 armor and Haste I.").attr(Attribute.ARMOR, 2).eff(HASTE, 0),
                "Mimic Technique", 45, 35,
                "Recall a technique you once read about: cast a random Sequence 9 to 6 ability from another pathway.",
                c -> {
                    books(c, c.chest().add(0, 0.6, 0), 4, 24);
                    c.sound("item.book.page_turn:1:1.5, block.enchantment_table.use:1:1.2");
                    return borrow(c, Pathways.random(6, 9, c.path));
                });

        w.seq(5, "Mysticism Magister",
                Passive.of("Arcane study: Regeneration I.").eff(REGENERATION, 0),
                "Arcane Missiles", 15, 35,
                "Fire 5 missiles of pure knowledge that home in on the nearest enemy within 25 blocks. 3 damage each.",
                c -> {
                    LivingEntity t = c.nearest(c.ahead(6), 25);
                    if (t == null) t = c.aim(25);
                    if (t == null) return c.fail("No target.");
                    LivingEntity tg = t;
                    for (int i = 0; i < 5; i++) {
                        Fx.later(i * 3, () -> c.homing(c.chest().add(c.right().multiply(Fx.rand(-0.8, 0.8))).add(0, 0.6, 0), tg, 1.1, 50,
                                l -> { Fx.dust(l, c.c3, c.c1, 0.9f); Fx.p(l, Particle.ENCHANT, 1, 0.05, 0); },
                                (l, hit) -> {
                                    if (hit != null) c.hit(hit, 3);
                                    Fx.burst(l, c.c3, c.c1, 6, 0.8);
                                    c.sound(l, "block.amethyst_block.hit:1:1.6");
                                }));
                    }
                    c.sound("entity.evoker.cast_spell:0.8:1.6, block.enchantment_table.use:1:1.8");
                    return true;
                });

        w.seq(4, "Prophet",
                Passive.of("You saw it coming: 10% chance to dodge hits.").flag(Flag.DODGE, 0.1),
                "Foresight", 60, 50,
                "Read what comes next. For 10 seconds the first 3 hits against you are foreseen and avoided.",
                c -> {
                    c.state("foresight", 10);
                    c.counter("premonition", 3);
                    Fx.repeat(20, 10, i -> {
                        if (!c.p.isOnline()) throw new Fx.Stop();
                        Fx.hoop(c.eye().add(0, 0.5, 0), new Vector(0, 1, 0), 0.5, 12, c.c3, c.c1, 0.8f);
                    });
                    c.glyph(c.eye().add(0, 0.9, 0), "👁", 1.5f, 30);
                    c.sound("block.beacon.power_select:1:1.8, block.amethyst_block.resonate:1:1.4");
                    return true;
                });

        w.seq(3, "Cognizer",
                Passive.of("A mind like a fortress: you are never blinded and dodge 10% of hits.").flag(Flag.DARK_RESIST).flag(Flag.DODGE, 0.1),
                "Knowledge Overload", 50, 60,
                "Pour too much knowledge into a target within 20 blocks. 10 damage, Nausea, Slowness II and silence for 4 seconds.",
                c -> {
                    LivingEntity t = c.aim(20);
                    if (t == null) return c.fail("No target.");
                    Location h = t.getLocation().add(0, t.getHeight() + 0.4, 0);
                    String[] sym = {"∑", "∫", "π", "∞", "√", "Δ", "λ", "Ω"};
                    for (int i = 0; i < 8; i++) {
                        double a = Math.PI * 2 * i / 8;
                        var d = Disp.text(h.clone().add(Math.cos(a) * 1.6, Fx.rand(0, 1), Math.sin(a) * 1.6), c.hex + "&l" + sym[i], 1f, 24);
                        Disp.moveTo(d, h, 14);
                    }
                    Fx.later(14, () -> {
                        if (!t.isValid()) return;
                        c.hit(t, 10);
                        c.eff(t, NAUSEA, 6, 0);
                        c.eff(t, SLOWNESS, 4, 1);
                        c.silence(t, 4);
                        Fx.burst(h, c.c3, c.c1, 20, 1.8);
                        c.sound(h, "entity.evoker.cast_spell:1:0.6, block.glass.break:1:1.4");
                    });
                    c.sound("block.enchantment_table.use:1:0.8, item.book.page_turn:1:0.6");
                    return true;
                });

        w.seq(2, "Wisdom Angel",
                Passive.of("Wisdom guards you: Resistance I.").eff(RESISTANCE, 0),
                "Library of Light", 100, 90,
                "Raise a library of light 10 blocks wide for 12 seconds. Allies inside regenerate and their cooldowns tick twice as fast. Enemies inside are weakened.",
                c -> {
                    Location at = c.feet();
                    BlockDisplay[] shelves = new BlockDisplay[8];
                    for (int i = 0; i < 8; i++) {
                        double a = Math.PI * 2 * i / 8;
                        Location q = at.clone().add(Math.cos(a) * 6, 0, Math.sin(a) * 6);
                        shelves[i] = Disp.block(q.clone().add(0, 1.5, 0), Material.BOOKSHELF, 1, 3, 1, 240);
                        Disp.glow(shelves[i], c.c1);
                    }
                    c.sound("block.beacon.activate:1:1.4, item.book.page_turn:1:0.6");
                    c.zone(at, 10, 12,
                            i -> {
                                Fx.ring(at.clone().add(0, 0.1, 0), 10, 60, c.c3, c.c1, 1.3f);
                                Fx.p(at.clone().add(0, 2, 0), Particle.ENCHANT, 20, 6, 1.5, 6, 0.5);
                            },
                            e -> c.eff(e, WEAKNESS, 2, 1),
                            a -> {
                                c.eff(a, REGENERATION, 2, 0);
                                var ad = c.svc().data(a);
                                long now = System.currentTimeMillis();
                                ad.cooldowns.replaceAll((k, v) -> v > now ? v - 1000 : v);
                            });
                    return true;
                });

        w.seq(1, "Omniscient Eye",
                Passive.of("Nothing escapes you: Spirit Vision, Danger Sense and Strength I.").flag(Flag.SPIRIT_VISION).flag(Flag.DANGER_SENSE).eff(STRENGTH, 0),
                "Omniscience", 90, 100,
                "Know everything for 10 seconds. Every enemy within 50 blocks glows and is marked, and you dodge 30% of hits.",
                c -> {
                    for (LivingEntity t : c.enemies(c.feet(), 50)) {
                        c.mark(t, 10);
                        c.eff(t, GLOWING, 10, 0);
                    }
                    c.state("foresight", 10);
                    c.counter("premonition", 4);
                    Location h = c.eye().add(0, 1.4, 0);
                    c.glyph(h, "◎", 3f, 60);
                    Fx.repeat(10, 2, i -> Fx.sphere(c.feet().add(0, 1, 0), 2 + i * 4, 60, c.c3, c.c1, 1.2f));
                    c.sound("block.end_portal.spawn:0.5:1.8, block.beacon.activate:1:1.8");
                    return true;
                });

        w.seq(0, "White Tower",
                Passive.of("All knowledge is yours: survive one killing blow every 5 minutes, +50% experience, and dodge 15% of hits.")
                        .flag(Flag.UNDYING).flag(Flag.XP_BOOST, 0.5).flag(Flag.DODGE, 0.15),
                "Tower of Knowledge", 300, 150,
                "Raise a tower of white stone and read five techniques from five other pathways at once.",
                c -> {
                    Location at = c.feet();
                    for (int y = 0; y < 6; y++) {
                        BlockDisplay b = Disp.block(at.clone().add(0, 4 + y * 0.9, 0), Material.QUARTZ_BRICKS, 1.6f - y * 0.2f, 0.9f, 1.6f - y * 0.2f, 100);
                        Disp.glow(b, c.c1);
                    }
                    books(c, at.clone().add(0, 2.5, 0), 6, 60);
                    Fx.pillar(at, 10, 1.5, c.c3, c.c1);
                    c.sound("block.end_portal.spawn:0.6:1.6, block.beacon.activate:1:1.2");
                    for (int i = 0; i < 5; i++) {
                        Ability a = Pathways.random(1, 5, c.path);
                        Fx.later(i * 12, () -> borrow(c, a));
                    }
                    return true;
                });

        return w;
    }
}
