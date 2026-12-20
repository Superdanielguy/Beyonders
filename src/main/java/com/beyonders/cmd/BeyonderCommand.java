package com.beyonders.cmd;

import com.beyonders.BeyondersPlugin;
import com.beyonders.core.BeyonderService;
import com.beyonders.core.Items;
import com.beyonders.data.BeyonderData;
import com.beyonders.path.Pathway;
import com.beyonders.path.Pathways;
import com.beyonders.util.Txt;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class BeyonderCommand implements TabExecutor {

    private static final List<String> PLAYER_SUBS = List.of("menu", "pathways", "info", "trust", "untrust", "trusted", "keys");
    private static final List<String> ADMIN_SUBS = List.of("set", "clear", "give", "digest", "sanity", "cd", "reload", "update");

    private final BeyondersPlugin plugin;
    private final BeyonderService svc;

    public BeyonderCommand(BeyondersPlugin plugin) {
        this.plugin = plugin;
        this.svc = plugin.service();
    }

    private void send(CommandSender s, String m) { s.sendMessage(Txt.c(m)); }

    @Override
    public boolean onCommand(CommandSender s, Command cmd, String label, String[] a) {
        String sub = a.length == 0 ? "menu" : a[0].toLowerCase();
        boolean admin = s.hasPermission("beyonders.admin");
        if (ADMIN_SUBS.contains(sub) && !admin) { send(s, "&cNo permission."); return true; }
        switch (sub) {
            case "menu" -> { if (s instanceof Player p) plugin.menus().open(p); }
            case "pathways" -> { if (s instanceof Player p) plugin.menus().browse(p); }
            case "info" -> info(s, a.length > 1 ? Bukkit.getPlayerExact(a[1]) : (s instanceof Player p ? p : null));
            case "trust" -> trust(s, a, true);
            case "untrust" -> trust(s, a, false);
            case "trusted" -> trusted(s);
            case "keys" -> {
                if (!(s instanceof Player p)) return true;
                BeyonderData d = svc.data(p);
                d.keys = !d.keys;
                send(p, d.keys ? "&a➔ Hotkeys on. &8· &7F casts the selected slot, Sneak + F picks the next one." : "&c➔ Hotkeys off.");
            }
            case "set" -> set(s, a);
            case "clear" -> {
                Player t = target(s, a, 1);
                if (t == null) return true;
                svc.clear(t);
                send(s, "&aCleared " + t.getName() + "'s pathway.");
            }
            case "give" -> give(s, a);
            case "digest" -> {
                Player t = target(s, a, 1);
                if (t == null || a.length < 3) { send(s, "&c/beyonder digest <player> <percent>"); return true; }
                BeyonderData d = svc.data(t);
                d.digestion = d.needed() * Double.parseDouble(a[2]) / 100.0;
                send(s, "&aSet digestion to " + a[2] + "%.");
            }
            case "sanity" -> {
                Player t = target(s, a, 1);
                if (t == null || a.length < 3) { send(s, "&c/beyonder sanity <player> <0-100>"); return true; }
                svc.data(t).sanity = Math.max(0, Math.min(100, Double.parseDouble(a[2])));
                send(s, "&aSet sanity to " + a[2] + ".");
            }
            case "cd" -> {
                Player t = a.length > 1 ? Bukkit.getPlayerExact(a[1]) : (s instanceof Player p ? p : null);
                if (t == null) { send(s, "&cPlayer not found."); return true; }
                BeyonderData d = svc.data(t);
                plugin.abilities().resetCooldowns(d);
                d.spirit = d.maxSpirit();
                send(s, "&aReset cooldowns and spirituality for " + t.getName() + ".");
            }
            case "update" -> plugin.updater().update(s, a.length > 1 && a[1].equalsIgnoreCase("force"));
            case "reload" -> {
                plugin.reloadConfig();
                send(s, "&aConfig reloaded.");
            }
            default -> help(s, admin);
        }
        return true;
    }

    private void help(CommandSender s, boolean admin) {
        send(s, "&f&l" + Txt.small("beyonders"));
        send(s, "&7/beyonder &8· &fmenu, pathways, info, trust, untrust, trusted, keys");
        send(s, "&7/a1 &8- &7/a5 &8· &fcast an ability slot");
        if (admin) send(s, "&7Admin &8· &fset, clear, give, digest, sanity, cd, reload, update");
    }

    private Player target(CommandSender s, String[] a, int i) {
        if (a.length <= i) { send(s, "&cName a player."); return null; }
        Player t = Bukkit.getPlayerExact(a[i]);
        if (t == null) send(s, "&cPlayer not found.");
        return t;
    }

    private void info(CommandSender s, Player t) {
        if (t == null) { send(s, "&cPlayer not found."); return; }
        BeyonderData d = svc.data(t);
        if (!d.isBeyonder()) { send(s, "&7" + t.getName() + " is an ordinary person."); return; }
        Pathway p = d.path();
        send(s, p.title() + " &8· &f" + t.getName());
        send(s, "&7Sequence " + p.hex + d.seq + " &f" + p.get(d.seq).name());
        send(s, "&7Digestion &d" + (int) d.digestPct() + "% &8· &7Sanity &a" + (int) d.sanity + " &8· &7Spirituality &b" + (int) d.spirit);
    }

    private void trust(CommandSender s, String[] a, boolean add) {
        if (!(s instanceof Player p)) return;
        if (a.length < 2) { send(p, "&c/beyonder " + (add ? "trust" : "untrust") + " <player>"); return; }
        @SuppressWarnings("deprecation")
        OfflinePlayer o = Bukkit.getOfflinePlayer(a[1]);
        if (o.getUniqueId().equals(p.getUniqueId())) { send(p, "&cYou cannot trust yourself."); return; }
        BeyonderData d = svc.data(p);
        if (add) {
            if (!d.trusted.add(o.getUniqueId())) { send(p, "&c" + a[1] + " is already trusted."); return; }
            send(p, "&aYou have trusted " + a[1] + ". &8· &7Your abilities won't hurt them.");
            if (o.getPlayer() != null) send(o.getPlayer(), "&aYou have been trusted by " + p.getName() + ".");
        } else {
            if (!d.trusted.remove(o.getUniqueId())) { send(p, "&c" + a[1] + " is not trusted."); return; }
            send(p, "&cYou have untrusted " + a[1] + ".");
        }
    }

    private void trusted(CommandSender s) {
        if (!(s instanceof Player p)) return;
        BeyonderData d = svc.data(p);
        if (d.trusted.isEmpty()) { send(p, "&cYou do not trust anyone."); return; }
        send(p, "&a&l" + Txt.small("trusted players"));
        for (UUID u : d.trusted) {
            String n = Bukkit.getOfflinePlayer(u).getName();
            send(p, "&7- &a" + (n == null ? u.toString() : n));
        }
    }

    private void set(CommandSender s, String[] a) {
        if (a.length < 4) { send(s, "&c/beyonder set <player> <pathway> <seq 0-9>"); return; }
        Player t = Bukkit.getPlayerExact(a[1]);
        Pathway p = Pathways.get(a[2]);
        if (t == null || p == null) { send(s, "&cUnknown player or pathway."); return; }
        int seq;
        try { seq = Integer.parseInt(a[3]); } catch (NumberFormatException e) { send(s, "&cSequence must be 0-9."); return; }
        if (seq < 0 || seq > 9) { send(s, "&cSequence must be 0-9."); return; }
        BeyonderData d = svc.data(t);
        svc.advance(t, p, seq, true);
        // equip the 5 strongest abilities
        java.util.Arrays.fill(d.slots, null);
        int filled = 0;
        for (int k = seq; k <= 9 && filled < 5; k++) d.slots[filled++] = p.get(k).ability().id;
        d.sanity = 100;
        svc.store().save(d);
        send(s, "&aSet " + t.getName() + " to " + p.hex + p.name + " &aSequence " + seq + ".");
    }

    private void give(CommandSender s, String[] a) {
        if (a.length < 5) { send(s, "&c/beyonder give <player> <formula|potion|essence|characteristic> <pathway> <seq>"); return; }
        Player t = Bukkit.getPlayerExact(a[1]);
        Pathway p = Pathways.get(a[3]);
        if (t == null || p == null) { send(s, "&cUnknown player or pathway."); return; }
        int seq;
        try { seq = Integer.parseInt(a[4]); } catch (NumberFormatException e) { send(s, "&cSequence must be 0-9."); return; }
        if (seq < 0 || seq > 9) { send(s, "&cSequence must be 0-9."); return; }
        ItemStack it = switch (a[2].toLowerCase()) {
            case "formula" -> Items.formula(p, seq);
            case "potion" -> Items.potion(p, seq);
            case "essence" -> Items.essence(p, seq);
            case "characteristic", "char" -> Items.characteristic(p, seq);
            default -> null;
        };
        if (it == null) { send(s, "&cType must be formula, potion, essence or characteristic."); return; }
        t.getInventory().addItem(it).values().forEach(left -> t.getWorld().dropItem(t.getLocation(), left));
        send(s, "&aGave " + a[2] + " to " + t.getName() + ".");
    }

    @Override
    public List<String> onTabComplete(CommandSender s, Command cmd, String label, String[] a) {
        List<String> out = new ArrayList<>();
        boolean admin = s.hasPermission("beyonders.admin");
        if (a.length == 1) {
            out.addAll(PLAYER_SUBS);
            if (admin) out.addAll(ADMIN_SUBS);
        } else if (a.length == 2 && !a[0].equalsIgnoreCase("pathways") && !a[0].equalsIgnoreCase("keys") && !a[0].equalsIgnoreCase("trusted")) {
            Bukkit.getOnlinePlayers().forEach(p -> out.add(p.getName()));
        } else if (admin && a[0].equalsIgnoreCase("set")) {
            if (a.length == 3) out.addAll(Pathways.ids());
            if (a.length == 4) for (int i = 9; i >= 0; i--) out.add(String.valueOf(i));
        } else if (admin && a[0].equalsIgnoreCase("give")) {
            if (a.length == 3) out.addAll(List.of("formula", "potion", "essence", "characteristic"));
            if (a.length == 4) out.addAll(Pathways.ids());
            if (a.length == 5) for (int i = 9; i >= 0; i--) out.add(String.valueOf(i));
        }
        String last = a[a.length - 1].toLowerCase();
        out.removeIf(x -> !x.toLowerCase().startsWith(last));
        return out;
    }
}
