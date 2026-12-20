package com.beyonders.pathways;

import com.beyonders.data.BeyonderData;
import com.beyonders.fx.Disp;
import com.beyonders.fx.Fx;
import com.beyonders.path.Ability;
import com.beyonders.path.Acting;
import com.beyonders.path.Flag;
import com.beyonders.path.Passive;
import com.beyonders.path.Pathway;
import com.beyonders.path.Pathways;
import com.beyonders.util.Txt;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

import static org.bukkit.potion.PotionEffectType.*;

/** ⌛ Error: thieves of effects, abilities, fate and time. */
public final class ErrorPathway {

    private ErrorPathway() {}

    static void steal(com.beyonders.ability.CastCtx c, LivingEntity from, double mult) {
        Location a = from.getLocation().add(0, 1, 0);
        for (PotionEffect e : c.strip(from)) {
            c.p.addPotionEffect(new PotionEffect(e.getType(), (int) (e.getDuration() * mult), e.getAmplifier(), false, true, true));
        }
        for (int i = 0; i < 6; i++) {
            Location q = a.clone().add(Fx.rand(-0.5, 0.5), Fx.rand(-0.5, 0.5), Fx.rand(-0.5, 0.5));
            Fx.streak(q, c.chest(), i % 2 == 0 ? c.c1 : c.c3, 10);
        }
    }

    static void glitch(com.beyonders.ability.CastCtx c, Location l, double r) {
        for (int i = 0; i < 18; i++) {
            Location q = l.clone().add(Fx.rand(-r, r), Fx.rand(-r * 0.5, r), Fx.rand(-r, r));
            Disp.block(q, i % 3 == 0 ? Material.LIGHT_BLUE_STAINED_GLASS : Material.BLUE_STAINED_GLASS, 0.15f, 0.15f, 0.15f, (int) Fx.rand(6, 14));
        }
    }

