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
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Wolf;
import org.bukkit.util.Vector;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

import static org.bukkit.potion.PotionEffectType.*;

/** ☽ Moon: apothecaries, beast tamers, vampires and the scarlet moon. */
public final class Moon {

    private Moon() {}

    public static Pathway build() {
        Pathway w = new Pathway("moon", "Moon", "☽",
                Fx.rgb(220, 60, 90), Fx.rgb(60, 10, 25), Fx.rgb(240, 230, 255),
                Material.RED_NETHER_BRICKS, Material.NETHER_WART, Acting.BREW,
                "Apothecaries, beast tamers and vampires. Blood, potions and the moon.");

        w.seq(9, "Apothecary",
                Passive.of("Used to strange brews: Regeneration I.").eff(REGENERATION, 0),
                "Brew Tonic", 30, 10,
                "Drink a quick tonic. Heal 6 and get a random good effect for 15 seconds.",
                c -> {
                    c.heal(c.p, 6);
                    var pick = List.of(SPEED, STRENGTH, RESISTANCE, JUMP_BOOST, HASTE);
                    c.self(pick.get(ThreadLocalRandom.current().nextInt(pick.size())), 15, 0);
                    Fx.p(c.chest(), Particle.WITCH, 20, 0.4, 0.6, 0.4, 0.1);
                    var b = Disp.item(c.eye().add(c.flat().multiply(0.5)), Material.POTION, 0.5f, 16);
                    Disp.drift(b, new Vector(0, 0.4, 0), 14);
                    c.sound("entity.generic.drink:1:1, block.brewing_stand.brew:0.6:1.4");
                    return true;
                });

        w.seq(8, "Beast Tamer",
                Passive.of("Beasts trust you: 5% faster.").speed(0.05),
                "Call Beasts", 50, 20,
                "Call 2 wolves that fight for you for 25 seconds.",
                c -> {
                    c.summon(EntityType.WOLF, 2, 25, c.feet(), m -> {
                        m.setCustomName(c.hex + "Moon Wolf");
                        if (m instanceof Wolf wf) wf.setAngry(true);
                    });
                    c.sound("entity.wolf.howl:1:1, entity.wolf.growl:1:0.8");
                    return true;
                });

        w.seq(7, "Vampire",
                Passive.of("Blood drinker: heal 15% of melee damage dealt, and Night Vision.").flag(Flag.LIFESTEAL, 0.15).eff(NIGHT_VISION, 0),
                "Blood Bats", 20, 25,
                "Send a swarm of blood bats at the nearest enemy within 20 blocks. 5 hits of 1.5 damage, each healing you.",
                c -> {
                    LivingEntity t = c.nearest(c.ahead(5), 20);
                    if (t == null) t = c.aim(20);
                    if (t == null) return c.fail("No target.");
                    LivingEntity tg = t;
                    for (int i = 0; i < 5; i++) {
                        Fx.later(i * 2, () -> c.homing(c.chest().add(0, 0.4, 0), tg, 0.9, 50,
                                l -> { Fx.dust(l, c.c1, c.c2, 1f); if (Fx.chance(0.3)) Fx.p(l, Particle.DAMAGE_INDICATOR, 1, 0.05, 0); },
                                (l, h) -> { if (h != null) { c.hit(h, 1.5); c.heal(c.p, 1); } Fx.burst(l, c.c1, c.c2, 4, 0.6); }));
                    }
                    c.sound("entity.bat.takeoff:1:0.8, entity.bat.ambient:1:0.6");
                    return true;
                });

        w.seq(6, "Potions Professor",
                Passive.of("A professor's tolerance: +2 armor and Fire Resistance.").attr(Attribute.ARMOR, 2).eff(FIRE_RESISTANCE, 0),
                "Potion Barrage", 20, 35,
                "Throw 4 potions in a spread. Each shatters for 4 damage and a random curse.",
                c -> {
                    var curses = List.of(SLOWNESS, WEAKNESS, POISON, NAUSEA);
                    for (int i = 0; i < 4; i++) {
                        Vector d = c.dir().rotateAroundY(Math.toRadians(-12 + i * 8));
                        int k = i;
                        Fx.later(i * 2, () -> c.projectile(c.eye().add(d.clone().multiply(0.6)).subtract(0, 0.2, 0), d, 1.2, 25, 0.7, false,
                                l -> { Fx.dust(l, c.c1, c.c3, 1f); Fx.p(l, Particle.WITCH, 1, 0.05, 0); },
                                (l, t) -> {
                                    Fx.blockBits(l, Material.GLASS, 6, 0.2);
                                    Fx.p(l, Particle.WITCH, 14, 0.6, 0.1);
                                    for (LivingEntity e : c.hitAll(l, 2, 4)) c.eff(e, curses.get(k), 4, 0);
                                    c.sound(l, "entity.splash_potion.break:1:1");
                                }));
                    }
                    c.sound("entity.witch.throw:1:0.8");
                    return true;
                });

        w.seq(5, "Scarlet Scholar",
                Passive.of("The moon fuels you: Strength and Speed at night.").flag(Flag.NIGHT_POWER),
                "Scarlet Moon", 60, 45,
                "Call the scarlet moon over you for 12 seconds. Your hits steal life, you get Strength II, and you regenerate.",
                c -> {
                    c.state("lifesteal", 12);
                    c.self(STRENGTH, 12, 1);
                    c.self(REGENERATION, 12, 0);
                    Location sky = c.feet().add(0, 6, 0);
                    BlockDisplay m = Disp.block(sky, Material.REDSTONE_BLOCK, 1.6f, 1.6f, 0.2f, 240);
                    Disp.glow(m, c.c1);
                    Fx.repeat(24, 10, i -> {
                        if (!c.p.isOnline()) throw new Fx.Stop();
                        Disp.moveTo(m, c.feet().add(0, 6, 0), 10);
                        Fx.line(c.feet().add(0, 5.5, 0), c.chest(), 0.4, c.c1, c.c2, 0.8f);
                    });
                    c.sound("ambient.crimson_forest.additions:1:0.6, entity.wolf.howl:0.6:0.6");
                    return true;
                });

        w.seq(4, "Shaman King",
                Passive.of("Curse-wise: +4 hearts.").hearts(4),
                "Shaman Curse", 45, 55,
                "Curse a target within 25 blocks. For 8 seconds it withers, weakens and takes 2 damage a second, and the curse jumps to one enemy nearby.",
                c -> {
                    LivingEntity t = c.aim(25);
                    if (t == null) return c.fail("No target.");
                    LivingEntity[] chain = {t, null};
                    for (LivingEntity o : c.enemies(t.getLocation(), 8)) if (o != t) { chain[1] = o; break; }
                    for (LivingEntity e : chain) {
                        if (e == null) continue;
                        c.eff(e, WITHER, 8, 0);
                        c.eff(e, WEAKNESS, 8, 1);
                        c.marker(e, "☽");
                        Fx.repeat(8, 20, i -> {
                            if (!e.isValid() || e.isDead()) throw new Fx.Stop();
                            c.hit(e, 2);
                            Fx.ring(e.getLocation().add(0, 0.1, 0), 0.8, 10, c.c1, c.c2, 1f);
                        });
                    }
                    if (chain[1] != null) Fx.line(t.getLocation().add(0, 1, 0), chain[1].getLocation().add(0, 1, 0), 0.3, c.c1, c.c2, 1f);
                    c.sound("entity.evoker.prepare_attack:1:0.6, entity.witch.ambient:1:0.5");
                    return true;
                });

        w.seq(3, "High Summoner",
                Passive.of("Beasts answer you: Resistance I.").eff(RESISTANCE, 0),
                "Summon Beasts", 90, 65,
                "Summon a pack: 3 wolves and a polar bear that fight for you for 30 seconds.",
                c -> {
                    c.summon(EntityType.WOLF, 3, 30, c.feet(), m -> { m.setCustomName(c.hex + "Moon Wolf"); if (m instanceof Wolf wf) wf.setAngry(true); });
                    c.summon(EntityType.POLAR_BEAR, 1, 30, c.front(2), m -> m.setCustomName(c.hex + "Moon Bear"));
                    c.sigil(c.feet(), 4);
                    c.sound("entity.wolf.howl:1:0.8, entity.polar_bear.warning:1:0.8");
                    return true;
                });

        w.seq(2, "Life-Giver",
                Passive.of("Life overflows: Regeneration I and +4 hearts.").eff(REGENERATION, 0).hearts(4),
                "Gift of Life", 90, 85,
                "Give life to everyone near. You and allies within 15 blocks are fully healed and get Absorption IV for 20 seconds.",
                c -> {
                    for (Player a : c.allies(c.feet(), 15, true)) {
                        var mh = a.getAttribute(Attribute.MAX_HEALTH);
                        a.setHealth(mh == null ? 20 : mh.getValue());
                        c.eff(a, ABSORPTION, 20, 3);
                        Fx.spiral(a.getLocation(), 1, 2.4, 40, 3, c.c1, c.c3, 1.2f);
                    }
                    Fx.pillar(c.feet(), 6, 2, c.c3, c.c1);
                    c.sound("item.totem.use:0.5:1.4, block.beacon.activate:1:1.4");
                    return true;
                });

        w.seq(1, "Beauty Goddess",
                Passive.of("Divine beauty: 15% chance to dodge.").flag(Flag.DODGE, 0.15),
                "Divine Beauty", 90, 100,
                "Reveal divine beauty. Monsters within 20 blocks fight for you for 20 seconds, and players are frozen and weakened for 3 seconds.",
                c -> {
                    for (LivingEntity t : c.enemies(c.feet(), 20)) {
                        if (t instanceof org.bukkit.entity.Mob m && !(t instanceof Player)) c.charm(m, 20);
                        else { c.stun(t, 3); c.eff(t, WEAKNESS, 6, 1); }
                        Disp.drift(Disp.text(t.getLocation().add(0, t.getHeight() + 0.3, 0), c.hex + "❤", 0.8f, 30), new Vector(0, 0.6, 0), 30);
                    }
                    Fx.repeat(10, 2, i -> Fx.sphere(c.chest(), 1 + i * 2, 50, c.c3, c.c1, 1.3f));
                    c.sound("block.amethyst_block.resonate:1:1.4, entity.allay.ambient_with_item:1:0.8");
                    return true;
                });

        w.seq(0, "Moon",
                Passive.of("The primordial moon: survive one killing blow every 5 minutes, heal 20% of melee damage, and night empowers you.")
                        .flag(Flag.UNDYING).flag(Flag.LIFESTEAL, 0.2).flag(Flag.NIGHT_POWER),
                "Primordial Moon", 300, 150,
                "Raise the primordial moon for 15 seconds. Within 25 blocks, enemies lose 4 health a second to you, and you and allies regenerate.",
                c -> {
                    Location at = c.feet();
                    Location sky = at.clone().add(0, 14, 0);
                    BlockDisplay moon = Disp.block(sky, Material.REDSTONE_BLOCK, 5, 5, 5, 300);
                    BlockDisplay halo = Disp.block(sky, Material.RED_STAINED_GLASS, 6.4f, 6.4f, 6.4f, 300);
                    Disp.glow(moon, c.c1);
                    Fx.repeat(30, 10, i -> { Disp.spin(moon, 20, 10); Disp.spin(halo, -20, 10); });
                    var near = c.world().getPlayers().stream().filter(o -> o.getLocation().distanceSquared(at) < 3600).toList();
                    for (Player o : near) o.setPlayerTime(18000, false);
                    Fx.later(300, () -> { for (Player o : near) if (o.isOnline()) o.resetPlayerTime(); });
                    c.sound("entity.wolf.howl:1:0.5, ambient.crimson_forest.mood:1:0.5, block.beacon.activate:1:0.5");
                    c.zone(at, 25, 15,
                            i -> Fx.ring(at.clone().add(0, 0.2, 0), 25, 100, c.c1, c.c2, 1.8f),
                            e -> { c.hit(e, 4); c.heal(c.p, 1.5); Fx.streak(e.getLocation().add(0, 1, 0), sky, c.c1, 8); },
                            a -> c.eff(a, REGENERATION, 2, 1));
                    return true;
                });

        return w;
    }
}
