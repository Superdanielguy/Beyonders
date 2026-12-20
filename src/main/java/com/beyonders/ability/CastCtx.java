package com.beyonders.ability;

import com.beyonders.BeyondersPlugin;
import com.beyonders.core.BeyonderService;
import com.beyonders.data.BeyonderData;
import com.beyonders.fx.Disp;
import com.beyonders.fx.Fx;
import com.beyonders.path.Ability;
import com.beyonders.path.Flag;
import com.beyonders.path.Pathway;
import com.beyonders.util.Txt;
import org.bukkit.Color;
import org.bukkit.FluidCollisionMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.block.Block;
import org.bukkit.entity.AbstractSkeleton;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.entity.Zombie;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

/**
 * Everything an ability needs, in one object. Damage numbers passed in are base values;
 * they grow by 10% for every Sequence the caster is above the ability's own Sequence.
 */
public final class CastCtx {

    @FunctionalInterface
    public interface Impact { void hit(Location at, LivingEntity target); }

    public final Player p;
    public final BeyonderData d;
    public final Ability ab;
    public final Pathway path;
    public final double pow;
    public final Color c1, c2, c3;
    public final String hex;
    private final BeyondersPlugin pl;
    private final BeyonderService svc;

    CastCtx(BeyondersPlugin pl, BeyonderService svc, Player p, BeyonderData d, Ability ab, double pow) {
        this.pl = pl;
        this.svc = svc;
        this.p = p;
        this.d = d;
        this.ab = ab;
        this.path = ab.path;
        this.pow = pow;
        this.c1 = path.c1;
        this.c2 = path.c2;
        this.c3 = path.c3;
        this.hex = path.hex;
    }

    public BeyondersPlugin plugin() { return pl; }
    public BeyonderService svc() { return svc; }

    // ------------------------------------------ MESSAGES ------------------------------------------ //

    public boolean fail(String m) { svc.bar(p, "&c" + m); return false; }
    public void bar(String m) { svc.bar(p, m); }
    public void msg(String m) { svc.msg(p, m); }

    // ------------------------------------------ POSITIONS ------------------------------------------ //

    public World world() { return p.getWorld(); }
    public Location eye() { return p.getEyeLocation(); }
    public Location feet() { return p.getLocation(); }
    public Location chest() { return p.getLocation().add(0, 1.1, 0); }
    public Vector dir() { return p.getEyeLocation().getDirection(); }

    public Vector flat() {
        Vector v = dir().setY(0);
        if (v.lengthSquared() < 1e-4) v = new Vector(0, 0, 1);
        return v.normalize();
    }

    public Vector right() { return flat().crossProduct(new Vector(0, 1, 0)).normalize().multiply(-1); }

    public Location ahead(double dist) { return eye().add(dir().multiply(dist)); }
    public Location front(double dist) { return feet().add(flat().multiply(dist)); }
    public static Location up(Location l, double y) { return l.clone().add(0, y, 0); }

    // ------------------------------------------ TARGETING ------------------------------------------ //

    public LivingEntity aim(double range) {
        RayTraceResult r = world().rayTrace(eye(), dir(), range, FluidCollisionMode.NEVER, true, 0.8,
                e -> e instanceof LivingEntity le && svc.isEnemy(p, le));
        return r != null && r.getHitEntity() instanceof LivingEntity le ? le : null;
    }

    public Player aimAlly(double range) {
        RayTraceResult r = world().rayTrace(eye(), dir(), range, FluidCollisionMode.NEVER, true, 1.0,
                e -> e instanceof Player o && svc.isAlly(p, o));
        return r != null && r.getHitEntity() instanceof Player o ? o : null;
    }

    public Location aimAt(double range) {
        RayTraceResult r = world().rayTraceBlocks(eye(), dir(), range, FluidCollisionMode.NEVER, true);
        if (r != null) return r.getHitPosition().toLocation(world()).subtract(dir().multiply(0.2));
        return ahead(range);
    }

    public Location ground(Location l) {
        Location q = l.clone();
        for (int i = 0; i < 4 && q.getBlock().getType().isSolid(); i++) q.add(0, 1, 0);
        for (int i = 0; i < 30 && q.getY() > q.getWorld().getMinHeight() && !q.clone().add(0, -1, 0).getBlock().getType().isSolid(); i++) q.add(0, -1, 0);
        q.setY(Math.floor(q.getY()));
        return q;
    }

