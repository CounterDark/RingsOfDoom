package dev.counterdark.ringsofdoom.ring;

import dev.counterdark.ringsofdoom.Config;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

/** Connects Minecraft levels to {@link RingMath}. Server side only. */
public final class Rings {
    private Rings() {}

    /** Overworld and modded dimensions use the overworld formula (DESIGN §2.4). */
    public static RingDimension dimensionOf(ResourceKey<Level> dimension) {
        if (dimension.equals(Level.NETHER)) return RingDimension.NETHER;
        if (dimension.equals(Level.END)) return RingDimension.END;
        return RingDimension.OVERWORLD;
    }

    public static RingParams params(ServerLevel level) {
        return RingParamsData.get(level.getServer());
    }

    public static RingMath.RingPosition locate(ServerLevel level, double x, double z) {
        return RingMath.locate(params(level), dimensionOf(level.dimension()), x, z);
    }

    /** Dimension difficulty multiplier m_dim (DESIGN §4.1). */
    public static double dimensionMultiplier(ServerLevel level) {
        return dimensionOf(level.dimension()) == RingDimension.NETHER ? Config.NETHER_DIFFICULTY.getAsDouble() : 1.0;
    }
}
