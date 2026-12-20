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
import org.bukkit.block.Block;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Vector;

import static org.bukkit.potion.PotionEffectType.*;

/** ⚙ Paragon: savants, craftsmen, machines and illumination. */
public final class Paragon {

    private Paragon() {}

    public static Pathway build() {
        Pathway w = new Pathway("paragon", "Paragon", "⚙",
                Fx.rgb(230, 150, 70), Fx.rgb(70, 40, 15), Fx.rgb(180, 240, 255),
                Material.CRAFTER, Material.COPPER_INGOT, Acting.CRAFT,
                "Savants and craftsmen. Machines, alchemy and pure reason.");

        w.seq(9, "Savant",
                Passive.of("Quick hands: Haste I.").eff(HASTE, 0),
                "Analysis", 20, 10,
                "Analyze a target within 25 blocks. You see its health and armor, it glows, and it takes 25% more damage from you for 8 seconds.",
                c -> {
                    LivingEntity t = c.aim(25);
                    if (t == null) return c.fail("No target.");
                    c.mark(t, 8);
                    c.eff(t, GLOWING, 8, 0);
                    var ar = t.getAttribute(Attribute.ARMOR);
                    c.bar(c.hex + "&l⚙ &f" + t.getName() + " &8· &7hp &f" + (int) t.getHealth() + " &8· &7armor &f" + (ar == null ? 0 : (int) ar.getValue()));
                    Location h = t.getLocation().add(0, t.getHeight() * 0.5, 0);
                    Fx.hoop(h, new Vector(0, 1, 0), 1, 20, c.c3, c.c1, 0.9f);
                    Fx.line(c.eye(), h, 0.4, c.c3, c.c1, 0.6f);
                    c.sound("block.note_block.bit:1:1.6, ui.loom.take_result:1:1.4");
                    return true;
                });

        w.seq(8, "Archaeologist",
                Passive.of("A digger's arms: Haste II.").eff(HASTE, 1),
                "Excavate", 15, 15,
                "Blast out a 3×3 tunnel 5 blocks deep where you look. Bedrock and containers are left alone.",
                c -> {
                    Vector d = c.dir();
                    Location base = c.eye();
                    Vector side = c.right();
                    Vector up = side.clone().crossProduct(d).normalize();
                    int broken = 0;
                    for (int dep = 1; dep <= 5; dep++) {
                        for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) {
                            Location q = base.clone().add(d.clone().multiply(dep)).add(side.clone().multiply(a)).add(up.clone().multiply(b));
                            Block bl = q.getBlock();
                            Material m = bl.getType();
                            if (m.isAir() || m == Material.BEDROCK || m.getHardness() < 0 || bl.getState() instanceof org.bukkit.block.Container) continue;
                            if (m.getHardness() > 50) continue;
                            Fx.blockBits(q, m, 4, 0.2);
                            bl.breakNaturally(new ItemStack(Material.DIAMOND_PICKAXE));
                            broken++;
                        }
                    }
                    if (broken == 0) return c.fail("Nothing to dig.");
                    c.sound("entity.generic.explode:0.4:1.6, block.stone.break:1:0.8");
                    return true;
                });

        w.seq(7, "Appraiser",
                Passive.of("You see the flaw in all things: +1 attack damage.").attr(Attribute.ATTACK_DAMAGE, 1),
                "Weak Point", 20, 20,
                "Find the weak points in your enemies. Your next 4 hits deal bonus damage.",
                c -> {
                    c.counter("weakpoint", 4);
                    for (LivingEntity t : c.enemies(c.feet(), 15)) c.marker(t, "⌖");
                    c.glyph(c.eye().add(0, 0.8, 0), "⌖", 1.4f, 30);
                    c.sound("ui.cartography_table.take_result:1:1.2, block.anvil.use:0.4:1.8");
                    return true;
                });

