package com.beyonders.core;

import com.beyonders.BeyondersPlugin;
import com.beyonders.data.BeyonderData;
import com.beyonders.data.DataStore;
import com.beyonders.fx.Disp;
import com.beyonders.fx.Fx;
import com.beyonders.path.Ability;
import com.beyonders.path.Acting;
import com.beyonders.path.Flag;
import com.beyonders.path.Passive;
import com.beyonders.path.Pathway;
import com.beyonders.util.Keys;
import com.beyonders.util.Txt;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.block.Block;
import org.bukkit.block.data.Ageable;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.AbstractSkeleton;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Enemy;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Phantom;
import org.bukkit.entity.Player;
import org.bukkit.entity.Tameable;
import org.bukkit.entity.Wither;
import org.bukkit.entity.Zoglin;
import org.bukkit.entity.Zombie;
import org.bukkit.inventory.EquipmentSlotGroup;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

import java.time.Duration;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/** The heart of the plugin: passives, sanity, digestion, damage, states, advancing and falling. */
public final class BeyonderService {

    public static final Attribute[] PASSIVE_ATTRS = {
            Attribute.MAX_HEALTH, Attribute.MOVEMENT_SPEED, Attribute.ATTACK_DAMAGE, Attribute.ARMOR,
            Attribute.ARMOR_TOUGHNESS, Attribute.KNOCKBACK_RESISTANCE, Attribute.LUCK,
            Attribute.ENTITY_INTERACTION_RANGE, Attribute.ATTACK_SPEED, Attribute.JUMP_STRENGTH,
            Attribute.SAFE_FALL_DISTANCE, Attribute.SCALE
    };
    private static final String[] SLOT_NUM = {"①", "②", "③", "④", "⑤"};

    private final BeyondersPlugin plugin;
    private final DataStore store;
    private final Map<UUID, EnumMap<Flag, Double>> flagCache = new HashMap<>();
    private final Map<UUID, Map<UUID, Long>> marks = new HashMap<>();
    private final Map<UUID, List<Object[]>> temps = new HashMap<>();
    private final Map<UUID, Long> stunned = new HashMap<>();
    private final Map<UUID, Long> hiddenUntil = new HashMap<>();
    private final Map<String, Long> farm = new HashMap<>();
    private int tempCounter;
    public boolean abilityHitting;

    public BeyonderService(BeyondersPlugin plugin, DataStore store) {
        this.plugin = plugin;
        this.store = store;
    }

    public BeyonderData data(Player p) { return store.get(p.getUniqueId()); }

    public DataStore store() { return store; }

    // ------------------------------------------ MESSAGES ------------------------------------------ //

    public void bar(Player p, String msg) {
        data(p).muteHudUntil = System.currentTimeMillis() + 1600;
        p.sendActionBar(Txt.c(msg));
    }

    public void msg(Player p, String msg) { p.sendMessage(Txt.c(msg)); }

    // ------------------------------------------ RELATIONS ------------------------------------------ //

    public boolean trusts(Player p, UUID other) { return data(p).trusts(other); }

    public boolean isAlly(Player p, Entity e) {
        if (!(e instanceof Player o) || o == p || o.isDead()) return false;
        return trusts(p, o.getUniqueId());
    }

    public boolean isEnemy(Player p, Entity e) {
        if (!(e instanceof LivingEntity le) || e == p || le.isDead() || !le.isValid()) return false;
        if (e instanceof ArmorStand || e.getScoreboardTags().contains(Disp.TAG)) return false;
        if (e.getScoreboardTags().contains("beyondersDecoy")) return false;
        UUID owner = plugin.summons().owner(e);
        if (owner != null) return !owner.equals(p.getUniqueId()) && !trusts(p, owner);
        if (e instanceof Player o) {
            if (o.getGameMode() == GameMode.CREATIVE || o.getGameMode() == GameMode.SPECTATOR) return false;
            if (!p.getWorld().getPVP()) return false;
            return !trusts(p, o.getUniqueId());
        }
        if (e instanceof Tameable t && t.isTamed() && t.getOwnerUniqueId() != null) {
            UUID o = t.getOwnerUniqueId();
            if (o.equals(p.getUniqueId()) || trusts(p, o)) return false;
            return true;
        }
        if (e instanceof Enemy) return true;
        return e instanceof Mob m && m.getTarget() == p;
    }

