package com.beyonders.pathways;

import com.beyonders.ability.CastCtx;
import com.beyonders.fx.Disp;
import com.beyonders.fx.Fx;
import com.beyonders.path.Acting;
import com.beyonders.path.Flag;
import com.beyonders.path.Passive;
import com.beyonders.path.Pathway;
import com.beyonders.util.Txt;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

import java.util.List;

import static org.bukkit.potion.PotionEffectType.*;

/** ◉ Visionary: minds, dreams and the collective unconscious. */
public final class Visionary {

    private Visionary() {}

    /** Psychic ripples coming off a head. */
    static void ripple(CastCtx c, Location head) {
        Fx.repeat(6, 2, i -> Fx.ring(head, 0.4 + i * 0.25, 10 + i * 2, c.c1, c.c2, 0.9f));
    }

    public static Pathway build() {
        Pathway w = new Pathway("visionary", "Visionary", "◉",
                Fx.rgb(255, 120, 200), Fx.rgb(80, 20, 80), Fx.rgb(255, 230, 250),
                Material.ENDER_EYE, Material.ENDER_EYE, Acting.NEAR_PLAYERS,
                "Spectators and dream walkers. They read minds and rewrite them.");

        w.seq(9, "Spectator",
                Passive.of("You notice everything: Spirit Vision and Danger Sense.").flag(Flag.SPIRIT_VISION).flag(Flag.DANGER_SENSE),
                "Observe", 20, 10,
                "Study a target within 30 blocks. They glow and take 25% more damage from you for 8 seconds. You see their health and what they hold.",
                c -> {
                    LivingEntity t = c.aim(30);
                    if (t == null) return c.fail("No target.");
                    c.mark(t, 8);
                    c.eff(t, GLOWING, 8, 0);
                    c.marker(t, "◉");
                    ripple(c, t.getLocation().add(0, t.getHeight() + 0.3, 0));
                    String held = t.getEquipment() == null ? "nothing" : t.getEquipment().getItemInMainHand().getType().name().toLowerCase().replace('_', ' ');
                    c.bar(c.hex + "&l◉ &f" + t.getName() + " &8· &7" + Txt.small("hp") + " &f" + (int) t.getHealth() + " &8· &7" + held);
                    c.sound("block.amethyst_block.chime:1:1.6, entity.ender_eye.launch:0.6:1.4");
                    return true;
                });

        w.seq(8, "Telepathist",
                Passive.of("Other minds are loud: 5% faster.").speed(0.05),
                "Mind Reading", 25, 20,
                "Read every mind within 12 blocks. Enemies glow and slow down; you get Speed II for 6 seconds.",
                c -> {
                    for (LivingEntity t : c.enemies(c.feet(), 12)) {
                        c.eff(t, GLOWING, 6, 0);
                        c.eff(t, SLOWNESS, 4, 0);
                        ripple(c, t.getLocation().add(0, t.getHeight() + 0.3, 0));
                    }
                    c.self(SPEED, 6, 1);
                    c.wave(c.feet(), 12);
                    Fx.repeat(5, 3, i -> Fx.hoop(c.eye(), new Vector(0, 1, 0), 0.5 + i * 0.4, 14, c.c3, c.c1, 1f));
                    c.sound("block.beacon.ambient:1:1.8, entity.allay.ambient_without_item:0.6:0.6");
                    return true;
                });

        w.seq(7, "Psychiatrist",
                Passive.of("A steady mind: blindness and darkness can't touch you.").flag(Flag.DARK_RESIST),
                "Frenzy", 30, 30,
                "Push the minds within 8 blocks into a frenzy. Nausea, Weakness, Slowness, and monsters turn on each other.",
                c -> {
                    List<LivingEntity> ts = c.enemies(c.feet(), 8);
                    for (int i = 0; i < ts.size(); i++) {
                        LivingEntity t = ts.get(i);
                        c.eff(t, NAUSEA, 6, 0);
                        c.eff(t, WEAKNESS, 6, 0);
                        c.eff(t, SLOWNESS, 4, 0);
                        if (t instanceof Mob m && ts.size() > 1) m.setTarget(ts.get((i + 1) % ts.size()));
                        Fx.p(t.getLocation().add(0, t.getHeight() + 0.3, 0), Particle.ANGRY_VILLAGER, 3, 0.3, 0);
                    }
                    c.nova(c.feet(), 8, 10, t -> {});
                    c.sound("entity.ravager.roar:0.4:1.8, entity.witch.celebrate:0.8:0.6");
                    return true;
                });

        w.seq(6, "Hypnotist",
                Passive.of("Your eyes hold others: +2 armor.").attr(Attribute.ARMOR, 2),
                "Hypnosis", 35, 35,
                "Hypnotize a target within 20 blocks. They fall asleep on their feet for 3 seconds with Blindness and Darkness.",
                c -> {
                    LivingEntity t = c.aim(20);
                    if (t == null) return c.fail("No target.");
                    Location h = t.getLocation().add(0, t.getHeight() + 0.2, 0);
                    Fx.repeat(20, 2, i -> {
                        double a = i * 0.6;
                        for (int k = 0; k < 3; k++) {
                            double an = a + k * Math.PI * 2 / 3;
                            Fx.dust(h.clone().add(Math.cos(an) * (0.2 + i * 0.03), 0.1, Math.sin(an) * (0.2 + i * 0.03)), c.c1, c.c3, 1f);
                        }
                    });
                    for (int i = 0; i < 3; i++) Fx.later(i * 12, () -> Disp.drift(Disp.text(h, "&f&lᶻ", 1f, 26), new Vector(Fx.rand(-0.3, 0.3), 0.8, 0), 20));
                    Fx.line(c.eye(), h, 0.3, c.c3, c.c1, 0.7f);
                    c.stun(t, 3);
                    c.eff(t, BLINDNESS, 3, 0);
                    c.eff(t, DARKNESS, 4, 0);
                    c.sound("block.note_block.chime:1:0.5, block.note_block.chime:1:0.7, entity.player.breath:0.8:0.6");
                    return true;
                });

        w.seq(5, "Dreamwalker",
                Passive.of("You walk between dreams: no fall damage.").flag(Flag.NO_FALL),
                "Dream Walk", 25, 40,
                "Step through a dream and appear behind a target within 25 blocks. 6 damage and Darkness.",
                c -> {
                    LivingEntity t = c.aim(25);
                    if (t == null) return c.fail("No target.");
                    Location from = c.chest();
                    Vector back = t.getLocation().getDirection().setY(0);
                    if (back.lengthSquared() < 0.01) back = new Vector(0, 0, 1);
                    Location to = t.getLocation().subtract(back.normalize().multiply(1.6));
                    to.setDirection(t.getLocation().toVector().subtract(to.toVector()));
                    Location safe = c.safe(to);
                    if (safe == null) return c.fail("No room behind them.");
                    safe.setYaw(to.getYaw());
                    safe.setPitch(to.getPitch());
                    Fx.p(from, Particle.CLOUD, 20, 0.3, 0.6, 0.3, 0.02);
                    Fx.burst(from, c.c1, c.c3, 12, 1.5);
                    c.p.teleport(safe);
                    c.hit(t, 6);
                    c.eff(t, DARKNESS, 3, 0);
                    Fx.burst(safe.clone().add(0, 1, 0), c.c1, c.c3, 12, 1.5);
                    Fx.arc(safe.clone().add(0, 1.1, 0), safe.getYaw(), 1.6, 120, 20, c.c3, c.c1);
                    c.sound("entity.illusioner.mirror_move:1:1.2, entity.player.attack.sweep:1:1.2");
                    return true;
                });

        w.seq(4, "Manipulator",
                Passive.of("Minds bend around you: Regeneration I.").eff(REGENERATION, 0),
                "Puppet Will", 60, 60,
                "Take hold of every will within 10 blocks. Monsters fight for you for 20 seconds. Players are dragged toward you with Slowness III and Weakness II.",
                c -> {
                    for (LivingEntity t : c.enemies(c.feet(), 10)) {
                        Fx.line(c.chest(), t.getLocation().add(0, t.getHeight() * 0.7, 0), 0.3, c.c3, c.c1, 0.6f);
                        if (t instanceof Mob m && !(t instanceof Player)) {
                            c.charm(m, 20);
                            c.marker(t, "♥");
                        } else {
                            c.pull(t, c.feet(), 1.2);
                            c.eff(t, SLOWNESS, 4, 2);
                            c.eff(t, WEAKNESS, 4, 1);
                        }
                    }
                    c.sigil(c.feet(), 4);
                    c.sound("entity.evoker.prepare_wololo:1:1.2, block.beacon.power_select:0.6:1.6");
                    return true;
                });

        w.seq(3, "Dream Weaver",
                Passive.of("You weave your own dream: Resistance I.").eff(RESISTANCE, 0),
                "Dreamscape", 100, 80,
                "Weave a dream 12 blocks wide for 10 seconds. Enemies drift slow and sick and take 1.5 damage a second. Allies get Speed and Regeneration.",
                c -> {
                    Location at = c.feet();
                    c.glyph(at.clone().add(0, 4, 0), "☁", 3f, 200);
                    c.sound("block.beacon.activate:1:1.6, music_disc.otherside:0.01:1, block.amethyst_block.resonate:1:0.6");
                    c.zone(at, 12, 10,
                            i -> {
                                for (int k = 0; k < 12; k++) Fx.dust(at.clone().add(Fx.rand(-12, 12), Fx.rand(0.3, 3), Fx.rand(-12, 12)), c.c3, c.c1, 2f);
                                Fx.p(at.clone().add(0, 2, 0), Particle.CLOUD, 6, 8, 1, 8, 0);
                                if (i % 4 == 0) Fx.ring(at.clone().add(0, 0.1, 0), 12, 70, c.c1, c.c2, 1.6f);
                            },
                            e -> { c.eff(e, SLOWNESS, 2, 1); c.eff(e, NAUSEA, 3, 0); c.hit(e, 1.5); },
                            a -> { c.eff(a, SPEED, 2, 0); c.eff(a, REGENERATION, 2, 0); });
                    return true;
                });

        w.seq(2, "Discerner",
                Passive.of("Clarity of thought: Strength I.").eff(STRENGTH, 0),
                "Mental Crush", 60, 90,
                "Fire a beam of pure will 30 blocks long. 12 damage to everything in it, and they are silenced for 5 seconds.",
                c -> {
                    Location s = c.eye().subtract(0, 0.2, 0);
                    Location e = c.beam(30, 0.8, true, l -> {}, t -> {
                        c.hit(t, 12);
                        c.silence(t, 5);
                        c.marker(t, "✖");
                    });
                    Fx.helix(s, e, 0.45, 6, c.c1, c.c3, 1.1f);
                    Fx.line(s, e, 0.2, c.c3, c.c1, 1.4f);
                    Fx.burst(e, c.c1, c.c2, 16, 2);
                    c.sound("entity.warden.sonic_boom:0.6:1.6, block.beacon.deactivate:1:1.8");
                    return true;
                });

        w.seq(1, "Author",
                Passive.of("You write the story: Danger Sense and +4 armor toughness.").flag(Flag.DANGER_SENSE).attr(Attribute.ARMOR_TOUGHNESS, 4),
                "Rewrite", 60, 100,
                "Rewrite where a target within 40 blocks stands. They are lifted 10 blocks into the air, frozen for 2 seconds and take 8 damage, then fall.",
                c -> {
                    LivingEntity t = c.aim(40);
                    if (t == null) return c.fail("No target.");
                    Location from = t.getLocation();
                    Location up = from.clone().add(0, 10, 0);
                    if (up.getBlock().getType().isSolid()) return c.fail("No room above them.");
                    Disp.text(from.clone().add(0, 1.5, 0), c.hex + "&l✎", 2f, 30);
                    Fx.line(from.clone().add(0, 1, 0), up, 0.25, c.c3, c.c1, 1f);
                    t.teleport(up);
                    c.stun(t, 2);
                    c.hit(t, 8);
                    Fx.sphere(up.clone().add(0, 1, 0), 1.2, 30, c.c1, c.c3, 1.2f);
                    c.sound(from, "item.book.page_turn:1:0.6, entity.enderman.teleport:1:0.5");
                    return true;
                });

        w.seq(0, "Visionary",
                Passive.of("Every mind is open to you: survive one killing blow every 5 minutes, and see all that hides.").flag(Flag.UNDYING).flag(Flag.SPIRIT_VISION),
                "Collective Unconscious", 300, 150,
                "Pull every mind within 30 blocks into the sea of the unconscious. Enemies freeze for 4 seconds, are blinded for 8 and take 10 damage. Allies are healed.",
                c -> {
                    Location at = c.feet();
                    c.glyph(at.clone().add(0, 4, 0), "◉", 5f, 80);
                    Fx.repeat(20, 2, i -> Fx.dome(at, 3 + i * 1.4, 80, c.c3, c.c1, 1.5f));
                    for (LivingEntity t : c.enemies(at, 30)) {
                        c.stun(t, 4);
                        c.eff(t, DARKNESS, 8, 0);
                        c.eff(t, BLINDNESS, 4, 0);
                        c.hit(t, 10);
                        ripple(c, t.getLocation().add(0, t.getHeight() + 0.3, 0));
                    }
                    for (Player a : c.allies(at, 30, true)) c.heal(a, 20);
                    c.sound("block.end_portal.spawn:1:0.6, entity.warden.sonic_boom:0.5:0.8, block.beacon.activate:1:0.6");
                    return true;
                });

        return w;
    }
}
