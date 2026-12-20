package com.beyonders.path;

import org.bukkit.attribute.Attribute;
import org.bukkit.potion.PotionEffectType;

import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;

/** A Sequence passive: permanent effects, attribute bonuses and flags. Built fluently. */
public final class Passive {

    public final String desc;
    public final Map<PotionEffectType, Integer> effects = new LinkedHashMap<>();
    public final Map<Attribute, Double> attrs = new LinkedHashMap<>();
    public final Map<Flag, Double> flags = new EnumMap<>(Flag.class);
    public double speedPct;

    private Passive(String desc) { this.desc = desc; }

    public static Passive of(String desc) { return new Passive(desc); }

    /** Permanent potion effect. amp 0 = level I. */
    public Passive eff(PotionEffectType t, int amp) { effects.put(t, amp); return this; }

    /** Flat attribute bonus. */
    public Passive attr(Attribute a, double amt) { attrs.merge(a, amt, Double::sum); return this; }

    /** Extra hearts. */
    public Passive hearts(double h) { return attr(Attribute.MAX_HEALTH, h * 2); }

    /** Movement speed in percent (0.1 = +10%). */
    public Passive speed(double pct) { speedPct += pct; return this; }

    public Passive flag(Flag f) { flags.put(f, 1.0); return this; }

    public Passive flag(Flag f, double v) { flags.put(f, v); return this; }
}