    public static boolean isUndead(Entity e) {
        return e instanceof Zombie || e instanceof AbstractSkeleton || e instanceof Wither
                || e instanceof Phantom || e instanceof Zoglin;
    }

    // ------------------------------------------ DAMAGE ------------------------------------------ //

    /** Outgoing damage multiplier from src to t (marks, sunlight, demon slaying...). */
    public double outMult(Player src, LivingEntity t) {
        double m = 1;
        Map<UUID, Long> mk = marks.get(t.getUniqueId());
        if (mk != null) {
            Long until = mk.get(src.getUniqueId());
            if (until != null && until > System.currentTimeMillis()) m *= 1.25;
        }
        if (flag(src, Flag.SUN_POWER) > 0 && inSun(src)) m *= 1.15;
        double ds = flag(src, Flag.DEMON_SLAYER);
        if (ds > 0 && (isUndead(t) || t.getWorld().getEnvironment() == World.Environment.NETHER)) m *= 1 + ds;
        return m;
    }

    /** Ability damage. Bypasses armor (spiritual damage). tru = straight off the health bar. */
    public void damage(Player src, LivingEntity t, double amt, boolean tru, Ability ab) {
        if (!isEnemy(src, t)) return;
        amt *= outMult(src, t);
        if (t instanceof Player tp) {
            BeyonderData td = data(tp);
            if (td.has("immune")) {
                Fx.sound(tp.getLocation(), "item.shield.block", 0.8f, 1.4f);
                return;
            }
            if (ab != null) td.lastHitBy = ab.id;
            td.combatUntil = System.currentTimeMillis() + 15000;
        }
        data(src).combatUntil = System.currentTimeMillis() + 15000;
        DamageSource source = DamageSource.builder(DamageType.MAGIC).withCausingEntity(src).withDirectEntity(src).build();
        abilityHitting = true;
        try {
            t.setNoDamageTicks(0);
            if (tru) {
                double h = t.getHealth() - amt;
                if (h > 0.5) {
                    t.setHealth(h);
                    t.damage(0.01, source);
                } else {
                    t.damage(1000, source);
                }
            } else {
                t.damage(amt, source);
            }
            t.setNoDamageTicks(0);
        } finally {
            abilityHitting = false;
        }
        BeyonderData sd = data(src);
        if (sd.has("lifesteal")) heal(src, amt * 0.25);
    }

    public void heal(LivingEntity e, double amt) {
        AttributeInstance mh = e.getAttribute(Attribute.MAX_HEALTH);
        double max = mh == null ? 20 : mh.getValue();
        if (e.isDead()) return;
        e.setHealth(Math.min(max, e.getHealth() + amt));
    }

    // ------------------------------------------ STATUS ------------------------------------------ //

    public void mark(Player src, LivingEntity t, double sec) {
        marks.computeIfAbsent(t.getUniqueId(), k -> new HashMap<>())
                .put(src.getUniqueId(), System.currentTimeMillis() + (long) (sec * 1000));
    }

    public boolean isStunned(Entity e) {
        Long t = stunned.get(e.getUniqueId());
        return t != null && t > System.currentTimeMillis();
    }

    public void unstun(Entity e) { stunned.remove(e.getUniqueId()); }

    /** Freeze an entity in place. */
    public void stun(LivingEntity t, int ticks) {
        long until = System.currentTimeMillis() + ticks * 50L;
        boolean already = isStunned(t);
        stunned.merge(t.getUniqueId(), until, Math::max);
        if (already) return;
        Location anchor = t.getLocation();
        if (t instanceof Mob m) m.setAware(false);
        Fx.repeat(ticks + 400, 1, i -> {
            if (!t.isValid() || t.isDead() || !isStunned(t)) {
                if (t instanceof Mob m && m.isValid()) m.setAware(true);
                stunned.remove(t.getUniqueId());
                throw new Fx.Stop();
            }
            t.setVelocity(new Vector(0, Math.min(0, t.getVelocity().getY()), 0));
            if (t instanceof Player && t.getLocation().distanceSquared(anchor) > 0.04) {
                Location to = anchor.clone();
                to.setYaw(t.getLocation().getYaw());
                to.setPitch(t.getLocation().getPitch());
                t.teleport(to);
            }
        });
    }

