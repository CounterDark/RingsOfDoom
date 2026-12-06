package dev.counterdark.ringsofdoom.region;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;

/** Checks the seeded region profile roll of DESIGN §3.2. */
class RegionRollerTest {
    /** The forest example from DESIGN §3.2. */
    private static final RegionRoller.Spec FOREST = new RegionRoller.Spec(
            1.0, 0.1, -1, 0, 1, 3,
            Map.of("poison", 30.0, "fire", 10.0, "cold", 5.0),
            Map.of("all_rounder", 40.0, "offensive", 30.0, "defensive", 30.0),
            0.5, 2.0);

    @Test
    void sameSeedGivesSameProfile() {
        assertEquals(RegionRoller.roll(99L, FOREST), RegionRoller.roll(99L, FOREST));
    }

    @Test
    void differentSeedsGiveDifferentProfiles() {
        assertNotEquals(RegionRoller.roll(1L, FOREST), RegionRoller.roll(2L, FOREST));
    }

    @Test
    void mapOrderDoesNotChangeTheRoll() {
        Map<String, Double> reversed = new LinkedHashMap<>();
        reversed.put("cold", 5.0);
        reversed.put("fire", 10.0);
        reversed.put("poison", 30.0);
        RegionRoller.Spec same = new RegionRoller.Spec(1.0, 0.1, -1, 0, 1, 3, reversed, FOREST.archetypes(), 0.5, 2.0);
        assertEquals(RegionRoller.roll(7L, FOREST), RegionRoller.roll(7L, same));
    }

    @Test
    void valuesStayInsideTheirRanges() {
        for (long seed = 0; seed < 5_000; seed++) {
            RegionRoller.Rolled r = RegionRoller.roll(seed, FOREST);
            assertTrue(r.levelMult() >= 0.9 && r.levelMult() <= 1.1, "levelMult " + r.levelMult());
            assertTrue(r.offsetMin() >= -1 && r.offsetMin() <= 0, "offsetMin " + r.offsetMin());
            assertTrue(r.offsetMax() >= 1 && r.offsetMax() <= 3, "offsetMax " + r.offsetMax());
            assertTrue(r.offsetMax() >= r.offsetMin());
        }
    }

    /** The heaviest base element should be the dominant one most often, but not always. */
    @Test
    void dominantElementFollowsWeights() {
        Map<String, Integer> counts = new HashMap<>();
        for (long seed = 0; seed < 10_000; seed++) {
            counts.merge(RegionRoller.roll(seed, FOREST).dominantElement(), 1, Integer::sum);
        }
        assertTrue(counts.get("poison") > counts.get("fire"));
        assertTrue(counts.get("fire") > counts.get("cold"));
        assertTrue(counts.get("cold") > 0);
    }

    @Test
    void dominantElementIsBoosted() {
        RegionRoller.Rolled r = RegionRoller.roll(5L, FOREST);
        double baseDominant = FOREST.elements().get(r.dominantElement());
        // varied weight is within ±50%, then ×2
        double weight = r.elementWeights().get(r.dominantElement());
        assertTrue(weight >= baseDominant * 0.5 * 2 && weight <= baseDominant * 1.5 * 2, "weight " + weight);
    }

    @Test
    void noElementsMeansNoDominantElement() {
        RegionRoller.Spec empty = new RegionRoller.Spec(1.0, 0.0, 0, 0, 0, 0, Map.of(), Map.of(), 0.5, 2.0);
        RegionRoller.Rolled r = RegionRoller.roll(3L, empty);
        assertNull(r.dominantElement());
        assertEquals(1.0, r.levelMult());
        assertEquals(0, r.offsetMin());
        assertEquals(0, r.offsetMax());
    }

    @Test
    void offsetMaxNeverBelowOffsetMin() {
        // Overlapping ranges: min can roll 2, max can roll 0.
        RegionRoller.Spec overlap = new RegionRoller.Spec(1.0, 0.0, 0, 2, 0, 2, Map.of(), Map.of(), 0.0, 1.0);
        for (long seed = 0; seed < 1_000; seed++) {
            RegionRoller.Rolled r = RegionRoller.roll(seed, overlap);
            assertTrue(r.offsetMax() >= r.offsetMin());
        }
    }
}
