package com.beyonders.gui;

import com.beyonders.BeyondersPlugin;
import com.beyonders.core.BeyonderService;
import com.beyonders.data.BeyonderData;
import com.beyonders.path.Ability;
import com.beyonders.path.Passive;
import com.beyonders.path.Pathway;
import com.beyonders.path.Pathways;
import com.beyonders.util.Txt;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;

/** /beyonder menu: your pathway, Sequences, ability slots, and a browser for all 22 pathways. */
public final class Menus implements Listener {

    private static final int[] SEQ_SLOTS = {11, 12, 13, 14, 15, 20, 21, 22, 23, 24}; // seq 9..0
    private static final int[] AB_SLOTS = {38, 39, 40, 41, 42};

    public static final class Holder implements InventoryHolder {
        final String mode;     // main | browse | path
        final String pathway;
        Inventory inv;
        Holder(String mode, String pathway) { this.mode = mode; this.pathway = pathway; }
        @Override public Inventory getInventory() { return inv; }
    }

    private final BeyondersPlugin plugin;
    private final BeyonderService svc;

    public Menus(BeyondersPlugin plugin) {
        this.plugin = plugin;
        this.svc = plugin.service();
    }

    private static ItemStack item(Material m, String name, List<String> lore, boolean glint) {
        ItemStack it = new ItemStack(m);
        ItemMeta meta = it.getItemMeta();
        meta.displayName(Txt.c(name));
        meta.lore(Txt.lore(lore));
        if (glint) meta.setEnchantmentGlintOverride(true);
        meta.addItemFlags(ItemFlag.values());
        it.setItemMeta(meta);
        return it;
    }

    private static Inventory create(Holder h, int rows, String title) {
        Inventory inv = Bukkit.createInventory(h, rows * 9, Txt.c(title));
        h.inv = inv;
        ItemStack pane = item(Material.GRAY_STAINED_GLASS_PANE, " ", List.of(), false);
        for (int i = 0; i < inv.getSize(); i++) inv.setItem(i, pane);
        return inv;
    }

    // ------------------------------------------ DESCRIPTIONS ------------------------------------------ //

    static List<String> passiveLines(Passive ps) {
        List<String> l = new ArrayList<>(Txt.wrap(ps.desc, "&7"));
        return l;
    }

    private List<String> seqLore(Pathway path, int s, boolean unlocked, boolean current) {
        Pathway.Sequence q = path.get(s);
        Ability ab = q.ability();
        List<String> l = new ArrayList<>();
        l.add("&8" + Txt.small("sequence " + s));
        l.add("");
        l.add("&f" + Txt.small("passive"));
        l.addAll(passiveLines(q.passive()));
        l.add("");
        l.add(path.hex + "&l" + Txt.small(ab.name) + " &8· &7" + Txt.time(ab.cooldown) + " &8· &b✦ " + ab.cost);
        l.addAll(Txt.wrap(ab.desc, "&7"));
        l.add("");
        if (current) l.add("&a✔ Your Sequence");
        else if (unlocked) l.add("&a✔ Unlocked");
        else l.add("&c✘ Locked");
        if (unlocked) l.add("&eClick to put it in the selected slot.");
        return l;
    }

    // ------------------------------------------ MAIN ------------------------------------------ //

