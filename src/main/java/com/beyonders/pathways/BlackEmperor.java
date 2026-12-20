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
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

import java.util.List;

import static org.bukkit.potion.PotionEffectType.*;

/** ♛ Black Emperor: lawyers, barbarians, bribes, chaos and decrees. */
public final class BlackEmperor {

    private BlackEmperor() {}

    public static Pathway build() {
        Pathway w = new Pathway("blackemperor", "Black Emperor", "♛",
                Fx.rgb(230, 190, 60), Fx.rgb(20, 15, 10), Fx.rgb(130, 40, 200),
                Material.GOLD_BLOCK, Material.EMERALD, Acting.TRADE,
                "Lawyers and barbarians. Loopholes, bribes, chaos and the emperor's word.");

        w.seq(9, "Lawyer",
                Passive.of("You know every loophole: +2 armor.").attr(Attribute.ARMOR, 2),
                "Loophole", 40, 15,
                "Find a loophole for 6 seconds. The next hit against you is turned back on the attacker.",
                c -> {
                    c.state("loophole", 6);
                    c.glyph(c.eye().add(0, 0.8, 0), "§", 1.4f, 30);
                    Fx.hoop(c.chest(), new Vector(0, 1, 0), 1, 20, c.c1, c.c3, 1f);
                    c.sound("item.book.put:1:0.8, block.note_block.bit:1:1.4");
                    return true;
                });

        w.seq(8, "Barbarian",
                Passive.of("Brute strength: +2 hearts and 15% more melee damage.").hearts(2).flag(Flag.MELEE_BONUS, 0.15),
                "Barbaric Smash", 12, 15,
                "Smash the ground. 6 damage within 4 blocks and everything is slowed.",
                c -> {
                    Location at = c.front(1);
                    Fx.crack(at, 3, 6, c.c1, c.c2);
                    Fx.blockBits(at, at.clone().subtract(0, 0.5, 0).getBlock().getType(), 20, 0.5);
                    c.nova(at, 4, 6, t -> { c.hit(t, 6); c.eff(t, SLOWNESS, 3, 1); c.launch(t, 0.4); });
                    c.sound(at, "item.mace.smash_ground:1:0.6, entity.ravager.attack:1:0.8");
                    return true;
                });

        w.seq(7, "Briber",
                Passive.of("Everyone has a price: Hero of the Village I.").eff(HERO_OF_THE_VILLAGE, 0),
                "Bribe", 30, 20,
                "Throw gold at a target within 15 blocks. A monster switches sides for 15 seconds; a player is distracted with Slowness and Weakness.",
                c -> {
                    LivingEntity t = c.aim(15);
                    if (t == null) return c.fail("No target.");
                    for (int i = 0; i < 5; i++) {
                        ItemDisplay g = Disp.item(c.chest(), Material.GOLD_INGOT, 0.4f, 16);
                        Disp.moveTo(g, t.getLocation().add(Fx.rand(-0.4, 0.4), 1 + Fx.rand(0, 0.6), Fx.rand(-0.4, 0.4)), 8);
                        Disp.spin(g, 360, 8);
                    }
                    if (t instanceof Mob m && !(t instanceof Player)) c.charm(m, 15);
                    else { c.eff(t, SLOWNESS, 4, 1); c.eff(t, WEAKNESS, 4, 1); }
                    c.marker(t, "$");
                    c.sound("entity.villager.yes:1:0.8, block.chain.place:0.6:1.6, entity.item.pickup:1:0.6");
                    return true;
                });

        w.seq(6, "Baron of Corruption",
                Passive.of("Corruption shields you: Resistance I.").eff(RESISTANCE, 0),
                "Corrupt", 30, 35,
                "Corrupt a target within 20 blocks. Their good effects become bad ones, and they take 5 damage.",
                c -> {
                    LivingEntity t = c.aim(20);
                    if (t == null) return c.fail("No target.");
                    var removed = c.strip(t);
                    int n = Math.max(1, removed.size());
                    var curses = List.of(WEAKNESS, SLOWNESS, POISON, MINING_FATIGUE, NAUSEA);
                    for (int i = 0; i < Math.min(n, curses.size()); i++) c.eff(t, curses.get(i), 6, 0);
                    c.hit(t, 5);
                    Fx.helix(c.chest(), t.getLocation().add(0, 1, 0), 0.3, 3, c.c3, c.c2, 0.9f);
                    c.sound("entity.evoker.cast_spell:1:0.6, block.respawn_anchor.deplete:0.6:1.2");
                    return true;
                });

        w.seq(5, "Mentor of Disorder",
                Passive.of("Chaos is your order: 10% chance to dodge.").flag(Flag.DODGE, 0.1),
                "Disorder", 45, 45,
                "Throw everything within 10 blocks into disorder. Enemies spin around, are scattered and confused, and monsters attack each other.",
                c -> {
                    List<LivingEntity> ts = c.enemies(c.feet(), 10);
                    for (int i = 0; i < ts.size(); i++) {
                        LivingEntity t = ts.get(i);
                        Location l = t.getLocation();
                        l.setYaw((float) Fx.rand(0, 360));
                        t.teleport(l);
                        t.setVelocity(new Vector(Fx.rand(-1, 1), 0.5, Fx.rand(-1, 1)));
                        c.eff(t, NAUSEA, 6, 0);
                        if (t instanceof Mob m && ts.size() > 1) m.setTarget(ts.get((i + 1) % ts.size()));
                    }
                    c.nova(c.feet(), 10, 8, t -> {});
                    c.sound("entity.illusioner.cast_spell:1:0.6, entity.witch.celebrate:1:0.6");
                    return true;
                });

        w.seq(4, "Earl of the Fallen",
                Passive.of("Fallen nobility: +4 hearts.").hearts(4),
                "Fallen Decree", 60, 55,
                "Decree a target within 25 blocks fallen. Their armor drops by 8 and they take 10 damage and Weakness for 8 seconds.",
                c -> {
                    LivingEntity t = c.aim(25);
                    if (t == null) return c.fail("No target.");
                    c.temp(t, Attribute.ARMOR, -8, 8);
                    c.eff(t, WEAKNESS, 8, 1);
                    c.hit(t, 10);
                    Location h = t.getLocation().add(0, t.getHeight() + 1, 0);
                    ItemDisplay crown = Disp.item(h, Material.GOLDEN_HELMET, 0.8f, 30);
                    Disp.drift(crown, new Vector(0, -1.6, 0), 14);
                    Disp.spin(crown, 180, 14);
                    c.sound("block.anvil.land:0.6:0.8, entity.item.break:1:0.6");
                    return true;
                });

        w.seq(3, "Frenzied Duke",
                Passive.of("Frenzied: Strength I.").eff(STRENGTH, 0),
                "Frenzy Spell", 70, 65,
                "Drive everyone within 14 blocks into frenzy. Monsters fight each other; players are weakened and nauseous. You get Strength II for 10 seconds.",
                c -> {
                    List<LivingEntity> ts = c.enemies(c.feet(), 14);
                    for (int i = 0; i < ts.size(); i++) {
                        LivingEntity t = ts.get(i);
                        if (t instanceof Mob m && ts.size() > 1) m.setTarget(ts.get((i + 1) % ts.size()));
                        if (t instanceof Player) { c.eff(t, WEAKNESS, 8, 1); c.eff(t, NAUSEA, 8, 0); }
                        c.hit(t, 4);
                    }
                    c.self(STRENGTH, 10, 1);
                    c.wave(c.feet(), 14);
                    c.sound("entity.ravager.roar:1:0.8, entity.pillager.celebrate:1:0.6");
                    return true;
                });

        w.seq(2, "Prince of Abolition",
                Passive.of("Rules don't apply to you: survive one killing blow every 5 minutes.").flag(Flag.UNDYING),
                "Entropy", 90, 85,
                "Rot everything within 12 blocks. Enemies take 4 damage a second for 6 seconds and their armor breaks down.",
                c -> {
                    Location at = c.feet();
                    for (LivingEntity t : c.enemies(at, 12)) c.temp(t, Attribute.ARMOR, -6, 6);
                    c.sound("block.sculk_catalyst.bloom:1:0.5, entity.wither.ambient:0.4:1.4");
                    c.zone(at, 12, 6,
                            i -> { Fx.p(at.clone().add(0, 0.5, 0), Particle.ASH, 40, 10, 0.5, 10, 0); Fx.ring(at.clone().add(0, 0.1, 0), 12, 60, c.c3, c.c2, 1.2f); },
                            e -> c.hit(e, 4),
                            null);
                    return true;
                });

        w.seq(1, "Duke of Entropy",
                Passive.of("Lord of decay: Resistance I and +4 armor toughness.").eff(RESISTANCE, 0).attr(Attribute.ARMOR_TOUGHNESS, 4),
                "Abolish", 120, 100,
                "Abolish a target's power (30 blocks). Every effect is removed, they are silenced for 10 seconds, all their cooldowns are set to 30 seconds, and they take 14 damage.",
                c -> {
                    LivingEntity t = c.aim(30);
                    if (t == null) return c.fail("No target.");
                    for (var e : t.getActivePotionEffects()) t.removePotionEffect(e.getType());
                    c.silence(t, 10);
                    c.hit(t, 14);
                    if (t instanceof Player tp) {
                        var td = c.svc().data(tp);
                        long until = System.currentTimeMillis() + 30000;
                        for (String id : td.slots) if (id != null) td.cooldowns.merge(id, until, Math::max);
                    }
                    Fx.pillar(t.getLocation(), 6, 1.2, c.c3, c.c2);
                    c.glyph(t.getLocation().add(0, t.getHeight() + 0.8, 0), "&4&l✘", 1.6f, 30);
                    c.sound("block.anvil.destroy:1:0.6, block.beacon.deactivate:1:0.6");
                    return true;
                });

        w.seq(0, "Black Emperor",
                Passive.of("The emperor's word is law: survive one killing blow every 5 minutes, +6 hearts, 20% dodge.")
                        .flag(Flag.UNDYING).hearts(6).flag(Flag.DODGE, 0.2),
                "Imperial Edict", 300, 150,
                "Issue an edict over 30 blocks for 15 seconds. Enemies kneel: slowed, weakened, silenced and lose 3 health a second. Allies get Strength II and Resistance II.",
                c -> {
                    Location at = c.feet();
                    BlockDisplay throne = Disp.block(at.clone().add(0, 6, 0), Material.GOLD_BLOCK, 1.6f, 0.4f, 1.6f, 300);
                    Disp.glow(throne, c.c1);
                    ItemDisplay crown = Disp.item(at.clone().add(0, 7, 0), Material.GOLDEN_HELMET, 2f, 300);
                    Fx.repeat(30, 10, i -> Disp.spin(crown, 30, 10));
                    c.sound("event.raid.horn:1:0.5, block.beacon.activate:1:0.5, block.bell.use:1:0.5");
                    c.zone(at, 30, 15,
                            i -> Fx.ring(at.clone().add(0, 0.2, 0), 30, 120, c.c1, c.c2, 2f),
                            e -> { c.eff(e, SLOWNESS, 2, 2); c.eff(e, WEAKNESS, 2, 1); c.silence(e, 1.5); c.hit(e, 3); },
                            a -> { c.eff(a, STRENGTH, 2, 1); c.eff(a, RESISTANCE, 2, 1); });
                    return true;
                });

        return w;
    }
}
