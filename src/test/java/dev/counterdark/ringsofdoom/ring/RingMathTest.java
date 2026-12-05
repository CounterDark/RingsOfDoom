package dev.counterdark.ringsofdoom.ring;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Checks RingMath against the ring table in DESIGN §2.2 and the dimension rules in §2.4. */
class RingMathTest {
    private static final RingParams P = RingParams.DEFAULT;

    /** Columns: ring, from, to, D(n), Nether D (x1.2). Copied from DESIGN §2.2. */
    @ParameterizedTest(name = "Ring {0}")
    @CsvSource({
            "0,  0,          742,        0.69,  0.83",
            "1,  742,        1548,       2.20,  2.64",
            "2,  1548,       2441,       4.16,  4.99",
            "3,  2441,       3453,       6.44,  7.73",
            "4,  3453,       4655,       8.96,  10.75",
            "5,  4655,       6220,       11.68, 14.01",
            "6,  6220,       10000,      14.56, 17.47",
            "7,  10000,      17944,      17.58, 21.09",
            "8,  17944,      32200,      20.72, 24.87",
            "9,  32200,      57780,      23.98, 28.77",
            "10, 57780,      103682,     27.33, 32.80",
            "11, 103682,     186049,     30.78, 36.94",
            "12, 186049,     333851,     34.31, 41.17",
            "13, 333851,     599070,     37.91, 45.50",
            "14, 599070,     1074986,    41.59, 49.91",
            "15, 1074986,    1928983,    45.33, 54.40",
            "16, 1928983,    3461415,    49.14, 58.96",
            "17, 3461415,    6211250,    53.00, 63.60",
            "18, 6211250,    11145624,   56.92, 68.30",
            "19, 11145624,   19999989,   60.89, 73.07",
            "20, 19999989,   29999984,   64.91, 77.89",
    })
    void overworldTable(int ring, double from, double to, double d, double netherD) {
        // The table is rounded to whole blocks.
        assertEquals(from, RingMath.ringStart(P, RingDimension.OVERWORLD, ring), 1.0, "start");
        if (ring < P.lastRing()) {
            assertEquals(to, RingMath.ringStart(P, RingDimension.OVERWORLD, ring + 1), 1.0, "end");
        }

        // Positions just inside the ring.
        assertEquals(ring, RingMath.ring(P, RingDimension.OVERWORLD, from + 1));
        assertEquals(ring, RingMath.ring(P, RingDimension.OVERWORLD, to - 1));
        assertEquals(ring, RingMath.ring(P, RingDimension.OVERWORLD, (from + to) / 2));

        assertEquals(d, RingMath.difficulty(ring), 0.005, "D(n)");
        assertEquals(netherD, RingMath.difficulty(ring) * 1.2, 0.005, "Nether D");
    }

    @Test
    void everyRingIsWiderThanThePreviousOne() {
        double previousWidth = 0;
        for (int n = 0; n < P.lastRing(); n++) {
            double width = RingMath.ringStart(P, RingDimension.OVERWORLD, n + 1) - RingMath.ringStart(P, RingDimension.OVERWORLD, n);
            assertTrue(width > previousWidth, "Ring " + n + " width " + width + " <= " + previousWidth);
            previousWidth = width;
        }
    }

    @Test
    void ringStartIsTheInverseOfProgress() {
        for (RingDimension dim : new RingDimension[] {RingDimension.OVERWORLD, RingDimension.NETHER}) {
            for (int n = 0; n <= P.lastRing(); n++) {
                double start = RingMath.ringStart(P, dim, n);
                assertEquals(n, RingMath.progress(P, dim, start), 1e-6, dim + " ring " + n);
            }
        }
    }

    @Test
    void roadmapCheck_tp5000IsRing5() {
        assertEquals(5, RingMath.locate(P, RingDimension.OVERWORLD, 5000, 0).ring());
    }

    @Test
    void ringsAreCirclesAroundOrigin() {
        // Same distance in any direction gives the same ring; negative coordinates work.
        assertEquals(RingMath.locate(P, RingDimension.OVERWORLD, 3000, 4000).ring(), RingMath.locate(P, RingDimension.OVERWORLD, 0, -5000).ring());
        assertEquals(RingMath.locate(P, RingDimension.OVERWORLD, -3000, -4000).ring(), RingMath.locate(P, RingDimension.OVERWORLD, 5000, 0).ring());
    }

    @Test
    void outsideTheEdgeStaysInLastRing() {
        // A corner of the world is ~42M blocks away, beyond E.
        RingMath.RingPosition pos = RingMath.locate(P, RingDimension.OVERWORLD, 29_999_984, 29_999_984);
        assertEquals(20, pos.ring());
        assertEquals(1.0, pos.fraction());
    }

    @Test
    void fractionIsProgressInsideTheRing() {
        RingMath.RingPosition origin = RingMath.locate(P, RingDimension.OVERWORLD, 0, 0);
        assertEquals(0, origin.ring());
        assertEquals(0.0, origin.fraction());

        double mid = (RingMath.ringStart(P, RingDimension.OVERWORLD, 7) + RingMath.ringStart(P, RingDimension.OVERWORLD, 8)) / 2;
        RingMath.RingPosition pos = RingMath.locate(P, RingDimension.OVERWORLD, mid, 0);
        assertEquals(7, pos.ring());
        assertTrue(pos.fraction() > 0 && pos.fraction() < 1);
    }

    @Test
    void netherUsesEightTimesTheDistance() {
        // Nether ring boundaries are the overworld ones divided by 8.
        assertEquals(1250.0, RingMath.ringStart(P, RingDimension.NETHER, 7), 1e-6);
        assertEquals(6, RingMath.ring(P, RingDimension.NETHER, 1249));
        assertEquals(7, RingMath.ring(P, RingDimension.NETHER, 1251));
        // Nether 625 = overworld 5000 -> Ring 5
        assertEquals(5, RingMath.ring(P, RingDimension.NETHER, 625));
        for (double d : new double[] {10, 500, 3000, 100_000, 2_000_000}) {
            assertEquals(RingMath.ring(P, RingDimension.OVERWORLD, d * 8), RingMath.ring(P, RingDimension.NETHER, d), "d=" + d);
        }
    }

    @ParameterizedTest(name = "End d={0} -> Ring {1}")
    @CsvSource({
            "0,       7",
            "999,     7",
            "1000,    8",
            "5999,    8",
            "6000,    9",
            "10999,   9",
            "11000,   10",
            "60999,   19",
            "61000,   20",
            "1000000, 20",
    })
    void endRings(double d, int expected) {
        assertEquals(expected, RingMath.ring(P, RingDimension.END, d));
    }

    @Test
    void endRingStarts() {
        assertEquals(0.0, RingMath.ringStart(P, RingDimension.END, 7));
        assertEquals(1000.0, RingMath.ringStart(P, RingDimension.END, 8));
        assertEquals(6000.0, RingMath.ringStart(P, RingDimension.END, 9));
        assertEquals(61000.0, RingMath.ringStart(P, RingDimension.END, 20));
    }

    @Test
    void invalidParamsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new RingParams(10_000, 7, 29_999_984, 8, 8, 7, 1000, 5000)); // too few rings
        assertThrows(IllegalArgumentException.class, () -> new RingParams(30_000_000, 7, 29_999_984, 21, 8, 7, 1000, 5000)); // B beyond 2E/3
        assertThrows(IllegalArgumentException.class, () -> RingMath.ringStart(P, RingDimension.OVERWORLD, 21));
    }
}