    /** Where you look: the enemy's feet if you look at one, else the ground. */
    public Location aimGround(double range) {
        LivingEntity t = aim(range);
        return t != null ? t.getLocation() : ground(aimAt(range));
    }

    public boolean enemy(Entity e) { return svc.isEnemy(p, e); }

    public List<LivingEntity> enemies(Location l, double r) {
        List<LivingEntity> out = new ArrayList<>();
        for (LivingEntity e : l.getWorld().getNearbyLivingEntities(l, r)) {
            if (e.getLocation().add(0, e.getHeight() / 2, 0).distanceSquared(l) > (r + 0.6) * (r + 0.6)) continue;
            if (svc.isEnemy(p, e)) out.add(e);
        }
        return out;
    }

    public List<Player> allies(Location l, double r, boolean self) {
        List<Player> out = new ArrayList<>();
        for (Player o : l.getWorld().getPlayers()) {
            if (o.getLocation().distanceSquared(l) > r * r || o.isDead()) continue;
            if (o == p ? self : svc.isAlly(p, o)) out.add(o);
        }
        return out;
    }

    public LivingEntity nearest(Location l, double r) {
        LivingEntity best = null;
        double bd = Double.MAX_VALUE;
        for (LivingEntity e : enemies(l, r)) {
            double dd = e.getLocation().distanceSquared(l);
            if (dd < bd) { bd = dd; best = e; }
        }
        return best;
    }

    // ------------------------------------------ ON ENTITIES ------------------------------------------ //

    public void hit(LivingEntity t, double dmg) { svc.damage(p, t, dmg * pow, false, ab); }
    public void trueHit(LivingEntity t, double dmg) { svc.damage(p, t, dmg * pow, true, ab); }

    public List<LivingEntity> hitAll(Location l, double r, double dmg) {
        List<LivingEntity> list = enemies(l, r);
        for (LivingEntity e : list) hit(e, dmg);
        return list;
    }

    public void eff(LivingEntity t, PotionEffectType type, double sec, int amp) {
        t.addPotionEffect(new PotionEffect(type, (int) (sec * 20), amp, false, true, true));
    }

    public void self(PotionEffectType type, double sec, int amp) {
        p.addPotionEffect(new PotionEffect(type, (int) (sec * 20), amp, false, false, true));
    }

    public void heal(LivingEntity t, double amt) {
        svc.heal(t, amt * pow);
        Fx.p(t.getLocation().add(0, 1.8, 0), Particle.HEART, 2, 0.3, 0);
    }

    public void knock(LivingEntity t, Location from, double str, double up) {
        Vector v = t.getLocation().toVector().subtract(from.toVector()).setY(0);
        if (v.lengthSquared() < 0.01) v = new Vector(Fx.rand(-1, 1), 0, Fx.rand(-1, 1));
        v.normalize().multiply(str).setY(up);
        t.setVelocity(v);
    }

    public void launch(LivingEntity t, double up) { t.setVelocity(t.getVelocity().setY(up)); }

    public void pull(LivingEntity t, Location to, double str) {
        Vector v = to.toVector().subtract(t.getLocation().toVector());
        if (v.lengthSquared() < 0.01) return;
        t.setVelocity(v.normalize().multiply(str).setY(Math.max(0.2, v.getY() * 0.1 + 0.25)));
    }

    public void stun(LivingEntity t, double sec) { svc.stun(t, (int) (sec * 20)); }

    public void silence(LivingEntity t, double sec) {
        if (t instanceof Player o) {
            svc.data(o).set("silenced", sec);
            svc.bar(o, "&cSilenced &8· &7" + (int) sec + "s");
        }
    }

    public void mark(LivingEntity t, double sec) { svc.mark(p, t, sec); }

    public void cleanse(LivingEntity t) {
        for (PotionEffect e : new ArrayList<>(t.getActivePotionEffects())) {
            if (isBad(e.getType())) t.removePotionEffect(e.getType());
        }
        t.setFireTicks(0);
    }

