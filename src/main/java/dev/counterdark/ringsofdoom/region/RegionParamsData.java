package dev.counterdark.ringsofdoom.region;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import dev.counterdark.ringsofdoom.Config;
import dev.counterdark.ringsofdoom.RingsOfDoom;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/**
 * The world's copy of the region layout, saved in {@code <world>/data/ringsofdoom/region_params.dat}.
 * Same idea as {@link dev.counterdark.ringsofdoom.ring.RingParamsData}: taken from the config the first time a
 * world starts, so a later config edit can't reshuffle existing regions. Delete the file to re-layout.
 */
public final class RegionParamsData extends SavedData {
    private static final Codec<RegionParamsData> CODEC = RecordCodecBuilder.create(i -> i.group(
                    Codec.intRange(16, 1_000_000).fieldOf("cell_size").forGetter(RegionParamsData::cellSize))
            .apply(i, RegionParamsData::new));

    public static final SavedDataType<RegionParamsData> TYPE = new SavedDataType<>(
            Identifier.fromNamespaceAndPath(RingsOfDoom.MODID, "region_params"), RegionParamsData::fromConfig, CODEC);

    private final int cellSize;

    private RegionParamsData(int cellSize) {
        this.cellSize = cellSize;
    }

    /** Voronoi grid size in blocks (DESIGN §3.1). */
    public int cellSize() {
        return cellSize;
    }

    public static RegionParamsData get(MinecraftServer server) {
        return server.getDataStorage().computeIfAbsent(TYPE);
    }

    private static RegionParamsData fromConfig() {
        RegionParamsData data = new RegionParamsData(Config.REGION_CELL_SIZE.getAsInt());
        RingsOfDoom.LOGGER.info("Saved region layout for this world: cell size {}", data.cellSize);
        data.setDirty();
        return data;
    }
}
