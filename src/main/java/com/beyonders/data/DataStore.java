package com.beyonders.data;

import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** YAML storage: plugins/Beyonders/players/<uuid>.yml and global.yml. */
public final class DataStore {

    private final JavaPlugin plugin;
    private final File dir;
    private final File globalFile;
    private final Map<UUID, BeyonderData> cache = new HashMap<>();
    private final YamlConfiguration global;

    public DataStore(JavaPlugin plugin) {
        this.plugin = plugin;
        this.dir = new File(plugin.getDataFolder(), "players");
        if (!dir.exists()) dir.mkdirs();
        this.globalFile = new File(plugin.getDataFolder(), "global.yml");
        this.global = YamlConfiguration.loadConfiguration(globalFile);
    }

    public BeyonderData get(UUID id) {
        return cache.computeIfAbsent(id, this::load);
    }

    public boolean loaded(UUID id) { return cache.containsKey(id); }

    private BeyonderData load(UUID id) {
        BeyonderData d = new BeyonderData(id);
        File f = new File(dir, id + ".yml");
        if (!f.exists()) return d;
        YamlConfiguration y = YamlConfiguration.loadConfiguration(f);
        d.pathway = y.getString("pathway");
        d.seq = y.getInt("seq", 10);
        d.digestion = y.getDouble("digestion");
        d.sanity = y.getDouble("sanity", 100);
        d.spirit = y.getDouble("spirit", 100);
        d.selected = y.getInt("selected");
        d.keys = y.getBoolean("keys");
        for (String s : y.getStringList("trusted")) {
            try { d.trusted.add(UUID.fromString(s)); } catch (IllegalArgumentException ignored) {}
        }
        List<String> sl = y.getStringList("slots");
        for (int i = 0; i < 5 && i < sl.size(); i++) d.slots[i] = sl.get(i).isEmpty() ? null : sl.get(i);
        return d;
    }

    public void save(BeyonderData d) {
        YamlConfiguration y = new YamlConfiguration();
        y.set("pathway", d.pathway);
        y.set("seq", d.seq);
        y.set("digestion", d.digestion);
        y.set("sanity", d.sanity);
        y.set("spirit", d.spirit);
        y.set("selected", d.selected);
        y.set("keys", d.keys);
        List<String> t = new ArrayList<>();
        d.trusted.forEach(u -> t.add(u.toString()));
        y.set("trusted", t);
        List<String> sl = new ArrayList<>();
        for (String s : d.slots) sl.add(s == null ? "" : s);
        y.set("slots", sl);
        try {
            y.save(new File(dir, d.id + ".yml"));
        } catch (IOException e) {
            plugin.getLogger().warning("Could not save " + d.id + ": " + e.getMessage());
        }
    }

    public void unload(UUID id) {
        BeyonderData d = cache.remove(id);
        if (d != null) save(d);
    }

    public void saveAll() {
        cache.values().forEach(this::save);
        saveGlobal();
    }

    // ------------------------------------------ GLOBAL ------------------------------------------ //

    /** Who holds Sequence 0 of a pathway, or null. */
    public UUID throne(String pathway) {
        String s = global.getString("throne." + pathway);
        if (s == null) return null;
        try { return UUID.fromString(s); } catch (IllegalArgumentException e) { return null; }
    }

    public void throne(String pathway, UUID holder) {
        global.set("throne." + pathway, holder == null ? null : holder.toString());
        saveGlobal();
    }

    private void saveGlobal() {
        try { global.save(globalFile); } catch (IOException e) { plugin.getLogger().warning("Could not save global.yml"); }
    }
}
