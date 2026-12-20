package com.beyonders.ability;

import com.beyonders.BeyondersPlugin;
import com.beyonders.core.BeyonderService;
import com.beyonders.data.BeyonderData;
import com.beyonders.path.Ability;
import com.beyonders.path.Acting;
import com.beyonders.path.Pathway;
import com.beyonders.path.Pathways;
import com.beyonders.util.Txt;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;

/** Casting: checks, cooldowns, spirituality and sanity. */
public final class AbilityService {

    private final BeyondersPlugin plugin;
    private final BeyonderService svc;

    public AbilityService(BeyondersPlugin plugin, BeyonderService svc) {
        this.plugin = plugin;
        this.svc = svc;
    }

    public long cooldownLeft(BeyonderData d, Ability ab) {
        Long t = d.cooldowns.get(ab.id);
        if (t == null) return 0;
        long left = (t - System.currentTimeMillis() + 999) / 1000;
        return Math.max(0, left);
    }

    public void resetCooldowns(BeyonderData d) { d.cooldowns.clear(); }

    /** True if the player owns this ability (it's from their pathway at or above their Sequence). */
    public boolean owns(BeyonderData d, Ability ab) {
        return ab != null && d.isBeyonder() && ab.path.id.equals(d.pathway) && ab.seq >= d.seq;
    }

    public void castSlot(Player p, int slot) {
        BeyonderData d = svc.data(p);
        if (!d.isBeyonder()) { svc.bar(p, "&cYou are not a Beyonder. &8· &7/beyonder"); return; }
        Ability ab = Pathways.ability(d.slots[slot]);
        if (ab == null || !owns(d, ab)) { svc.bar(p, "&cNothing in slot " + (slot + 1) + ". &8· &7/beyonder"); return; }
        cast(p, ab, false);
    }

    /** Cast an ability. borrowed = cast through another ability (Scribe, Polymath...): no checks, no cost. */
    public boolean cast(Player p, Ability ab, boolean borrowed) {
        BeyonderData d = svc.data(p);
        if (p.getGameMode() == GameMode.SPECTATOR || p.isDead()) return false;
        if (!borrowed) {
            if (d.has("silenced")) { svc.bar(p, "&cSilenced &8· &7" + (d.left("silenced") / 1000 + 1) + "s"); return false; }
            if (svc.isStunned(p)) { svc.bar(p, "&cStunned."); return false; }
            long left = cooldownLeft(d, ab);
            if (left > 0) {
                svc.bar(p, ab.path.hex + "&l" + Txt.small(ab.name) + " &8· &7" + Txt.time(left));
                return false;
            }
        }
        Pathway own = d.path();
        int baseSeq = borrowed && own != null ? Math.min(ab.seq, d.seq) : ab.seq;
        double pow = 1 + Math.max(0, baseSeq - d.seq) * 0.1;
        CastCtx c = new CastCtx(plugin, svc, p, d, ab, pow);
        boolean ok;
        try {
            ok = ab.cast.run(c);
        } catch (Exception ex) {
            plugin.getLogger().warning("Ability " + ab.id + " failed: " + ex);
            ex.printStackTrace();
            return false;
        }
        if (!ok || borrowed) return ok;

        d.cooldowns.put(ab.id, System.currentTimeMillis() + ab.cooldown * 1000L);
        if (d.spirit >= ab.cost) {
            d.spirit -= ab.cost;
        } else {
            double over = ab.cost - d.spirit;
            d.spirit = 0;
            svc.sanity(p, -over * 0.4);
            svc.bar(p, "&5Out of spirituality. &8· &cSanity -" + (int) Math.ceil(over * 0.4));
            p.playSound(p.getLocation(), "entity.warden.heartbeat", 1f, 1.2f);
        }
        // high-Sequence power wears on the mind
        if (ab.seq <= 2) svc.sanity(p, -1.5);
        svc.digest(p, Acting.CAST, 1.5);
        if (own != null && own.acting == Acting.CAST_SEEN) {
            for (Player o : p.getWorld().getPlayers()) {
                if (o != p && o.getLocation().distanceSquared(p.getLocation()) < 24 * 24) {
                    svc.digest(p, Acting.CAST_SEEN, 4);
                    break;
                }
            }
        }
        return true;
    }
}
