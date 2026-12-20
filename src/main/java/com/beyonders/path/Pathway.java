package com.beyonders.path;

import com.beyonders.util.Txt;
import org.bukkit.Color;
import org.bukkit.Material;

/** One of the 22 pathways. Holds Sequence 9 (index 9) down to Sequence 0 (index 0). */
public final class Pathway {

    public record Sequence(int seq, String name, String word, Passive passive, Ability ability) {}

    public final String id;
    public final String name;
    public final String word;
    public final String glyph;
    public final Color c1, c2, c3;
    public final String hex, hex2;
    public final Material icon;
    public final Material signature;
    public final Acting acting;
    public final String tagline;
    private final Sequence[] seqs = new Sequence[10];

    public Pathway(String id, String name, String glyph, Color c1, Color c2, Color c3,
                   Material icon, Material signature, Acting acting, String tagline) {
        this.id = id;
        this.name = name;
        this.word = Txt.small(name);
        this.glyph = glyph;
        this.c1 = c1;
        this.c2 = c2;
        this.c3 = c3;
        this.hex = Txt.hex(c1);
        this.hex2 = Txt.hex(c3);
        this.icon = icon;
        this.signature = signature;
        this.acting = acting;
        this.tagline = tagline;
    }

    public Pathway seq(int s, String name, Passive passive, String abName, int cd, int cost, String abDesc, Ability.Cast cast) {
        Ability ab = new Ability(this, s, abName, cd, cost, abDesc, cast);
        seqs[s] = new Sequence(s, name, Txt.small(name), passive, ab);
        return this;
    }

    public Sequence get(int s) {
        if (s < 0 || s > 9) return null;
        return seqs[s];
    }

    public String title() { return hex + "&l" + glyph + " " + word; }
}
