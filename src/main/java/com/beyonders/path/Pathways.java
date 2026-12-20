package com.beyonders.path;

import com.beyonders.pathways.*;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/** Registry of all 22 pathways. */
public final class Pathways {

    private static final Map<String, Pathway> BY_ID = new LinkedHashMap<>();

    private Pathways() {}

    public static void registerAll() {
        BY_ID.clear();
        add(Fool.build());
        add(Door.build());
        add(ErrorPathway.build());
        add(Visionary.build());
        add(Sun.build());
        add(Tyrant.build());
        add(WhiteTower.build());
        add(HangedMan.build());
        add(Darkness.build());
        add(Death.build());
        add(TwilightGiant.build());
        add(Demoness.build());
        add(RedPriest.build());
        add(Hermit.build());
        add(Paragon.build());
        add(WheelOfFortune.build());
        add(Mother.build());
        add(Moon.build());
        add(Abyss.build());
        add(Chained.build());
        add(BlackEmperor.build());
        add(Justiciar.build());
    }

    private static void add(Pathway p) { BY_ID.put(p.id, p); }

    public static Pathway get(String id) { return id == null ? null : BY_ID.get(id.toLowerCase()); }

    public static Collection<Pathway> all() { return BY_ID.values(); }

    public static List<String> ids() { return new ArrayList<>(BY_ID.keySet()); }

    /** "fool_7" -> the Magician ability. */
    public static Ability ability(String id) {
        if (id == null) return null;
        int i = id.lastIndexOf('_');
        if (i < 0) return null;
        Pathway p = get(id.substring(0, i));
        if (p == null) return null;
        try {
            Pathway.Sequence s = p.get(Integer.parseInt(id.substring(i + 1)));
            return s == null ? null : s.ability();
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** A random ability from another pathway between two Sequences (inclusive). */
    public static Ability random(int fromSeq, int toSeq, Pathway exclude) {
        List<Ability> pool = new ArrayList<>();
        for (Pathway p : BY_ID.values()) {
            if (p == exclude) continue;
            for (int s = Math.min(fromSeq, toSeq); s <= Math.max(fromSeq, toSeq); s++) {
                Pathway.Sequence q = p.get(s);
                if (q != null) pool.add(q.ability());
            }
        }
        return pool.isEmpty() ? null : pool.get(ThreadLocalRandom.current().nextInt(pool.size()));
    }
}
