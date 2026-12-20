package com.beyonders;

import com.beyonders.ability.AbilityService;
import com.beyonders.cmd.BeyonderCommand;
import com.beyonders.core.BeyonderService;
import com.beyonders.core.Summons;
import com.beyonders.core.Updater;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import com.beyonders.data.DataStore;
import com.beyonders.fx.Disp;
import com.beyonders.fx.Fx;
import com.beyonders.gui.Menus;
import com.beyonders.listen.ActingListener;
import com.beyonders.listen.CombatListener;
import com.beyonders.listen.CoreListener;
import com.beyonders.listen.LootListener;
import com.beyonders.path.Pathways;
import com.beyonders.util.Keys;
import org.bukkit.Bukkit;
import org.bukkit.command.PluginCommand;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

public final class BeyondersPlugin extends JavaPlugin {

    private DataStore store;
    private BeyonderService service;
    private AbilityService abilities;
    private Summons summons;
    private Menus menus;
    private Updater updater;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        Fx.init(this);
        Keys.init(this);
        Pathways.registerAll();

        store = new DataStore(this);
        summons = new Summons(this);
        service = new BeyonderService(this, store);
        abilities = new AbilityService(this, service);
        menus = new Menus(this);

        Disp.cleanupAll();

        var pm = Bukkit.getPluginManager();
        pm.registerEvents(new CoreListener(this), this);
        pm.registerEvents(new CombatListener(this), this);
        pm.registerEvents(new ActingListener(this), this);
        pm.registerEvents(new LootListener(this), this);
        pm.registerEvents(menus, this);

        BeyonderCommand bc = new BeyonderCommand(this);
        PluginCommand c = getCommand("beyonder");
        if (c != null) { c.setExecutor(bc); c.setTabCompleter(bc); }
        for (int i = 1; i <= 5; i++) {
            int slot = i - 1;
            PluginCommand ac = getCommand("a" + i);
            if (ac != null) ac.setExecutor((s, cmd, l, a) -> {
                if (s instanceof Player p) abilities.castSlot(p, slot);
                return true;
            });
        }

        Bukkit.getScheduler().runTaskTimer(this, service::tickSecond, 20L, 20L);
        Bukkit.getScheduler().runTaskTimer(this, service::tickHud, 10L, 10L);
        Bukkit.getScheduler().runTaskTimer(this, summons::tick, 10L, 10L);
        Bukkit.getScheduler().runTaskTimer(this, store::saveAll, 20L * 300, 20L * 300);

        for (Player p : Bukkit.getOnlinePlayers()) service.onJoin(p);
        getLogger().info("Loaded " + Pathways.all().size() + " pathways.");

        updater = new Updater(this, getFile());
        pm.registerEvents(new Listener() {
            @EventHandler
            public void onJoin(PlayerJoinEvent e) {
                Player p = e.getPlayer();
                Bukkit.getScheduler().runTaskLater(BeyondersPlugin.this, () -> { if (p.isOnline()) updater.notifyJoin(p); }, 60L);
            }
        }, this);
        updater.checkOnStart();
    }

    @Override
    public void onDisable() {
        if (service != null) service.shutdown();
        if (summons != null) summons.removeAll();
        Disp.cleanupAll();
    }

    public DataStore store() { return store; }
    public BeyonderService service() { return service; }
    public AbilityService abilities() { return abilities; }
    public Summons summons() { return summons; }
    public Menus menus() { return menus; }
    public Updater updater() { return updater; }
}
