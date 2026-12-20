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
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

import static org.bukkit.potion.PotionEffectType.*;

/** ⛓ Chained: prisoners, werewolves, zombies, wraiths and abominations. */
public final class Chained {

    private Chained() {}

    static void chain(com.beyonders.ability.CastCtx c, Location a, Location b, int life) {
        Vector d = b.toVector().subtract(a.toVector());
        Disp.glow(Disp.beam(a, d, Material.IRON_CHAIN, 0.25f, (float) d.length(), life), c.c3);
        Fx.line(a, b, 0.4, c.c1, c.c2, 0.8f);
    }

    public static Pathway build() {
        Pathway w = new Pathway("chained", "Chained", "⛓",
                Fx.rgb(170, 170, 180), Fx.rgb(40, 40, 45), Fx.rgb(200, 80, 60),
                Material.IRON_CHAIN, Material.IRON_CHAIN, Acting.TAKE_DAMAGE,
                "Prisoners of their own curse. Beasts, undeath and chains.");

        w.seq(9, "Prisoner",
                Passive.of("Unbreakable spirit: Strength and Resistance when you are close to death.").flag(Flag.LAST_STAND),
                "Break Chains", 30, 10,
                "Break free. Remove slowness, roots and other bad effects, and get Speed II for 5 seconds.",
                c -> {
                    c.cleanse(c.p);
                    c.svc().unstun(c.p);
                    c.self(SPEED, 5, 1);
                    Fx.blockBits(c.chest(), Material.IRON_CHAIN, 14, 0.4);
                    Fx.burst(c.chest(), c.c1, c.c3, 10, 1.2);
                    c.sound("block.chain.break:1:0.6, block.chain.break:1:0.9, entity.item.break:1:0.6");
                    return true;
                });

        w.seq(8, "Lunatic",
                Passive.of("Madness makes you strong: 10% more melee damage.").flag(Flag.MELEE_BONUS, 0.1),
                "Lunacy", 40, 15,
                "Give in to madness for 10 seconds. Strength II and Speed I, but you take 20% more damage.",
                c -> {
                    c.state("lunacy", 10);
                    c.self(STRENGTH, 10, 1);
                    c.self(SPEED, 10, 0);
                    c.glyph(c.eye().add(0, 0.8, 0), "&c&l!?", 1.2f, 24);
                    Fx.p(c.chest(), Particle.ANGRY_VILLAGER, 4, 0.4, 0);
                    c.sound("entity.ravager.roar:0.6:1.6, entity.player.breath:1:0.6");
                    return true;
                });

        w.seq(7, "Werewolf",
                Passive.of("Beast blood: +2 hearts and Night Vision.").hearts(2).eff(NIGHT_VISION, 0),
                "Wolf Form", 60, 30,
                "Turn into a wolf for 15 seconds. Speed II, Jump Boost II, Strength I and 15% lifesteal.",
                c -> {
                    c.self(SPEED, 15, 1);
                    c.self(JUMP_BOOST, 15, 1);
                    c.self(STRENGTH, 15, 0);
                    c.state("lifesteal", 15);
                    Fx.p(c.chest(), Particle.CLOUD, 20, 0.4, 0.6, 0.4, 0.03);
                    c.sound("entity.wolf.howl:1:0.6, entity.wolf.growl:1:0.6");
                    return true;
                });

        w.seq(6, "Zombie",
                Passive.of("Dead flesh: undead leave you alone and you never go hungry.").flag(Flag.UNDEAD_FRIEND).flag(Flag.HUNGER_IMMUNE),
                "Undead Body", 60, 35,
                "Your body forgets pain for 10 seconds. Resistance II, Regeneration II and immunity to knockback.",
                c -> {
                    c.self(RESISTANCE, 10, 1);
                    c.self(REGENERATION, 10, 1);
                    c.temp(c.p, Attribute.KNOCKBACK_RESISTANCE, 1, 10);
                    Fx.p(c.chest(), Particle.SCULK_SOUL, 14, 0.4, 0.04);
                    c.sound("entity.zombie.ambient:1:0.6, entity.zombie_villager.cure:0.4:0.6");
                    return true;
                });

        w.seq(5, "Wraith",
                Passive.of("Half spirit: 10% chance to dodge and no fall damage.").flag(Flag.DODGE, 0.1).flag(Flag.NO_FALL),
                "Wraith Walk", 30, 40,
                "Become a wraith for 5 seconds. You pass through everything, nothing can hurt you, and enemies you pass take 4 damage.",
                c -> {
                    c.immune(5);
                    c.hide(5);
                    c.self(INVISIBILITY, 5, 0);
                    c.self(SPEED, 5, 2);
                    java.util.Set<java.util.UUID> hit = new java.util.HashSet<>();
                    Fx.repeat(25, 4, i -> {
                        if (!c.p.isOnline()) throw new Fx.Stop();
                        Fx.p(c.chest(), Particle.SOUL, 2, 0.3, 0.4, 0.3, 0.01);
                        for (LivingEntity t : c.enemies(c.chest(), 2)) if (hit.add(t.getUniqueId())) { c.hit(t, 4); c.eff(t, SLOWNESS, 2, 1); }
                    });
                    c.sound("particle.soul_escape:1:0.6, entity.vex.ambient:1:0.5");
                    return true;
                });

        w.seq(4, "Puppet",
                Passive.of("Strings hold you up: +4 hearts.").hearts(4),
                "Chain Bind", 35, 50,
                "Throw chains at up to 3 enemies within 15 blocks. They are bound for 3 seconds and take 6 damage.",
                c -> {
                    int n = 0;
                    for (LivingEntity t : c.enemies(c.feet(), 15)) {
                        if (n++ >= 3) break;
                        chain(c, c.chest(), t.getLocation().add(0, 1, 0), 60);
                        c.stun(t, 3);
                        c.hit(t, 6);
                        Disp.circle(t.getLocation(), Material.IRON_CHAIN, 6, 0.6, 0.3f, 60);
                    }
                    if (n == 0) return c.fail("No one to bind.");
                    c.sound("block.chain.place:1:0.5, block.chain.hit:1:0.6, item.armor.equip_chain:1:0.6");
                    return true;
                });

        w.seq(3, "Disciple of Silence",
                Passive.of("Silence protects you: blindness and darkness can't touch you.").flag(Flag.DARK_RESIST),
                "Silence", 60, 60,
                "Spread silence 10 blocks wide for 6 seconds. Enemies inside cannot use abilities and are slowed.",
                c -> {
                    Location at = c.feet();
                    c.sound("block.sculk_shrieker.shriek:0.3:0.6, entity.warden.listening:1:0.6");
                    c.zone(at, 10, 6,
                            i -> { Fx.dome(at, 10, 60, c.c1, c.c2, 1.1f); Fx.p(at.clone().add(0, 1, 0), Particle.ASH, 20, 8, 1, 8, 0); },
                            e -> { c.silence(e, 1.5); c.eff(e, SLOWNESS, 2, 0); },
                            null);
                    return true;
                });

        w.seq(2, "Ancient Bane",
                Passive.of("A curse older than you: Strength I.").eff(STRENGTH, 0),
                "Ancient Curse", 80, 85,
                "Curse a target within 25 blocks with your own chains. 14 damage, Wither II, and they cannot heal for 6 seconds.",
                c -> {
                    LivingEntity t = c.aim(25);
                    if (t == null) return c.fail("No target.");
                    chain(c, c.chest(), t.getLocation().add(0, 1, 0), 40);
                    c.hit(t, 14);
                    c.eff(t, WITHER, 6, 1);
                    c.eff(t, HUNGER, 6, 2);
                    c.state(t, "noHeal", 6);
                    Fx.p(t.getLocation().add(0, 1, 0), Particle.SCULK_SOUL, 20, 0.4, 0.04);
                    c.marker(t, "⛓");
                    c.sound("block.chain.break:1:0.4, entity.wither.shoot:0.6:0.6");
                    return true;
                });

        w.seq(1, "Abomination",
                Passive.of("Monstrous body: +6 hearts and Resistance I.").hearts(6).eff(RESISTANCE, 0),
                "Abomination Form", 120, 100,
                "Become an abomination for 15 seconds. Huge, +20 hearts, Strength III, and chains lash every enemy within 6 blocks each second for 4 damage.",
                c -> {
                    c.grow(1, 15);
                    c.temp(c.p, Attribute.MAX_HEALTH, 40, 15);
                    c.self(STRENGTH, 15, 2);
                    Fx.later(2, () -> c.heal(c.p, 40));
                    c.sound("entity.warden.roar:1:0.6, block.chain.break:1:0.5");
                    Fx.repeat(15, 20, i -> {
                        if (!c.p.isOnline() || c.p.isDead()) throw new Fx.Stop();
                        for (LivingEntity t : c.enemies(c.feet(), 6)) {
                            chain(c, c.chest().add(0, 0.6, 0), t.getLocation().add(0, 1, 0), 10);
                            c.hit(t, 4);
                        }
                        Fx.ring(c.feet().add(0, 0.1, 0), 6, 30, c.c1, c.c3, 1.3f);
                    });
                    return true;
                });

        w.seq(0, "Chained",
                Passive.of("Bound by your own chains: survive one killing blow every 5 minutes, +6 hearts, Strength when near death.")
                        .flag(Flag.UNDYING).hearts(6).flag(Flag.LAST_STAND),
                "Chains of Fate", 300, 150,
                "Chain every enemy within 25 blocks to fate. They are bound for 5 seconds, take 16 damage, and their abilities are silenced for 10 seconds.",
                c -> {
                    Location at = c.feet();
                    c.glyph(at.clone().add(0, 5, 0), "⛓", 5f, 80);
                    Disp.circle(at, Material.IRON_CHAIN, 20, 6, 0.6f, 100);
                    c.sound("block.chain.place:1:0.4, block.anvil.land:1:0.5, entity.warden.sonic_charge:1:0.5");
                    for (LivingEntity t : c.enemies(at, 25)) {
                        chain(c, at.clone().add(0, 5, 0), t.getLocation().add(0, 1, 0), 100);
                        c.stun(t, 5);
                        c.hit(t, 16);
                        c.silence(t, 10);
                    }
                    for (Player a : c.allies(at, 25, false)) c.eff(a, RESISTANCE, 10, 1);
                    return true;
                });

        return w;
    }
}
