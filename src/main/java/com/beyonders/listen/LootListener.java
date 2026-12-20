package com.beyonders.listen;

import com.beyonders.BeyondersPlugin;
import com.beyonders.core.Items;
import com.beyonders.data.BeyonderData;
import com.beyonders.path.Pathway;
import com.beyonders.path.Pathways;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Blaze;
import org.bukkit.entity.Breeze;
import org.bukkit.entity.ElderGuardian;
import org.bukkit.entity.EnderDragon;
import org.bukkit.entity.Enderman;
import org.bukkit.entity.Enemy;
import org.bukkit.entity.Evoker;
import org.bukkit.entity.Ghast;
import org.bukkit.entity.Guardian;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.PiglinBrute;
import org.bukkit.entity.Player;
import org.bukkit.entity.Ravager;
import org.bukkit.entity.Shulker;
import org.bukkit.entity.Vindicator;
import org.bukkit.entity.Warden;
import org.bukkit.entity.Witch;
import org.bukkit.entity.Wither;
import org.bukkit.entity.WitherSkeleton;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.world.LootGenerateEvent;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/** Where formulas and essences come from. */
public final class LootListener implements Listener {

    private final BeyondersPlugin plugin;

    public LootListener(BeyondersPlugin plugin) { this.plugin = plugin; }

    private static double r() { return ThreadLocalRandom.current().nextDouble(); }

    private static int between(int a, int b) { return ThreadLocalRandom.current().nextInt(Math.min(a, b), Math.max(a, b) + 1); }

    private static Pathway randomPath() {
        List<Pathway> all = new ArrayList<>(Pathways.all());
        return all.get(ThreadLocalRandom.current().nextInt(all.size()));
    }

    /** Leans toward what the killer needs next, if it fits the tier. */
    private Pathway pickPath(Player k, int lo, int hi, int[] seqOut) {
        BeyonderData d = plugin.service().data(k);
        if (d.isBeyonder() && d.seq - 1 >= lo && d.seq - 1 <= hi && r() < 0.4) {
            seqOut[0] = d.seq - 1;
            return d.path();
        }
        seqOut[0] = between(lo, hi);
        return randomPath();
    }

    @EventHandler(ignoreCancelled = true)
    public void onLoot(LootGenerateEvent e) {
        String key = e.getLootTable().getKey().getKey();
        if (!key.startsWith("chests/")) return;
        FileConfiguration c = plugin.getConfig();
        boolean rare = key.contains("ancient_city") || key.contains("end_city") || key.contains("bastion")
                || key.contains("stronghold") || key.contains("woodland_mansion") || key.contains("trial_chambers/reward");
        if (rare && r() < c.getDouble("loot.rare-formula-chance", 0.25)) {
            e.getLoot().add(Items.formula(randomPath(), between(4, 6)));
        }
        if (r() < c.getDouble("loot.formula-chance", 0.18)) {
            double roll = r();
            int s = roll < 0.6 ? 9 : roll < 0.85 ? 8 : 7;
            e.getLoot().add(Items.formula(randomPath(), s));
        }
    }

    @EventHandler
    public void onMobDeath(EntityDeathEvent e) {
        LivingEntity v = e.getEntity();
        Player k = v.getKiller();
        if (k == null || v instanceof Player || plugin.summons().isSummon(v)) return;
        FileConfiguration c = plugin.getConfig();
        List<ItemStack> drops = e.getDrops();
        int[] s = new int[1];

        boolean boss = v instanceof Wither || v instanceof EnderDragon || v instanceof Warden || v instanceof ElderGuardian;
        if (boss) {
            if (r() < c.getDouble("drops.boss-essence", 1.0)) {
                Pathway p = pickPath(k, 2, 4, s);
                drops.add(Items.essence(p, s[0]));
            }
            if (r() < c.getDouble("drops.boss-formula", 0.6)) drops.add(Items.formula(randomPath(), between(2, 5)));
            if ((v instanceof Wither || v instanceof Warden) && r() < c.getDouble("drops.seq1-essence", 0.06)) {
                Pathway p = pickPath(k, 1, 1, s);
                drops.add(Items.essence(p, 1));
                drops.add(Items.formula(p, 1));
            }
            if (v instanceof EnderDragon && r() < c.getDouble("drops.seq0-essence", 0.04)) {
                Pathway p = pickPath(k, 0, 0, s);
                drops.add(Items.essence(p, 0));
                drops.add(Items.formula(p, 0));
            }
            return;
        }

        boolean strong = v instanceof Blaze || v instanceof Enderman || v instanceof Witch || v instanceof Evoker
                || v instanceof Ravager || v instanceof PiglinBrute || v instanceof Guardian || v instanceof WitherSkeleton
                || v instanceof Vindicator || v instanceof Breeze || v instanceof Ghast || v instanceof Shulker;
        if (strong) {
            if (r() < c.getDouble("drops.strong-essence", 0.08)) {
                Pathway p = pickPath(k, 5, 7, s);
                drops.add(Items.essence(p, s[0]));
            }
            if (r() < 0.03) drops.add(Items.formula(randomPath(), between(6, 8)));
            return;
        }

        if (v instanceof Enemy) {
            if (r() < c.getDouble("drops.common-essence", 0.035)) {
                Pathway p = pickPath(k, 8, 9, s);
                drops.add(Items.essence(p, s[0]));
            }
            if (r() < 0.01) drops.add(Items.formula(randomPath(), 9));
        }
    }
}
