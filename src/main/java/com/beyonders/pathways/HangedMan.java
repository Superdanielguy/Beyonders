package com.beyonders.pathways;

import com.beyonders.ability.CastCtx;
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
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Vex;
import org.bukkit.util.Vector;

import static org.bukkit.potion.PotionEffectType.*;

/** ☩ Hanged Man: secret prayers, flesh and shadow, profane corruption. */
public final class HangedMan {

    private HangedMan() {}

    static void blood(CastCtx c, Location l, int n) {
        for (int i = 0; i < n; i++) Fx.dust(l.clone().add(Fx.rand(-0.4, 0.4), Fx.rand(-0.4, 0.4), Fx.rand(-0.4, 0.4)), c.c1, c.c2, 1.3f);
        Fx.blockBits(l, Material.REDSTONE_BLOCK, n / 2, 0.3);
    }

    public static Pathway build() {
        Color shadow = Fx.rgb(20, 10, 20);
        Pathway w = new Pathway("hangedman", "Hanged Man", "☩",
                Fx.rgb(140, 20, 40), Fx.rgb(20, 5, 10), Fx.rgb(90, 60, 70),
                Material.CRYING_OBSIDIAN, Material.INK_SAC, Acting.DARK,
                "Secret suppliants and shepherds of flesh. Shadow, prayer and corruption.");

        w.seq(9, "Secrets Suppliant",
                Passive.of("Shadows know you: Night Vision.").eff(NIGHT_VISION, 0),
                "Secret Prayer", 30, 15,
                "Pray to something hidden. Absorption II and Resistance for 10 seconds, at the cost of 2 sanity.",
                c -> {
                    c.self(ABSORPTION, 10, 1);
                    c.self(RESISTANCE, 10, 0);
                    c.svc().sanity(c.p, -2);
                    Fx.repeat(10, 2, i -> Fx.ring(c.feet().add(0, 0.1 + i * 0.2, 0), 1.2 - i * 0.08, 14, c.c1, shadow, 1.2f));
                    c.glyph(c.eye().add(0, 0.8, 0), "☩", 1.4f, 30);
                    c.sound("ambient.cave:0.8:1.4, entity.warden.heartbeat:1:1.2");
                    return true;
                });

        w.seq(8, "Listener",
                Passive.of("You hear the whispers: Danger Sense.").flag(Flag.DANGER_SENSE),
                "Whispers", 25, 20,
                "Let the whispers out at a target within 15 blocks. 4 damage, Darkness and Nausea.",
                c -> {
                    LivingEntity t = c.aim(15);
                    if (t == null) return c.fail("No target.");
                    Location h = t.getLocation().add(0, t.getHeight(), 0);
                    for (int i = 0; i < 5; i++) {
                        var d = Disp.text(h.clone().add(Fx.rand(-1.5, 1.5), Fx.rand(0, 1), Fx.rand(-1.5, 1.5)), "&4&o" + "...", 0.8f, 30);
                        Disp.moveTo(d, h, 20);
                    }
                    c.hit(t, 4);
                    c.eff(t, DARKNESS, 5, 0);
                    c.eff(t, NAUSEA, 5, 0);
                    c.sound(h, "ambient.cave:1:0.6, entity.warden.ambient:0.4:1.6");
                    return true;
                });

        w.seq(7, "Shadow Ascetic",
                Passive.of("Shadow-light: 5% faster and a 5% chance to dodge.").speed(0.05).flag(Flag.DODGE, 0.05),
                "Shadow Step", 12, 15,
                "Slip into your shadow and come out 12 blocks forward, unseen for 3 seconds.",
                c -> {
                    Location from = c.feet();
                    Fx.p(from.clone().add(0, 1, 0), Particle.LARGE_SMOKE, 20, 0.3, 0.6, 0.3, 0.02);
                    Fx.ring(from.clone().add(0, 0.05, 0), 1, 14, shadow, c.c1, 1.4f);
                    Location to = c.blink(12);
                    c.hide(3);
                    c.self(INVISIBILITY, 3, 0);
                    Fx.p(to.clone().add(0, 1, 0), Particle.SQUID_INK, 14, 0.3, 0.5, 0.3, 0.02);
                    c.sound("entity.enderman.teleport:0.8:0.5, block.sculk.spread:1:0.6");
                    return true;
                });

        w.seq(6, "Rose Bishop",
                Passive.of("Grafted flesh: +2 hearts.").hearts(2),
                "Flesh Grafting", 30, 35,
                "Rip life from a target within 12 blocks. 6 damage and you heal for 6. They bleed for 3 seconds.",
                c -> {
                    LivingEntity t = c.aim(12);
                    if (t == null) return c.fail("No target.");
                    Location from = t.getLocation().add(0, 1, 0);
                    c.hit(t, 6);
                    c.heal(c.p, 6);
                    c.eff(t, WITHER, 3, 0);
                    blood(c, from, 12);
                    Fx.helix(from, c.chest(), 0.3, 3, c.c1, c.c2, 1.1f);
                    c.sound("entity.player.hurt_sweet_berry_bush:1:0.6, block.honey_block.break:1:0.5");
                    return true;
                });

        w.seq(5, "Shepherd",
                Passive.of("Your flock of souls: +2 armor.").attr(Attribute.ARMOR, 2),
                "Graze Souls", 60, 45,
                "Release 3 grazed souls that fight for you for 20 seconds.",
                c -> {
                    c.summon(EntityType.VEX, 3, 20, c.chest().add(0, 0.5, 0), m -> {
                        if (m instanceof Vex v) v.setLimitedLifetimeTicks(400);
                        m.setCustomName(c.hex + "Grazed Soul");
                    });
                    c.sound("entity.vex.charge:1:0.6, particle.soul_escape:1:0.6, entity.allay.death:0.5:0.6");
                    return true;
                });

        w.seq(4, "Black Knight",
                Passive.of("Shadow-forged armor: +4 armor and 15% of melee damage reflected.").attr(Attribute.ARMOR, 4).flag(Flag.THORNS, 0.15),
                "Shadow Armor", 60, 50,
                "Wrap yourself in shadow armor for 12 seconds. Resistance II and a further half of melee damage reflected.",
                c -> {
                    c.self(RESISTANCE, 12, 1);
                    c.state("thorns", 12);
                    Disp.orbit(c.p, Material.BLACKSTONE, 6, 0.9, 1, 0.3f, 240, 6);
                    Fx.repeat(24, 10, i -> {
                        if (!c.p.isOnline()) throw new Fx.Stop();
                        Fx.p(c.chest(), Particle.SQUID_INK, 4, 0.4, 0.6, 0.4, 0.01);
                    });
                    c.sound("item.armor.equip_netherite:1:0.6, block.sculk_shrieker.shriek:0.3:1.4");
                    return true;
                });

        w.seq(3, "Trinity Templar",
                Passive.of("Three in one: Strength I.").eff(STRENGTH, 0),
                "Trinity", 70, 60,
                "Split into three. Two shadow copies of you appear and draw attention while you turn invisible for 6 seconds.",
                c -> {
                    for (int i = -1; i <= 1; i += 2) {
                        Location l = c.feet().add(c.right().multiply(i * 2));
                        ArmorStand a = c.decoy(l, 8);
                        Fx.p(l.clone().add(0, 1, 0), Particle.LARGE_SMOKE, 15, 0.3, 0.6, 0.3, 0.02);
                        for (LivingEntity t : c.enemies(l, 12)) if (t instanceof org.bukkit.entity.Mob m) m.setTarget(null);
                        Disp.orbit(a, Material.BLACK_CONCRETE, 3, 0.6, 1, 0.2f, 160, 8);
                    }
                    c.hide(6);
                    c.self(INVISIBILITY, 6, 0);
                    c.self(SPEED, 6, 1);
                    c.sound("entity.illusioner.mirror_move:1:0.6, entity.illusioner.cast_spell:1:0.6");
                    return true;
                });

        w.seq(2, "Profane Presbyter",
                Passive.of("Profane: Regeneration I.").eff(REGENERATION, 0),
                "Profane Corruption", 90, 90,
                "Corrupt the ground 10 blocks around you for 10 seconds. Enemies wither, weaken and take 2.5 damage a second while you heal from it.",
                c -> {
                    Location at = c.feet();
                    c.sigil(at, 10);
                    c.sound("block.sculk_catalyst.bloom:1:0.6, entity.wither.ambient:0.5:0.6");
                    c.zone(at, 10, 10,
                            i -> {
                                Fx.p(at.clone().add(0, 0.3, 0), Particle.SCULK_SOUL, 6, 8, 0.2, 8, 0.01);
                                for (int k = 0; k < 10; k++) Fx.dust(at.clone().add(Fx.rand(-10, 10), 0.2, Fx.rand(-10, 10)), c.c1, shadow, 1.8f);
                            },
                            e -> { c.eff(e, WITHER, 2, 0); c.eff(e, WEAKNESS, 2, 0); c.hit(e, 2.5); c.heal(c.p, 1); },
                            null);
                    return true;
                });

        w.seq(1, "Dark Angel",
                Passive.of("Wings of shadow: Resistance I and no fall damage.").eff(RESISTANCE, 0).flag(Flag.NO_FALL),
                "Fall of Darkness", 100, 100,
                "Bring down darkness. Everyone within 15 blocks is blinded for 6 seconds, and enemies take 10 damage and are slowed.",
                c -> {
                    Location at = c.feet();
                    Fx.wings(c.chest(), at.getYaw(), shadow, c.c1, 1.4f);
                    Fx.repeat(12, 1, i -> Fx.dome(at, 15 - i, 80, shadow, c.c1, 2f));
                    for (LivingEntity t : c.enemies(at, 15)) {
                        c.hit(t, 10);
                        c.eff(t, BLINDNESS, 6, 0);
                        c.eff(t, DARKNESS, 8, 0);
                        c.eff(t, SLOWNESS, 6, 1);
                    }
                    c.sound("entity.warden.emerge:0.6:1.2, entity.wither.spawn:0.4:0.6");
                    return true;
                });

        w.seq(0, "Hanged Man",
                Passive.of("Sacrifice is strength: survive one killing blow every 5 minutes and heal from 15% of melee damage.")
                        .flag(Flag.UNDYING).flag(Flag.LIFESTEAL, 0.15),
                "Embrace of the Hanged", 300, 150,
                "Hang every enemy within 20 blocks from the sky for 5 seconds. They take 3 damage a second and you heal for all of it.",
                c -> {
                    Location at = c.feet();
                    c.sound("entity.warden.sonic_charge:1:0.6, block.chain.place:1:0.5, entity.wither.spawn:0.5:0.5");
                    c.glyph(c.eye().add(0, 1.2, 0), "☩", 3f, 100);
                    for (LivingEntity t : c.enemies(at, 20)) {
                        Location top = t.getLocation().add(0, 5, 0);
                        c.eff(t, LEVITATION, 1.5, 1);
                        Fx.repeat(25, 4, i -> {
                            if (!t.isValid() || t.isDead()) throw new Fx.Stop();
                            Location h = t.getLocation().add(0, t.getHeight(), 0);
                            Fx.line(top, h, 0.3, c.c3, c.c1, 0.9f);
                            if (i > 6) t.setVelocity(new Vector(0, 0.04, 0));
                            if (i % 5 == 0) {
                                c.hit(t, 3);
                                c.heal(c.p, 3);
                                blood(c, t.getLocation().add(0, 1, 0), 6);
                            }
                        });
                    }
                    for (Player a : c.allies(at, 20, false)) c.heal(a, 6);
                    return true;
                });

        return w;
    }
}
