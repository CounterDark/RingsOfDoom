package dev.counterdark.ringsofdoom.tier;

import dev.counterdark.ringsofdoom.Config;
import dev.shadowsoffire.apotheosis.tiers.WorldTier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;

/** Apotheosis World Tier lookups for the level formula (DESIGN §4.1, §8). */
public final class Tiers {
    private Tiers() {}

    /**
     * Tier of the nearest player, the same rule Apotheosis uses for mob spawns (unbounded distance,
     * creative and spectator players included). HAVEN when the dimension has no players.
     */
    public static WorldTier nearestPlayerTier(ServerLevel level, double x, double y, double z) {
        Player player = level.getNearestPlayer(x, y, z, -1, false);
        return player == null ? WorldTier.HAVEN : WorldTier.getTier(player);
    }

    /** Levels added for a tier (config {@code levels.tierBonus}). */
    public static int levelBonus(WorldTier tier) {
        return switch (tier) {
            case HAVEN -> Config.TIER_BONUS_HAVEN.getAsInt();
            case FRONTIER -> Config.TIER_BONUS_FRONTIER.getAsInt();
            case ASCENT -> Config.TIER_BONUS_ASCENT.getAsInt();
            case SUMMIT -> Config.TIER_BONUS_SUMMIT.getAsInt();
            case PINNACLE -> Config.TIER_BONUS_PINNACLE.getAsInt();
        };
    }
}