    /** Removes good effects from t and returns them. */
    public List<PotionEffect> strip(LivingEntity t) {
        List<PotionEffect> out = new ArrayList<>();
        for (PotionEffect e : new ArrayList<>(t.getActivePotionEffects())) {
            if (!isBad(e.getType()) && e.getDuration() > 0 && e.getDuration() < 20 * 60 * 30) {
                out.add(e);
                t.removePotionEffect(e.getType());
            }
        }
        return out;
    }

    public static boolean isBad(PotionEffectType t) {
        return t == PotionEffectType.SLOWNESS || t == PotionEffectType.MINING_FATIGUE || t == PotionEffectType.INSTANT_DAMAGE
                || t == PotionEffectType.NAUSEA || t == PotionEffectType.BLINDNESS || t == PotionEffectType.HUNGER
                || t == PotionEffectType.WEAKNESS || t == PotionEffectType.POISON || t == PotionEffectType.WITHER
                || t == PotionEffectType.LEVITATION || t == PotionEffectType.UNLUCK || t == PotionEffectType.DARKNESS
                || t == PotionEffectType.GLOWING || t == PotionEffectType.BAD_OMEN;
    }

    public void fire(LivingEntity t, double sec) { t.setFireTicks(Math.max(t.getFireTicks(), (int) (sec * 20))); }

    public void state(String key, double sec) { d.set(key, sec); }

    public void state(LivingEntity t, String key, double sec) {
        if (t instanceof Player o) svc.data(o).set(key, sec);
    }

    public void counter(String key, int n) { d.count(key, n); }

    public void immune(double sec) { d.set("immune", sec); }
    public void hide(double sec) { svc.hide(p, (int) (sec * 20)); }
    public void fly(double sec) { svc.fly(p, sec); }

    public void temp(LivingEntity e, Attribute a, double amt, double sec) {
        svc.tempAttr(e, a, amt, AttributeModifier.Operation.ADD_NUMBER, sec);
    }

    /** extra = added scale (0.5 = 50% bigger). */
    public void grow(double extra, double sec) { temp(p, Attribute.SCALE, extra, sec); }

    // ------------------------------------------ FX SHORTCUTS ------------------------------------------ //

    public void sound(String spec) { Fx.sounds(feet(), spec); }
    public void sound(Location l, String spec) { Fx.sounds(l, spec); }

    public TextDisplay glyph(Location l, String text, float sc, int life) {
        return Disp.text(l, hex + "&l" + text, sc, life);
    }

    public void marker(LivingEntity t, String text) {
        Disp.text(t.getLocation().add(0, t.getHeight() + 0.6, 0), hex + "&l" + text, 1.6f, 24);
    }

    public void ring(Location l, double r) { Fx.ring(l, r, (int) (r * 12 + 8), c1, c2, 1.3f); }
    public void burst(Location l) { Fx.burst(l, c1, c2, 16, 2.2); }
    public void sigil(Location l, double r) { Fx.sigil(l.clone().add(0, 0.05, 0), r, 5, Fx.rand(0, 72), c1, c2); }
    public void wave(Location l, double r) { Fx.shockwave(l.clone().add(0, 0.15, 0), r, (int) Math.max(6, r * 1.4), c1, c2); }
    public void dust(Location l, float s) { Fx.dust(l, c1, c2, s); }
    public void line(Location a, Location b) { Fx.line(a, b, 0.25, c1, c2, 1.2f); }
    public void flash(Location l) { Fx.flash(l, c1, c2); }

    // ------------------------------------------ ARCHETYPES ------------------------------------------ //

    private List<LivingEntity> touching(Location pos, double radius) {
        List<LivingEntity> out = new ArrayList<>();
        for (LivingEntity e : pos.getWorld().getNearbyLivingEntities(pos, radius + 2)) {
            if (!e.getBoundingBox().expand(radius).contains(pos.toVector())) continue;
            if (svc.isEnemy(p, e)) out.add(e);
        }
        return out;
    }