    /** Vanish from every player that does not trust... that you do not trust. */
    public void hide(Player p, int ticks) {
        hiddenUntil.put(p.getUniqueId(), System.currentTimeMillis() + ticks * 50L);
        for (Player o : Bukkit.getOnlinePlayers()) {
            if (o == p || trusts(p, o.getUniqueId())) continue;
            o.hidePlayer(plugin, p);
        }
        Fx.later(ticks, () -> unhide(p));
    }

    public void unhide(Player p) {
        Long t = hiddenUntil.get(p.getUniqueId());
        if (t != null && t > System.currentTimeMillis() + 100) return;
        hiddenUntil.remove(p.getUniqueId());
        for (Player o : Bukkit.getOnlinePlayers()) o.showPlayer(plugin, p);
    }

    public void forceUnhide(Player p) {
        hiddenUntil.remove(p.getUniqueId());
        for (Player o : Bukkit.getOnlinePlayers()) o.showPlayer(plugin, p);
    }

    public boolean isHidden(Player p) {
        Long t = hiddenUntil.get(p.getUniqueId());
        return t != null && t > System.currentTimeMillis();
    }

    public void fly(Player p, double sec) {
        data(p).set("fly", sec);
        p.setAllowFlight(true);
        p.setFlying(true);
    }

    private void endFly(Player p) {
        if (p.getGameMode() == GameMode.SURVIVAL || p.getGameMode() == GameMode.ADVENTURE) {
            p.setFlying(false);
            p.setAllowFlight(false);
        }
        data(p).set("nofall", 8);
    }

    /** Temporary attribute change, removed after sec. */
    public void tempAttr(LivingEntity e, Attribute a, double amt, AttributeModifier.Operation op, double sec) {
        AttributeInstance inst = e.getAttribute(a);
        if (inst == null) return;
        NamespacedKey key = Keys.of("t_" + (tempCounter++));
        inst.addModifier(new AttributeModifier(key, amt, op, EquipmentSlotGroup.ANY));
        temps.computeIfAbsent(e.getUniqueId(), k -> new ArrayList<>()).add(new Object[]{a, key});
        Fx.later((int) (sec * 20), () -> {
            AttributeInstance i = e.getAttribute(a);
            if (i != null) i.removeModifier(key);
            List<Object[]> l = temps.get(e.getUniqueId());
            if (l != null) l.removeIf(o -> o[1].equals(key));
        });
    }

    /** Removes leftover temporary modifiers (after a crash or on quit). */
    public void stripTemps(LivingEntity e) {
        for (Attribute a : PASSIVE_ATTRS) {
            AttributeInstance inst = e.getAttribute(a);
            if (inst == null) continue;
            for (AttributeModifier m : new ArrayList<>(inst.getModifiers())) {
                NamespacedKey k = m.getKey();
                if (k.getNamespace().equals(plugin.getName().toLowerCase()) && k.getKey().startsWith("t_")) inst.removeModifier(m);
            }
        }
        temps.remove(e.getUniqueId());
    }

    // ------------------------------------------ FLAGS ------------------------------------------ //

    public double flag(Player p, Flag f) {
        EnumMap<Flag, Double> m = flagCache.get(p.getUniqueId());
        return m == null ? 0 : m.getOrDefault(f, 0.0);
    }

    public static boolean inSun(Player p) {
        World w = p.getWorld();
        long t = w.getTime();
        return w.getEnvironment() == World.Environment.NORMAL && t < 12300 && !w.hasStorm()
                && p.getEyeLocation().getBlock().getLightFromSky() >= 15;
    }

    public static boolean isNight(Player p) {
        World w = p.getWorld();
        long t = w.getTime();
        return w.getEnvironment() == World.Environment.NORMAL && t >= 13000 && t <= 23000;
    }

    // ------------------------------------------ PASSIVES ------------------------------------------ //

