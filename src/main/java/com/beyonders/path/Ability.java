package com.beyonders.path;

import com.beyonders.ability.CastCtx;

/** An active ability. One per Sequence. */
public final class Ability {

    @FunctionalInterface
    public interface Cast {
        /** Return true if it went off (starts the cooldown and spends spirituality). */
        boolean run(CastCtx c);
    }

    public final String id;
    public final String name;
    public final String desc;
    public final int cooldown;
    public final int cost;
    public final Cast cast;
    public final Pathway path;
    public final int seq;

    public Ability(Pathway path, int seq, String name, int cooldown, int cost, String desc, Cast cast) {
        this.path = path;
        this.seq = seq;
        this.id = path.id + "_" + seq;
        this.name = name;
        this.cooldown = cooldown;
        this.cost = cost;
        this.desc = desc;
        this.cast = cast;
    }
}
