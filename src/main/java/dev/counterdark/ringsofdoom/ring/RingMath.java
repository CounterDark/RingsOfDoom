package dev.counterdark.ringsofdoom.ring;

/**
 * Ring formulas from DESIGN §2. Pure static functions (like a C# static class), covered by RingMathTest.
 *
 * <p>"Progress" f is the continuous ring position: ring = floor(f), and the fraction f - ring tells how far
 * into that ring a position is.
 */
public final class RingMath {
    private RingMath() {}

    /** Position in a ring, as shown by /ringsofdoom info. */
    public record RingPosition(int ring, double progress, double fraction, double difficulty) {}

    /** Ring difficulty D(n) = (n + 1) * ln(n + 2), DESIGN §2.3. */
    public static double difficulty(int ring) {
        return (ring + 1) * Math.log(ring + 2);
    }

    /** Horizontal distance from (0,0). */
    public static double distance(double x, double z) {
        return Math.sqrt(x * x + z * z);
    }

    /** Continuous ring progress f in [0, totalRings] at distance d from (0,0). */
    public static double progress(RingParams p, RingDimension dim, double d) {
        double f = switch (dim) {
            case OVERWORLD -> overworldProgress(p, d);
            case NETHER -> overworldProgress(p, d * p.netherScale());
            case END -> endProgress(p, d);
        };
        return Math.clamp(f, 0.0, p.totalRings());
    }

    public static int ring(RingParams p, RingDimension dim, double d) {
        return ringOf(p, progress(p, dim, d));
    }

    public static RingPosition locate(RingParams p, RingDimension dim, double x, double z) {
        double f = progress(p, dim, distance(x, z));
        int ring = ringOf(p, f);
        return new RingPosition(ring, f, Math.clamp(f - ring, 0.0, 1.0), difficulty(ring));
    }

    /**
     * Distance where a ring starts (inverse of {@link #progress}). In the End, rings below the island ring
     * don't exist and return 0.
     */
    public static double ringStart(RingParams p, RingDimension dim, int ring) {
        if (ring < 0 || ring > p.lastRing()) throw new IllegalArgumentException("ring out of range: " + ring);
        return switch (dim) {
            case OVERWORLD -> overworldRingStart(p, ring);
            case NETHER -> overworldRingStart(p, ring) / p.netherScale();
            case END -> ring <= p.endIslandRing() ? 0 : p.endIslandRadius() + (ring - p.endIslandRing() - 1) * p.endRingWidth();
        };
    }

    private static int ringOf(RingParams p, double f) {
        return Math.clamp((int) Math.floor(f), 0, p.lastRing());
    }

    private static double overworldProgress(RingParams p, double d) {
        double b = p.baseDistance();
        if (d <= b) {
            double t = 1 - d / b; // easeOutQuad: narrow rings near spawn, wider towards B
            return p.baseRings() * (1 - t * t);
        }
        double lastStart = p.lastRingStart();
        if (d < lastStart) {
            return p.baseRings() + Math.log(d / b) / Math.log(p.growth());
        }
        // Last ring, 2E/3 -> E. Linear so the fraction still means something there.
        return p.lastRing() + (d - lastStart) / (p.edgeDistance() - lastStart);
    }

    private static double overworldRingStart(RingParams p, int ring) {
        if (ring <= p.baseRings()) {
            return p.baseDistance() * (1 - Math.sqrt(1 - (double) ring / p.baseRings()));
        }
        if (ring == p.lastRing()) return p.lastRingStart(); // exact, avoids pow() rounding
        return p.baseDistance() * Math.pow(p.growth(), ring - p.baseRings());
    }

    private static double endProgress(RingParams p, double d) {
        if (d < p.endIslandRadius()) {
            return p.endIslandRing() + d / p.endIslandRadius();
        }
        return p.endIslandRing() + 1 + (d - p.endIslandRadius()) / p.endRingWidth();
    }
}
