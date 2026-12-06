package dev.counterdark.ringsofdoom.difficulty;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import dev.counterdark.ringsofdoom.ring.RingMath;

class LevelMathTest {
    private static final double K = 1.5;

    /** The rough values listed in the design doc (overworld, no region, Haven). */
    @ParameterizedTest
    @CsvSource({ "0,1", "3,10", "6,22", "10,41", "20,97" })
    void overworldLevelsMatchDesign(int ring, int expected) {
        assertEquals(expected, LevelMath.level(K, 1.0, RingMath.difficulty(ring), 1.0, 0, 0));
    }

    @Test
    void tierBonusAndOffsetAreAddedAfterRounding() {
        // Ring 3: round(1.5 * 6.44) = 10; + offset 2 + Pinnacle 15 = 27
        assertEquals(27, LevelMath.level(K, 1.0, RingMath.difficulty(3), 1.0, 2, 15));
    }

    @Test
    void netherMultiplierRaisesLevel() {
        // Ring 6: round(1.5 * 1.2 * 14.56) = round(26.2) = 26
        assertEquals(26, LevelMath.level(K, 1.2, RingMath.difficulty(6), 1.0, 0, 0));
    }

    @Test
    void levelNeverBelowOne() {
        assertEquals(1, LevelMath.level(K, 1.0, RingMath.difficulty(0), 1.0, -5, 0));
        assertEquals(1, LevelMath.level(0, 1.0, 100, 1.0, 0, 0));
    }

    @Test
    void regionMultiplierScalesBeforeRounding() {
        // Ring 3: round(1.5 * 6.44 * 1.1) = round(10.63) = 11
        assertEquals(11, LevelMath.level(K, 1.0, RingMath.difficulty(3), 1.1, 0, 0));
    }

    @Test
    void averageLevelIsMiddleOfOffsetRange() {
        // base 10, offsets -1..+3 -> middle +1 -> 11; Frontier +3 -> 14
        assertEquals(11, LevelMath.averageLevel(10, -1, 3, 0));
        assertEquals(14, LevelMath.averageLevel(10, -1, 3, 3));
        // middle +0.5 rounds up
        assertEquals(11, LevelMath.averageLevel(10, 0, 1, 0));
        assertEquals(1, LevelMath.averageLevel(1, -5, -3, 0));
    }

    @Test
    void levelBonusIsZeroAtLevelOne() {
        assertEquals(0.0, LevelMath.levelBonus(1, 0.08));
        assertEquals(0.0, LevelMath.levelBonus(0, 0.08)); // invalid levels are treated as 1
    }

    @Test
    void levelBonusIsLinear() {
        // Lv 11 zombie: health x (1 + 0.08 * 10) = x1.8, damage x (1 + 0.05 * 10) = x1.5
        assertEquals(0.8, LevelMath.levelBonus(11, 0.08), 1e-9);
        assertEquals(0.5, LevelMath.levelBonus(11, 0.05), 1e-9);
    }
}
