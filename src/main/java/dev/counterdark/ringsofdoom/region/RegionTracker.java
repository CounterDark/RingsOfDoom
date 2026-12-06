package dev.counterdark.ringsofdoom.region;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

import org.jspecify.annotations.Nullable;

import dev.counterdark.ringsofdoom.Config;
import dev.counterdark.ringsofdoom.difficulty.MobLevels;
import dev.counterdark.ringsofdoom.network.RegionTitlePayload;
import dev.shadowsoffire.apotheosis.tiers.WorldTier;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.biome.Biome;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Watches each player's region and ring and sends a {@link RegionTitlePayload} when either changes (DESIGN §3.3).
 * Runs every {@link #CHECK_INTERVAL} ticks per player, on the server thread only.
 */
public final class RegionTracker {
    private RegionTracker() {}

    /** Ticks between checks (DESIGN §11). */
    private static final int CHECK_INTERVAL = 20;
    /** How many recently shown regions each player remembers for the cooldown. */
    private static final int RECENT_LIMIT = 16;

    /** Where the player is: a title is shown when this changes. */
    private record Spot(RegionKey region, int ring) {}

    private static final class PlayerState {
        @Nullable Spot current;
        /** Spot → server tick it was last shown, oldest first. */
        final Map<Spot, Integer> recent = new LinkedHashMap<>(16, 0.75f, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<Spot, Integer> eldest) {
                return size() > RECENT_LIMIT;
            }
        };

        void reset() {
            current = null;
            recent.clear();
        }
    }

    // Only touched on the server thread, so a plain HashMap is fine.
    private static final Map<UUID, PlayerState> STATES = new HashMap<>();

    public static void register(IEventBus gameBus) {
        gameBus.addListener(RegionTracker::onPlayerTick);
        // A new login, dimension or respawn always shows where the player is now.
        gameBus.addListener((PlayerEvent.PlayerLoggedInEvent e) -> reset(e.getEntity().getUUID()));
        gameBus.addListener((PlayerEvent.PlayerChangedDimensionEvent e) -> reset(e.getEntity().getUUID()));
        gameBus.addListener((PlayerEvent.PlayerRespawnEvent e) -> reset(e.getEntity().getUUID()));
        gameBus.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> STATES.remove(e.getEntity().getUUID()));
    }

    private static void reset(UUID player) {
        PlayerState state = STATES.get(player);
        if (state != null) state.reset();
    }

    private static void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && player.tickCount % CHECK_INTERVAL == 0) {
            check(player);
        }
    }

    private static void check(ServerPlayer player) {
        ServerLevel level = player.level();
        Holder<Biome> biome = level.getBiome(player.blockPosition());
        // Tier of this player, not the nearest one: the title tells *this* player what they will face.
        MobLevels.LevelInfo info = MobLevels.levelAt(level, biome, player.getX(), player.getZ(), WorldTier.getTier(player));

        Spot spot = new Spot(info.region().key(), info.ring());
        PlayerState state = STATES.computeIfAbsent(player.getUUID(), id -> new PlayerState());
        if (spot.equals(state.current)) return;
        state.current = spot;

        int now = level.getServer().getTickCount();
        Integer lastShown = state.recent.get(spot);
        if (lastShown != null && now - lastShown < Config.REGION_TITLE_COOLDOWN.getAsInt() * 20) return;
        state.recent.put(spot, now);

        PacketDistributor.sendToPlayer(player, new RegionTitlePayload(info.ring(), info.averageLevel(), info.region().name()));
    }
}