    public static Pathway build() {
        Pathway w = new Pathway("error", "Error", "⌛",
                Fx.rgb(90, 120, 255), Fx.rgb(20, 16, 60), Fx.rgb(200, 255, 255),
                Material.CLOCK, Material.CLOCK, Acting.CAST,
                "Marauders and swindlers. They steal effects, abilities, fate and time.");

        w.seq(9, "Marauder",
                Passive.of("Light fingers: 5% faster and a 5% chance to slip out of hits.").speed(0.05).flag(Flag.DODGE, 0.05),
                "Pilfer", 25, 15,
                "Steal every good potion effect from a target within 15 blocks. If they have none, steal 3 health instead.",
                c -> {
                    LivingEntity t = c.aim(15);
                    if (t == null) return c.fail("No target.");
                    boolean any = false;
                    for (PotionEffect e : t.getActivePotionEffects()) if (!com.beyonders.ability.CastCtx.isBad(e.getType())) any = true;
                    if (any) steal(c, t, 1);
                    else { c.hit(t, 3); c.heal(c.p, 3); }
                    c.marker(t, "✋");
                    glitch(c, t.getLocation().add(0, 1, 0), 0.6);
                    c.sound("entity.item.pickup:1:0.6, entity.illusioner.mirror_move:0.6:1.8, block.chain.hit:0.6:1.6");
                    return true;
                });

        w.seq(8, "Swindler",
                Passive.of("A silver tongue: Hero of the Village I.").eff(HERO_OF_THE_VILLAGE, 0),
                "Deceive", 20, 20,
                "Lie to a target within 15 blocks. They reel with Nausea and Slowness II, and a player drops their grip on the item they hold.",
                c -> {
                    LivingEntity t = c.aim(15);
                    if (t == null) return c.fail("No target.");
                    c.eff(t, NAUSEA, 5, 0);
                    c.eff(t, SLOWNESS, 4, 1);
                    if (t instanceof Player tp) tp.getInventory().setHeldItemSlot(ThreadLocalRandom.current().nextInt(9));
                    c.marker(t, "?");
                    Fx.helix(c.chest(), t.getLocation().add(0, 1, 0), 0.3, 3, c.c1, c.c3, 0.8f);
                    c.sound("entity.villager.no:1:0.6, entity.illusioner.cast_spell:0.8:1.6");
                    return true;
                });

        w.seq(7, "Cryptologist",
                Passive.of("You decode what hides: Spirit Vision.").flag(Flag.SPIRIT_VISION),
                "Decrypt", 30, 25,
                "Decrypt a target within 30 blocks. They glow, take 25% more damage from you for 10 seconds, and you learn their secrets.",
                c -> {
                    LivingEntity t = c.aim(30);
                    if (t == null) return c.fail("No target.");
                    c.mark(t, 10);
                    c.eff(t, GLOWING, 10, 0);
                    Location h = t.getLocation().add(0, t.getHeight() + 0.4, 0);
                    String[] runes = {"ᚠ", "ᚢ", "ᚦ", "ᚨ", "ᚱ", "ᚲ"};
                    for (int i = 0; i < 6; i++) {
                        double a = Math.PI * 2 * i / 6;
                        Disp.text(h.clone().add(Math.cos(a) * 0.8, 0, Math.sin(a) * 0.8), c.hex + runes[i], 0.9f, 40);
                    }
                    String info = "&7" + Txt.small("hp") + " &f" + (int) t.getHealth();
                    if (t instanceof Player tp) {
                        BeyonderData td = c.svc().data(tp);
                        info += td.isBeyonder() ? " &8· " + td.path().hex + td.path().get(td.seq).name() + " &8(" + td.seq + ")" : " &8· &7ordinary";
                    }
                    c.bar(c.hex + "&l⌛ &f" + t.getName() + " &8· " + info);
                    c.sound("block.note_block.bit:1:1.4, block.note_block.bit:1:1.8, ui.cartography_table.take_result:1:1.2");
                    return true;
                });

        w.seq(6, "Prometheus",
                Passive.of("Stolen fire: Fire Resistance.").eff(FIRE_RESISTANCE, 0),
                "Steal Fire", 60, 40,
                "Steal an ability from a Beyonder within 20 blocks. Their ability goes on a 30 second cooldown and you cast it at once.",
                c -> {
                    LivingEntity t = c.aim(20);
                    if (!(t instanceof Player tp)) return c.fail("No Beyonder in sight.");
                    BeyonderData td = c.svc().data(tp);
                    List<Ability> owned = new ArrayList<>();
                    for (String id : td.slots) {
                        Ability a = Pathways.ability(id);
                        if (a != null) owned.add(a);
                    }
                    if (!td.isBeyonder() || owned.isEmpty()) return c.fail("They have nothing to steal.");
                    Ability a = owned.get(ThreadLocalRandom.current().nextInt(owned.size()));
                    td.cooldowns.merge(a.id, System.currentTimeMillis() + 30000, Math::max);
                    Location from = tp.getLocation().add(0, 1.2, 0);
                    Disp.text(from.clone().add(0, 1, 0), a.path.hex + "&l" + Txt.small(a.name), 0.9f, 30);
                    Fx.p(from, Particle.FLAME, 12, 0.3, 0.05);
                    Fx.streak(from, c.chest(), Fx.rgb(255, 160, 60), 8);
                    c.sound("entity.blaze.shoot:0.8:1.4, entity.item.pickup:1:0.5");
                    c.bar(c.hex + "&l⌛ " + Txt.small("stolen") + " &8· " + a.path.hex + Txt.small(a.name));
                    return c.plugin().abilities().cast(c.p, a, true) || true;
                });

        w.seq(5, "Dream Stealer",
                Passive.of("You wake clear: you can never be blinded.").flag(Flag.DARK_RESIST),
                "Steal Intent", 40, 40,
                "Steal what a target within 20 blocks meant to do. They are silenced and weakened for 4 seconds and take 3 damage.",
                c -> {
                    LivingEntity t = c.aim(20);
                    if (t == null) return c.fail("No target.");
                    c.silence(t, 4);
                    c.eff(t, WEAKNESS, 4, 1);
                    c.hit(t, 3);
                    Location h = t.getLocation().add(0, t.getHeight(), 0);
                    for (int i = 0; i < 5; i++) Fx.streak(h.clone().add(Fx.rand(-0.4, 0.4), Fx.rand(0, 0.5), Fx.rand(-0.4, 0.4)), c.chest(), c.c3, 14);
                    Fx.p(h, Particle.WITCH, 10, 0.3, 0.05);
                    c.sound("entity.allay.item_taken:1:0.5, block.respawn_anchor.deplete:0.6:1.6");
                    return true;
                });

        w.seq(4, "Parasite",
                Passive.of("You feed on others: heal 10% of melee damage you deal.").flag(Flag.LIFESTEAL, 0.1),
                "Parasitize", 70, 50,
                "Burrow into a creature within 10 blocks for 8 seconds. You are invisible and cannot be hurt. If it is an enemy, you drain 1.5 health a second. Sneak to leave.",
                c -> {
                    LivingEntity t = c.aim(10);
                    if (t == null) t = c.aimAlly(10);
                    if (t == null) return c.fail("No host.");
                    LivingEntity host = t;
                    boolean foe = c.enemy(host);
                    c.immune(8);
                    c.hide(8);
                    c.self(INVISIBILITY, 8, 0);
                    c.sound("entity.silverfish.ambient:1:0.5, block.honey_block.slide:1:0.6");
                    Fx.repeat(80, 2, i -> {
                        if (!c.p.isOnline() || !host.isValid() || host.isDead() || (i > 4 && c.p.isSneaking())) {
                            c.d.clear("immune");
                            c.svc().forceUnhide(c.p);
                            c.p.removePotionEffect(INVISIBILITY);
                            Fx.burst(c.chest(), c.c1, c.c2, 10, 1.2);
                            throw new Fx.Stop();
                        }
                        Location l = host.getLocation().add(host.getLocation().getDirection().setY(0).multiply(-0.4));
                        l.setYaw(c.feet().getYaw());
                        l.setPitch(c.feet().getPitch());
                        c.p.teleport(l);
                        if (i % 5 == 0) Fx.ring(host.getLocation().add(0, 1, 0), 0.6, 8, c.c1, c.c2, 0.7f);
                        if (foe && i % 10 == 0) { c.hit(host, 1.5); c.heal(c.p, 1.5); }
                    });
                    return true;
                });

        w.seq(3, "Mentor of Deceit",
                Passive.of("Nothing surprises you: Danger Sense and a 10% chance to dodge hits.").flag(Flag.DANGER_SENSE).flag(Flag.DODGE, 0.1),
                "Rule Bending", 90, 60,
                "For 8 seconds half the damage you take is passed on to the nearest enemy.",
                c -> {
                    c.state("deceit", 8);
                    glitch(c, c.chest(), 1.2);
                    Fx.repeat(16, 10, i -> {
                        if (!c.p.isOnline()) throw new Fx.Stop();
                        Fx.hoop(c.chest(), new Vector(0, 1, 0), 1, 16, c.c1, c.c2, 0.9f);
                    });
                    c.sound("block.respawn_anchor.charge:1:1.4, entity.illusioner.prepare_mirror:1:0.8");
                    return true;
                });

        w.seq(2, "Trojan Horse of Destiny",
                Passive.of("Fate's stowaway: Resistance I and +3 Luck.").eff(RESISTANCE, 0).attr(Attribute.LUCK, 3),
                "Destiny Theft", 120, 90,
                "Steal the destiny of a target within 20 blocks. 8 damage, you take their effects at double length, and if they are healthier than you, you swap health.",
                c -> {
                    LivingEntity t = c.aim(20);
                    if (t == null) return c.fail("No target.");
                    steal(c, t, 2);
                    c.hit(t, 8);
                    AttributeInstance ta = t.getAttribute(Attribute.MAX_HEALTH), pa = c.p.getAttribute(Attribute.MAX_HEALTH);
                    if (ta != null && pa != null && !t.isDead()) {
                        double tp = t.getHealth() / ta.getValue(), pp = c.p.getHealth() / pa.getValue();
                        if (tp > pp) {
                            t.setHealth(Math.max(1, pp * ta.getValue()));
                            c.p.setHealth(Math.min(pa.getValue(), tp * pa.getValue()));
                        }
                    }
                    Fx.helix(c.chest(), t.getLocation().add(0, 1, 0), 0.6, 4, c.c1, c.c3, 1.1f);
                    glitch(c, t.getLocation().add(0, 1, 0), 1);
                    c.sound("entity.evoker.cast_spell:1:0.6, block.beacon.deactivate:0.8:1.6");
                    return true;
                });

        w.seq(1, "Worm of Time",
                Passive.of("Time bends for you: Speed I and Haste II.").eff(SPEED, 0).eff(HASTE, 1),
                "Time Theft", 120, 100,
                "Steal 3 seconds from everyone within 10 blocks. They freeze while you get Speed III and Haste III.",
                c -> {
                    Location at = c.chest();
                    var clock = c.glyph(at.clone().add(0, 1.6, 0), "⌛", 3f, 60);
                    Disp.spin(clock, 360, 60);
                    Color gray = Fx.rgb(160, 160, 170);
                    for (LivingEntity t : c.enemies(c.feet(), 10)) {
                        c.stun(t, 3);
                        Fx.sphere(t.getLocation().add(0, 1, 0), 0.9, 24, gray, c.c2, 1f);
                        c.marker(t, "⌛");
                    }
                    c.self(SPEED, 6, 2);
                    c.self(HASTE, 6, 2);
                    Fx.shockwave(c.feet().add(0, 0.1, 0), 10, 12, c.c3, gray);
                    c.sound("block.bell.use:1:0.5, block.beacon.deactivate:1:0.5, entity.warden.heartbeat:1:0.5");
                    return true;
                });

        w.seq(0, "Error",
                Passive.of("You are the flaw in the rules: you survive one killing blow every 5 minutes and dodge 15% of hits.")
                        .flag(Flag.UNDYING).flag(Flag.DODGE, 0.15),
                "Loophole", 600, 0,
                "Find the loophole. Every cooldown resets, your spirituality fills, and nothing can hurt you for 10 seconds.",
                c -> {
                    c.plugin().abilities().resetCooldowns(c.d);
                    c.d.spirit = c.d.maxSpirit();
                    c.immune(10);
                    glitch(c, c.chest(), 2);
                    Fx.pillar(c.feet(), 5, 1.5, c.c3, c.c1);
                    c.glyph(c.eye().add(0, 1, 0), "⌛", 2.6f, 40);
                    c.sound("block.end_portal.spawn:0.6:2, block.beacon.activate:1:2, entity.player.levelup:1:0.5");
                    return true;
                });

        return w;
    }
}