    /** A flying projectile. impact gets target = null when it hits a wall or runs out of range. */
    public void projectile(Location start, Vector dir, double speed, double range, double radius, boolean pierce,
                           Consumer<Location> trail, Impact impact) {
        Vector step = dir.clone().normalize().multiply(0.5);
        int perTick = Math.max(1, (int) Math.round(speed / 0.5));
        int maxSteps = (int) (range / 0.5);
        Location pos = start.clone();
        Set<UUID> hit = new HashSet<>();
        int[] steps = {0};
        Fx.repeat(maxSteps / perTick + 3, 1, t -> {
            for (int k = 0; k < perTick; k++) {
                if (steps[0]++ >= maxSteps) { impact.hit(pos.clone(), null); throw new Fx.Stop(); }
                pos.add(step);
                if (pos.getBlock().getType().isSolid()) { impact.hit(pos.clone().subtract(step), null); throw new Fx.Stop(); }
                if (trail != null) trail.accept(pos.clone());
                for (LivingEntity e : touching(pos, radius)) {
                    if (hit.add(e.getUniqueId())) {
                        impact.hit(pos.clone(), e);
                        if (!pierce) throw new Fx.Stop();
                    }
                }
            }
        });
    }

    /** Shoots from the eyes where you look. */
    public void shoot(double speed, double range, double radius, Consumer<Location> trail, Impact impact) {
        projectile(eye().add(dir().multiply(0.6)).subtract(0, 0.2, 0), dir(), speed, range, radius, false, trail, impact);
    }

    /** A projectile that steers into a target. */
    public void homing(Location start, LivingEntity target, double speed, int maxTicks, Consumer<Location> trail, Impact impact) {
        Location pos = start.clone();
        Vector vel = new Vector(Fx.rand(-0.4, 0.4), Fx.rand(0.2, 0.6), Fx.rand(-0.4, 0.4));
        Fx.repeat(maxTicks, 1, t -> {
            if (!target.isValid() || target.isDead()) { impact.hit(pos.clone(), null); throw new Fx.Stop(); }
            Location aimPt = target.getLocation().add(0, target.getHeight() * 0.6, 0);
            if (aimPt.getWorld() != pos.getWorld()) throw new Fx.Stop();
            Vector want = aimPt.toVector().subtract(pos.toVector());
            double dist = want.length();
            if (dist < 1.0) { impact.hit(pos.clone(), target); throw new Fx.Stop(); }
            vel.multiply(0.6).add(want.normalize().multiply(speed * 0.5));
            if (vel.length() > speed) vel.normalize().multiply(speed);
            int sub = 3;
            for (int i = 0; i < sub; i++) {
                pos.add(vel.clone().multiply(1.0 / sub));
                if (trail != null) trail.accept(pos.clone());
            }
            if (t == maxTicks - 1) impact.hit(pos.clone(), null);
        });
    }

    /** Instant beam where you look. Returns where it ended. */
    public Location beam(double range, double width, boolean pierce, Consumer<Location> step, Consumer<LivingEntity> onHit) {
        Location pos = eye().subtract(0, 0.15, 0);
        Vector d = dir().multiply(0.4);
        Set<UUID> hit = new HashSet<>();
        int n = (int) (range / 0.4);
        for (int i = 0; i < n; i++) {
            pos.add(d);
            if (pos.getBlock().getType().isSolid()) break;
            if (step != null && i > 1) step.accept(pos.clone());
            for (LivingEntity e : touching(pos, width)) {
                if (hit.add(e.getUniqueId())) {
                    onHit.accept(e);
                    if (!pierce) return pos;
                }
            }
        }
        return pos;
    }

    /** A growing shockwave that hits each enemy once as it passes. */
    public void nova(Location c, double r, int ticks, Consumer<LivingEntity> onHit) {
        Fx.shockwave(c.clone().add(0, 0.15, 0), r, ticks, c1, c2);
        Set<UUID> hit = new HashSet<>();
        Fx.repeat(ticks, 1, i -> {
            double cur = r * (i + 1) / ticks;
            for (LivingEntity e : enemies(c, cur)) if (hit.add(e.getUniqueId())) onHit.accept(e);
        });
    }

    /** A lasting area. visual runs every 5 ticks; enemy and ally ticks run every second. */
    public void zone(Location c, double r, int seconds, IntConsumer visual, Consumer<LivingEntity> enemyTick, Consumer<Player> allyTick) {
        Fx.repeat(seconds * 4, 5, i -> {
            if (visual != null) visual.accept(i);
            if (i % 4 == 0) {
                if (enemyTick != null) for (LivingEntity e : enemies(c, r)) enemyTick.accept(e);
                if (allyTick != null) for (Player a : allies(c, r, true)) allyTick.accept(a);
            }
        });
    }

