package dev.counterdark.ringsofdoom.region;

import java.util.Collections;
import java.util.Map;
import java.util.TreeMap;

import org.jspecify.annotations.Nullable;

/**
 * Rolls a region's profile from its seed and its biome group's base values (DESIGN §3.2).
 * Pure Java, covered by RegionRollerTest. The same seed and spec always give the same result.
 *
 * <p>The roll order is part of the world format: adding a new roll must go at the end, or existing
 * worlds get different regions.
 */
public final class RegionRoller {
    private RegionRoller() {}

    /**
     * Base values of a biome group, without Minecraft types.
     *
     * @param levelMult      base level multiplier
     * @param levelMultVar   ± variance of the multiplier, as a fraction (0.1 = 0.9..1.1 × base)
     * @param offsetMinLow   lowest possible "min offset"
     * @param offsetMinHigh  highest possible "min offset"
     * @param offsetMaxLow   lowest possible "max offset"
     * @param offsetMaxHigh  highest possible "max offset"
     * @param elements       element id → base weight
     * @param archetypes     archetype id → base weight
     * @param weightVariance ± variance of every element/archetype weight, as a fraction
     * @param elementBoost   multiplier for the one boosted (dominant) element
     */
    public record Spec(double levelMult, double levelMultVar,
                       int offsetMinLow, int offsetMinHigh, int offsetMaxLow, int offsetMaxHigh,
                       Map<String, Double> elements, Map<String, Double> archetypes,
                       double weightVariance, double elementBoost) {}

    /**
     * A rolled profile.
     *
     * @param dominantElement the boosted element, or null if the group has no elements
     * @param nameRoll        random number for picking the name adjective (floorMod by the list size)
     */
    public record Rolled(double levelMult, int offsetMin, int offsetMax,
                         Map<String, Double> elementWeights, @Nullable String dominantElement,
                         Map<String, Double> archetypeWeights, long nameRoll) {}

    public static Rolled roll(long seed, Spec spec) {
        RegionHash.Stream rng = new RegionHash.Stream(seed);

        double levelMult = Math.max(0, spec.levelMult() * (1 + rng.nextSigned() * spec.levelMultVar()));
        int offsetMin = rng.nextIntInclusive(spec.offsetMinLow(), spec.offsetMinHigh());
        int offsetMax = Math.max(offsetMin, rng.nextIntInclusive(spec.offsetMaxLow(), spec.offsetMaxHigh()));

        TreeMap<String, Double> elements = vary(rng, spec.elements(), spec.weightVariance());
        String dominant = pick(rng, elements);
        if (dominant != null) elements.put(dominant, elements.get(dominant) * spec.elementBoost());

        Map<String, Double> archetypes = vary(rng, spec.archetypes(), spec.weightVariance());
        long nameRoll = rng.nextLong();

        return new Rolled(levelMult, offsetMin, offsetMax,
                Collections.unmodifiableMap(elements), dominant, Collections.unmodifiableMap(archetypes), nameRoll);
    }

    /** base × (1 ± variance) per entry, in sorted key order so the roll doesn't depend on map order. */
    private static TreeMap<String, Double> vary(RegionHash.Stream rng, Map<String, Double> base, double variance) {
        TreeMap<String, Double> out = new TreeMap<>();
        for (Map.Entry<String, Double> e : new TreeMap<>(base).entrySet()) {
            out.put(e.getKey(), Math.max(0, e.getValue() * (1 + rng.nextSigned() * variance)));
        }
        return out;
    }

    /** Weighted pick, or null if there is nothing with weight > 0. Always uses one roll. */
    static @Nullable String pick(RegionHash.Stream rng, TreeMap<String, Double> weights) {
        double total = 0;
        for (double w : weights.values()) total += w;
        double r = rng.nextDouble() * total;
        if (total <= 0) return null;
        for (Map.Entry<String, Double> e : weights.entrySet()) {
            r -= e.getValue();
            if (r < 0) return e.getKey();
        }
        // Floating-point rounding left r >= 0: take the last entry that has any weight.
        return weights.descendingMap().entrySet().stream().filter(e -> e.getValue() > 0).findFirst().orElseThrow().getKey();
    }
}
