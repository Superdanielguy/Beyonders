package com.beyonders.util;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Color;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/** Text helpers: "&" codes, "<#RRGGBB>" hex, and small caps. */
public final class Txt {

    private static final LegacyComponentSerializer LEGACY = LegacyComponentSerializer.builder()
            .character('&').hexColors().build();
    private static final Pattern HEX = Pattern.compile("<#([0-9a-fA-F]{6})>");

    private static final String NORMAL = "abcdefghijklmnopqrstuvwxyz";
    private static final String SMALL = "ᴀʙᴄᴅᴇꜰɢʜɪᴊᴋʟᴍɴᴏᴘǫʀꜱᴛᴜᴠᴡxʏᴢ";

    private Txt() {}

    public static Component c(String s) {
        return LEGACY.deserialize(HEX.matcher(s).replaceAll("&#$1")).decoration(TextDecoration.ITALIC, false);
    }

    public static List<Component> lore(List<String> lines) {
        List<Component> out = new ArrayList<>();
        for (String l : lines) out.add(c(l));
        return out;
    }

    /** "Seer of Mysteries" -> "ꜱᴇᴇʀ ᴏꜰ ᴍʏꜱᴛᴇʀɪᴇꜱ" */
    public static String small(String s) {
        StringBuilder b = new StringBuilder();
        for (char ch : s.toLowerCase().toCharArray()) {
            int i = NORMAL.indexOf(ch);
            b.append(i >= 0 ? SMALL.charAt(i) : ch);
        }
        return b.toString();
    }

    public static String hex(Color c) {
        return String.format("<#%02X%02X%02X>", c.getRed(), c.getGreen(), c.getBlue());
    }

    public static String time(long secs) {
        if (secs < 60) return secs + "s";
        long m = secs / 60, r = secs % 60;
        return r == 0 ? m + "m" : m + "m " + r + "s";
    }

    /** Split a long description into lore lines of about 38 chars. */
    public static List<String> wrap(String text, String color) {
        List<String> out = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String word : text.split(" ")) {
            if (line.length() + word.length() > 38 && !line.isEmpty()) {
                out.add(color + line.toString().trim());
                line.setLength(0);
            }
            line.append(word).append(' ');
        }
        if (!line.isEmpty()) out.add(color + line.toString().trim());
        return out;
    }
}