    public void open(Player p) {
        BeyonderData d = svc.data(p);
        if (!d.isBeyonder()) { browse(p); return; }
        Pathway path = d.path();
        Holder h = new Holder("main", path.id);
        Inventory inv = create(h, 6, "&f&l" + Txt.small("beyonder") + " &8· " + path.title());

        List<String> top = new ArrayList<>();
        top.add("&8" + Txt.small("your pathway"));
        top.add("&7" + path.tagline);
        top.add("");
        top.add("&7Sequence &8· " + path.hex + d.seq + " &f" + path.get(d.seq).name());
        top.add("&7Digestion &8· &d⚗ " + (int) d.digestPct() + "%" + (d.seq == 0 ? " &8(peak)" : ""));
        top.add("&7Spirituality &8· &b✦ " + (int) d.spirit + "&8/&7" + (int) d.maxSpirit());
        top.add("&7Sanity &8· " + (d.sanity < 30 ? "&4" : d.sanity < 60 ? "&6" : "&a") + "☯ " + (int) d.sanity);
        top.add("");
        top.add("&f" + Txt.small("acting method"));
        top.add("&7" + path.acting.desc + ".");
        top.add("&8Using abilities also digests a little.");
        inv.setItem(4, item(path.icon, path.title() + " &8(" + Txt.small("seq ") + d.seq + ")", top, true));

        for (int s = 9; s >= 0; s--) {
            Pathway.Sequence q = path.get(s);
            boolean un = s >= d.seq;
            Material m = un ? (s == d.seq ? Material.ENCHANTED_BOOK : Material.BOOK) : Material.GRAY_DYE;
            String name = (un ? path.hex : "&8") + "&l" + q.word() + " &8(" + s + ")";
            inv.setItem(SEQ_SLOTS[9 - s], item(m, name, seqLore(path, s, un, s == d.seq), s == d.seq));
        }

        for (int i = 0; i < 5; i++) {
            Ability ab = Pathways.ability(d.slots[i]);
            boolean sel = d.selected == i;
            List<String> l = new ArrayList<>();
            l.add("&8" + Txt.small("slot " + (i + 1)) + " &8· &7/a" + (i + 1));
            if (ab != null) { l.add(""); l.addAll(Txt.wrap(ab.desc, "&7")); }
            l.add("");
            l.add(sel ? "&a✔ Selected" : "&eClick to select.");
            l.add("&8Right click to clear.");
            String name = ab == null ? "&8&l" + Txt.small("empty") : ab.path.hex + "&l" + Txt.small(ab.name);
            Material m = ab == null ? Material.BLACK_STAINED_GLASS_PANE : sel ? Material.LIME_STAINED_GLASS_PANE : Material.WHITE_STAINED_GLASS_PANE;
            inv.setItem(AB_SLOTS[i], item(m, name, l, sel));
        }

        inv.setItem(45, item(Material.TRIPWIRE_HOOK, "&f&l" + Txt.small("hotkeys") + (d.keys ? " &a" + Txt.small("on") : " &c" + Txt.small("off")),
                List.of("&7When on:", "&f F &7casts the selected slot.", "&f Sneak + F &7selects the next slot.", "", "&eClick to toggle."), d.keys));
        inv.setItem(49, item(Material.COMPASS, "&f&l" + Txt.small("all pathways"), List.of("&7Browse all 22 pathways.", "", "&eClick to open."), false));
        inv.setItem(53, item(Material.PAPER, "&f&l" + Txt.small("how it works"), List.of(
                "&7Find &fFormulas &7in loot chests.",
                "&7Kill monsters for &fEssences&7.",
                "&7Brew at a full water cauldron.",
                "&7Act like your role to digest.",
                "&7Drink the next potion at 100%.",
                "",
                "&cEmpty spirituality eats sanity.",
                "&cAt 0 sanity you lose control.",
                "&cDying to a player drops your Sequence."), false));
        p.openInventory(inv);
        p.playSound(p.getLocation(), "block.enchantment_table.use", 0.6f, 1.3f);
    }

    // ------------------------------------------ BROWSE ------------------------------------------ //

