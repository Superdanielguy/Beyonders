package com.beyonders.data;

import com.beyonders.path.Pathway;
import com.beyonders.path.Pathways;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Everything about one player. Saved fields first, runtime-only fields after. */
public final class BeyonderData {

    public final UUID id;

    // saved
    public String pathway;          // null = ordinary person
    public int seq = 10;            // 10 = ordinary, 9..0 = Sequence
    public double digestion;        // acting points toward the next Sequence
    public double sanity = 100;
    public double spirit = 100;
    public final Set<UUID> trusted = new HashSet<>();
    public final String[] slots = new String[5];
    public int selected = 0;
    public boolean keys = false;

    // runtime
    public final Map<String, Long> cooldowns = new HashMap<>();
    public final Map<String, Long> states = new HashMap<>();
    public final Map<String, Integer> counters = new HashMap<>();
    public String lastHitBy;        // last ability id that hit this player (Scribe copies it)
    public long combatUntil;
    public long muteHudUntil;
    public long cheatDeathReady;
    public double travelled;
    public boolean dirty;

    public BeyonderData(UUID id) { this.id = id; }

    public boolean isBeyonder() { return pathway != null && seq <= 9; }

    public Pathway path() { return Pathways.get(pathway); }

    public double needed() { return needed(seq); }

    public static double needed(int seq) { return 100 + (9 - seq) * 60; }

    public double digestPct() {
        if (!isBeyonder()) return 0;
        return Math.min(100, digestion / needed() * 100);
    }

    public double maxSpirit() { return isBeyonder() ? 100 + (9 - seq) * 50 : 0; }

    public boolean has(String state) {
        Long t = states.get(state);
        if (t == null) return false;
        if (t < System.currentTimeMillis()) { states.remove(state); return false; }
        return true;
    }

    public long left(String state) {
        Long t = states.get(state);
        return t == null ? 0 : Math.max(0, t - System.currentTimeMillis());
    }

    public void set(String state, double seconds) {
        states.put(state, System.currentTimeMillis() + (long) (seconds * 1000));
    }

    public void clear(String state) { states.remove(state); }

    public int count(String key) { return counters.getOrDefault(key, 0); }

    public void count(String key, int v) {
        if (v <= 0) counters.remove(key); else counters.put(key, v);
    }

    public boolean inCombat() { return combatUntil > System.currentTimeMillis(); }

    public boolean trusts(UUID other) { return trusted.contains(other); }
}
