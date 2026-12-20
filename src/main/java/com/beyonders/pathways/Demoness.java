package com.beyonders.pathways;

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
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

import java.util.List;

import static org.bukkit.potion.PotionEffectType.*;

/** ❦ Demoness: assassins, black flame, charm, plague and calamity. */
public final class Demoness {

    private Demoness() {}

    public static Pathway build() {
        Color black = Fx.rgb(30, 10, 30);
        Color ice = Fx.rgb(190, 230, 255);
        Pathway w = new Pathway("demoness", "Demoness", "❦",
                Fx.rgb(255, 90, 170), Fx.rgb(50, 5, 30), Fx.rgb(255, 210, 235),
                Material.PINK_TULIP, Material.SPIDER_EYE, Acting.HIT_PLAYERS,
                "Assassins and witches. Black flames, charm, plague and disaster.");

        w.seq(9, "Assassin",
                Passive.of("Light on your feet: 10% faster and no fall damage under 8 blocks.").speed(0.1).flag(Flag.FALL_REDUCE, 0.5),
                "Shadow Strike", 12, 10,
                "Blink behind a target within 10 blocks and strike for 5 damage.",
                c -> {
                    LivingEntity t = c.aim(10);
                    if (t == null) return c.fail("No target.");
                    Vector back = t.getLocation().getDirection().setY(0);
                    if (back.lengthSquared() < 0.01) back = c.flat();
                    Location to = c.safe(t.getLocation().subtract(back.normalize().multiply(1.3)));
                    if (to == null) return c.fail("No room behind them.");
                    to.setDirection(t.getLocation().toVector().subtract(to.toVector()));
                    Fx.p(c.chest(), Particle.LARGE_SMOKE, 12, 0.3, 0.5, 0.3, 0.02);
                    c.p.teleport(to);
                    c.hit(t, 5);
                    Fx.arc(to.clone().add(0, 1.1, 0), to.getYaw(), 1.4, 120, -25, c.c1, black);
                    c.sound("entity.player.attack.crit:1:1.2, entity.enderman.teleport:0.6:1.6");
                    return true;
                });

        w.seq(8, "Instigator",
                Passive.of("Sharp words: +1 attack damage.").attr(Attribute.ATTACK_DAMAGE, 1),
                "Instigate", 30, 20,
                "Turn enemies within 10 blocks against each other. Monsters attack the nearest other monster, and players get Nausea and Weakness.",
                c -> {
                    List<LivingEntity> ts = c.enemies(c.feet(), 10);
                    for (int i = 0; i < ts.size(); i++) {
                        LivingEntity t = ts.get(i);
                        if (t instanceof Mob m && ts.size() > 1) m.setTarget(ts.get((i + 1) % ts.size()));
                        if (t instanceof Player) { c.eff(t, NAUSEA, 5, 0); c.eff(t, WEAKNESS, 5, 0); }
                        Fx.p(t.getLocation().add(0, t.getHeight() + 0.2, 0), Particle.ANGRY_VILLAGER, 2, 0.2, 0);
                        if (i > 0) Fx.line(ts.get(i - 1).getLocation().add(0, 1, 0), t.getLocation().add(0, 1, 0), 0.3, c.c1, black, 0.7f);
                    }
                    c.sound("entity.witch.celebrate:1:1.2, entity.villager.no:1:0.6");
                    return true;
                });

        w.seq(7, "Witch",
                Passive.of("Black flame does not burn its maker: fire and lava cannot hurt you.").flag(Flag.FIRE_IMMUNE),
                "Black Flame", 15, 25,
                "Throw black flame. 6 damage, they burn for 5 seconds, and frost slows them.",
                c -> {
                    c.shoot(1.6, 30, 0.8,
                            l -> { Fx.dust(l, black, c.c1, 1.6f); Fx.p(l, Particle.SOUL_FIRE_FLAME, 1, 0.05, 0.01); Fx.dust(l, ice, ice, 0.7f); },
                            (l, t) -> {
                                Fx.burst(l, black, c.c1, 14, 1.6);
                                Fx.p(l, Particle.SOUL_FIRE_FLAME, 14, 0.4, 0.05);
                                for (LivingEntity e : c.hitAll(l, 2, 6)) { c.fire(e, 5); c.eff(e, SLOWNESS, 3, 1); e.setFreezeTicks(140); }
                                c.sound(l, "entity.blaze.shoot:1:0.5, block.glass.break:0.6:1.6");
                            });
                    c.sound("entity.blaze.shoot:1:0.7");
                    return true;
                });

        w.seq(6, "Pleasure",
                Passive.of("Allure: Regeneration I.").eff(REGENERATION, 0),
                "Charm", 40, 35,
                "Charm a target within 15 blocks. A monster fights for you for 20 seconds; a player walks toward you, slowed and weakened, for 4 seconds.",
                c -> {
                    LivingEntity t = c.aim(15);
                    if (t == null) return c.fail("No target.");
                    Fx.helix(c.chest(), t.getLocation().add(0, 1, 0), 0.3, 3, c.c1, c.c3, 0.9f);
                    Location h = t.getLocation().add(0, t.getHeight() + 0.3, 0);
                    for (int i = 0; i < 4; i++) Disp.drift(Disp.text(h.clone().add(Fx.rand(-0.4, 0.4), 0, Fx.rand(-0.4, 0.4)), c.hex + "❤", 0.7f, 30), new Vector(0, 0.8, 0), 30);
                    if (t instanceof Mob m && !(t instanceof Player)) c.charm(m, 20);
                    else {
                        c.eff(t, SLOWNESS, 4, 2);
                        c.eff(t, WEAKNESS, 4, 1);
                        Fx.repeat(8, 5, i -> { if (t.isValid()) c.pull(t, c.feet(), 0.35); });
                    }
                    c.sound("entity.allay.ambient_with_item:1:1.2, block.amethyst_block.chime:1:1.6");
                    return true;
                });

        w.seq(5, "Affliction",
                Passive.of("Hardened by sickness: Resistance I.").eff(RESISTANCE, 0),
                "Plague", 45, 45,
                "Release a plague cloud 8 blocks wide for 6 seconds. Enemies are poisoned, hungry and take 1.5 damage a second.",
                c -> {
                    Location at = c.feet();
                    c.sound("entity.puffer_fish.blow_up:1:0.5, block.fungus.break:1:0.5");
                    c.zone(at, 8, 6,
                            i -> {
                                Fx.p(at.clone().add(0, 1, 0), Particle.SPORE_BLOSSOM_AIR, 12, 6, 1, 6, 0);
                                for (int k = 0; k < 14; k++) Fx.dust(at.clone().add(Fx.rand(-8, 8), Fx.rand(0.3, 2), Fx.rand(-8, 8)), Fx.rgb(90, 150, 40), black, 2f);
                            },
                            e -> { c.eff(e, POISON, 3, 1); c.eff(e, HUNGER, 3, 1); c.hit(e, 1.5); },
                            a -> { a.removePotionEffect(POISON); a.removePotionEffect(WITHER); });
                    return true;
                });

        w.seq(4, "Despair",
                Passive.of("Nothing left to lose: Strength while under half health.").flag(Flag.RAGE),
                "Despair", 60, 55,
                "Spread despair within 12 blocks. Enemies lose all their good effects, get Weakness II, Mining Fatigue and Darkness, and take 6 damage.",
                c -> {
                    for (LivingEntity t : c.enemies(c.feet(), 12)) {
                        c.strip(t);
                        c.eff(t, WEAKNESS, 8, 1);
                        c.eff(t, MINING_FATIGUE, 8, 1);
                        c.eff(t, DARKNESS, 6, 0);
                        c.hit(t, 6);
                        Fx.p(t.getLocation().add(0, 1, 0), Particle.FALLING_OBSIDIAN_TEAR, 10, 0.3, 0.5, 0.3, 0);
                    }
                    c.nova(c.feet(), 12, 10, t -> {});
                    c.sound("entity.ghast.hurt:1:0.5, ambient.cave:1:0.6");
                    return true;
                });

        w.seq(3, "Unaging",
                Passive.of("Ageless beauty: +4 hearts.").hearts(4),
                "Mirror World", 60, 65,
                "Step into the mirror world for 6 seconds. You are invisible and immune, and every enemy you leave behind is blinded.",
                c -> {
                    c.immune(6);
                    c.hide(6);
                    c.self(INVISIBILITY, 6, 0);
                    c.self(SPEED, 6, 2);
                    for (LivingEntity t : c.enemies(c.feet(), 10)) c.eff(t, BLINDNESS, 3, 0);
                    Location at = c.feet();
                    at.setPitch(0);
                    for (int i = 0; i < 6; i++) {
                        Location q = at.clone();
                        q.setYaw(at.getYaw() + i * 60);
                        BlockDisplay g = Disp.part(q, Material.WHITE_STAINED_GLASS_PANE, 1.4f, 2.4f, 0.05f, -0.7f, 0, 1.6f, 30);
                        Disp.glow(g, c.c3);
                    }
                    Fx.p(c.chest(), Particle.END_ROD, 20, 0.6, 0.05);
                    c.sound("block.glass.break:1:1.2, entity.illusioner.mirror_move:1:1");
                    return true;
                });

        w.seq(2, "Catastrophe",
                Passive.of("Frost-hearted: Resistance I.").eff(RESISTANCE, 0),
                "Blizzard", 90, 85,
                "Call a blizzard 14 blocks wide for 10 seconds. Enemies freeze, slow down and take 3 damage a second.",
                c -> {
                    Location at = c.feet();
                    c.sound("block.powder_snow.step:1:0.5, weather.rain.above:1:1.6, entity.player.hurt_freeze:1:0.6");
                    c.zone(at, 14, 10,
                            i -> {
                                Fx.p(at.clone().add(0, 6, 0), Particle.SNOWFLAKE, 40, 12, 3, 12, 0.05);
                                Fx.p(at.clone().add(0, 3, 0), Particle.WHITE_ASH, 30, 12, 3, 12, 0);
                                Fx.ring(at.clone().add(0, 0.2, 0), 14, 60, ice, c.c3, 1.4f);
                            },
                            e -> { e.setFreezeTicks(Math.min(300, e.getFreezeTicks() + 60)); c.eff(e, SLOWNESS, 2, 2); c.hit(e, 3); },
                            null);
                    return true;
                });

        w.seq(1, "Apocalypse",
                Passive.of("Bringer of the end: Strength I.").eff(STRENGTH, 0),
                "Apocalypse", 120, 100,
                "Rain meteors of black flame down where you look. 10 meteors, 6 damage each, and they set the ground alight.",
                c -> {
                    Location at = c.aimGround(40);
                    c.rain(at, 8, 10, 40, Material.MAGMA_BLOCK, 6, 3);
                    Fx.repeat(10, 4, i -> Fx.p(at.clone().add(Fx.rand(-8, 8), 0.5, Fx.rand(-8, 8)), Particle.SOUL_FIRE_FLAME, 20, 0.6, 0.3, 0.6, 0.05));
                    c.sound(at, "entity.ender_dragon.growl:0.6:1.4, entity.blaze.shoot:1:0.5");
                    return true;
                });

        w.seq(0, "Demoness",
                Passive.of("Primordial calamity: survive one killing blow every 5 minutes, and fire and lava cannot hurt you.")
                        .flag(Flag.UNDYING).flag(Flag.FIRE_IMMUNE),
                "Primordial Calamity", 300, 150,
                "Unleash every disaster at once within 25 blocks: black flame, frost and plague. Enemies burn, freeze and rot for 4 damage a second over 12 seconds.",
                c -> {
                    Location at = c.feet();
                    c.glyph(at.clone().add(0, 5, 0), "❦", 5f, 240);
                    c.sound("entity.ender_dragon.growl:1:0.6, entity.wither.spawn:0.6:1.4, block.respawn_anchor.deplete:1:0.5");
                    c.zone(at, 25, 12,
                            i -> {
                                Fx.p(at.clone().add(0, 4, 0), Particle.SOUL_FIRE_FLAME, 25, 18, 3, 18, 0.02);
                                Fx.p(at.clone().add(0, 6, 0), Particle.SNOWFLAKE, 25, 18, 3, 18, 0.02);
                                Fx.p(at.clone().add(0, 1, 0), Particle.SPORE_BLOSSOM_AIR, 20, 18, 1, 18, 0);
                                Fx.ring(at.clone().add(0, 0.2, 0), 25, 120, c.c1, black, 2f);
                            },
                            e -> {
                                c.fire(e, 3);
                                e.setFreezeTicks(Math.min(300, e.getFreezeTicks() + 40));
                                c.eff(e, POISON, 2, 1);
                                c.hit(e, 4);
                            },
                            null);
                    return true;
                });

        return w;
    }
}
