package dev.counterdark.ringsofdoom.region;

import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

/**
 * Identifies a region (DESIGN §3.1): one Voronoi cell of one dimension, for one biome group.
 * Two forests in different cells are different regions; a forest and a plain in the same cell are too.
 */
public record RegionKey(ResourceKey<Level> dimension, int cellX, int cellZ, Identifier group) {

    /** Seed of this region's profile roll. Stable across restarts (String.hashCode is specified by Java). */
    public long seed(long worldSeed) {
        return RegionHash.hash(worldSeed, dimension.identifier().toString().hashCode(), cellX, cellZ, group.toString().hashCode());
    }
}
