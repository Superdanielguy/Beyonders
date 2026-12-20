package com.beyonders.core;

import com.beyonders.path.Pathway;
import com.beyonders.path.Pathways;
import com.beyonders.util.Keys;
import com.beyonders.util.Txt;
import org.bukkit.Material;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.List;

/** Formulas, potions, essences and Beyonder Characteristics. */
public final class Items {

    public static final String FORMULA = "formula", POTION = "potion", ESSENCE = "essence", CHAR = "characteristic";

    private Items() {}

    private static ItemStack make(Material m, String name, List<String> lore, String type, Pathway p, int s) {
        ItemStack it = new ItemStack(m);
        ItemMeta meta = it.getItemMeta();
        meta.displayName(Txt.c(name));
        meta.lore(Txt.lore(lore));
        meta.setEnchantmentGlintOverride(true);
        meta.addItemFlags(ItemFlag.HIDE_ADDITIONAL_TOOLTIP, ItemFlag.HIDE_ATTRIBUTES);
        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        pdc.set(Keys.TYPE, PersistentDataType.STRING, type);
        pdc.set(Keys.PATH, PersistentDataType.STRING, p.id);
        pdc.set(Keys.SEQ, PersistentDataType.INTEGER, s);
        if (meta instanceof PotionMeta pm) pm.setColor(p.c1);
        if (type.equals(CHAR)) meta.setMaxStackSize(1);
        it.setItemMeta(meta);
        return it;
    }

    public static ItemStack formula(Pathway p, int s) {
        Pathway.Sequence q = p.get(s);
        List<String> lore = new ArrayList<>();
        lore.add("&f• " + p.hex2 + "Potion Formula");
        lore.add("&8" + Txt.small("sequence " + s) + " &8· " + p.title());
        lore.add("");
        lore.add("&7Main ingredient:");
        lore.add("  " + p.hex + "Essence of the " + q.name() + " &8or its Characteristic");
        lore.add("&7Supplementary:");
        for (ItemStack sup : supplements(p, s)) {
            lore.add("  &f" + sup.getAmount() + "x &7" + nice(sup.getType()));
        }
        lore.add("");
        lore.add("&eRight click a water cauldron &7with the");
        lore.add("&7ingredients in your inventory to brew.");
        return make(Material.PAPER, p.hex + "&l" + Txt.small("formula") + " &8· &f" + q.word(), lore, FORMULA, p, s);
    }

    public static ItemStack potion(Pathway p, int s) {
        Pathway.Sequence q = p.get(s);
        List<String> lore = new ArrayList<>();
        lore.add("&f• " + p.hex2 + "Beyonder Potion");
        lore.add("&8" + Txt.small("sequence " + s) + " &8· " + p.title());
        lore.add("");
        if (s == 9) lore.add("&7Drink to become a " + p.hex + q.name() + "&7.");
        else lore.add("&7Drink as a " + p.hex + p.get(s + 1).name() + " &7to advance.");
        lore.add("&cDrinking before full digestion is dangerous.");
        return make(Material.POTION, p.hex + "&l" + q.word() + " &f" + Txt.small("potion"), lore, POTION, p, s);
    }

    public static ItemStack essence(Pathway p, int s) {
        Pathway.Sequence q = p.get(s);
        Material m = s >= 7 ? Material.PRISMARINE_CRYSTALS : s >= 5 ? Material.GHAST_TEAR : s >= 2 ? Material.HEART_OF_THE_SEA : Material.NETHER_STAR;
        List<String> lore = List.of(
                "&f• " + p.hex2 + "Beyonder Essence",
                "&8" + Txt.small("sequence " + s) + " &8· " + p.title(),
                "",
                "&7Main ingredient for the " + p.hex + q.name() + " &7potion.");
        return make(m, p.hex + "&l" + Txt.small("essence of the") + " &f" + q.word(), lore, ESSENCE, p, s);
    }

    public static ItemStack characteristic(Pathway p, int s) {
        Pathway.Sequence q = p.get(s);
        List<String> lore = List.of(
                "&f• " + p.hex2 + "Beyonder Characteristic",
                "&8" + Txt.small("sequence " + s) + " &8· " + p.title(),
                "",
                "&7All that is left of a " + p.hex + q.name() + "&7.",
                "&7Works as the main ingredient of their potion.",
                "&8Powers are never destroyed. Only passed on.");
        return make(Material.AMETHYST_SHARD, p.hex + "&l" + q.word() + " &f" + Txt.small("characteristic"), lore, CHAR, p, s);
    }

    public static String type(ItemStack it) {
        if (it == null || !it.hasItemMeta()) return null;
        return it.getItemMeta().getPersistentDataContainer().get(Keys.TYPE, PersistentDataType.STRING);
    }

    public static Pathway path(ItemStack it) {
        if (it == null || !it.hasItemMeta()) return null;
        return Pathways.get(it.getItemMeta().getPersistentDataContainer().get(Keys.PATH, PersistentDataType.STRING));
    }

    public static int seq(ItemStack it) {
        if (it == null || !it.hasItemMeta()) return -1;
        Integer s = it.getItemMeta().getPersistentDataContainer().get(Keys.SEQ, PersistentDataType.INTEGER);
        return s == null ? -1 : s;
    }

    /** Vanilla items the potion needs besides the main ingredient. Higher Sequences need rarer things. */
    public static List<ItemStack> supplements(Pathway p, int s) {
        List<ItemStack> l = new ArrayList<>();
        if (s >= 8) {
            l.add(new ItemStack(p.signature, 2));
            l.add(new ItemStack(Material.AMETHYST_SHARD, 2));
        } else if (s >= 5) {
            l.add(new ItemStack(p.signature, 6));
            l.add(new ItemStack(Material.GOLD_INGOT, 4));
            l.add(new ItemStack(Material.ENDER_PEARL, 2));
        } else if (s >= 3) {
            l.add(new ItemStack(p.signature, 12));
            l.add(new ItemStack(Material.DIAMOND, 4));
            l.add(new ItemStack(Material.ECHO_SHARD, 2));
        } else if (s >= 1) {
            l.add(new ItemStack(p.signature, 24));
            l.add(new ItemStack(Material.NETHERITE_INGOT, 2));
            l.add(new ItemStack(Material.NETHER_STAR, 1));
        } else {
            l.add(new ItemStack(p.signature, 48));
            l.add(new ItemStack(Material.NETHER_STAR, 3));
            l.add(new ItemStack(Material.DRAGON_BREATH, 4));
            l.add(new ItemStack(Material.HEAVY_CORE, 1));
        }
        return l;
    }

    public static String nice(Material m) {
        String[] parts = m.name().toLowerCase().split("_");
        StringBuilder b = new StringBuilder();
        for (String s : parts) b.append(Character.toUpperCase(s.charAt(0))).append(s.substring(1)).append(' ');
        return b.toString().trim();
    }
}
