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
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

import static org.bukkit.potion.PotionEffectType.*;

/** ⚔ Twilight Giant: warriors, guardians, silver and dawn. */
public final class TwilightGiant {

    private TwilightGiant() {}

    /** Ground slam: crack, debris, shake. */
    static void slam(CastCtx c, Location at, double r) {
        Fx.crack(at, r, (int) (r * 2), c.c1, c.c2);
        Fx.blockBits(at.clone().add(0, 0.2, 0), at.clone().subtract(0, 0.5, 0).getBlock().getType(), (int) (r * 6), 0.5);
        Fx.shake(at, r * 2, c.p, 2);
        Disp.spikes(at, Material.COBBLED_DEEPSLATE, (int) (r * 2), r * 0.6, 1.2f, 0.35f, 14);
    }

    public static Pathway build() {
        Pathway w = new Pathway("twilightgiant", "Twilight Giant", "⚔",
                Fx.rgb(255, 150, 70), Fx.rgb(60, 30, 20), Fx.rgb(230, 230, 240),
                Material.NETHERITE_SWORD, Material.IRON_INGOT, Acting.MELEE_HITS,
                "Warriors and guardians. Steel, silver, and the last light of dawn.");

        w.seq(9, "Warrior",
                Passive.of("Trained body: +2 hearts and +1 attack damage.").hearts(2).attr(Attribute.ATTACK_DAMAGE, 1),
                "Charge", 10, 10,
                "Charge forward. The first enemy you hit takes 4 damage and is knocked back.",
                c -> {
                    c.dash(c.flat().multiply(1.5).setY(0.15), 8, 1.3,
                            l -> { Fx.p(l.clone().subtract(0, 0.9, 0), Particle.CLOUD, 2, 0.2, 0.01); Fx.dust(l, c.c1, c.c2, 1f); },
                            t -> { c.hit(t, 4); c.knock(t, c.feet(), 1.2, 0.4); c.sound(t.getLocation(), "entity.player.attack.knockback:1:0.8"); });
                    c.sound("entity.horse.gallop:1:0.8, entity.player.attack.sweep:0.6:0.6");
                    return true;
                });

        w.seq(8, "Pugilist",
                Passive.of("Fists like iron: 20% more melee damage.").flag(Flag.MELEE_BONUS, 0.2),
                "Crushing Fist", 12, 15,
                "Punch the ground. 5 damage within 4 blocks and everything is thrown into the air.",
                c -> {
                    Location at = c.front(1.2);
                    slam(c, at, 2);
                    c.nova(at, 4, 6, t -> { c.hit(t, 5); c.launch(t, 0.8); });
                    c.sound(at, "item.mace.smash_ground:1:0.8, entity.iron_golem.attack:1:0.8");
                    return true;
                });

        w.seq(7, "Weapon Master",
                Passive.of("Every weapon fits your hand: Haste I and +1 attack damage.").eff(HASTE, 0).attr(Attribute.ATTACK_DAMAGE, 1),
                "Blade Storm", 18, 25,
                "Spin with your weapon for 2 seconds. Every enemy within 4 blocks takes 2 damage each spin.",
                c -> {
                    c.sound("entity.player.attack.sweep:1:0.8");
                    ItemDisplay blade = Disp.item(c.chest(), c.p.getInventory().getItemInMainHand().getType().isAir() ? Material.IRON_SWORD : c.p.getInventory().getItemInMainHand().getType(), 1.2f, 40);
                    Fx.repeat(8, 5, i -> {
                        if (!c.p.isOnline()) throw new Fx.Stop();
                        float yaw = c.feet().getYaw() + i * 90;
                        Fx.arc(c.chest(), yaw, 3, 300, 0, c.c3, c.c1);
                        Disp.moveTo(blade, c.chest(), 5);
                        Disp.spin(blade, 360, 5);
                        c.hitAll(c.chest(), 4, 2);
                        c.sound("entity.player.attack.sweep:1:" + (0.8 + i * 0.08));
                    });
                    return true;
                });

        w.seq(6, "Dawn Paladin",
                Passive.of("Dawn armor: +4 armor.").attr(Attribute.ARMOR, 4),
                "Dawn Armor", 50, 35,
                "Cover yourself in armor of dawn light for 12 seconds. Resistance II, Absorption II and immune to knockback.",
                c -> {
                    c.self(RESISTANCE, 12, 1);
                    c.self(ABSORPTION, 12, 1);
                    c.temp(c.p, Attribute.KNOCKBACK_RESISTANCE, 1, 12);
                    Fx.spiral(c.feet(), 1, 2.2, 40, 3, c.c3, c.c1, 1.2f);
                    Disp.orbit(c.p, Material.GOLD_BLOCK, 4, 0.9, 1.1, 0.25f, 240, 6);
                    c.sound("item.armor.equip_gold:1:0.8, block.beacon.activate:0.6:1.6");
                    return true;
                });

        w.seq(5, "Guardian",
                Passive.of("You hold the line: Resistance I and +1 armor toughness.").eff(RESISTANCE, 0).attr(Attribute.ARMOR_TOUGHNESS, 1),
                "Guardian's Stand", 50, 45,
                "Plant yourself. For 8 seconds you can't be moved, take 30% of damage meant for nearby allies, and all within 6 blocks get Resistance II.",
                c -> {
                    Location at = c.feet();
                    c.self(SLOWNESS, 8, 1);
                    c.temp(c.p, Attribute.KNOCKBACK_RESISTANCE, 1, 8);
                    Disp.circle(at, Material.IRON_BARS, 10, 3, 1f, 160);
                    c.zone(at, 6, 8,
                            i -> Fx.dome(at, 6, 60, c.c3, c.c1, 1.2f),
                            null,
                            a -> c.eff(a, RESISTANCE, 2, 1));
                    c.sound("block.anvil.land:1:0.6, item.shield.block:1:0.6");
                    return true;
                });

        w.seq(4, "Demon Hunter",
                Passive.of("Bane of the unnatural: 30% more damage against undead and in the Nether.").flag(Flag.DEMON_SLAYER, 0.3),
                "Hunter's Leap", 25, 50,
                "Leap to where you look (up to 25 blocks) and crash down. 9 damage within 4 blocks.",
                c -> {
                    Location to = c.aimGround(25);
                    Vector v = to.toVector().subtract(c.feet().toVector());
                    double dist = v.length();
                    v.setY(0).normalize().multiply(Math.min(2.2, dist / 10)).setY(1.1);
                    c.p.setVelocity(v);
                    c.state("nofall", 4);
                    c.sound("entity.player.attack.strong:1:0.6, entity.breeze.jump:1:0.6");
                    Fx.repeat(60, 1, i -> {
                        if (!c.p.isOnline()) throw new Fx.Stop();
                        Fx.dust(c.feet().add(0, 0.5, 0), c.c1, c.c2, 1.2f);
                        if (i > 4 && c.p.isOnGround()) {
                            Location at = c.feet();
                            slam(c, at, 3);
                            c.nova(at, 4, 6, t -> { c.hit(t, 9); c.launch(t, 0.6); });
                            c.sound(at, "item.mace.smash_ground_heavy:1:0.8, entity.generic.explode:0.6:0.8");
                            throw new Fx.Stop();
                        }
                    });
                    return true;
                });

        w.seq(3, "Silver Knight",
                Passive.of("Silver blood: +4 hearts.").hearts(4),
                "Silver Rain", 50, 60,
                "Rain silver spears down where you look. 12 spears, 4 damage each.",
                c -> {
                    c.rain(c.aimGround(35), 5, 12, 30, Material.IRON_BLOCK, 4, 2);
                    c.sound("block.anvil.use:1:1.4, entity.arrow.shoot:1:0.6");
                    return true;
                });

        w.seq(2, "Glory",
                Passive.of("Glory in battle: Strength I.").eff(STRENGTH, 0),
                "Glory Strike", 40, 80,
                "Gather glory for 8 seconds. Your hits deal 20 extra damage. Speed and Strength II.",
                c -> {
                    c.state("glory", 8);
                    c.self(STRENGTH, 8, 1);
                    c.self(SPEED, 8, 0);
                    c.sound("block.beacon.activate:1:1.4, item.trident.thunder:0.4:1.6");
                    Fx.repeat(16, 10, i -> {
                        if (!c.p.isOnline()) throw new Fx.Stop();
                        Fx.wings(c.chest(), c.feet().getYaw(), c.c3, c.c1, 0.9f);
                        Fx.p(c.chest(), Particle.END_ROD, 3, 0.4, 0.6, 0.4, 0.01);
                    });
                    return true;
                });

        w.seq(1, "Hand of God",
                Passive.of("A god's strength: Strength I and +4 armor toughness.").eff(STRENGTH, 0).attr(Attribute.ARMOR_TOUGHNESS, 4),
                "Twilight Fist", 60, 100,
                "Bring down a fist of twilight where you look (30 blocks). 18 damage within 5 blocks.",
                c -> {
                    Location at = c.aimGround(30);
                    Location sky = at.clone().add(0, 16, 0);
                    BlockDisplay fist = Disp.block(sky, Material.RAW_GOLD_BLOCK, 4, 4, 4, 30);
                    Disp.glow(fist, c.c1);
                    Disp.drift(fist, new Vector(0, -15, 0), 10);
                    Fx.repeat(10, 1, i -> Fx.ring(at.clone().add(0, 0.1, 0), 5, 30, c.c3, c.c1, 1.4f));
                    Fx.later(11, () -> {
                        slam(c, at, 5);
                        c.nova(at, 5, 8, t -> { c.hit(t, 18); c.launch(t, 1); });
                        Fx.flash(at.clone().add(0, 1, 0), c.c3, c.c1);
                        c.sound(at, "item.mace.smash_ground_heavy:1:0.5, entity.generic.explode:1:0.6, entity.lightning_bolt.thunder:0.4:1.2");
                    });
                    return true;
                });

        w.seq(0, "Twilight Giant",
                Passive.of("Last light of the gods: survive one killing blow every 5 minutes, +6 hearts and 30% more melee damage.")
                        .flag(Flag.UNDYING).hearts(6).flag(Flag.MELEE_BONUS, 0.3),
                "Giant's Twilight", 300, 150,
                "Become a giant for 20 seconds: 2.5× size, +20 hearts, Strength III and longer reach. Every step shakes the ground.",
                c -> {
                    c.grow(1.5, 20);
                    c.temp(c.p, Attribute.MAX_HEALTH, 40, 20);
                    c.temp(c.p, Attribute.ENTITY_INTERACTION_RANGE, 3, 20);
                    c.temp(c.p, Attribute.KNOCKBACK_RESISTANCE, 1, 20);
                    c.self(STRENGTH, 20, 2);
                    c.self(RESISTANCE, 20, 1);
                    Fx.later(2, () -> c.heal(c.p, 40));
                    c.glyph(c.eye().add(0, 2, 0), "⚔", 3f, 40);
                    c.sound("entity.ravager.roar:1:0.5, entity.iron_golem.repair:1:0.5, block.beacon.activate:1:0.5");
                    Fx.repeat(40, 10, i -> {
                        if (!c.p.isOnline() || c.p.isDead()) throw new Fx.Stop();
                        Location at = c.feet();
                        Fx.ring(at.clone().add(0, 0.1, 0), 3, 30, c.c1, c.c2, 1.6f);
                        if (i % 2 == 0) {
                            Fx.crack(at, 2.5, 5, c.c1, c.c2);
                            for (LivingEntity t : c.enemies(at, 5)) c.hit(t, 3);
                            c.sound(at, "entity.warden.step:1:0.5");
                        }
                    });
                    return true;
                });

        return w;
    }
}