        w.seq(6, "Craftsman",
                Passive.of("A master's touch: +2 armor.").attr(Attribute.ARMOR, 2),
                "Clockwork Turret", 40, 35,
                "Build a turret where you look. For 15 seconds it shoots the nearest enemy within 16 blocks for 3 damage every second.",
                c -> {
                    c.turret(c.aimGround(8), Material.DISPENSER, 15, 16, 3, 20);
                    return true;
                });

        w.seq(5, "Astronomer",
                Passive.of("You read the sky: Night Vision and +2 Luck.").eff(NIGHT_VISION, 0).attr(Attribute.LUCK, 2),
                "Telescope Strike", 20, 40,
                "Lock on through your lens and fire. A beam 50 blocks long that deals 10 damage to the first target hit.",
                c -> {
                    Location s = c.eye().subtract(0, 0.2, 0);
                    ItemDisplay scope = Disp.item(s.clone().add(c.dir().multiply(0.6)), Material.SPYGLASS, 0.6f, 16);
                    Location face = s.clone();
                    face.setDirection(c.dir());
                    scope.setRotation(face.getYaw(), face.getPitch());
                    Location e = c.beam(50, 0.5, false, l -> {}, t -> { c.hit(t, 10); c.marker(t, "⌖"); });
                    Fx.line(s, e, 0.2, c.c3, c.c1, 1f);
                    Fx.burst(e, c.c3, c.c1, 12, 1.4);
                    c.sound("item.spyglass.use:1:1, entity.firework_rocket.blast:1:1.6, entity.warden.sonic_boom:0.2:2");
                    return true;
                });

        w.seq(4, "Alchemist",
                Passive.of("Chemically tempered: Regeneration I and Fire Resistance.").eff(REGENERATION, 0).eff(FIRE_RESISTANCE, 0),
                "Alchemic Flask", 25, 45,
                "Throw a flask where you look. It shatters into a cloud 5 blocks wide for 6 seconds: enemies take 2.5 damage a second and are weakened, allies heal.",
                c -> {
                    Location at = c.aimGround(25).add(0, 0.5, 0);
                    ItemDisplay f = Disp.item(c.chest(), Material.SPLASH_POTION, 0.6f, 20);
                    Disp.moveTo(f, at, 10);
                    Disp.spin(f, 540, 10);
                    Fx.later(10, () -> {
                        Fx.blockBits(at, Material.GLASS, 10, 0.3);
                        c.sound(at, "entity.splash_potion.break:1:0.8");
                        c.zone(at, 5, 6,
                                i -> { Fx.p(at, Particle.WITCH, 20, 3, 0.6, 3, 0.1); for (int k = 0; k < 8; k++) Fx.dust(at.clone().add(Fx.rand(-5, 5), Fx.rand(0, 1.5), Fx.rand(-5, 5)), c.c1, c.c3, 1.6f); },
                                e -> { c.hit(e, 2.5); c.eff(e, WEAKNESS, 2, 0); c.eff(e, POISON, 2, 0); },
                                a -> c.heal(a, 2));
                    });
                    c.sound("entity.splash_potion.throw:1:0.8");
                    return true;
                });

        w.seq(3, "Arcane Engineer",
                Passive.of("An engineer's frame: +2 armor toughness and Resistance I.").attr(Attribute.ARMOR_TOUGHNESS, 2).eff(RESISTANCE, 0),
                "Arcane Engine", 90, 60,
                "Assemble 2 arcane golems that fight for you for 30 seconds.",
                c -> {
                    c.summon(EntityType.IRON_GOLEM, 2, 30, c.front(2), m -> {
                        m.setCustomName(c.hex + "Arcane Engine");
                        m.addPotionEffect(new org.bukkit.potion.PotionEffect(SPEED, 600, 1, false, false));
                    });
                    Disp.circle(c.feet(), Material.COPPER_BLOCK, 8, 2.5, 0.4f, 40);
                    c.sound("block.anvil.use:1:0.8, block.copper_bulb.turn_on:1:0.8, block.piston.extend:1:0.6");
                    return true;
                });

