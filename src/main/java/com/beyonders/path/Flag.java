package com.beyonders.path;

/** Passive behaviours handled by listeners. The value is a strength (chance, percent, flat). */
public enum Flag {
    SPIRIT_VISION,     // see invisible things nearby
    DANGER_SENSE,      // warned when an enemy player stares at you
    NO_FALL,           // no fall damage
    FALL_REDUCE,       // value = fraction of fall damage removed
    FIRE_IMMUNE,
    LIGHTNING_IMMUNE,
    DODGE,             // value = chance to dodge melee/projectiles
    LIFESTEAL,         // value = fraction of melee damage healed
    THORNS,            // value = flat damage reflected to melee attackers
    UNDEAD_FRIEND,     // undead mobs ignore you
    NIGHT_POWER,       // Strength + Speed at night
    SUN_POWER,         // Regen + bonus damage in sunlight
    RAGE,              // Strength under half health
    LAST_STAND,        // Resistance under 30% health
    DEMON_SLAYER,      // value = bonus damage % vs undead and nether mobs
    UNDYING,           // survive one killing blow every 5 minutes
    XP_BOOST,          // value = extra xp %
    GROWTH,            // crops around you grow
    DARK_RESIST,       // blindness and darkness are removed
    HUNGER_IMMUNE,
    MELEE_BONUS        // value = flat bonus melee damage
}
