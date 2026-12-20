package com.beyonders.listen;

import com.beyonders.BeyondersPlugin;
import com.beyonders.core.BeyonderService;
import com.beyonders.data.BeyonderData;
import com.beyonders.path.Acting;
import com.beyonders.path.Flag;
import com.beyonders.path.Pathway;
import io.papermc.paper.event.player.PlayerTradeEvent;
import org.bukkit.Location;
import org.bukkit.block.data.Ageable;
import org.bukkit.entity.Enemy;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.enchantment.EnchantItemEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.inventory.BrewEvent;
import org.bukkit.event.inventory.CraftItemEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.PlayerExpChangeEvent;
import org.bukkit.event.player.PlayerFishEvent;
import org.bukkit.event.player.PlayerMoveEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Digestion: each pathway "acts" its role to digest the potion. */
public final class ActingListener implements Listener {

    private final BeyondersPlugin plugin;
    private final BeyonderService svc;
    private final Map<Location, UUID> brewers = new HashMap<>();

    public ActingListener(BeyondersPlugin plugin) {
        this.plugin = plugin;
        this.svc = plugin.service();
    }

    private boolean acts(Player p, Acting a) {
        BeyonderData d = svc.data(p);
        Pathway path = d.path();
        return d.isBeyonder() && path != null && path.acting == a;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onKill(EntityDeathEvent e) {
        LivingEntity v = e.getEntity();
        Player k = v.getKiller();
        if (k == null || k == v || plugin.summons().isSummon(v)) return;
        if (v instanceof Player) {
            svc.digest(k, Acting.KILL_PLAYER, 25);
            return;
        }
        if (v instanceof Enemy) svc.digest(k, Acting.KILL_HOSTILE, 3);
        if (BeyonderService.isUndead(v)) svc.digest(k, Acting.KILL_UNDEAD, 4);
        svc.digest(k, Acting.KILL_ANY, 2);
    }

    @EventHandler(ignoreCancelled = true)
    public void onMove(PlayerMoveEvent e) {
        Location f = e.getFrom(), t = e.getTo();
        if (f.getBlockX() == t.getBlockX() && f.getBlockZ() == t.getBlockZ()) return;
        Player p = e.getPlayer();
        if (!acts(p, Acting.TRAVEL)) return;
        BeyonderData d = svc.data(p);
        double dx = t.getX() - f.getX(), dz = t.getZ() - f.getZ();
        double dist = Math.sqrt(dx * dx + dz * dz);
        if (dist > 3) return;
        d.travelled += dist;
        if (d.travelled >= 50) {
            d.travelled -= 50;
            svc.digest(p, Acting.TRAVEL, 1.2);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onEnchant(EnchantItemEvent e) { svc.digest(e.getEnchanter(), Acting.ENCHANT, 6); }

    @EventHandler(ignoreCancelled = true)
    public void onCraft(CraftItemEvent e) {
        if (e.getWhoClicked() instanceof Player p) svc.digest(p, Acting.CRAFT, e.isShiftClick() ? 3 : 1);
    }

    @EventHandler(ignoreCancelled = true)
    public void onFish(PlayerFishEvent e) {
        if (e.getState() == PlayerFishEvent.State.CAUGHT_FISH) svc.digest(e.getPlayer(), Acting.FISH, 4);
    }

    @EventHandler(ignoreCancelled = true)
    public void onHarvest(BlockBreakEvent e) {
        if (e.getBlock().getBlockData() instanceof Ageable a && a.getAge() >= a.getMaximumAge()) {
            svc.digest(e.getPlayer(), Acting.FARM, 0.6);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onOpen(InventoryOpenEvent e) {
        if (e.getInventory().getType() == InventoryType.BREWING && e.getInventory().getLocation() != null
                && e.getPlayer() instanceof Player p) {
            brewers.put(e.getInventory().getLocation().getBlock().getLocation(), p.getUniqueId());
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onBrew(BrewEvent e) {
        UUID id = brewers.get(e.getBlock().getLocation());
        if (id == null) return;
        Player p = plugin.getServer().getPlayer(id);
        if (p != null && p.getWorld() == e.getBlock().getWorld() && p.getLocation().distanceSquared(e.getBlock().getLocation()) < 400) {
            svc.digest(p, Acting.BREW, 5);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onTrade(PlayerTradeEvent e) { svc.digest(e.getPlayer(), Acting.TRADE, 4); }

    @EventHandler(ignoreCancelled = true)
    public void onXp(PlayerExpChangeEvent e) {
        if (e.getAmount() <= 0) return;
        Player p = e.getPlayer();
        double boost = svc.flag(p, Flag.XP_BOOST);
        if (boost > 0) e.setAmount((int) Math.round(e.getAmount() * (1 + boost)));
        svc.digest(p, Acting.XP, e.getAmount() * 0.2);
    }
}