    private void setMod(Player p, Attribute a, String name, double amt, AttributeModifier.Operation op) {
        AttributeInstance inst = p.getAttribute(a);
        if (inst == null) return;
        NamespacedKey key = Keys.of(name);
        AttributeModifier cur = inst.getModifier(key);
        if (amt == 0) {
            if (cur != null) inst.removeModifier(key);
            return;
        }
        if (cur != null && Math.abs(cur.getAmount() - amt) < 1e-6 && cur.getOperation() == op) return;
        if (cur != null) inst.removeModifier(key);
        inst.addModifier(new AttributeModifier(key, amt, op, EquipmentSlotGroup.ANY));
    }

    /** Recompute and apply every passive. Called each second and when the Sequence changes. */
    public void refresh(Player p) {
        BeyonderData d = data(p);
        EnumMap<Flag, Double> flags = new EnumMap<>(Flag.class);
        Map<Attribute, Double> attrs = new HashMap<>();
        Map<PotionEffectType, Integer> effects = new HashMap<>();
        double speed = 0;
        Pathway path = d.path();
        if (d.isBeyonder() && path != null) {
            attrs.put(Attribute.MAX_HEALTH, (9 - d.seq) * 2.0);
            for (int s = 9; s >= d.seq; s--) {
                Pathway.Sequence q = path.get(s);
                if (q == null || q.passive() == null) continue;
                Passive ps = q.passive();
                ps.flags.forEach((f, v) -> flags.merge(f, v, Math::max));
                ps.attrs.forEach((a, v) -> attrs.merge(a, v, Double::sum));
                ps.effects.forEach((e, amp) -> effects.merge(e, amp, Math::max));
                speed += ps.speedPct;
            }
        }
        flagCache.put(p.getUniqueId(), flags);
        for (Attribute a : PASSIVE_ATTRS) {
            if (a == Attribute.MOVEMENT_SPEED) continue;
            setMod(p, a, "p_" + a.getKey().getKey().replace('.', '_'), attrs.getOrDefault(a, 0.0), AttributeModifier.Operation.ADD_NUMBER);
        }
        setMod(p, Attribute.MOVEMENT_SPEED, "p_speed", speed, AttributeModifier.Operation.ADD_SCALAR);
        AttributeInstance mh = p.getAttribute(Attribute.MAX_HEALTH);
        if (mh != null && p.getHealth() > mh.getValue()) p.setHealth(mh.getValue());

        for (Map.Entry<PotionEffectType, Integer> e : effects.entrySet()) {
            int dur = e.getKey() == PotionEffectType.NIGHT_VISION ? 300 : 60;
            p.addPotionEffect(new PotionEffect(e.getKey(), dur, e.getValue(), true, false, true));
        }
    }

    // ------------------------------------------ TICK ------------------------------------------ //

