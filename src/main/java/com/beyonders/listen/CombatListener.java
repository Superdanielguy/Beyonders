package com.beyonders.listen;

import com.beyonders.BeyondersPlugin;
import com.beyonders.core.BeyonderService;
import com.beyonders.data.BeyonderData;
import com.beyonders.fx.Disp;
import com.beyonders.fx.Fx;
import com.beyonders.path.Acting;
import com.beyonders.path.Flag;
import com.beyonders.path.Pathway;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityTargetLivingEntityEvent;
import org.bukkit.event.entity.EntityToggleGlideEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.event.player.PlayerToggleFlightEvent;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

import java.util.UUID;

/** Passive flags and timed states that change combat. */
public final class CombatListener implements Listener {

    private final BeyondersPlugin plugin;
    private final BeyonderService svc;

    public CombatListener(BeyondersPlugin plugin) {
        this.plugin = plugin;
        this.svc = plugin.service();
    }

    private static Player attacker(Entity damager) {
        if (damager instanceof Player p) return p;
        if (damager instanceof Projectile pr && pr.getShooter() instanceof Player s) return s;
        return null;
    }

    // ------------------------------------------ INCOMING ------------------------------------------ //

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onHurt(EntityDamageEvent e) {
        if (!(e.getEntity() instanceof Player p)) return;
        BeyonderData d = svc.data(p);
        if (d.has("immune")) { e.setCancelled(true); return; }
        switch (e.getCause()) {
            case FALL -> {
                if (svc.flag(p, Flag.NO_FALL) > 0 || d.has("nofall")) { e.setCancelled(true); return; }
                double r = svc.flag(p, Flag.FALL_REDUCE);
                if (r > 0) e.setDamage(e.getDamage() * (1 - Math.min(1, r)));
            }
            case FIRE, FIRE_TICK, LAVA, HOT_FLOOR, CAMPFIRE -> {
                if (svc.flag(p, Flag.FIRE_IMMUNE) > 0) { e.setCancelled(true); p.setFireTicks(0); return; }
            }
            case LIGHTNING -> {
                if (svc.flag(p, Flag.LIGHTNING_IMMUNE) > 0) { e.setCancelled(true); return; }
            }
            default -> {}
        }
        if (!d.isBeyonder()) return;
        Pathway path = d.path();

        if (d.has("lunacy")) e.setDamage(e.getDamage() * 1.2);

        boolean physical = e.getCause() == EntityDamageEvent.DamageCause.ENTITY_ATTACK
                || e.getCause() == EntityDamageEvent.DamageCause.ENTITY_SWEEP_ATTACK
                || e.getCause() == EntityDamageEvent.DamageCause.PROJECTILE;
        Entity damager = e instanceof EntityDamageByEntityEvent ed ? ed.getDamager() : null;
        Entity source = damager instanceof Projectile pr && pr.getShooter() instanceof Entity sh ? sh : damager;

        if (physical && damager != null && !svc.abilityHitting) {
            if (d.has("substitute")) {
                e.setCancelled(true);
                d.clear("substitute");
                substitute(p, path);
                return;
            }
            if (d.has("foresight")) {
                e.setCancelled(true);
                dodgeFx(p, path);
                return;
            }
            int pre = d.count("premonition");
            if (pre > 0) {
                d.count("premonition", pre - 1);
                if (Fx.chance(0.6)) { e.setCancelled(true); dodgeFx(p, path); return; }
            }
            double dodge = svc.flag(p, Flag.DODGE);
            if (dodge > 0 && Fx.chance(dodge)) { e.setCancelled(true); dodgeFx(p, path); return; }

            double thorns = svc.flag(p, Flag.THORNS) + (d.has("thorns") ? 4 : 0);
            if (thorns > 0 && source instanceof LivingEntity le && le != p) {
                svc.damage(p, le, thorns, false, null);
                Fx.p(le.getLocation().add(0, 1, 0), Particle.CRIT, 8, 0.3, 0.2);
            }
        }

        if (d.has("loophole")) { e.setDamage(e.getDamage() * 0.5); d.clear("loophole"); }

        if (d.has("deceit") && !svc.abilityHitting) {
            LivingEntity near = null;
            double best = 100;
            for (Entity n : p.getNearbyEntities(10, 6, 10)) {
                if (!(n instanceof LivingEntity le) || !svc.isEnemy(p, le)) continue;
                double dd = n.getLocation().distanceSquared(p.getLocation());
                if (dd < best) { best = dd; near = le; }
            }
            if (near != null) {
                double half = e.getDamage() * 0.5;
                e.setDamage(half);
                LivingEntity t = near;
                Fx.later(1, () -> svc.damage(p, t, half, false, null));
                if (path != null) Fx.line(p.getLocation().add(0, 1, 0), near.getLocation().add(0, 1, 0), 0.3, path.c1, path.c2, 1f);
            }
        }

        if (source != null && source != p) d.combatUntil = System.currentTimeMillis() + 15000;

        // cheat death
        if (svc.flag(p, Flag.UNDYING) > 0 && e.getFinalDamage() >= p.getHealth() && System.currentTimeMillis() >= d.cheatDeathReady) {
            e.setCancelled(true);
            d.cheatDeathReady = System.currentTimeMillis() + 300_000;
            AttributeInstance mh = p.getAttribute(Attribute.MAX_HEALTH);
            p.setHealth(Math.min(mh == null ? 20 : mh.getValue(), 8));
            p.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, 60, 2, false, false, true));
            if (path != null) {
                Fx.flash(p.getLocation().add(0, 1, 0), path.c1, path.c2);
                Disp.text(p.getLocation().add(0, 2.6, 0), path.hex + "&l✟", 2.2f, 30);
            }
            Fx.sounds(p.getLocation(), "item.totem.use:0.7:0.7, entity.wither.ambient:0.5:1.6");
            svc.bar(p, "&5✟ " + "ᴜɴᴅʏɪɴɢ &8· &7You refused to die.");
            return;
        }

        svc.digest(p, Acting.TAKE_DAMAGE, e.getFinalDamage() * 0.15);
    }

    private void dodgeFx(Player p, Pathway path) {
        Location l = p.getLocation().add(0, 1, 0);
        Color a = path == null ? Color.WHITE : path.c1, b = path == null ? Color.GRAY : path.c2;
        Fx.burst(l, a, b, 8, 1.2);
        Fx.sound(l, "entity.breeze.deflect", 0.7f, 1.4f);
        Vector side = p.getLocation().getDirection().setY(0).crossProduct(new Vector(0, 1, 0));
        if (side.lengthSquared() > 0.01) p.setVelocity(side.normalize().multiply(Fx.chance(0.5) ? 0.5 : -0.5).setY(0.15));
        svc.bar(p, "&7" + "ᴅᴏᴅɢᴇᴅ");
    }

    /** Paper Substitute: leave paper behind and appear a few blocks back. */
    private void substitute(Player p, Pathway path) {
        Location from = p.getLocation();
        Vector back = from.getDirection().setY(0).normalize().multiply(-7);
        Location to = from.clone().add(back);
        for (int up = 0; up <= 3; up++) {
            Location q = to.clone().add(0, up, 0);
            if (!q.getBlock().getType().isSolid() && !q.clone().add(0, 1, 0).getBlock().getType().isSolid()) {
                p.teleport(q);
                break;
            }
        }
        Location m = from.clone().add(0, 1, 0);
        for (int i = 0; i < 10; i++) {
            var it = Disp.item(m.clone().add(Fx.rand(-0.4, 0.4), Fx.rand(-0.6, 0.6), Fx.rand(-0.4, 0.4)), Material.PAPER, 0.5f, 26);
            Disp.drift(it, new Vector(Fx.rand(-1, 1), Fx.rand(0.2, 1.2), Fx.rand(-1, 1)), 22);
        }
        Fx.p(m, Particle.POOF, 14, 0.3, 0.05);
        if (path != null) Fx.burst(p.getLocation().add(0, 1, 0), path.c1, path.c2, 10, 1.5);
        Fx.sounds(from, "item.book.page_turn:1:1.4, entity.illusioner.mirror_move:0.8:1.2");
        svc.bar(p, "&f" + "ᴘᴀᴘᴇʀ ꜱᴜʙꜱᴛɪᴛᴜᴛᴇ");
    }

    // ------------------------------------------ OUTGOING ------------------------------------------ //

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onHit(EntityDamageByEntityEvent e) {
        if (svc.abilityHitting) return;
        Player a = attacker(e.getDamager());
        if (a == null || !(e.getEntity() instanceof LivingEntity t) || t == a) return;
        BeyonderData d = svc.data(a);
        if (!d.isBeyonder()) return;
        Pathway path = d.path();
        boolean melee = e.getCause() == EntityDamageEvent.DamageCause.ENTITY_ATTACK
                || e.getCause() == EntityDamageEvent.DamageCause.ENTITY_SWEEP_ATTACK;
        double dmg = e.getDamage() * svc.outMult(a, t);
        if (melee) {
            dmg += svc.flag(a, Flag.MELEE_BONUS);
            Location hl = t.getLocation().add(0, t.getHeight() * 0.6, 0);
            if (d.has("glory")) {
                d.clear("glory");
                dmg += 20;
                if (path != null) { Fx.shockwave(t.getLocation().add(0, 0.1, 0), 5, 10, path.c1, path.c2); Fx.flash(hl, path.c1, path.c2); }
                Fx.sounds(hl, "item.mace.smash_ground_heavy:1:0.8, entity.generic.explode:0.6:1.2");
            }
            if (d.has("arcane")) {
                d.clear("arcane");
                dmg += 8;
                if (path != null) Fx.burst(hl, path.c1, path.c2, 14, 2);
                Fx.sound(hl, "entity.illusioner.cast_spell", 0.8f, 1.6f);
            }
            int butcher = d.count("butcher");
            if (butcher > 0) {
                d.count("butcher", butcher - 1);
                dmg += 5;
                t.addPotionEffect(new PotionEffect(PotionEffectType.WITHER, 60, 1));
                Fx.blockBits(hl, Material.REDSTONE_BLOCK, 14, 0.3);
            }
            int weak = d.count("weakpoint");
            if (weak > 0) {
                d.count("weakpoint", weak - 1);
                dmg += 4;
                Fx.p(hl, Particle.ENCHANTED_HIT, 12, 0.3, 0.2);
            }
            if (d.has("discipline")) {
                t.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 40, 1));
                if (t instanceof Player tp) svc.data(tp).set("silenced", 1);
            }
            if (d.has("winner")) {
                int st = d.count("winStack");
                dmg += st;
                d.count("winStack", Math.min(10, st + 1));
            }
            if (d.has("frost")) {
                t.setFreezeTicks(Math.min(300, t.getFreezeTicks() + 60));
                t.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 40, 0));
            }
            svc.digest(a, Acting.MELEE_HITS, 0.4);
        }
        e.setDamage(dmg);
        double ls = svc.flag(a, Flag.LIFESTEAL) + (d.has("lifesteal") ? 0.25 : 0);
        if (ls > 0 && melee) svc.heal(a, dmg * ls);
        d.combatUntil = System.currentTimeMillis() + 15000;
        if (t instanceof Player) svc.digest(a, Acting.HIT_PLAYERS, 1.5);
    }

    // ------------------------------------------ MOBS ------------------------------------------ //

    @EventHandler(ignoreCancelled = true)
    public void onTarget(EntityTargetLivingEntityEvent e) {
        Entity m = e.getEntity();
        LivingEntity t = e.getTarget();
        if (t == null) return;
        UUID owner = plugin.summons().owner(m);
        if (owner != null) {
            Player o = plugin.getServer().getPlayer(owner);
            if (o == null || !svc.isEnemy(o, t)) e.setCancelled(true);
            return;
        }
        if (t instanceof Player p && BeyonderService.isUndead(m) && svc.flag(p, Flag.UNDEAD_FRIEND) > 0 && !p.equals(lastAttacker(m))) {
            e.setCancelled(true);
        }
    }

    private Player lastAttacker(Entity m) {
        if (m instanceof Mob mob && mob.getLastDamageCause() instanceof EntityDamageByEntityEvent ed) return attacker(ed.getDamager());
        return null;
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onSummonHit(EntityDamageByEntityEvent e) {
        UUID owner = plugin.summons().owner(e.getDamager());
        if (owner == null) return;
        Player o = plugin.getServer().getPlayer(owner);
        if (o == null || !svc.isEnemy(o, e.getEntity())) e.setCancelled(true);
    }

    // ------------------------------------------ PROHIBITIONS ------------------------------------------ //

    @EventHandler(ignoreCancelled = true)
    public void onFly(PlayerToggleFlightEvent e) {
        if (e.isFlying() && svc.data(e.getPlayer()).has("noFlight")) {
            e.setCancelled(true);
            svc.bar(e.getPlayer(), "&cFlight is forbidden here.");
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onGlide(EntityToggleGlideEvent e) {
        if (e.isGliding() && e.getEntity() instanceof Player p && svc.data(p).has("noFlight")) e.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onTeleport(PlayerTeleportEvent e) {
        PlayerTeleportEvent.TeleportCause c = e.getCause();
        if ((c == PlayerTeleportEvent.TeleportCause.ENDER_PEARL || c == PlayerTeleportEvent.TeleportCause.CONSUMABLE_EFFECT)
                && svc.data(e.getPlayer()).has("noTeleport")) {
            e.setCancelled(true);
            svc.bar(e.getPlayer(), "&cTeleporting is forbidden here.");
        }
    }

    /** Ancient Curse: no healing while it lasts. */
    @EventHandler(ignoreCancelled = true)
    public void onRegen(org.bukkit.event.entity.EntityRegainHealthEvent e) {
        if (e.getEntity() instanceof Player p && svc.data(p).has("noHeal")) e.setCancelled(true);
    }
}