    /** Throw yourself forward. Hits each enemy you pass once. */
    public void dash(Vector vel, int ticks, double hitR, Consumer<Location> trail, Consumer<LivingEntity> onHit) {
        p.setVelocity(vel);
        d.set("nofall", 4);
        Set<UUID> hit = new HashSet<>();
        Fx.repeat(ticks, 1, i -> {
            if (!p.isOnline() || p.isDead()) throw new Fx.Stop();
            if (trail != null) trail.accept(p.getLocation().add(0, 1, 0));
            if (onHit != null) for (LivingEntity e : enemies(p.getLocation().add(0, 1, 0), hitR)) if (hit.add(e.getUniqueId())) onHit.accept(e);
        });
    }

    private static boolean open(Block b) { return !b.getType().isSolid(); }

    /** Teleport where you look, up to dist, without ending in a wall. */
    public Location blink(double dist) {
        Location from = feet();
        RayTraceResult r = world().rayTraceBlocks(eye(), dir(), dist, FluidCollisionMode.NEVER, true);
        double len = r == null ? dist : Math.max(0, r.getHitPosition().distance(eye().toVector()) - 0.8);
        Location to = eye().add(dir().multiply(len)).subtract(0, 1.6, 0);
        Location safe = safe(to);
        if (safe == null) return from;
        safe.setYaw(from.getYaw());
        safe.setPitch(from.getPitch());
        p.teleport(safe);
        p.setFallDistance(0);
        d.set("nofall", 3);
        return safe;
    }

    public Location safe(Location to) {
        for (int up = 0; up <= 3; up++) {
            Location q = to.clone().add(0, up, 0);
            if (open(q.getBlock()) && open(q.clone().add(0, 1, 0).getBlock())) return q;
        }
        return null;
    }

    public void teleport(LivingEntity e, Location to) {
        Location s = safe(to);
        if (s == null) return;
        s.setYaw(e.getLocation().getYaw());
        s.setPitch(e.getLocation().getPitch());
        e.teleport(s);
    }

