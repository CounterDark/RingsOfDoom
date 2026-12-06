package dev.counterdark.ringsofdoom.region;

/**
 * Deterministic hashing and random numbers for regions (DESIGN §3). Pure Java, no Minecraft state.
 *
 * <p>We use our own SplitMix64 instead of java.util.Random so the same world seed gives the same regions
 * on every Java version, forever: changing this class reshuffles every existing world.
 */
public final class RegionHash {
    private RegionHash() {}

    private static final long GOLDEN = 0x9E3779B97F4A7C15L;

    /** SplitMix64 finalizer: spreads every input bit over the whole output. */
    public static long mix(long z) {
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }

    /** Hash of a seed and any number of values. Order matters. */
    public static long hash(long seed, long... values) {
        long h = mix(seed + GOLDEN);
        for (long v : values) {
            h = mix(h ^ mix(v + GOLDEN));
        }
        return h;
    }

    /** Maps a hash to [0, 1). */
    public static double unit(long hash) {
        return (hash >>> 11) * 0x1.0p-53;
    }

    /** A small seeded random stream (SplitMix64). Not thread safe; create one per roll. */
    public static final class Stream {
        private long state;

        public Stream(long seed) {
            this.state = seed;
        }

        public long nextLong() {
            state += GOLDEN;
            return mix(state);
        }

        /** Uniform in [0, 1). */
        public double nextDouble() {
            return unit(nextLong());
        }

        /** Uniform in [-1, 1). */
        public double nextSigned() {
            return nextDouble() * 2 - 1;
        }

        /** Uniform integer in [low, high], both inclusive. */
        public int nextIntInclusive(int low, int high) {
            if (high <= low) return low;
            return low + (int) Math.floor(nextDouble() * ((long) high - low + 1));
        }
    }
}
