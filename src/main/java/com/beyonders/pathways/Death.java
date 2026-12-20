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
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Vector;

import static org.bukkit.potion.PotionEffectType.*;

/** ☠ Death: corpses, spirits and the gate of the underworld. */
public final class Death {

    private Death() {}

    public static Pathway build() {
        Pathway w = new Pathway("death", "Death", "☠",
                Fx.rgb(120, 230, 180), Fx.rgb(10, 40, 30), Fx.rgb(230, 255, 240),
                Material.WITHER_SKELETON_SKULL, Material.BONE, Acting.KILL_UNDEAD,
                "Corpse collectors and gravediggers. Masters of the dead.");

        w.seq(9, "Corpse Collector",
                Passive.of("The dead are calm around you: undead don't attack you first.").flag(Flag.UNDEAD_FRIEND),
                "Death Sense", 30, 10,
                "Sense the dying. Enemies within 25 blocks glow; those under half health show a skull.",
                c -> {
                    for (LivingEntity t : c.enemies(c.feet(), 25)) {
                        c.eff(t, GLOWING, 8, 0);
                        AttributeInstance mh = t.getAttribute(Attribute.MAX_HEALTH);
                        if (mh != null && t.getHealth() < mh.getValue() / 2) c.marker(t, "☠");
                    }
                    c.wave(c.feet(), 10);
                    Fx.p(c.chest(), Particle.SOUL, 10, 0.5, 0.03);
                    c.sound("particle.soul_escape:1:0.8, block.soul_sand.step:1:0.6");
                    return true;
                });

        w.seq(8, "Gravedigger",
                Passive.of("Hard as packed earth: +2 armor.").attr(Attribute.ARMOR, 2),
                "Raise Corpse", 45, 25,
                "Raise 2 corpses that fight for you for 25 seconds.",
                c -> {
                    c.summon(EntityType.ZOMBIE, 2, 25, c.front(2), m -> {
                        m.setCustomName(c.hex + "Risen Corpse");
                        if (m.getEquipment() != null) m.getEquipment().setItemInMainHand(new ItemStack(Material.STONE_SHOVEL));
                        Fx.blockBits(m.getLocation(), Material.DIRT, 14, 0.4);
                    });
                    c.sound("block.rooted_dirt.break:1:0.6, entity.zombie.ambient:1:0.6");
                    return true;
                });

        w.seq(7, "Spirit Medium",
                Passive.of("Spirits whisper to you: Spirit Vision.").flag(Flag.SPIRIT_VISION),
                "Spirit Channel", 25, 20,
                "Channel a spirit into a target within 20 blocks. 5 damage and Slowness, and you heal for half.",
                c -> {
                    LivingEntity t = c.aim(20);
                    if (t == null) return c.fail("No target.");
                    c.homing(c.chest().add(0, 0.6, 0), t, 1.1, 40,
                            l -> { Fx.p(l, Particle.SOUL, 1, 0.05, 0.01); Fx.dust(l, c.c1, c.c2, 1f); },
                            (l, h) -> {
                                if (h == null) return;
                                c.hit(h, 5);
                                c.heal(c.p, 2.5);
                                c.eff(h, SLOWNESS, 3, 1);
                                Fx.p(l, Particle.SCULK_SOUL, 10, 0.3, 0.05);
                                c.sound(l, "particle.soul_escape:1:0.5");
                            });
                    c.sound("entity.allay.ambient_without_item:1:0.5, particle.soul_escape:1:1");
                    return true;
                });

        w.seq(6, "Spirit Guide",
                Passive.of("Death walks beside you: Regeneration I.").eff(REGENERATION, 0),
                "Guide of the Dead", 60, 40,
                "Call 3 skeleton archers from the underworld for 25 seconds.",
                c -> {
                    c.summon(EntityType.SKELETON, 3, 25, c.feet(), m -> m.setCustomName(c.hex + "Guide of the Dead"));
                    c.sigil(c.feet(), 3);
                    c.sound("entity.skeleton.ambient:1:0.6, block.respawn_anchor.charge:0.6:0.6");
                    return true;
                });

        w.seq(5, "Gatekeeper",
                Passive.of("The gate is yours to keep: +3 armor and Resistance I.").attr(Attribute.ARMOR, 3).eff(RESISTANCE, 0),
                "Gate of Death", 50, 50,
                "Open the gate of death where you look (25 blocks). For 6 seconds it pulls enemies in and deals 3 damage a second.",
                c -> {
                    Location at = c.aimGround(25);
                    Location mid = at.clone().add(0, 1.5, 0);
                    Location o = at.clone();
                    o.setYaw(c.feet().getYaw());
                    o.setPitch(0);
                    BlockDisplay l = Disp.part(o, Material.POLISHED_BLACKSTONE, 0.4f, 3.2f, 0.4f, -1.4f, 0, -0.2f, 120);
                    BlockDisplay r = Disp.part(o, Material.POLISHED_BLACKSTONE, 0.4f, 3.2f, 0.4f, 1f, 0, -0.2f, 120);
                    BlockDisplay top = Disp.part(o, Material.POLISHED_BLACKSTONE, 2.8f, 0.4f, 0.4f, -1.4f, 3.2f, -0.2f, 120);
                    BlockDisplay v = Disp.part(o, Material.BLACK_STAINED_GLASS, 2f, 3.1f, 0.05f, -1f, 0.05f, -0.03f, 120);
                    for (BlockDisplay b : new BlockDisplay[]{l, r, top}) Disp.glow(b, c.c1);
                    c.sound(at, "block.end_portal_frame.fill:1:0.5, block.respawn_anchor.set_spawn:1:0.6");
                    c.zone(at, 7, 6,
                            i -> {
                                Fx.p(mid, Particle.SOUL, 4, 0.6, 1, 0.1, 0.02);
                                Fx.p(mid, Particle.SCULK_SOUL, 3, 3, 1, 3, 0.02);
                                for (LivingEntity e : c.enemies(at, 7)) c.pull(e, mid, 0.35);
                            },
                            e -> { c.hit(e, 3); Fx.streak(e.getLocation().add(0, 1, 0), mid, c.c1, 8); },
                            null);
                    return true;
                });

        w.seq(4, "Undying",
                Passive.of("Death won't take you yet: survive one killing blow every 5 minutes.").flag(Flag.UNDYING),
                "Death Aura", 70, 60,
                "Wrap yourself in a death aura for 10 seconds. Enemies within 5 blocks wither and take 2 damage a second; you heal for each.",
                c -> {
                    c.sound("entity.wither.ambient:1:0.8, particle.soul_escape:1:0.5");
                    Fx.repeat(40, 5, i -> {
                        if (!c.p.isOnline() || c.p.isDead()) throw new Fx.Stop();
                        Location at = c.feet();
                        Fx.ring(at.clone().add(0, 0.2, 0), 5, 30, c.c1, c.c2, 1.2f);
                        Fx.p(at.clone().add(0, 1, 0), Particle.SOUL, 4, 1.5, 0.6, 1.5, 0.01);
                        if (i % 4 == 0) for (LivingEntity t : c.enemies(at, 5)) {
                            c.hit(t, 2);
                            c.eff(t, WITHER, 2, 0);
                            c.heal(c.p, 1);
                            Fx.streak(t.getLocation().add(0, 1, 0), c.chest(), c.c1, 6);
                        }
                    });
                    return true;
                });

        w.seq(3, "Ferryman",
                Passive.of("The river is calm for you: Water Breathing and Strength I.").eff(WATER_BREATHING, 0).eff(STRENGTH, 0),
                "River of Souls", 60, 70,
                "Send a river of souls 20 blocks forward. 9 damage to everything in its path and they are carried along.",
                c -> {
                    Vector f = c.flat();
                    Location base = c.feet().add(0, 0.6, 0);
                    java.util.Set<java.util.UUID> hit = new java.util.HashSet<>();
                    c.sound("block.soul_sand.break:1:0.5, particle.soul_escape:1:0.6, ambient.soul_sand_valley.additions:1:1");
                    Fx.repeat(20, 1, i -> {
                        Location q = base.clone().add(f.clone().multiply(i + 1));
                        for (int k = -2; k <= 2; k++) {
                            Location s = q.clone().add(c.right().multiply(k));
                            Fx.p(s, Particle.SOUL, 2, 0.2, 0.2, 0.2, 0.02);
                            Fx.dust(s, c.c1, c.c2, 1.6f);
                        }
                        for (LivingEntity t : c.enemies(q, 3)) {
                            if (hit.add(t.getUniqueId())) c.hit(t, 9);
                            t.setVelocity(f.clone().multiply(0.9).setY(0.2));
                        }
                    });
                    return true;
                });

        w.seq(2, "Death Consul",
                Passive.of("The law of death: +4 armor toughness.").attr(Attribute.ARMOR_TOUGHNESS, 4),
                "Death Decree", 90, 90,
                "Decree a target's death (30 blocks). After 4 seconds they take 20 damage. While the decree hangs they are slowed and cannot heal.",
                c -> {
                    LivingEntity t = c.aim(30);
                    if (t == null) return c.fail("No target.");
                    Location h = t.getLocation().add(0, t.getHeight() + 0.8, 0);
                    var sk = Disp.item(h, Material.WITHER_SKELETON_SKULL, 0.9f, 80);
                    Disp.glow(sk, c.c1);
                    c.eff(t, SLOWNESS, 4, 1);
                    c.eff(t, WITHER, 4, 1);
                    c.mark(t, 4);
                    Fx.repeat(4, 20, i -> {
                        if (!t.isValid()) throw new Fx.Stop();
                        Disp.moveTo(sk, t.getLocation().add(0, t.getHeight() + 0.8, 0), 20);
                        Disp.text(t.getLocation().add(0, t.getHeight() + 1.6, 0), c.hex + "&l" + (4 - i), 1.2f, 18);
                        c.sound(t.getLocation(), "block.bell.use:1:0.5");
                    });
                    Fx.later(80, () -> {
                        if (!t.isValid() || t.isDead()) return;
                        c.hit(t, 20);
                        Fx.pillar(t.getLocation(), 6, 1, c.c3, c.c1);
                        Fx.p(t.getLocation().add(0, 1, 0), Particle.SCULK_SOUL, 30, 0.5, 0.1);
                        c.sound(t.getLocation(), "entity.wither.death:0.6:1.4");
                    });
                    return true;
                });

        w.seq(1, "Pale Emperor",
                Passive.of("Emperor of the dead: Resistance I and undead serve you.").eff(RESISTANCE, 0).flag(Flag.UNDEAD_FRIEND),
                "Legion of the Dead", 120, 100,
                "Raise a legion: 4 wither skeletons that fight for you for 30 seconds.",
                c -> {
                    c.sigil(c.feet(), 6);
                    Fx.repeat(10, 2, i -> Fx.ring(c.feet().add(0, i * 0.3, 0), 6, 40, c.c1, c.c2, 1.4f));
                    c.summon(EntityType.WITHER_SKELETON, 4, 30, c.feet(), m -> {
                        m.setCustomName(c.hex + "Legionnaire");
                        if (m.getEquipment() != null) m.getEquipment().setItemInMainHand(new ItemStack(Material.STONE_SWORD));
                    });
                    c.sound("entity.wither_skeleton.ambient:1:0.5, entity.wither.spawn:0.3:1.2");
                    return true;
                });

        w.seq(0, "Death",
                Passive.of("You are the end of all things: survive one killing blow every 5 minutes, undead serve you, Strength I.")
                        .flag(Flag.UNDYING).flag(Flag.UNDEAD_FRIEND).eff(STRENGTH, 0),
                "Final Hour", 300, 150,
                "The final hour strikes. Every enemy within 25 blocks below 35% health dies. The rest take 15 damage and wither.",
                c -> {
                    Location at = c.feet();
                    var clock = c.glyph(at.clone().add(0, 5, 0), "☠", 5f, 60);
                    Disp.spin(clock, 360, 40);
                    Fx.repeat(10, 2, i -> Fx.dome(at, 25 - i * 2, 80, c.c1, c.c2, 1.8f));
                    c.sound("block.bell.use:1:0.5, block.bell.resonate:1:0.5, entity.wither.death:0.5:0.6");
                    Fx.later(20, () -> {
                        for (LivingEntity t : c.enemies(at, 25)) {
                            AttributeInstance mh = t.getAttribute(Attribute.MAX_HEALTH);
                            boolean low = mh != null && t.getHealth() <= mh.getValue() * 0.35;
                            if (low) c.trueHit(t, 1000);
                            else { c.hit(t, 15); c.eff(t, WITHER, 6, 1); }
                            Fx.pillar(t.getLocation(), 5, 0.8, c.c3, c.c1);
                            Fx.p(t.getLocation().add(0, 1, 0), Particle.SOUL, 14, 0.4, 0.05);
                        }
                        for (Player a : c.allies(at, 25, true)) c.heal(a, 6);
                    });
                    return true;
                });

        return w;
    }
}
