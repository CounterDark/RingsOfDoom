package dev.counterdark.ringsofdoom.difficulty;

/** Mob level formula and v0.1 stat scaling (DESIGN §4.1, §4.2). Pure functions, covered by LevelMathTest. */
public final class LevelMath {
    private LevelMath() {}

    /**
     * L = max(1, round(k · m_dim · D · regionMult) + regionOffset + tierBonus).
     *
     * @param k            global level factor (config)
     * @param dimMult      m_dim, the dimension multiplier
     * @param difficulty   D(ring)
     * @param regionMult   region level multiplier
     * @param regionOffset region level offset (picked per spawn from the region's range)
     * @param tierBonus    bonus from the nearest player's World Tier
     */
    public static int level(double k, double dimMult, double difficulty, double regionMult, int regionOffset, int tierBonus) {
        return withOffset(baseLevel(k, dimMult, difficulty, regionMult), regionOffset, tierBonus);
    }

    /** round(k · m_dim · D · regionMult): the part of the level that is the same for every spawn at a position. */
    public static int baseLevel(double k, double dimMult, double difficulty, double regionMult) {
        return (int) Math.round(k * dimMult * difficulty * regionMult);
    }

    /** max(1, base + offset + tierBonus). */
    public static int withOffset(int baseLevel, int offset, int tierBonus) {
        return Math.max(1, baseLevel + offset + tierBonus);
    }

    /**
     * Average level of spawns at a position, the middle of the region's offset range (shown in the region title).
     * A .5 middle rounds up.
     */
    public static int averageLevel(int baseLevel, int offsetMin, int offsetMax, int tierBonus) {
        return (int) Math.max(1, Math.round(baseLevel + (offsetMin + offsetMax) / 2.0 + tierBonus));
    }

    /**
     * Fraction added on top of the base value at level L: perLevel · (L − 1).
     * Used with ADD_MULTIPLIED_BASE, so the result is base × (1 + perLevel · (L − 1)).
     */
    public static double levelBonus(int level, double perLevel) {
        return perLevel * (Math.max(1, level) - 1);
    }
}
