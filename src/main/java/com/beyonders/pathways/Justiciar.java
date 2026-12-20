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
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

import static org.bukkit.potion.PotionEffectType.*;

/** ⚖ Justiciar: arbiters, sheriffs, judges and order. */
public final class Justiciar {

    private Justiciar() {}

    static void gavel(com.beyonders.ability.CastCtx c, Location at) {
        ItemDisplay g = Disp.item(at.clone().add(0, 2.4, 0), Material.MACE, 1.2f, 20);
        Disp.drift(g, new Vector(0, -1.6, 0), 6);
        Fx.later(6, () -> {
            Fx.ring(at.clone().add(0, 0.1, 0), 1.6, 20, c.c3, c.c1, 1.3f);
            c.sound(at, "block.anvil.land:0.8:1.2, block.bell.use:0.6:1.4");
        });
    }

    public static Pathway build() {
        Pathway w = new Pathway("justiciar", "Justiciar", "⚖",
                Fx.rgb(140, 190, 255), Fx.rgb(20, 35, 80), Fx.rgb(255, 250, 220),
                Material.LODESTONE, Material.IRON_BARS, Acting.KILL_HOSTILE,
                "Arbiters and judges. Authority, law and the final verdict.");

        w.seq(9, "Arbiter",
                Passive.of("Your presence commands: +2 armor.").attr(Attribute.ARMOR, 2),
                "Authority", 30, 10,
                "Speak with authority. Enemies within 8 blocks are knocked back and Slowed; you get Resistance for 6 seconds.",
                c -> {
                    for (LivingEntity t : c.enemies(c.feet(), 8)) { c.knock(t, c.feet(), 1, 0.3); c.eff(t, SLOWNESS, 3, 1); }
                    c.self(RESISTANCE, 6, 0);
                    c.wave(c.feet(), 8);
                    c.glyph(c.eye().add(0, 0.8, 0), "⚖", 1.4f, 24);
                    c.sound("block.bell.use:1:1.2, entity.villager.no:0.6:0.6");
                    return true;
                });

        w.seq(8, "Sheriff",
                Passive.of("On patrol: 10% faster.").speed(0.1),
                "Arrest", 20, 15,
                "Arrest a target within 15 blocks. They are dragged to you and held for 2 seconds.",
                c -> {
                    LivingEntity t = c.aim(15);
                    if (t == null) return c.fail("No target.");
                    Fx.line(c.chest(), t.getLocation().add(0, 1, 0), 0.25, c.c3, c.c1, 0.8f);
                    c.pull(t, c.feet(), 1.4);
                    Fx.later(6, () -> {
                        if (!t.isValid()) return;
                        c.stun(t, 2);
                        Disp.circle(t.getLocation(), Material.IRON_BARS, 8, 0.8, 0.5f, 40);
                    });
                    c.sound("block.chain.place:1:1, block.iron_door.close:1:1");
                    return true;
                });

        w.seq(7, "Interrogator",
                Passive.of("Nothing hides from questioning: Spirit Vision.").flag(Flag.SPIRIT_VISION),
                "Interrogate", 25, 20,
                "Interrogate a target within 15 blocks. 5 damage, Glowing and Weakness, and if they are a Beyonder you learn their pathway.",
                c -> {
                    LivingEntity t = c.aim(15);
                    if (t == null) return c.fail("No target.");
                    c.hit(t, 5);
                    c.eff(t, GLOWING, 10, 0);
                    c.eff(t, WEAKNESS, 6, 0);
                    c.marker(t, "?");
                    if (t instanceof Player tp) {
                        var td = c.svc().data(tp);
                        c.bar(td.isBeyonder()
                                ? c.hex + "&l⚖ &f" + tp.getName() + " &8· " + td.path().hex + td.path().get(td.seq).name() + " &8(" + td.seq + ")"
                                : c.hex + "&l⚖ &f" + tp.getName() + " &8· &7ordinary");
                    }
                    c.sound("block.note_block.bass:1:0.6, entity.villager.trade:0.6:0.6");
                    return true;
                });

        w.seq(6, "Judge",
                Passive.of("The bench steadies you: Resistance I.").eff(RESISTANCE, 0),
                "Verdict", 30, 35,
                "Deliver a verdict on a target within 20 blocks. 8 damage, doubled if they hit you in the last 10 seconds.",
                c -> {
                    LivingEntity t = c.aim(20);
                    if (t == null) return c.fail("No target.");
                    boolean guilty = c.p.getLastDamageCause() instanceof org.bukkit.event.entity.EntityDamageByEntityEvent ev
                            && ev.getDamager().getUniqueId().equals(t.getUniqueId()) && c.d.inCombat();
                    c.hit(t, guilty ? 16 : 8);
                    gavel(c, t.getLocation());
                    Disp.text(t.getLocation().add(0, t.getHeight() + 1, 0), guilty ? "&c&lGUILTY" : c.hex + "&lJUDGED", 1f, 30);
                    return true;
                });

        w.seq(5, "Disciplinary Paladin",
                Passive.of("Disciplined body: +4 armor.").attr(Attribute.ARMOR, 4),
                "Discipline", 45, 40,
                "Discipline yourself for 10 seconds. Your hits slow and weaken, and you get Strength I and Resistance II.",
                c -> {
                    c.state("discipline", 10);
                    c.self(STRENGTH, 10, 0);
                    c.self(RESISTANCE, 10, 1);
                    Fx.spiral(c.feet(), 1, 2.2, 40, 3, c.c3, c.c1, 1.1f);
                    c.sound("item.armor.equip_iron:1:0.8, block.beacon.power_select:1:1.2");
                    return true;
                });

        w.seq(4, "Imperative Mage",
                Passive.of("Your word is a rule: 10% chance to dodge.").flag(Flag.DODGE, 0.1),
                "Prohibition", 60, 55,
                "Lay down a law 12 blocks wide for 10 seconds: no flying, no teleporting. Enemies inside are also slowed.",
                c -> {
                    Location at = c.feet();
                    for (int i = 0; i < 8; i++) {
                        double a = Math.PI * 2 * i / 8;
                        BlockDisplay post = Disp.block(at.clone().add(Math.cos(a) * 12, 1, Math.sin(a) * 12), Material.IRON_BARS, 0.4f, 2f, 0.4f, 200);
                        Disp.glow(post, c.c1);
                    }
                    c.sound("block.iron_door.close:1:0.6, block.beacon.activate:1:1");
                    c.zone(at, 12, 10,
                            i -> Fx.ring(at.clone().add(0, 0.2 + (i % 4) * 0.5, 0), 12, 60, c.c3, c.c1, 1.2f),
                            e -> {
                                c.state(e, "noFlight", 1.5);
                                c.state(e, "noTeleport", 1.5);
                                c.eff(e, SLOWNESS, 2, 0);
                                if (e instanceof Player tp && tp.isGliding()) tp.setGliding(false);
                                if (e instanceof Player tp && tp.isFlying() && tp.getGameMode() == org.bukkit.GameMode.SURVIVAL) tp.setFlying(false);
                            },
                            null);
                    return true;
                });

        w.seq(3, "Chaos Hunter",
                Passive.of("Hunter of chaos: 30% more damage against undead and in the Nether.").flag(Flag.DEMON_SLAYER, 0.3),
                "Hunt Chaos", 40, 60,
                "Fire a bolt of order at the nearest enemy within 30 blocks. 10 damage; 20 if they are a Beyonder who has lost control or is under half sanity.",
                c -> {
                    LivingEntity t = c.nearest(c.feet(), 30);
                    if (t == null) return c.fail("No target.");
                    boolean chaotic = t instanceof Player tp && (c.svc().data(tp).sanity < 50 || c.svc().data(tp).has("lost"));
                    c.homing(c.chest().add(0, 0.6, 0), t, 1.3, 60,
                            l -> { Fx.dust(l, c.c3, c.c1, 1.2f); Fx.p(l, Particle.END_ROD, 1, 0.02, 0); },
                            (l, h) -> {
                                if (h != null) c.hit(h, chaotic ? 20 : 10);
                                Fx.burst(l, c.c3, c.c1, 12, 1.4);
                                c.sound(l, "block.bell.use:1:1.6");
                            });
                    c.sound("entity.evoker.cast_spell:1:1.2, block.beacon.power_select:1:1.6");
                    return true;
                });

        w.seq(2, "Balancer",
                Passive.of("Everything in balance: +4 hearts and Regeneration I.").hearts(4).eff(REGENERATION, 0),
                "Balance", 90, 85,
                "Balance the scales with a target within 20 blocks. Your health fractions are averaged, and they take 8 damage.",
                c -> {
                    LivingEntity t = c.aim(20);
                    if (t == null) return c.fail("No target.");
                    AttributeInstance ta = t.getAttribute(Attribute.MAX_HEALTH), pa = c.p.getAttribute(Attribute.MAX_HEALTH);
                    if (ta != null && pa != null) {
                        double avg = (t.getHealth() / ta.getValue() + c.p.getHealth() / pa.getValue()) / 2;
                        t.setHealth(Math.max(1, avg * ta.getValue()));
                        c.p.setHealth(Math.max(1, Math.min(pa.getValue(), avg * pa.getValue())));
                    }
                    c.hit(t, 8);
                    Location mid = c.chest().add(t.getLocation().add(0, 1, 0)).multiply(0.5).add(0, 1.5, 0);
                    c.glyph(mid, "⚖", 2.4f, 40);
                    Fx.line(c.chest(), t.getLocation().add(0, 1, 0), 0.3, c.c3, c.c1, 1f);
                    c.sound("block.bell.use:1:0.8, block.amethyst_block.chime:1:0.8");
                    return true;
                });

        w.seq(1, "Hand of Order",
                Passive.of("Order made flesh: Resistance I and +4 armor toughness.").eff(RESISTANCE, 0).attr(Attribute.ARMOR_TOUGHNESS, 4),
                "Law of Order", 100, 100,
                "Declare the law over 20 blocks for 12 seconds. Enemies cannot use abilities, fly or teleport. Allies get Resistance II.",
                c -> {
                    Location at = c.feet();
                    c.glyph(at.clone().add(0, 5, 0), "⚖", 4f, 240);
                    c.sound("block.bell.use:1:0.5, block.bell.resonate:1:0.6, block.beacon.activate:1:0.8");
                    c.zone(at, 20, 12,
                            i -> Fx.dome(at, 20, 90, c.c3, c.c1, 1.4f),
                            e -> { c.silence(e, 1.5); c.state(e, "noFlight", 1.5); c.state(e, "noTeleport", 1.5); },
                            a -> c.eff(a, RESISTANCE, 2, 1));
                    return true;
                });

        w.seq(0, "Justiciar",
                Passive.of("The final word: survive one killing blow every 5 minutes, +6 hearts, Resistance I.")
                        .flag(Flag.UNDYING).hearts(6).eff(RESISTANCE, 0),
                "Final Judgement", 300, 150,
                "Pass final judgement on every enemy within 30 blocks. A giant blade of law falls on each: 18 damage, silenced and slowed for 8 seconds.",
                c -> {
                    Location at = c.feet();
                    c.glyph(at.clone().add(0, 6, 0), "⚖", 6f, 60);
                    c.sound("block.bell.use:1:0.4, block.bell.resonate:1:0.4, block.end_portal.spawn:0.6:1.4");
                    int k = 0;
                    for (LivingEntity t : c.enemies(at, 30)) {
                        int delay = 10 + (k++) * 3;
                        Location tl = t.getLocation();
                        Location top = tl.clone().add(0, 12, 0);
                        top.setPitch(90);
                        BlockDisplay blade = Disp.part(top, Material.IRON_BLOCK, 0.4f, 0.1f, 4f, -0.2f, -0.05f, 0, 40);
                        Disp.glow(blade, c.c3);
                        Fx.later(delay, () -> {
                            Disp.drift(blade, new Vector(0, -10, 0), 6);
                            Fx.later(6, () -> {
                                if (!t.isValid()) return;
                                c.hit(t, 18);
                                c.silence(t, 8);
                                c.eff(t, SLOWNESS, 8, 1);
                                gavel(c, t.getLocation());
                                Fx.pillar(t.getLocation(), 6, 1, c.c3, c.c1);
                            });
                        });
                    }
                    return true;
                });

        return w;
    }
}
