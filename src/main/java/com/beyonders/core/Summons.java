package com.beyonders.core;

import com.beyonders.BeyondersPlugin;
import com.beyonders.fx.Fx;
import org.bukkit.Bukkit;
import org.bukkit.Particle;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/** Mobs that fight for a player: summons and charmed/bribed mobs. */
public final class Summons {

    private record Bound(UUID owner, long until, boolean remove) {}

    private final BeyondersPlugin plugin;
    private final Map<UUID, Bound> bound = new HashMap<>();

    public Summons(BeyondersPlugin plugin) { this.plugin = plugin; }

    /** A summon: removed when its time is up. */
    public void add(Mob m, Player owner, double sec) {
        bound.put(m.getUniqueId(), new Bound(owner.getUniqueId(), System.currentTimeMillis() + (long) (sec * 1000), true));
        m.addScoreboardTag("beyondersSummon");
        m.setPersistent(false);
        m.setRemoveWhenFarAway(false);
        m.setTarget(null);
    }

    /** A charmed mob: fights for you for a while, then goes back to normal. */
    public void charm(Mob m, Player owner, double sec) {
        bound.put(m.getUniqueId(), new Bound(owner.getUniqueId(), System.currentTimeMillis() + (long) (sec * 1000), false));
        m.setTarget(null);
    }

    public UUID owner(Entity e) {
        Bound b = bound.get(e.getUniqueId());
        if (b == null) return null;
        if (b.until < System.currentTimeMillis()) return null;
        return b.owner;
    }

    public boolean isSummon(Entity e) { return e.getScoreboardTags().contains("beyondersSummon"); }

    /** Every 10 ticks: expire, retarget, keep near owner. */
    public void tick() {
        long now = System.currentTimeMillis();
        Iterator<Map.Entry<UUID, Bound>> it = bound.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, Bound> en = it.next();
            Entity e = Bukkit.getEntity(en.getKey());
            Bound b = en.getValue();
            Player owner = Bukkit.getPlayer(b.owner);
            if (e == null || !e.isValid()) { it.remove(); continue; }
            if (b.until < now || owner == null || owner.isDead() || owner.getWorld() != e.getWorld()) {
                it.remove();
                if (b.remove) {
                    Fx.p(e.getLocation().add(0, 1, 0), Particle.POOF, 12, 0.3, 0.05);
                    Fx.p(e.getLocation().add(0, 1, 0), Particle.SOUL, 5, 0.3, 0.03);
                    e.remove();
                } else if (e instanceof Mob m) {
                    m.setTarget(null);
                }
                continue;
            }
            if (!(e instanceof Mob m)) continue;
            if (b.remove && e.getLocation().distanceSquared(owner.getLocation()) > 30 * 30) {
                m.teleport(owner.getLocation());
            }
            LivingEntity t = m.getTarget();
            if (t == null || t.isDead() || !plugin.service().isEnemy(owner, t)) {
                LivingEntity best = null;
                double bd = 20 * 20;
                for (Entity n : m.getNearbyEntities(20, 10, 20)) {
                    if (!(n instanceof LivingEntity le) || n == m) continue;
                    if (!plugin.service().isEnemy(owner, le)) continue;
                    double d = n.getLocation().distanceSquared(m.getLocation());
                    if (d < bd) { bd = d; best = le; }
                }
                m.setTarget(best);
            }
        }
    }

    public void removeAll() {
        for (UUID id : bound.keySet()) {
            Entity e = Bukkit.getEntity(id);
            if (e != null && isSummon(e)) e.remove();
        }
        bound.clear();
    }
}
