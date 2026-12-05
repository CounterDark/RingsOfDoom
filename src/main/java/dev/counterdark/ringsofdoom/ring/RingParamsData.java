package dev.counterdark.ringsofdoom.ring;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import dev.counterdark.ringsofdoom.Config;
import dev.counterdark.ringsofdoom.RingsOfDoom;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/**
 * The world's copy of {@link RingParams}, saved in {@code <world>/data/ringsofdoom/ring_params.dat}.
 * Created from the server config the first time a world starts, then never changed, so editing the
 * config later can't move rings under existing builds (DESIGN §2.2).
 *
 * <p>SavedData is Minecraft's per-world storage; a {@link Codec} (a JSON/NBT (de)serializer contract,
 * like a System.Text.Json converter) describes how it is written to disk.
 */
public final class RingParamsData extends SavedData {
    private static final Codec<RingParams> PARAMS_CODEC = RecordCodecBuilder.create(i -> i.group(
                    Codec.DOUBLE.fieldOf("base_distance").forGetter(RingParams::baseDistance),
                    Codec.INT.fieldOf("base_rings").forGetter(RingParams::baseRings),
                    Codec.DOUBLE.fieldOf("edge_distance").forGetter(RingParams::edgeDistance),
                    Codec.INT.fieldOf("total_rings").forGetter(RingParams::totalRings),
                    Codec.DOUBLE.fieldOf("nether_scale").forGetter(RingParams::netherScale),
                    Codec.INT.fieldOf("end_island_ring").forGetter(RingParams::endIslandRing),
                    Codec.DOUBLE.fieldOf("end_island_radius").forGetter(RingParams::endIslandRadius),
                    Codec.DOUBLE.fieldOf("end_ring_width").forGetter(RingParams::endRingWidth))
            .apply(i, RingParams::new));

    private static final Codec<RingParamsData> CODEC = PARAMS_CODEC.xmap(RingParamsData::new, RingParamsData::params);

    public static final SavedDataType<RingParamsData> TYPE = new SavedDataType<>(
            Identifier.fromNamespaceAndPath(RingsOfDoom.MODID, "ring_params"), RingParamsData::fromConfig, CODEC);

    private final RingParams params;

    private RingParamsData(RingParams params) {
        this.params = params;
    }

    public RingParams params() {
        return params;
    }

    /**
     * The ring layout of this server's world. The first call on a new world takes the snapshot.
     * Uses the server-wide storage (not per dimension), so all dimensions share one layout.
     */
    public static RingParams get(MinecraftServer server) {
        return server.getDataStorage().computeIfAbsent(TYPE).params();
    }

    /** Called by computeIfAbsent when the world has no saved copy yet. */
    private static RingParamsData fromConfig() {
        RingParams params;
        try {
            params = Config.ringParams();
        } catch (IllegalArgumentException e) {
            RingsOfDoom.LOGGER.error("Invalid ring config ({}), using defaults for this world", e.getMessage());
            params = RingParams.DEFAULT;
        }
        RingsOfDoom.LOGGER.info("Saved ring layout for this world: {}", params);
        RingParamsData data = new RingParamsData(params);
        data.setDirty(); // make sure the snapshot is written on the next save
        return data;
    }
}