        w.seq(2, "Knowledge Magister",
                Passive.of("Your mind computes: Strength I.").eff(STRENGTH, 0),
                "Formula Cannon", 60, 85,
                "Build a cannon at your side and fire 3 heavy shells. 9 damage each in a 3 block blast.",
                c -> {
                    Location base = c.feet().add(c.right().multiply(1.2));
                    base.setYaw(c.feet().getYaw());
                    BlockDisplay barrel = Disp.beam(base.clone().add(0, 1.2, 0), c.dir(), Material.CUT_COPPER, 0.6f, 2.4f, 60);
                    Disp.glow(barrel, c.c1);
                    for (int i = 0; i < 3; i++) {
                        Fx.later(10 + i * 12, () -> {
                            Location muzzle = base.clone().add(0, 1.2, 0).add(c.dir().multiply(2.4));
                            Fx.p(muzzle, Particle.EXPLOSION, 1, 0, 0);
                            Fx.p(muzzle, Particle.LARGE_SMOKE, 10, 0.2, 0.05);
                            c.sound(muzzle, "entity.generic.explode:0.8:1.2");
                            c.projectile(muzzle, c.dir(), 2, 45, 0.8, false,
                                    l -> { Fx.dust(l, c.c1, c.c2, 1.6f); Fx.p(l, Particle.SMOKE, 1, 0.05, 0); },
                                    (l, t) -> {
                                        Fx.p(l, Particle.EXPLOSION_EMITTER, 1, 0, 0);
                                        Fx.burst(l, c.c1, c.c3, 16, 3);
                                        c.hitAll(l, 3, 9);
                                        c.sound(l, "entity.generic.explode:1:0.8");
                                    });
                        });
                    }
                    c.sound("block.anvil.place:1:0.6, block.piston.extend:1:0.6");
                    return true;
                });

        w.seq(1, "Illuminator",
                Passive.of("Lit by reason: Night Vision and +25% experience.").eff(NIGHT_VISION, 0).flag(Flag.XP_BOOST, 0.25),
                "Illumination", 90, 100,
                "Illuminate everything within 25 blocks. Enemies are blinded, lose invisibility, glow and take 10 damage; allies are cleansed and healed.",
                c -> {
                    Location at = c.feet();
                    for (LivingEntity t : c.enemies(at, 25)) {
                        t.removePotionEffect(INVISIBILITY);
                        if (t instanceof Player tp) c.svc().forceUnhide(tp);
                        c.eff(t, GLOWING, 10, 0);
                        c.eff(t, BLINDNESS, 3, 0);
                        c.hit(t, 10);
                    }
                    for (Player a : c.allies(at, 25, true)) { c.cleanse(a); c.heal(a, 8); }
                    Fx.flash(c.chest(), c.c3, c.c1);
                    Fx.repeat(10, 2, i -> Fx.sphere(c.chest(), 2 + i * 2.3, 60, c.c3, c.c1, 1.4f));
                    c.sound("block.beacon.activate:1:2, block.copper_bulb.turn_on:1:1.2");
                    return true;
                });

        w.seq(0, "Paragon",
                Passive.of("Perfection of craft: survive one killing blow every 5 minutes, Haste II and +4 armor.")
                        .flag(Flag.UNDYING).eff(HASTE, 1).attr(Attribute.ARMOR, 4),
                "Paragon's Machine", 300, 150,
                "Build four turrets around you that shoot enemies within 24 blocks for 6 damage every half second for 20 seconds.",
                c -> {
                    for (int i = 0; i < 4; i++) {
                        double a = Math.PI / 2 * i + Math.PI / 4;
                        c.turret(c.feet().add(Math.cos(a) * 3, 0, Math.sin(a) * 3), Material.OBSERVER, 20, 24, 6, 10);
                    }
                    c.glyph(c.eye().add(0, 1.2, 0), "⚙", 3f, 60);
                    c.sound("block.beacon.activate:1:0.8, block.anvil.use:1:0.6");
                    return true;
                });

        return w;
    }
}
