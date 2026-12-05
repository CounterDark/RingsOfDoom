package dev.counterdark.ringsofdoom.ring;

/**
 * Ring layout of one world (DESIGN §2.2, §2.4). Pure data, no Minecraft classes, so JUnit can use it.
 * A world keeps its own copy in {@link RingParamsData}, so later config edits don't move existing rings.
 *
 * @param baseDistance    B: radius that holds the base rings
 * @param baseRings       number of rings inside B (Rings 0 .. baseRings-1)
 * @param edgeDistance    E: world edge; the last ring runs from 2E/3 to E
 * @param totalRings      number of rings (Rings 0 .. totalRings-1)
 * @param netherScale     Nether distances are multiplied by this before the overworld formula
 * @param endIslandRing   ring of the End main island
 * @param endIslandRadius radius of the End main island ring
 * @param endRingWidth    width of every End ring after the island
 */
public record RingParams(
        double baseDistance,
        int baseRings,
        double edgeDistance,
        int totalRings,
        double netherScale,
        int endIslandRing,
        double endIslandRadius,
        double endRingWidth) {

    public static final RingParams DEFAULT = new RingParams(10_000, 7, 29_999_984, 21, 8, 7, 1_000, 5_000);

    /** Compact constructor (like a C# record's validation in the primary constructor): runs before the fields are set. */
    public RingParams {
        if (baseDistance <= 0) throw new IllegalArgumentException("baseDistance must be > 0");
        if (baseRings < 1) throw new IllegalArgumentException("baseRings must be >= 1");
        if (totalRings < baseRings + 2) throw new IllegalArgumentException("totalRings must be >= baseRings + 2");
        if (edgeDistance * 2 / 3 <= baseDistance) throw new IllegalArgumentException("2/3 of edgeDistance must be > baseDistance");
        if (netherScale <= 0) throw new IllegalArgumentException("netherScale must be > 0");
        if (endIslandRing < 0 || endIslandRing >= totalRings) throw new IllegalArgumentException("endIslandRing must be a valid ring");
        if (endIslandRadius <= 0 || endRingWidth <= 0) throw new IllegalArgumentException("End radius and ring width must be > 0");
    }

    public int lastRing() {
        return totalRings - 1;
    }

    /** Where the last ring starts: 2E/3. */
    public double lastRingStart() {
        return edgeDistance * 2 / 3;
    }

    /** Growth factor r between geometric rings: (2E / 3B) ^ (1 / (totalRings - 1 - baseRings)). */
    public double growth() {
        return Math.pow(lastRingStart() / baseDistance, 1.0 / (lastRing() - baseRings));
    }
}
