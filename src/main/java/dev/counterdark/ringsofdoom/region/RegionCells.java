package dev.counterdark.ringsofdoom.region;

/**
 * Jittered Voronoi cells (DESIGN §3.1). Pure Java, covered by RegionCellsTest.
 *
 * <p>The plane is cut into a square grid of {@code size} blocks. Each grid square gets one seed point at a
 * random spot inside it (kept 10% away from the edges). A position belongs to the cell of the nearest seed
 * point, which gives irregular, roughly {@code size}-wide cells. Lookup checks a fixed 5×5 neighbourhood,
 * so it is O(1) and needs no scanning.
 */
public final class RegionCells {
    private RegionCells() {}

    /** Seed points stay within [JITTER_MIN, JITTER_MAX] of their grid square, so 5×5 neighbours are always enough. */
    static final double JITTER_MIN = 0.1;
    static final double JITTER_MAX = 0.9;
    private static final int SEARCH = 2; // 5×5 grid squares around the position

    /** A cell, named by the grid square that holds its seed point. */
    public record Cell(int x, int z) {}

    /**
     * The cell at a position.
     *
     * @param seed per-dimension seed (world seed hashed with the dimension)
     * @param size grid size in blocks
     */
    public static Cell cellAt(long seed, double x, double z, int size) {
        int gx = (int) Math.floor(x / size);
        int gz = (int) Math.floor(z / size);
        int bestX = gx, bestZ = gz;
        double bestDist = Double.MAX_VALUE;
        for (int dx = -SEARCH; dx <= SEARCH; dx++) {
            for (int dz = -SEARCH; dz <= SEARCH; dz++) {
                int cx = gx + dx, cz = gz + dz;
                double px = pointX(seed, cx, cz, size) - x;
                double pz = pointZ(seed, cx, cz, size) - z;
                double dist = px * px + pz * pz;
                if (dist < bestDist) {
                    bestDist = dist;
                    bestX = cx;
                    bestZ = cz;
                }
            }
        }
        return new Cell(bestX, bestZ);
    }

    /** Block X of a cell's seed point. */
    public static double pointX(long seed, int cx, int cz, int size) {
        return (cx + jitter(RegionHash.hash(seed, cx, cz, 0))) * size;
    }

    /** Block Z of a cell's seed point. */
    public static double pointZ(long seed, int cx, int cz, int size) {
        return (cz + jitter(RegionHash.hash(seed, cx, cz, 1))) * size;
    }

    private static double jitter(long hash) {
        return JITTER_MIN + RegionHash.unit(hash) * (JITTER_MAX - JITTER_MIN);
    }
}
