package com.beyonders.util;

import org.bukkit.NamespacedKey;
import org.bukkit.plugin.Plugin;

public final class Keys {
    public static NamespacedKey TYPE, PATH, SEQ;
    private static Plugin plugin;

    private Keys() {}

    public static void init(Plugin p) {
        plugin = p;
        TYPE = new NamespacedKey(p, "type");
        PATH = new NamespacedKey(p, "path");
        SEQ = new NamespacedKey(p, "seq");
    }

    public static NamespacedKey of(String key) {
        return new NamespacedKey(plugin, key);
    }
}
