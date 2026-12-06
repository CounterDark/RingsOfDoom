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
     * @param regionMult   region level multiplier (1.0 until regions exist, M3)
     * @param regionOffset region level offset (0 until regions exist, M3)
     * @param tierBonus    bonus from the nearest player's World Tier
     */
    public static int level(double k, double dimMult, double difficulty, double regionMult, int regionOffset, int tierBonus) {
        long scaled = Math.round(k * dimMult * difficulty * regionMult);
        return (int) Math.max(1, scaled + regionOffset + tierBonus);
    }

    /**
     * Fraction added on top of the base value at level L: perLevel · (L − 1).
     * Used with ADD_MULTIPLIED_BASE, so the result is base × (1 + perLevel · (L − 1)).
     */
    public static double levelBonus(int level, double perLevel) {
        return perLevel * (Math.max(1, level) - 1);
    }
}