    public void browse(Player p) {
        Holder h = new Holder("browse", null);
        Inventory inv = create(h, 4, "&f&l" + Txt.small("the 22 pathways"));
        int i = 0;
        for (Pathway path : Pathways.all()) {
            List<String> l = new ArrayList<>();
            l.add("&7" + path.tagline);
            l.add("");
            for (int s = 9; s >= 0; s--) {
                String c = s >= 7 ? "&a" : s >= 5 ? "&e" : s >= 3 ? "&c" : s >= 1 ? "&5" : "&6&l";
                l.add(c + s + " &f" + path.get(s).name());
            }
            l.add("");
            l.add("&7Acting &8· &f" + path.acting.desc);
            l.add("&eClick for details.");
            inv.setItem(i, item(path.icon, path.title(), l, false));
            i++;
        }
        BeyonderData d = svc.data(p);
        if (d.isBeyonder()) inv.setItem(31, item(Material.ARROW, "&f&l" + Txt.small("back"), List.of(), false));
        else inv.setItem(31, item(Material.GLASS_BOTTLE, "&7&l" + Txt.small("ordinary person"), List.of(
                "&7You are not a Beyonder yet.", "", "&7Find a &fSequence 9 Formula &7in loot", "&7chests, gather the ingredients and", "&7brew it at a full water cauldron."), false));
        p.openInventory(inv);
        p.playSound(p.getLocation(), "item.book.page_turn", 0.7f, 1f);
    }

    public void pathView(Player p, Pathway path) {
        Holder h = new Holder("path", path.id);
        Inventory inv = create(h, 4, path.title());
        inv.setItem(4, item(path.icon, path.title(), List.of("&7" + path.tagline, "", "&7Acting &8· &f" + path.acting.desc), true));
        for (int s = 9; s >= 0; s--) {
            Pathway.Sequence q = path.get(s);
            List<String> l = seqLore(path, s, true, false);
            l.remove(l.size() - 1);
            l.remove(l.size() - 1);
            inv.setItem(SEQ_SLOTS[9 - s], item(s == 0 ? Material.NETHER_STAR : Material.BOOK, path.hex + "&l" + q.word() + " &8(" + s + ")", l, s == 0));
        }
        inv.setItem(31, item(Material.ARROW, "&f&l" + Txt.small("back"), List.of(), false));
        p.openInventory(inv);
        p.playSound(p.getLocation(), "item.book.page_turn", 0.7f, 1.2f);
    }

    // ------------------------------------------ CLICKS ------------------------------------------ //

    @EventHandler
    public void onDrag(InventoryDragEvent e) {
        if (e.getInventory().getHolder() instanceof Holder) e.setCancelled(true);
    }

    @EventHandler
    public void onClick(InventoryClickEvent e) {
        if (!(e.getInventory().getHolder() instanceof Holder h)) return;
        e.setCancelled(true);
        if (!(e.getWhoClicked() instanceof Player p)) return;
        if (e.getClickedInventory() != e.getInventory()) return;
        int slot = e.getRawSlot();
        BeyonderData d = svc.data(p);
        switch (h.mode) {
            case "browse" -> {
                if (slot == 31 && d.isBeyonder()) { open(p); return; }
                List<Pathway> all = new ArrayList<>(Pathways.all());
                if (slot >= 0 && slot < all.size()) pathView(p, all.get(slot));
            }
            case "path" -> { if (slot == 31) browse(p); }
            case "main" -> {
                if (!d.isBeyonder()) { p.closeInventory(); return; }
                Pathway path = d.path();
                if (slot == 49) { browse(p); return; }
                if (slot == 45) { d.keys = !d.keys; open(p); return; }
                for (int i = 0; i < 5; i++) {
                    if (slot == AB_SLOTS[i]) {
                        if (e.isRightClick()) d.slots[i] = null;
                        else d.selected = i;
                        p.playSound(p.getLocation(), "ui.button.click", 0.5f, 1.4f);
                        open(p);
                        return;
                    }
                }
                for (int k = 0; k < 10; k++) {
                    if (slot != SEQ_SLOTS[k]) continue;
                    int s = 9 - k;
                    if (s < d.seq) { svc.bar(p, "&cLocked."); return; }
                    String id = path.get(s).ability().id;
                    for (int i = 0; i < 5; i++) if (id.equals(d.slots[i])) d.slots[i] = null;
                    d.slots[d.selected] = id;
                    p.playSound(p.getLocation(), "block.amethyst_block.chime", 0.6f, 1.5f);
                    open(p);
                    return;
                }
            }
            default -> {}
        }
    }
}
