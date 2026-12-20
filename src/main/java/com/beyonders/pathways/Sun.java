package com.beyonders.pathways;

import com.beyonders.core.BeyonderService;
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
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import static org.bukkit.potion.PotionEffectType.*;

/** ☀ Sun: song, holy light, purification and the blazing sun. */
public final class Sun {

    private Sun() {}

    public static Pathway build() {
        Pathway w = new Pathway("sun", "Sun", "☀",
                Fx.rgb(255, 200, 60), Fx.rgb(140, 70, 0), Fx.rgb(255, 255, 220),
                Material.SUNFLOWER, Material.GLOWSTONE_DUST, Acting.SUNLIGHT,
                "Bards and priests of light. Holy fire that burns the undead.");

        w.seq(9, "Bard",
                Passive.of("The sun favors you: Regeneration and 15% more damage while you stand in sunlight.").flag(Flag.SUN_POWER),
                "Song of Courage", 45, 20,
                "Sing. You and allies within 10 blocks get Strength and Resistance for 15 seconds.",
                c -> {
                    for (Player a : c.allies(c.feet(), 10, true)) {
                        c.eff(a, STRENGTH, 15, 0);
                        c.eff(a, RESISTANCE, 15, 0);
                        Fx.ring(a.getLocation().add(0, 0.1, 0), 0.9, 12, c.c1, c.c2, 1.1f);
                    }
                    Fx.repeat(10, 3, i -> {
                        Fx.p(c.eye().add(0, 0.6, 0), Particle.NOTE, 2, 0.6, 0.3, 0.6, 1);
                        Fx.ring(c.feet().add(0, 0.2 + i * 0.1, 0), 1 + i * 0.6, 16, c.c1, c.c2, 1f);
                    });
                    c.sound("block.note_block.bell:1:1, block.note_block.bell:1:1.26, block.note_block.bell:1:1.5, block.note_block.harp:1:2");
                    return true;
                });

        w.seq(8, "Light Suppliant",
                Passive.of("Warm blood: Fire Resistance.").eff(FIRE_RESISTANCE, 0),
                "Daylight", 15, 15,
                "Burst with daylight. Enemies within 6 blocks take 4 damage (8 if undead) and are blinded for 2 seconds.",
                c -> {
                    Location at = c.chest();
                    Fx.sphere(at, 2, 50, c.c3, c.c1, 1.6f);
                    Fx.p(at, Particle.END_ROD, 30, 0.2, 0.3);
                    c.nova(c.feet(), 6, 8, t -> {
                        c.hit(t, BeyonderService.isUndead(t) ? 8 : 4);
                        c.eff(t, BLINDNESS, 2, 0);
                    });
                    c.sound("block.beacon.activate:1:2, entity.blaze.shoot:0.6:1.8");
                    return true;
                });

        w.seq(7, "Solar High Priest",
                Passive.of("Bane of the dead: 30% more damage against undead and in the Nether.").flag(Flag.DEMON_SLAYER, 0.3),
                "Holy Light", 20, 25,
                "Call a pillar of holy light where you look (30 blocks). 7 damage around it and the hit catch fire.",
                c -> {
                    Location at = c.aimGround(30);
                    Fx.repeat(8, 1, i -> Fx.ring(at.clone().add(0, 0.1, 0), 3 - i * 0.3, 20, c.c3, c.c1, 1.4f));
                    Fx.later(8, () -> {
                        BlockDisplay col = Disp.block(at.clone().add(0, 8, 0), Material.GLOWSTONE, 1.4f, 16, 1.4f, 14);
                        Disp.glow(col, c.c1);
                        Fx.pillar(at, 14, 1.6, c.c3, c.c1);
                        Fx.burst(at.clone().add(0, 0.5, 0), c.c3, c.c1, 18, 2.5);
                        for (LivingEntity t : c.hitAll(at.clone().add(0, 1, 0), 3, 7)) c.fire(t, 4);
                        c.sound(at, "block.beacon.power_select:1:1.6, entity.lightning_bolt.impact:0.6:1.6");
                    });
                    return true;
                });

        w.seq(6, "Notary",
                Passive.of("Your word is binding: +2 armor.").attr(Attribute.ARMOR, 2),
                "Notarize", 40, 30,
                "Notarize yourself as pure. Remove every bad effect, then get Strength II and Resistance for 10 seconds.",
                c -> {
                    c.cleanse(c.p);
                    c.self(STRENGTH, 10, 1);
                    c.self(RESISTANCE, 10, 0);
                    c.glyph(c.eye().add(0, 0.9, 0), "✎", 1.6f, 30);
                    Fx.spiral(c.feet(), 1.2, 2.4, 40, 2, c.c3, c.c1, 1.1f);
                    c.sound("block.enchantment_table.use:1:1.4, item.book.put:1:0.8");
                    return true;
                });

        w.seq(5, "Priest of Light",
                Passive.of("Sunlight never leaves you: Regeneration I.").eff(REGENERATION, 0),
                "Purification", 45, 50,
                "Release a sphere of light 8 blocks wide. Enemies take 6 damage (12 if undead). Allies are healed for 6 and cleansed.",
                c -> {
                    Location at = c.chest();
                    Fx.repeat(8, 1, i -> Fx.sphere(at, 1 + i, 40 + i * 10, c.c3, c.c1, 1.4f));
                    for (LivingEntity t : c.enemies(at, 8)) c.hit(t, BeyonderService.isUndead(t) ? 12 : 6);
                    for (Player a : c.allies(at, 8, true)) { c.heal(a, 6); c.cleanse(a); }
                    c.sound("block.beacon.activate:1:1.4, item.totem.use:0.4:1.8");
                    return true;
                });

        w.seq(4, "Unshadowed",
                Passive.of("You cast no shadow: fire and lava cannot hurt you.").flag(Flag.FIRE_IMMUNE),
                "Unshadowed Form", 80, 60,
                "Become living sunlight for 10 seconds. Regeneration II, and enemies within 4 blocks burn for 2 damage a second.",
                c -> {
                    c.self(REGENERATION, 10, 1);
                    c.self(GLOWING, 10, 0);
                    c.sound("block.beacon.activate:1:1.8, entity.blaze.ambient:1:0.6");
                    Fx.repeat(40, 5, i -> {
                        if (!c.p.isOnline() || c.p.isDead()) throw new Fx.Stop();
                        Location h = c.eye().add(0, 0.9, 0);
                        Fx.hoop(h, new Vector(0, 1, 0), 0.6, 14, c.c3, c.c1, 1.2f);
                        Fx.ring(c.feet().add(0, 0.1, 0), 4, 30, c.c1, c.c2, 1.1f);
                        Fx.p(c.chest(), Particle.FLAME, 6, 0.4, 0.6, 0.4, 0.02);
                        if (i % 4 == 0) for (LivingEntity t : c.hitAll(c.chest(), 4, 2)) c.fire(t, 3);
                    });
                    return true;
                });

        w.seq(3, "Justice Mentor",
                Passive.of("Righteous: +3 armor.").attr(Attribute.ARMOR, 3),
                "Sword of Light", 50, 70,
                "A giant sword of light falls where you look (30 blocks). 12 damage within 4 blocks and everything is thrown back.",
                c -> {
                    Location at = c.aimGround(30);
                    Location top = at.clone().add(0, 14, 0);
                    Location blade = top.clone();
                    blade.setPitch(90);
                    BlockDisplay b1 = Disp.part(blade, Material.GOLD_BLOCK, 0.5f, 0.12f, 6f, -0.25f, -0.06f, 0, 30);
                    BlockDisplay b2 = Disp.part(blade, Material.WHITE_STAINED_GLASS, 0.8f, 0.2f, 6.2f, -0.4f, -0.1f, -0.1f, 30);
                    BlockDisplay g = Disp.part(blade, Material.GOLD_BLOCK, 2.2f, 0.3f, 0.3f, -1.1f, -0.15f, -0.4f, 30);
                    Disp.glow(b1, c.c1);
                    Vector down = new Vector(0, -8, 0);
                    for (BlockDisplay d : new BlockDisplay[]{b1, b2, g}) Disp.drift(d, down, 8);
                    Fx.repeat(8, 1, i -> Fx.ring(at.clone().add(0, 0.1, 0), 4, 30, c.c3, c.c1, 1.3f));
                    Fx.later(9, () -> {
                        c.nova(at, 4, 8, t -> { c.hit(t, 12); c.knock(t, at, 1.4, 0.6); });
                        Fx.crack(at, 4, 8, c.c1, c.c2);
                        Fx.flash(at.clone().add(0, 1, 0), c.c3, c.c1);
                        Fx.shake(at, 12, null, 3);
                        c.sound(at, "item.mace.smash_ground_heavy:1:0.8, block.beacon.deactivate:1:1.6, entity.generic.explode:0.6:1.4");
                    });
                    return true;
                });

        w.seq(2, "Lightseeker",
                Passive.of("Bright as noon: Strength I.").eff(STRENGTH, 0),
                "Solar Flare", 80, 90,
                "Flare in every direction. 16 rays of light reach 20 blocks; each enemy hit takes 8 damage and burns.",
                c -> {
                    Location o = c.chest();
                    Set<UUID> hit = new HashSet<>();
                    for (int r = 0; r < 16; r++) {
                        double a = Math.PI * 2 * r / 16;
                        Vector d = new Vector(Math.cos(a), 0, Math.sin(a)).multiply(0.5);
                        Location q = o.clone();
                        for (int s = 0; s < 40; s++) {
                            q.add(d);
                            if (q.getBlock().getType().isSolid()) break;
                            if (s % 2 == 0) Fx.dust(q, c.c3, c.c1, (float) (1.6 - s * 0.03));
                            for (LivingEntity t : c.enemies(q, 1)) {
                                if (hit.add(t.getUniqueId())) { c.hit(t, 8); c.fire(t, 4); }
                            }
                        }
                    }
                    Fx.flash(o, c.c3, c.c1);
                    c.sound("block.beacon.activate:1:2, entity.blaze.shoot:1:0.6, entity.firework_rocket.large_blast:1:0.8");
                    return true;
                });

        w.seq(1, "White Angel",
                Passive.of("Wings of light: Resistance I and no fall damage.").eff(RESISTANCE, 0).flag(Flag.NO_FALL),
                "Divine Wings", 120, 100,
                "Spread wings of light and fly for 15 seconds with Regeneration II and extra hearts. Light rains on enemies below for 3 a second.",
                c -> {
                    c.fly(15);
                    c.self(REGENERATION, 15, 1);
                    c.self(ABSORPTION, 15, 2);
                    c.sound("entity.ender_dragon.flap:1:1.4, block.beacon.activate:1:1.6");
                    Fx.repeat(60, 5, i -> {
                        if (!c.p.isOnline() || c.p.isDead()) throw new Fx.Stop();
                        Fx.wings(c.chest().add(0, 0.2, 0), c.feet().getYaw(), c.c3, c.c1, 1.1f);
                        if (i % 4 == 0) {
                            for (LivingEntity t : c.enemies(c.feet().subtract(0, 4, 0), 7)) {
                                Fx.line(c.feet(), t.getLocation().add(0, 1, 0), 0.4, c.c3, c.c1, 1f);
                                c.hit(t, 3);
                            }
                        }
                    });
                    return true;
                });

        w.seq(0, "Sun",
                Passive.of("You are the sun: survive one killing blow every 5 minutes, fire cannot hurt you, and sunlight empowers you.")
                        .flag(Flag.UNDYING).flag(Flag.FIRE_IMMUNE).flag(Flag.SUN_POWER),
                "Eternal Blazing Sun", 300, 150,
                "Raise a sun above you for 15 seconds. Every second, enemies within 25 blocks take 3 damage (9 if undead) and burn. Allies regenerate.",
                c -> {
                    Location at = c.feet();
                    Location sky = at.clone().add(0, 12, 0);
                    BlockDisplay core = Disp.block(sky, Material.SHROOMLIGHT, 3, 3, 3, 300);
                    BlockDisplay halo = Disp.block(sky, Material.YELLOW_STAINED_GLASS, 4.4f, 4.4f, 4.4f, 300);
                    Disp.glow(core, c.c1);
                    Fx.repeat(30, 10, i -> { Disp.spin(core, 45, 10); Disp.spin(halo, -45, 10); });
                    c.sound("block.beacon.activate:1:0.5, entity.blaze.ambient:1:0.5, block.respawn_anchor.charge:1:0.6");
                    c.zone(at, 25, 15,
                            i -> {
                                Fx.sphere(sky, 2.6, 40, c.c3, c.c1, 2f);
                                if (i % 2 == 0) for (int k = 0; k < 6; k++) {
                                    Location g = at.clone().add(Fx.rand(-20, 20), 0.2, Fx.rand(-20, 20));
                                    Fx.streak(sky, g, c.c1, 12);
                                }
                            },
                            e -> {
                                c.hit(e, BeyonderService.isUndead(e) ? 9 : 3);
                                c.fire(e, 3);
                                Fx.line(sky, e.getLocation().add(0, 1, 0), 0.6, c.c3, c.c1, 1.2f);
                            },
                            a -> c.eff(a, REGENERATION, 2, 0));
                    return true;
                });

        return w;
    }
}
