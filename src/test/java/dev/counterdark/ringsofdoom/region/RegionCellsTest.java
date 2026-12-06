package dev.counterdark.ringsofdoom.region;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Random;
import java.util.Set;

import org.junit.jupiter.api.Test;

/** Checks the jittered Voronoi cells of DESIGN §3.1. */
class RegionCellsTest {
    private static final long SEED = 123456789L;
    private static final int SIZE = 768;

    @Test
    void sameInputGivesSameCell() {
        assertEquals(RegionCells.cellAt(SEED, 1234.5, -9876.25, SIZE), RegionCells.cellAt(SEED, 1234.5, -9876.25, SIZE));
    }

    /** The 5×5 search must always find the true nearest seed point; compare with a wide brute-force search. */
    @Test
    void matchesBruteForceNearestPoint() {
        Random random = new Random(42);
        for (int i = 0; i < 20_000; i++) {
            double x = (random.nextDouble() - 0.5) * 2_000_000;
            double z = (random.nextDouble() - 0.5) * 2_000_000;
            assertEquals(bruteForce(SEED, x, z, SIZE), RegionCells.cellAt(SEED, x, z, SIZE), "at " + x + ", " + z);
        }
    }

    @Test
    void positionAtSeedPointIsInItsOwnCell() {
        for (int cx = -5; cx <= 5; cx++) {
            for (int cz = -5; cz <= 5; cz++) {
                double px = RegionCells.pointX(SEED, cx, cz, SIZE);
                double pz = RegionCells.pointZ(SEED, cx, cz, SIZE);
                assertEquals(new RegionCells.Cell(cx, cz), RegionCells.cellAt(SEED, px, pz, SIZE));
            }
        }
    }

    @Test
    void differentSeedsGiveDifferentLayouts() {
        int differences = 0;
        for (int i = 0; i < 100; i++) {
            double x = i * 997.0, z = i * -613.0;
            if (!RegionCells.cellAt(1L, x, z, SIZE).equals(RegionCells.cellAt(2L, x, z, SIZE))) differences++;
        }
        assertTrue(differences > 10, "seed should change the layout, only " + differences + " differences");
    }

    /** Roughly one cell per grid square: a 10×10 square area should contain about 100 cells. */
    @Test
    void cellsAreRoughlyGridSized() {
        Set<RegionCells.Cell> cells = new HashSet<>();
        for (int x = 0; x < 10 * SIZE; x += 16) {
            for (int z = 0; z < 10 * SIZE; z += 16) {
                cells.add(RegionCells.cellAt(SEED, x, z, SIZE));
            }
        }
        assertTrue(cells.size() > 90 && cells.size() < 140, "cells: " + cells.size());
    }

    private static RegionCells.Cell bruteForce(long seed, double x, double z, int size) {
        int gx = (int) Math.floor(x / size), gz = (int) Math.floor(z / size);
        RegionCells.Cell best = null;
        double bestDist = Double.MAX_VALUE;
        for (int cx = gx - 4; cx <= gx + 4; cx++) {
            for (int cz = gz - 4; cz <= gz + 4; cz++) {
                double dx = RegionCells.pointX(seed, cx, cz, size) - x;
                double dz = RegionCells.pointZ(seed, cx, cz, size) - z;
                double d = dx * dx + dz * dz;
                if (d < bestDist) {
                    bestDist = d;
                    best = new RegionCells.Cell(cx, cz);
                }
            }
        }
        return best;
    }
}
