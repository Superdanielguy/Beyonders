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
import org.bukkit.block.data.Ageable;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

import static org.bukkit.potion.PotionEffectType.*;

/** ❀ Mother: planters, doctors, harvest and the earth itself. */
public final class Mother {

    private Mother() {}

    static void bloom(Location at, double r, int n) {
        for (int i = 0; i < n; i++) {
            Location q = at.clone().add(Fx.rand(-r, r), Fx.rand(0, 1.5), Fx.rand(-r, r));
            Fx.p(q, Particle.CHERRY_LEAVES, 1, 0.1, 0);
            Fx.p(q, Particle.HAPPY_VILLAGER, 1, 0.1, 0);
        }
    }

    public static Pathway build() {
        Pathway w = new Pathway("mother", "Mother", "❀",
                Fx.rgb(110, 200, 90), Fx.rgb(40, 60, 20), Fx.rgb(255, 190, 210),
                Material.FLOWERING_AZALEA, Material.BONE_MEAL, Acting.FARM,
                "Planters and doctors. Life, harvest and the weight of the earth.");

        w.seq(9, "Planter",
                Passive.of("Green thumb: crops around you grow faster.").flag(Flag.GROWTH),
                "Bloom", 20, 10,
                "Make everything within 6 blocks grow. Crops ripen and you get Regeneration for 5 seconds.",
                c -> {
                    Location at = c.feet();
                    int n = 0;
                    for (int x = -6; x <= 6; x++) for (int y = -2; y <= 2; y++) for (int z = -6; z <= 6; z++) {
                        Block b = at.clone().add(x, y, z).getBlock();
                        if (b.getBlockData() instanceof Ageable ag && ag.getAge() < ag.getMaximumAge()) {
                            ag.setAge(ag.getMaximumAge());
                            b.setBlockData(ag);
                            Fx.p(b.getLocation().add(0.5, 0.5, 0.5), Particle.HAPPY_VILLAGER, 4, 0.3, 0);
                            n++;
                        }
                    }
                    c.self(REGENERATION, 5, 0);
                    bloom(at, 6, 30);
                    c.ring(at.clone().add(0, 0.1, 0), 6);
                    c.bar(c.hex + "&l❀ " + n + " &7" + "plants bloomed.");
                    c.sound("item.bone_meal.use:1:0.8, block.azalea.place:1:1.2");
                    return true;
                });

        w.seq(8, "Doctor",
                Passive.of("A doctor's constitution: +2 hearts.").hearts(2),
                "Treat", 15, 15,
                "Treat an ally within 15 blocks, or yourself. Heal 8 and cure bad effects.",
                c -> {
                    Player t = c.aimAlly(15);
                    if (t == null) t = c.p;
                    c.heal(t, 8);
                    c.cleanse(t);
                    Fx.spiral(t.getLocation(), 0.8, 2.2, 30, 2, c.c1, c.c3, 1.1f);
                    Disp.drift(Disp.text(t.getLocation().add(0, 2.2, 0), "&a&l✚", 1.2f, 24), new Vector(0, 0.6, 0), 24);
                    c.sound(t.getLocation(), "block.amethyst_block.chime:1:1.4, entity.player.levelup:0.4:1.8");
                    return true;
                });

        w.seq(7, "Harvest Priest",
                Passive.of("The harvest feeds you: you never go hungry.").flag(Flag.HUNGER_IMMUNE),
                "Harvest Blessing", 40, 25,
                "Bless yourself and allies within 10 blocks. Saturation, Regeneration and Absorption for 12 seconds.",
                c -> {
                    for (Player a : c.allies(c.feet(), 10, true)) {
                        c.eff(a, SATURATION, 2, 0);
                        c.eff(a, REGENERATION, 12, 0);
                        c.eff(a, ABSORPTION, 12, 1);
                        bloom(a.getLocation(), 1, 8);
                    }
                    Disp.circle(c.feet(), Material.HAY_BLOCK, 8, 2, 0.4f, 30);
                    c.sound("block.crop.break:1:0.6, block.composter.ready:1:1.2");
                    return true;
                });

        w.seq(6, "Biologist",
                Passive.of("You know living things: Regeneration I.").eff(REGENERATION, 0),
                "Thorn Vines", 25, 35,
                "Grow thorny vines where you look (20 blocks). Enemies within 4 blocks are rooted for 3 seconds and take 6 damage.",
                c -> {
                    Location at = c.aimGround(20);
                    Disp.spikes(at, Material.TWISTING_VINES, 10, 3, 1.6f, 0.25f, 60);
                    Disp.spikes(at, Material.SWEET_BERRY_BUSH, 6, 2, 1f, 0.6f, 60);
                    for (LivingEntity t : c.hitAll(at.clone().add(0, 1, 0), 4, 6)) { c.stun(t, 3); c.eff(t, POISON, 3, 0); }
                    c.sound(at, "block.vine.place:1:0.6, block.sweet_berry_bush.place:1:0.6, entity.player.hurt_sweet_berry_bush:1:0.8");
                    return true;
                });

        w.seq(5, "Druid",
                Passive.of("Wild blood: 10% faster and Jump Boost I.").speed(0.1).eff(JUMP_BOOST, 0),
                "Wild Shape", 60, 45,
                "Take a beast's shape for 15 seconds. Speed II, Strength I, Jump Boost II and 15% lifesteal.",
                c -> {
                    c.self(SPEED, 15, 1);
                    c.self(STRENGTH, 15, 0);
                    c.self(JUMP_BOOST, 15, 1);
                    c.state("lifesteal", 15);
                    c.grow(0.15, 15);
                    bloom(c.feet(), 1.5, 30);
                    Fx.p(c.chest(), Particle.COMPOSTER, 30, 0.5, 0.8, 0.5, 0.05);
                    c.sound("entity.wolf.growl:1:0.8, entity.ravager.ambient:0.6:1.4");
                    return true;
                });

        w.seq(4, "Classical Alchemist",
                Passive.of("Living tissue: +4 hearts.").hearts(4),
                "Life Elixir", 70, 55,
                "Brew a life elixir and share it. You and allies within 12 blocks heal 14 and get Regeneration II for 8 seconds.",
                c -> {
                    for (Player a : c.allies(c.feet(), 12, true)) {
                        c.heal(a, 14);
                        c.eff(a, REGENERATION, 8, 1);
                        Fx.spiral(a.getLocation(), 0.9, 2.4, 40, 3, c.c1, c.c3, 1.1f);
                    }
                    var flask = Disp.item(c.eye().add(0, 0.8, 0), Material.HONEY_BOTTLE, 0.7f, 30);
                    Disp.spin(flask, 360, 30);
                    c.sound("item.bottle.fill:1:0.8, block.brewing_stand.brew:1:1.2, entity.player.levelup:0.5:1.6");
                    return true;
                });

        w.seq(3, "Pallbearer",
                Passive.of("Strong enough to carry the dead: Strength I.").eff(STRENGTH, 0),
                "Burial", 60, 65,
                "Bury a target within 20 blocks. The earth closes over them: they are rooted, blinded and take 12 damage.",
                c -> {
                    LivingEntity t = c.aim(20);
                    if (t == null) return c.fail("No target.");
                    Location at = t.getLocation();
                    c.stun(t, 3);
                    c.eff(t, BLINDNESS, 3, 0);
                    c.hit(t, 12);
                    Disp.circle(at, Material.ROOTED_DIRT, 8, 0.9, 0.6f, 60);
                    Disp.spikes(at, Material.MUD, 8, 1, 2.2f, 0.6f, 60);
                    Fx.blockBits(at.clone().add(0, 1, 0), Material.DIRT, 30, 0.6);
                    c.sound(at, "block.rooted_dirt.place:1:0.5, block.gravel.break:1:0.5, entity.zombie.attack_wooden_door:0.4:0.6");
                    return true;
                });

        w.seq(2, "Desolate Matriarch",
                Passive.of("Life and its end: 15% lifesteal on melee.").flag(Flag.LIFESTEAL, 0.15),
                "Desolation", 90, 85,
                "Drain the life from everything within 12 blocks. Enemies take 12 damage and wither; you heal half of it.",
                c -> {
                    Location at = c.feet();
                    double total = 0;
                    for (LivingEntity t : c.enemies(at, 12)) {
                        c.hit(t, 12);
                        c.eff(t, WITHER, 5, 1);
                        total += 12;
                        Fx.streak(t.getLocation().add(0, 1, 0), c.chest(), c.c1, 12);
                        Fx.p(t.getLocation().add(0, 1, 0), Particle.FALLING_SPORE_BLOSSOM, 10, 0.4, 0);
                    }
                    c.heal(c.p, total / 2);
                    c.nova(at, 12, 10, t -> {});
                    Fx.p(at.clone().add(0, 0.2, 0), Particle.ASH, 80, 10, 0.2, 10, 0);
                    c.sound("block.sculk_catalyst.bloom:1:0.6, entity.wither.ambient:0.4:1.2");
                    return true;
                });

        w.seq(1, "Naturewalker",
                Passive.of("Nature carries you: Resistance I, Regeneration I and growth around you.").eff(RESISTANCE, 0).eff(REGENERATION, 0).flag(Flag.GROWTH),
                "Verdant Domain", 100, 100,
                "Fill 16 blocks around you with wild growth for 12 seconds. Allies heal 3 a second; enemies are tangled and take 2.5 damage a second.",
                c -> {
                    Location at = c.feet();
                    Disp.circle(at, Material.FLOWERING_AZALEA_LEAVES, 16, 8, 0.8f, 240);
                    Disp.circle(at, Material.MOSS_BLOCK, 12, 12, 0.6f, 240);
                    c.sound("block.azalea.place:1:0.6, block.moss.place:1:0.6, block.beacon.activate:1:1.4");
                    c.zone(at, 16, 12,
                            i -> bloom(at, 16, 20),
                            e -> { c.eff(e, SLOWNESS, 2, 2); c.hit(e, 2.5); },
                            a -> c.heal(a, 3));
                    return true;
                });

        w.seq(0, "Mother",
                Passive.of("Mother of all life: survive one killing blow every 5 minutes, +6 hearts, Regeneration II.")
                        .flag(Flag.UNDYING).hearts(6).eff(REGENERATION, 1),
                "Mother Earth", 300, 150,
                "The earth rises. Within 25 blocks, enemies are crushed for 16 damage and thrown into the air; allies are fully healed and given Resistance II for 15 seconds.",
                c -> {
                    Location at = c.feet();
                    c.glyph(at.clone().add(0, 5, 0), "❀", 5f, 60);
                    Fx.shake(at, 25, null, 6);
                    c.sound("entity.warden.emerge:1:0.5, block.rooted_dirt.break:1:0.4, block.beacon.activate:1:0.6");
                    for (int i = 0; i < 4; i++) {
                        int k = i;
                        Fx.later(i * 5, () -> Disp.spikes(at, Material.MOSSY_COBBLESTONE, 10 + k * 4, 6 + k * 5, 2.5f, 0.7f, 40));
                    }
                    c.nova(at, 25, 20, t -> { c.hit(t, 16); c.launch(t, 1.2); });
                    for (Player a : c.allies(at, 25, true)) {
                        var mh = a.getAttribute(Attribute.MAX_HEALTH);
                        a.setHealth(mh == null ? 20 : mh.getValue());
                        c.eff(a, RESISTANCE, 15, 1);
                        bloom(a.getLocation(), 1.5, 20);
                    }
                    return true;
                });

        return w;
    }
}
