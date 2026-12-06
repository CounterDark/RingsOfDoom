package dev.counterdark.ringsofdoom;

import dev.counterdark.ringsofdoom.ring.RingParams;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Server config: {@code <world>/serverconfig/ringsofdoom-server.toml}. New worlds copy it from
 * {@code defaultconfigs/ringsofdoom-server.toml} if that file exists. See docs/DESIGN.md §10.
 */
public class Config {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();
    private static final RingParams D = RingParams.DEFAULT;

    public static final ModConfigSpec.BooleanValue DEBUG_LOGGING = BUILDER
            .comment("Log extra information about ring/region/difficulty calculations.")
            .define("debugLogging", false);

    // --- Rings (DESIGN §2). Layout values are copied into the world once, when it first starts. ---
    static {
        BUILDER.comment(
                "Ring layout (DESIGN §2). The layout values are saved into the world the first time it starts",
                "(data/ringsofdoom/ring_params.dat). Changing them later has no effect on that world.")
                .push("rings");
    }

    public static final ModConfigSpec.DoubleValue BASE_DISTANCE = BUILDER
            .comment("B: radius from (0,0) that holds the base rings (typical server border).")
            .defineInRange("baseDistance", D.baseDistance(), 100.0, 10_000_000.0);
    public static final ModConfigSpec.IntValue BASE_RINGS = BUILDER
            .comment("Number of rings inside baseDistance (Rings 0 .. baseRings-1).")
            .defineInRange("baseRings", D.baseRings(), 1, 100);
    public static final ModConfigSpec.DoubleValue EDGE_DISTANCE = BUILDER
            .comment("E: world edge. The last ring runs from 2E/3 to E.")
            .defineInRange("edgeDistance", D.edgeDistance(), 1_000.0, 30_000_000.0);
    public static final ModConfigSpec.IntValue TOTAL_RINGS = BUILDER
            .comment("Total number of rings (Rings 0 .. totalRings-1). Must be at least baseRings + 2.")
            .defineInRange("totalRings", D.totalRings(), 3, 200);
    public static final ModConfigSpec.DoubleValue NETHER_SCALE = BUILDER
            .comment("Nether distances are multiplied by this before the ring formula (8 = same as overworld coordinates).")
            .defineInRange("netherScale", D.netherScale(), 0.01, 1_000.0);
    public static final ModConfigSpec.IntValue END_ISLAND_RING = BUILDER
            .comment("Ring of the End main island.")
            .defineInRange("endIslandRing", D.endIslandRing(), 0, 199);
    public static final ModConfigSpec.DoubleValue END_ISLAND_RADIUS = BUILDER
            .comment("Radius of the End main island ring.")
            .defineInRange("endIslandRadius", D.endIslandRadius(), 1.0, 10_000_000.0);
    public static final ModConfigSpec.DoubleValue END_RING_WIDTH = BUILDER
            .comment("Width of each End ring after the main island.")
            .defineInRange("endRingWidth", D.endRingWidth(), 1.0, 10_000_000.0);

    // Not part of the layout snapshot: a balance knob, safe to change at any time.
    public static final ModConfigSpec.DoubleValue NETHER_DIFFICULTY = BUILDER
            .comment("Difficulty multiplier for the Nether (m_dim in DESIGN §4.1). Not saved into the world; changes apply immediately.")
            .defineInRange("netherDifficulty", 1.2, 0.0, 100.0);

    static {
        BUILDER.pop();
    }

    // --- Mob levels (DESIGN §4.1, §4.2). Balance knobs, read at each spawn, safe to change at any time. ---
    static {
        BUILDER.comment("Mob levels and v0.1 stat scaling (DESIGN §4). Applied when a mob spawns; existing mobs keep their level.")
                .push("levels");
    }

    public static final ModConfigSpec.BooleanValue SCALE_MOBS = BUILDER
            .comment("Give monsters a level and scale their stats. Turn off to disable all mob changes.")
            .define("scaleMobs", true);
    public static final ModConfigSpec.DoubleValue LEVEL_FACTOR = BUILDER
            .comment("k: level = max(1, round(k * dimensionMultiplier * D(ring) * regionMult) + regionOffset + tierBonus).")
            .defineInRange("levelFactor", 1.5, 0.0, 100.0);
    public static final ModConfigSpec.DoubleValue HEALTH_PER_LEVEL = BUILDER
            .comment("Max health bonus per level above 1: health x (1 + value * (level - 1)).")
            .defineInRange("healthPerLevel", 0.08, 0.0, 10.0);
    public static final ModConfigSpec.DoubleValue DAMAGE_PER_LEVEL = BUILDER
            .comment("Attack damage bonus per level above 1: damage x (1 + value * (level - 1)).")
            .defineInRange("damagePerLevel", 0.05, 0.0, 10.0);

    static {
        BUILDER.comment("Levels added for the World Tier of the nearest player (Apotheosis).").push("tierBonus");
    }

    public static final ModConfigSpec.IntValue TIER_BONUS_HAVEN = BUILDER.defineInRange("haven", 0, -1000, 1000);
    public static final ModConfigSpec.IntValue TIER_BONUS_FRONTIER = BUILDER.defineInRange("frontier", 3, -1000, 1000);
    public static final ModConfigSpec.IntValue TIER_BONUS_ASCENT = BUILDER.defineInRange("ascent", 6, -1000, 1000);
    public static final ModConfigSpec.IntValue TIER_BONUS_SUMMIT = BUILDER.defineInRange("summit", 10, -1000, 1000);
    public static final ModConfigSpec.IntValue TIER_BONUS_PINNACLE = BUILDER.defineInRange("pinnacle", 15, -1000, 1000);

    static {
        BUILDER.pop(2);
    }

    // --- Regions (DESIGN §3). ---
    static {
        BUILDER.comment("Regions (DESIGN §3): seeded Voronoi cells combined with biome groups.").push("regions");
    }

    public static final ModConfigSpec.IntValue REGION_CELL_SIZE = BUILDER
            .comment("Voronoi grid size in blocks; regions are roughly this wide. Saved into the world the first time it",
                    "starts (data/ringsofdoom/region_params.dat); changing it later has no effect on that world.")
            .defineInRange("cellSize", 768, 16, 1_000_000);
    public static final ModConfigSpec.IntValue REGION_TITLE_COOLDOWN = BUILDER
            .comment("Seconds before the same region (and ring) can show its title again. Stops title spam when walking",
                    "along a biome or ring border. Live setting.")
            .defineInRange("titleCooldownSeconds", 60, 0, 3600);

    static {
        BUILDER.pop();
    }

    static final ModConfigSpec SPEC = BUILDER.build();

    /** Ring layout from the current config. Throws IllegalArgumentException if the values don't fit together. */
    public static RingParams ringParams() {
        return new RingParams(
                BASE_DISTANCE.getAsDouble(),
                BASE_RINGS.getAsInt(),
                EDGE_DISTANCE.getAsDouble(),
                TOTAL_RINGS.getAsInt(),
                NETHER_SCALE.getAsDouble(),
                END_ISLAND_RING.getAsInt(),
                END_ISLAND_RADIUS.getAsDouble(),
                END_RING_WIDTH.getAsDouble());
    }
}
