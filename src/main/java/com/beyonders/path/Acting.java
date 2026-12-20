package com.beyonders.path;

/** The "acting method": what a pathway does to digest its potion. */
public enum Acting {
    CAST("Use your abilities"),
    CAST_SEEN("Perform your abilities in front of other players"),
    TRAVEL("Travel far and wide"),
    NEAR_PLAYERS("Watch other players up close"),
    SUNLIGHT("Stand in the sunlight"),
    WATER("Be in water or in the rain"),
    ENCHANT("Enchant items"),
    DARK("Lurk in the dark"),
    NIGHT("Stay awake through the night"),
    KILL_UNDEAD("Put the undead to rest"),
    MELEE_HITS("Fight up close"),
    HIT_PLAYERS("Hurt other players"),
    KILL_ANY("Hunt anything that lives"),
    XP("Gain experience"),
    CRAFT("Craft items"),
    FISH("Fish"),
    FARM("Harvest crops"),
    BREW("Brew potions"),
    KILL_PLAYER("Kill other players"),
    TAKE_DAMAGE("Endure pain"),
    TRADE("Trade with villagers"),
    KILL_HOSTILE("Slay monsters");

    public final String desc;

    Acting(String desc) { this.desc = desc; }
}