    public List<Mob> summon(EntityType type, int n, double sec, Location at, Consumer<Mob> setup) {
        List<Mob> out = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            Location l = at.clone().add(Fx.rand(-1.5, 1.5), 0, Fx.rand(-1.5, 1.5));
            Location s = safe(l);
            if (s == null) s = at.clone();
            Entity e = world().spawnEntity(s, type);
            if (!(e instanceof Mob m)) { e.remove(); continue; }
            if (m instanceof Zombie z) { z.setShouldBurnInDay(false); z.setAdult(); }
            if (m instanceof AbstractSkeleton sk) sk.setShouldBurnInDay(false);
            EntityEquipment eq = m.getEquipment();
            if (eq != null) {
                eq.setHelmetDropChance(0); eq.setChestplateDropChance(0); eq.setLeggingsDropChance(0);
                eq.setBootsDropChance(0); eq.setItemInMainHandDropChance(0); eq.setItemInOffHandDropChance(0);
            }
            pl.summons().add(m, p, sec);
            if (setup != null) setup.accept(m);
            Location fx = s.clone().add(0, 1, 0);
            Fx.burst(fx, c1, c2, 10, 1.4);
            Fx.ring(s.clone().add(0, 0.1, 0), 1, 12, c1, c2, 1.2f);
            Fx.p(fx, Particle.SOUL, 4, 0.3, 0.02);
            out.add(m);
        }
        return out;
    }

    public void charm(Mob m, double sec) { pl.summons().charm(m, p, sec); }

    public void lightning(Location l, double dmg, double r) {
        l.getWorld().strikeLightningEffect(l);
        for (LivingEntity e : enemies(l, r)) {
            if (e instanceof Player o && svc.flag(o, Flag.LIGHTNING_IMMUNE) > 0) continue;
            hit(e, dmg);
        }
    }

    /** Things falling from the sky across an area. */
    public void rain(Location c, double r, int n, int overTicks, Material m, double dmg, double hitR) {
        Fx.repeat(n, Math.max(1, overTicks / n), i -> {
            Location tgt = ground(c.clone().add(Fx.rand(-r, r), 3, Fx.rand(-r, r)));
            Location top = tgt.clone().add(Fx.rand(-1.5, 1.5), 12, Fx.rand(-1.5, 1.5));
            Vector fall = tgt.toVector().subtract(top.toVector());
            BlockDisplay b = Disp.beam(top, fall, m, 0.35f, 1.8f, 16);
            Disp.glow(b, c1);
            Disp.drift(b, fall, 8);
            Fx.later(9, () -> {
                Fx.burst(tgt.clone().add(0, 0.3, 0), c1, c2, 8, 1.6);
                Fx.blockBits(tgt.clone().add(0, 0.3, 0), tgt.clone().add(0, -0.5, 0).getBlock().getType(), 10, 0.4);
                Fx.ring(tgt.clone().add(0, 0.1, 0), hitR, 10, c1, c2, 1.2f);
                Fx.sound(tgt, "entity.generic.explode", 0.35f, 1.6f);
                hitAll(tgt.clone().add(0, 0.5, 0), hitR, dmg);
            });
        });
    }

    /** A fake you. It vanishes in a puff when the time is up. */
    public ArmorStand decoy(Location l, double sec) {
        ArmorStand a = world().spawn(l, ArmorStand.class, s -> {
            s.setPersistent(false);
            s.addScoreboardTag("beyondersDecoy");
            s.setArms(true);
            s.setBasePlate(false);
            s.setInvulnerable(true);
            s.setRotation(p.getLocation().getYaw(), 0);
            ItemStack head = new ItemStack(Material.PLAYER_HEAD);
            if (head.getItemMeta() instanceof SkullMeta sm) { sm.setOwningPlayer(p); head.setItemMeta(sm); }
            EntityEquipment eq = s.getEquipment();
            eq.setHelmet(head);
            ItemStack[] armor = p.getInventory().getArmorContents();
            if (armor[2] != null) eq.setChestplate(armor[2].clone());
            if (armor[1] != null) eq.setLeggings(armor[1].clone());
            if (armor[0] != null) eq.setBoots(armor[0].clone());
            eq.setItemInMainHand(p.getInventory().getItemInMainHand().clone());
        });
        Fx.later((int) (sec * 20), () -> {
            if (!a.isValid()) return;
            Fx.p(a.getLocation().add(0, 1, 0), Particle.POOF, 16, 0.3, 0.05);
            Fx.burst(a.getLocation().add(0, 1, 0), c1, c2, 10, 1.5);
            a.remove();
        });
        return a;
    }

    /** A turret that shoots the nearest enemy every period ticks. */
    public void turret(Location l, Material head, double sec, double range, double dmg, int period) {
        Location base = ground(l);
        int life = (int) (sec * 20);
        BlockDisplay stand = Disp.block(base.clone().add(0, 0.45, 0), Material.POLISHED_DEEPSLATE_WALL, 0.5f, 0.9f, 0.5f, life);
        ItemDisplay top = Disp.item(base.clone().add(0, 1.15, 0), head, 0.9f, life);
        Disp.glow(stand, c1);
        Location muzzle = base.clone().add(0, 1.15, 0);
        Fx.sounds(base, "block.anvil.place:0.6:1.4, block.piston.extend:0.8:1.2");
        Fx.repeat(life / period, period, i -> {
            if (!top.isValid()) throw new Fx.Stop();
            LivingEntity t = nearest(muzzle, range);
            Fx.ring(base.clone().add(0, 0.05, 0), 0.6, 8, c1, c2, 0.9f);
            if (t == null) return;
            Location tl = t.getLocation().add(0, t.getHeight() * 0.6, 0);
            Location look = muzzle.clone();
            look.setDirection(tl.toVector().subtract(muzzle.toVector()));
            top.setRotation(look.getYaw(), look.getPitch());
            Fx.line(muzzle, tl, 0.3, c3, c1, 0.9f);
            Fx.p(tl, Particle.CRIT, 6, 0.2, 0.2);
            Fx.sound(muzzle, "entity.arrow.shoot", 0.5f, 1.6f);
            hit(t, dmg);
        });
    }
}