    /** Every second. */
    public void tickSecond() {
        long now = System.currentTimeMillis();
        stunned.values().removeIf(t -> t < now);
        marks.values().forEach(m -> m.values().removeIf(t -> t < now));
        marks.values().removeIf(Map::isEmpty);
        farm.values().removeIf(t -> t < now);

        for (Player p : Bukkit.getOnlinePlayers()) {
            BeyonderData d = data(p);
            if (d.states.containsKey("fly") && !d.has("fly")) { d.clear("fly"); endFly(p); }
            refresh(p);
            if (!d.isBeyonder()) continue;
            Pathway path = d.path();
            if (path == null) continue;

            // spirituality
            d.spirit = Math.min(d.maxSpirit(), d.spirit + d.maxSpirit() * 0.02 + 1);

            // sanity
            if (!d.has("lost")) {
                if (!d.inCombat()) d.sanity = Math.min(100, d.sanity + 0.4);
                if (d.sanity < 30) madness(p, d);
                if (d.sanity <= 0) loseControl(p, d);
            } else {
                lostTick(p, d, path);
            }

            // flag passives
            if (flag(p, Flag.NIGHT_POWER) > 0 && isNight(p)) {
                p.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, 60, 0, true, false, true));
                p.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 60, 0, true, false, true));
            }
            if (flag(p, Flag.SUN_POWER) > 0 && inSun(p)) {
                p.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, 60, 0, true, false, true));
            }
            AttributeInstance mh = p.getAttribute(Attribute.MAX_HEALTH);
            double max = mh == null ? 20 : mh.getValue();
            if (flag(p, Flag.RAGE) > 0 && p.getHealth() < max * 0.5) {
                p.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, 60, 0, true, false, true));
            }
            if (flag(p, Flag.LAST_STAND) > 0 && p.getHealth() < max * 0.3) {
                p.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, 60, 0, true, false, true));
            }
            if (flag(p, Flag.DARK_RESIST) > 0) {
                p.removePotionEffect(PotionEffectType.BLINDNESS);
                p.removePotionEffect(PotionEffectType.DARKNESS);
            }
            if (flag(p, Flag.HUNGER_IMMUNE) > 0 && p.getFoodLevel() < 18) p.setFoodLevel(18);
            if (flag(p, Flag.SPIRIT_VISION) > 0) spiritVision(p);
            if (flag(p, Flag.DANGER_SENSE) > 0) dangerSense(p, d);
            if (flag(p, Flag.GROWTH) > 0) growth(p);

            // time-based acting
            actingTick(p, d, path);
            d.dirty = true;
        }
    }

    private void actingTick(Player p, BeyonderData d, Pathway path) {
        switch (path.acting) {
            case SUNLIGHT -> { if (inSun(p)) digest(p, Acting.SUNLIGHT, 0.25); }
            case NIGHT -> { if (isNight(p)) digest(p, Acting.NIGHT, 0.25); }
            case DARK -> { if (p.getLocation().getBlock().getLightLevel() <= 5) digest(p, Acting.DARK, 0.25); }
            case WATER -> { if (p.isInWater() || p.isInRain()) digest(p, Acting.WATER, 0.3); }
            case NEAR_PLAYERS -> {
                for (Player o : p.getWorld().getPlayers()) {
                    if (o != p && o.getLocation().distanceSquared(p.getLocation()) < 400 && !isHidden(o)) {
                        digest(p, Acting.NEAR_PLAYERS, 0.3);
                        break;
                    }
                }
            }
            default -> {}
        }
    }

    private void madness(Player p, BeyonderData d) {
        if (ThreadLocalRandom.current().nextInt(8) != 0) return;
        String[] lines = {"...do you hear them?", "...let go...", "...it's so loud...", "...you are not you...", "...listen..."};
        bar(p, "&8&o" + lines[ThreadLocalRandom.current().nextInt(lines.length)]);
        p.playSound(p.getLocation(), "ambient.cave", 0.7f, (float) Fx.rand(0.5, 1.2));
        if (d.sanity < 15) p.addPotionEffect(new PotionEffect(PotionEffectType.NAUSEA, 100, 0, true, false, false));
    }

    private void spiritVision(Player p) {
        for (Entity e : p.getNearbyEntities(24, 12, 24)) {
            if (!(e instanceof LivingEntity le)) continue;
            boolean hidden = le.isInvisible() || le.hasPotionEffect(PotionEffectType.INVISIBILITY)
                    || (e instanceof Player o && isHidden(o));
            if (!hidden) continue;
            Location l = e.getLocation().add(0, 1, 0);
            p.spawnParticle(Particle.DUST, l, 6, 0.25, 0.5, 0.25, 0, new Particle.DustOptions(Color.fromRGB(190, 200, 255), 1.2f));
        }
    }

    private void dangerSense(Player p, BeyonderData d) {
        if (d.has("dangerCd")) return;
        for (Player o : p.getWorld().getPlayers()) {
            if (o == p || !isEnemy(p, o)) continue;
            if (o.getLocation().distanceSquared(p.getLocation()) > 400) continue;
            Vector to = p.getEyeLocation().toVector().subtract(o.getEyeLocation().toVector()).normalize();
            if (o.getEyeLocation().getDirection().dot(to) > 0.975 && o.hasLineOfSight(p)) {
                bar(p, "&c⚠ " + Txt.small("someone is watching you"));
                p.playSound(p.getLocation(), "block.note_block.bell", 0.6f, 0.6f);
                d.set("dangerCd", 6);
                return;
            }
        }
    }

    private void growth(Player p) {
        Location c = p.getLocation();
        for (int i = 0; i < 6; i++) {
            Block b = c.clone().add(Fx.rand(-6, 6), Fx.rand(-2, 2), Fx.rand(-6, 6)).getBlock();
            if (b.getBlockData() instanceof Ageable a && a.getAge() < a.getMaximumAge()) {
                a.setAge(a.getAge() + 1);
                b.setBlockData(a);
                b.getWorld().spawnParticle(Particle.HAPPY_VILLAGER, b.getLocation().add(0.5, 0.5, 0.5), 3, 0.3, 0.3, 0.3, 0);
            }
        }
    }

    // ------------------------------------------ HUD ------------------------------------------ //

    public void tickHud() {
        if (!plugin.getConfig().getBoolean("hud", true)) return;
        long now = System.currentTimeMillis();
        for (Player p : Bukkit.getOnlinePlayers()) {
            BeyonderData d = data(p);
            if (!d.isBeyonder() || d.muteHudUntil > now) continue;
            Pathway path = d.path();
            if (path == null) continue;
            StringBuilder s = new StringBuilder();
            for (int i = 0; i < 5; i++) {
                Ability ab = com.beyonders.path.Pathways.ability(d.slots[i]);
                String sel = d.keys && d.selected == i ? "&n" : "";
                if (ab == null) { s.append("&8").append(SLOT_NUM[i]).append("  "); continue; }
                long left = plugin.abilities().cooldownLeft(d, ab);
                if (left > 0) s.append("&8").append(sel).append(SLOT_NUM[i]).append("&r &7").append(left).append("  ");
                else s.append(ab.path.hex).append(sel).append(SLOT_NUM[i]).append("&r  ");
            }
            String san = d.sanity < 30 ? "&4" : d.sanity < 60 ? "&6" : "&a";
            if (d.has("lost")) {
                s = new StringBuilder("&4&l" + Txt.small("losing control") + " &c" + (d.left("lost") / 1000) + "s  ");
            }
            s.append("&8│ ").append(path.hex).append(Txt.small("seq ")).append(d.seq)
                    .append(" &8│ &d⚗ ").append((int) d.digestPct()).append("%")
                    .append(" &8│ &b✦ ").append((int) d.spirit)
                    .append(" &8│ ").append(san).append("☯ ").append((int) d.sanity);
            p.sendActionBar(Txt.c(s.toString()));
        }
    }

    // ------------------------------------------ DIGESTION ------------------------------------------ //

    public void digest(Player p, Acting act, double pts) {
        BeyonderData d = data(p);
        if (!d.isBeyonder()) return;
        Pathway path = d.path();
        if (path == null) return;
        boolean match = path.acting == act;
        if (!match && act != Acting.CAST) return;
        double before = d.digestPct();
        d.digestion = Math.min(d.needed() * 1.5, d.digestion + pts * plugin.getConfig().getDouble("digestion-speed", 1.0));
        double after = d.digestPct();
        if (before < 100 && after >= 100 && d.seq > 0) {
            msg(p, "&d⚗ " + path.hex + "&l" + path.get(d.seq).word() + " &dis fully digested. &8· &7You can drink the next potion safely.");
            p.playSound(p.getLocation(), "block.amethyst_block.resonate", 1f, 1.2f);
        }
        if (match && act != Acting.CAST && ThreadLocalRandom.current().nextInt(4) == 0 && d.muteHudUntil < System.currentTimeMillis()) {
            p.spawnParticle(Particle.WITCH, p.getLocation().add(0, 2.1, 0), 2, 0.2, 0.1, 0.2, 0);
        }
    }

    public void sanity(Player p, double delta) {
        BeyonderData d = data(p);
        if (!d.isBeyonder()) return;
        d.sanity = Math.max(0, Math.min(100, d.sanity + delta));
    }

    // ------------------------------------------ LOSING CONTROL ------------------------------------------ //

    public void loseControl(Player p, BeyonderData d) {
        if (d.has("lost")) return;
        Pathway path = d.path();
        int secs = plugin.getConfig().getInt("lose-control.seconds", 30);
        d.set("lost", secs);
        Bukkit.broadcast(Txt.c("&4⚠ &c" + p.getName() + " &4is losing control! &8· " + path.title()));
        p.showTitle(Title.title(Txt.c("&4&l" + Txt.small("losing control")), Txt.c("&7Kill them before it's too late."),
                Title.Times.times(Duration.ofMillis(200), Duration.ofSeconds(3), Duration.ofMillis(800))));
        Location l = p.getLocation();
        Fx.sounds(l, "entity.warden.roar:1:0.8, entity.wither.spawn:0.6:1.4, ambient.soul_sand_valley.mood:1:0.6");
        Fx.shockwave(l.clone().add(0, 0.2, 0), 8, 14, path.c1, Color.BLACK);
        Disp.text(l.clone().add(0, 2.6, 0), "&4&l⚠", 3f, 60);
    }

    private void lostTick(Player p, BeyonderData d, Pathway path) {
        p.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, 40, 1, true, false, true));
        p.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 40, 1, true, false, true));
        p.addPotionEffect(new PotionEffect(PotionEffectType.GLOWING, 40, 0, true, false, true));
        Location l = p.getLocation().add(0, 1, 0);
        Fx.p(l, Particle.SQUID_INK, 6, 0.4, 0.6, 0.4, 0.02);
        Fx.ring(p.getLocation().add(0, 0.1, 0), 1.2, 14, path.c2, Color.BLACK, 1.4f);
        Fx.burst(l, path.c1, Color.BLACK, 4, 1.5);
        if (d.left("lost") < 1100) {
            d.clear("lost");
            if (plugin.getConfig().getBoolean("lose-control.lethal", true)) {
                d.set("lostDeath", 5);
                Fx.sounds(p.getLocation(), "entity.wither.death:0.8:0.6, block.beacon.deactivate:1:0.5");
                p.setHealth(0);
            } else {
                d.sanity = 25;
                msg(p, "&7You claw your way back to yourself. &8(☯ 25)");
            }
        }
    }

    // ------------------------------------------ ADVANCE / FALL ------------------------------------------ //

    public void advance(Player p, Pathway path, int seq, boolean fx) {
        BeyonderData d = data(p);
        boolean fresh = !d.isBeyonder() || !path.id.equals(d.pathway);
        if (fresh) java.util.Arrays.fill(d.slots, null);
        d.pathway = path.id;
        d.seq = seq;
        d.digestion = 0;
        d.spirit = d.maxSpirit();
        if (seq == 0) store.throne(path.id, p.getUniqueId());
        // fill slots: newest abilities first
        String id = path.get(seq).ability().id;
        boolean placed = false;
        for (String s : d.slots) if (id.equals(s)) placed = true;
        if (!placed) {
            for (int i = 0; i < 5 && !placed; i++) {
                if (d.slots[i] == null) { d.slots[i] = id; placed = true; }
            }
        }
        if (!placed) msg(p, "&7New ability unlocked. &8· &7Equip it in &f/beyonder&7.");
        refresh(p);
        store.save(d);
        if (fx) awaken(p, path, seq);
    }

    public void fall(Player p, String reason) {
        BeyonderData d = data(p);
        if (!d.isBeyonder()) return;
        Pathway path = d.path();
        int old = d.seq;
        String oldId = path.get(old).ability().id;
        for (int i = 0; i < 5; i++) if (oldId.equals(d.slots[i])) d.slots[i] = null;
        if (old == 0 && p.getUniqueId().equals(store.throne(path.id))) store.throne(path.id, null);
        d.seq = old + 1;
        d.digestion = 0;
        d.sanity = 60;
        if (d.seq > 9) {
            d.pathway = null;
            d.seq = 10;
            java.util.Arrays.fill(d.slots, null);
            msg(p, "&c➔ You are no longer a Beyonder. &8(" + reason + ")");
        } else {
            msg(p, "&c➔ You fell to " + path.hex + "&l" + Txt.small("sequence " + d.seq) + " &8· " + path.hex + path.get(d.seq).word() + " &8(" + reason + ")");
        }
        refresh(p);
        store.save(d);
    }

    public void clear(Player p) {
        BeyonderData d = data(p);
        if (d.isBeyonder() && d.seq == 0 && p.getUniqueId().equals(store.throne(d.pathway))) store.throne(d.pathway, null);
        d.pathway = null;
        d.seq = 10;
        d.digestion = 0;
        d.sanity = 100;
        java.util.Arrays.fill(d.slots, null);
        refresh(p);
        store.save(d);
    }

    /** Should this death drop a Sequence? Records the farm timer. */
    public boolean deathFalls(Player victim, Player killer) {
        BeyonderData d = data(victim);
        if (!d.isBeyonder()) return false;
        if (d.has("lostDeath") || d.has("lost")) return true;
        if (killer != null && killer != victim) {
            String key = killer.getUniqueId() + ":" + victim.getUniqueId();
            Long last = farm.get(key);
            long mins = plugin.getConfig().getLong("pvp-death.farm-protection-minutes", 10);
            farm.put(key, System.currentTimeMillis() + mins * 60000);
            if (last != null && last > System.currentTimeMillis()) return false;
            return plugin.getConfig().getBoolean("pvp-death.drop-sequence", true);
        }
        return plugin.getConfig().getBoolean("other-death.drop-sequence", false);
    }

    /** The big effect when someone drinks a potion and advances. */
    public void awaken(Player p, Pathway path, int seq) {
        Location l = p.getLocation();
        Location chest = l.clone().add(0, 1.2, 0);
        String seqName = path.get(seq).word();
        p.showTitle(Title.title(Txt.c(path.hex + "&l" + seqName), Txt.c("&7" + Txt.small("sequence " + seq) + " &8· " + path.title()),
                Title.Times.times(Duration.ofMillis(300), Duration.ofSeconds(3), Duration.ofMillis(900))));
        Fx.sounds(l, "block.beacon.activate:1:0.8, entity.illusioner.cast_spell:1:0.6, block.respawn_anchor.charge:0.8:0.7, entity.evoker.prepare_summon:0.6:1.2");
        Disp.text(l.clone().add(0, 2.6, 0), path.hex + "&l" + path.glyph, 3.2f, 50);
        Fx.repeat(30, 1, i -> {
            double r = 2.6 - i * 0.07;
            Fx.ring(l.clone().add(0, i * 0.08, 0), Math.max(0.4, r), 16, path.c1, path.c2, 1.4f);
            if (i % 5 == 0) Fx.sigil(l.clone().add(0, 0.05, 0), 3, 5, i * 9, path.c1, path.c2);
            if (i % 3 == 0) Fx.helix(l, l.clone().add(0, 3.4, 0), 0.9, 2, path.c1, path.c3, 1.1f);
        });
        Fx.later(30, () -> {
            Fx.flash(chest, path.c1, path.c2);
            Fx.shockwave(l.clone().add(0, 0.1, 0), 6, 12, path.c1, path.c2);
            Fx.pillar(l, 6, 1.4, path.c1, path.c2);
            Fx.sound(l, "entity.player.levelup", 1f, 0.6f);
            Fx.sound(l, "item.totem.use", 0.4f, 1.6f);
        });
        if (seq <= 4) {
            Bukkit.broadcast(Txt.c(path.hex + "&l" + path.glyph + " &f" + p.getName() + " &7has become " + path.hex + "&l" + seqName + " &8(" + Txt.small("sequence " + seq) + ")"));
            for (Player o : Bukkit.getOnlinePlayers()) o.playSound(o.getLocation(), "ui.toast.challenge_complete", 0.6f, 0.7f);
        }
    }

    // ------------------------------------------ LIFECYCLE ------------------------------------------ //

    public void onJoin(Player p) {
        BeyonderData d = data(p);
        stripTemps(p);
        d.states.clear();
        d.cooldowns.clear();
        if (d.isBeyonder() && d.path() == null) clear(p);
        refresh(p);
        for (UUID h : new HashSet<>(hiddenUntil.keySet())) {
            Player hp = Bukkit.getPlayer(h);
            if (hp != null && isHidden(hp) && !trusts(hp, p.getUniqueId())) p.hidePlayer(plugin, hp);
        }
    }

    public void onQuit(Player p) {
        BeyonderData d = data(p);
        if (d.states.containsKey("fly")) endFly(p);
        forceUnhide(p);
        stripTemps(p);
        flagCache.remove(p.getUniqueId());
        store.unload(p.getUniqueId());
    }

    public void shutdown() {
        for (Player p : Bukkit.getOnlinePlayers()) {
            BeyonderData d = data(p);
            if (d.states.containsKey("fly")) endFly(p);
            forceUnhide(p);
            stripTemps(p);
        }
        Set<UUID> ids = new HashSet<>(stunned.keySet());
        for (UUID id : ids) {
            Entity e = Bukkit.getEntity(id);
            if (e instanceof Mob m) m.setAware(true);
        }
        store.saveAll();
    }
}
