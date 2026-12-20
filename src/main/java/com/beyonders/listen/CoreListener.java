package com.beyonders.listen;

import com.beyonders.BeyondersPlugin;
import com.beyonders.core.BeyonderService;
import com.beyonders.core.Items;
import com.beyonders.data.BeyonderData;
import com.beyonders.fx.Disp;
import com.beyonders.fx.Fx;
import com.beyonders.path.Ability;
import com.beyonders.path.Pathway;
import com.beyonders.path.Pathways;
import com.beyonders.util.Txt;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.block.Block;
import org.bukkit.block.data.Levelled;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerArmorStandManipulateEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Join/quit, death, potions, the brewing ritual and hotkeys. */
public final class CoreListener implements Listener {

    private final BeyondersPlugin plugin;
    private final BeyonderService svc;
    private final Set<Location> brewing = new HashSet<>();

    public CoreListener(BeyondersPlugin plugin) {
        this.plugin = plugin;
        this.svc = plugin.service();
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent e) {
        Player p = e.getPlayer();
        svc.onJoin(p);
        BeyonderData d = svc.data(p);
        if (!d.isBeyonder()) {
            Fx.later(60, () -> {
                if (p.isOnline()) svc.msg(p, "&8➔ &7You are an ordinary person. &8· &7Find a &fPotion Formula &7in loot chests. &8· &f/beyonder");
            });
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) { svc.onQuit(e.getPlayer()); }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent e) {
        Player p = e.getPlayer();
        Fx.later(1, () -> { if (p.isOnline()) svc.refresh(p); });
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onDeath(PlayerDeathEvent e) {
        Player v = e.getEntity();
        BeyonderData d = svc.data(v);
        if (!d.isBeyonder()) return;
        Player k = v.getKiller();
        boolean lost = d.has("lost") || d.has("lostDeath");
        boolean falls = svc.deathFalls(v, k);
        Pathway path = d.path();
        int s = d.seq;
        d.states.clear();
        if (falls && path != null) {
            e.getDrops().add(Items.characteristic(path, s));
            Location l = v.getLocation().add(0, 1, 0);
            Fx.burst(l, path.c1, path.c2, 24, 3);
            Fx.pillar(v.getLocation(), 5, 1, path.c1, path.c2);
            Disp.text(l.clone().add(0, 1.5, 0), path.hex + "&l" + path.glyph, 2.4f, 50);
            Fx.sounds(l, "block.beacon.deactivate:1:0.7, entity.allay.death:0.8:0.6, block.amethyst_block.break:1:0.6");
            String why = lost ? "lost control" : k != null && k != v ? "slain by " + k.getName() : "died";
            svc.fall(v, why);
        }
        d.sanity = Math.max(d.sanity, 50);
    }

    @EventHandler
    public void onSummonDeath(EntityDeathEvent e) {
        if (plugin.summons().isSummon(e.getEntity())) {
            e.getDrops().clear();
            e.setDroppedExp(0);
        }
    }

    @EventHandler
    public void onDecoy(PlayerArmorStandManipulateEvent e) {
        if (e.getRightClicked().getScoreboardTags().contains("beyondersDecoy")) e.setCancelled(true);
    }

    // ------------------------------------------ HOTKEYS ------------------------------------------ //

    @EventHandler
    public void onSwap(PlayerSwapHandItemsEvent e) {
        Player p = e.getPlayer();
        BeyonderData d = svc.data(p);
        if (!d.keys || !d.isBeyonder()) return;
        e.setCancelled(true);
        if (p.isSneaking()) {
            for (int k = 1; k <= 5; k++) {
                int i = (d.selected + k) % 5;
                if (d.slots[i] != null) { d.selected = i; break; }
            }
            Ability ab = Pathways.ability(d.slots[d.selected]);
            svc.bar(p, "&7Selected &f" + (d.selected + 1) + " &8· " + (ab == null ? "&8empty" : ab.path.hex + "&l" + Txt.small(ab.name)));
            p.playSound(p.getLocation(), "ui.button.click", 0.5f, 1.6f);
        } else {
            plugin.abilities().castSlot(p, d.selected);
        }
    }

    // ------------------------------------------ POTIONS ------------------------------------------ //

    @EventHandler(ignoreCancelled = true)
    public void onDrink(PlayerItemConsumeEvent e) {
        ItemStack it = e.getItem();
        if (!Items.POTION.equals(Items.type(it))) return;
        Player p = e.getPlayer();
        Pathway path = Items.path(it);
        int s = Items.seq(it);
        if (path == null || s < 0) { e.setCancelled(true); return; }
        BeyonderData d = svc.data(p);
        String err = null;
        if (!d.isBeyonder()) {
            if (s != 9) err = "You must begin at Sequence 9.";
        } else if (!path.id.equals(d.pathway)) {
            err = "This potion belongs to another pathway.";
        } else if (s >= d.seq) {
            err = "You are already past this Sequence.";
        } else if (s != d.seq - 1) {
            err = "You can only advance one Sequence at a time.";
        }
        if (err == null && s == 0 && plugin.getConfig().getBoolean("unique-sequence-0", true)) {
            var holder = svc.store().throne(path.id);
            if (holder != null && !holder.equals(p.getUniqueId())) err = "The throne of the " + path.name + " is already taken.";
        }
        if (err != null) {
            e.setCancelled(true);
            svc.msg(p, "&c" + err);
            p.playSound(p.getLocation(), "block.note_block.bass", 0.8f, 0.6f);
            return;
        }
        boolean early = d.isBeyonder() && d.digestPct() < 100;
        Fx.later(1, () -> {
            if (!p.isOnline()) return;
            svc.advance(p, path, s, true);
            svc.sanity(p, -(4 + (9 - s) * 1.5));
            if (early) {
                svc.sanity(p, -45);
                svc.msg(p, "&c➔ The potion was not ready. It fights you from the inside. &8(☯ -45)");
                p.playSound(p.getLocation(), "entity.warden.heartbeat", 1f, 0.6f);
                if (Math.random() < 0.35) svc.data(p).sanity = 0;
            }
        });
    }

    // ------------------------------------------ BREWING ------------------------------------------ //

    @EventHandler(priority = EventPriority.LOW)
    public void onCauldron(PlayerInteractEvent e) {
        if (e.getAction() != Action.RIGHT_CLICK_BLOCK || e.getHand() != EquipmentSlot.HAND) return;
        ItemStack it = e.getItem();
        String type = Items.type(it);
        if (type == null) return;
        Block b = e.getClickedBlock();
        if (b == null) return;
        if (!Items.FORMULA.equals(type)) {
            // our items never place or get used on blocks
            if (!Items.POTION.equals(type)) e.setCancelled(true);
            return;
        }
        if (b.getType() != Material.WATER_CAULDRON) return;
        e.setCancelled(true);
        Player p = e.getPlayer();
        Pathway path = Items.path(it);
        int s = Items.seq(it);
        if (path == null || s < 0) return;
        if (brewing.contains(b.getLocation())) { svc.bar(p, "&cAlready brewing."); return; }
        if (b.getBlockData() instanceof Levelled lv && lv.getLevel() < lv.getMaximumLevel()) {
            svc.bar(p, "&cThe cauldron needs to be full.");
            return;
        }
        PlayerInventory inv = p.getInventory();
        int main = -1;
        ItemStack[] contents = inv.getContents();
        for (int i = 0; i < contents.length; i++) {
            ItemStack c = contents[i];
            String t = Items.type(c);
            if ((Items.ESSENCE.equals(t) || Items.CHAR.equals(t)) && Items.path(c) == path && Items.seq(c) == s) {
                main = i;
                if (Items.CHAR.equals(t)) break;
            }
        }
        List<String> missing = new ArrayList<>();
        if (main < 0) missing.add(path.hex + "Essence of the " + path.get(s).name() + " &8(or its Characteristic)");
        for (ItemStack sup : Items.supplements(path, s)) {
            if (!inv.containsAtLeast(new ItemStack(sup.getType()), sup.getAmount())) {
                missing.add("&f" + sup.getAmount() + "x &7" + Items.nice(sup.getType()));
            }
        }
        if (!missing.isEmpty()) {
            svc.msg(p, "&c➔ Missing ingredients:");
            for (String m : missing) svc.msg(p, "  &8• " + m);
            p.playSound(p.getLocation(), "block.note_block.bass", 0.8f, 0.6f);
            return;
        }
        ItemStack mainItem = contents[main];
        mainItem.setAmount(mainItem.getAmount() - 1);
        for (ItemStack sup : Items.supplements(path, s)) inv.removeItem(sup.clone());
        ritual(b, path, s);
    }

    private void ritual(Block b, Pathway path, int s) {
        Location key = b.getLocation();
        brewing.add(key);
        Location top = b.getLocation().add(0.5, 1.1, 0.5);
        List<ItemDisplay> orbit = new ArrayList<>();
        Material[] mats = {path.signature, Items.essence(path, s).getType(), Material.AMETHYST_SHARD, path.icon};
        for (Material m : mats) orbit.add(Disp.item(top, m, 0.55f, 70));
        Fx.sounds(top, "block.brewing_stand.brew:1:0.7, block.enchantment_table.use:1:0.6, ambient.cave:0.5:1.4");
        Disp.text(top.clone().add(0, 1.4, 0), path.hex + "&l" + path.glyph, 1.8f, 70);
        Fx.repeat(60, 1, i -> {
            double t = i / 60.0;
            for (int k = 0; k < orbit.size(); k++) {
                double a = i * 0.25 + Math.PI * 2 * k / orbit.size();
                double r = 1.3 * (1 - t * 0.85);
                Location q = top.clone().add(Math.cos(a) * r, 0.9 * (1 - t) + 0.2, Math.sin(a) * r);
                Disp.moveTo(orbit.get(k), q, 1);
            }
            if (i % 3 == 0) Fx.ring(top.clone().add(0, -0.15, 0), 0.38, 8, path.c1, path.c2, 0.8f);
            if (i % 10 == 0) Fx.sigil(b.getLocation().add(0.5, 0.02, 0.5), 2.2, 5, i * 6, path.c1, path.c2);
            if (i % 4 == 0) {
                Fx.p(top, Particle.BUBBLE_POP, 4, 0.25, 0.05, 0.25, 0.02);
                Fx.p(top, Particle.WITCH, 3, 0.3, 0.2, 0.3, 0.01);
            }
            if (i % 20 == 0) Fx.sound(top, "block.bubble_column.upwards_inside", 0.7f, 0.8f + i / 100f);
        });
        Fx.later(62, () -> {
            brewing.remove(key);
            if (b.getType() == Material.WATER_CAULDRON) b.setType(Material.CAULDRON);
            Fx.flash(top, path.c1, path.c2);
            Fx.pillar(top.clone().subtract(0, 0.2, 0), 3, 0.6, path.c1, path.c2);
            Fx.sounds(top, "entity.generic.splash:1:0.8, block.beacon.power_select:0.8:1.4, entity.player.levelup:0.6:1.2");
            top.getWorld().dropItem(top.clone().add(0, 0.4, 0), Items.potion(path, s)).setVelocity(new org.bukkit.util.Vector(0, 0.25, 0));
        });
    }
}
