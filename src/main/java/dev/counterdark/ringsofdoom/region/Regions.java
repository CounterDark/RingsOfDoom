package dev.counterdark.ringsofdoom.region;

import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

import dev.counterdark.ringsofdoom.RingsOfDoom;
import dev.counterdark.ringsofdoom.element.ElementDefinition;
import dev.counterdark.ringsofdoom.element.Elements;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.biome.Biome;

/**
 * Region lookup (DESIGN §3): Voronoi cell + biome group → cached {@link RegionProfile}. Server side only.
 *
 * <p>Safe to call from worldgen threads (chunk-generation spawns): the data is replaced atomically on reload
 * and the caches are thread-safe. Callers pass the biome in, so this class never loads chunks itself.
 */
public final class Regions {
    private Regions() {}

    /** Group for biomes no other group matches. Packs can define it; otherwise {@link BiomeGroup#FALLBACK} is used. */
    public static final Identifier OTHER = Identifier.fromNamespaceAndPath(RingsOfDoom.MODID, "other");
    private static final int PROFILE_CACHE_SIZE = 4096;
    private static final long CELL_SALT = 0x52_6F_44_43_65_6C_6CL; // "RoDCell"

    /** Biome groups, highest priority first (ties broken by id, so the order is stable). */
    private static volatile List<Map.Entry<Identifier, BiomeGroup>> groups = List.of();
    private static volatile Map<Identifier, BiomeGroup> groupsById = Map.of();
    /** Cell size of the running world, from {@link RegionParamsData}; 0 until the server starts. */
    private static volatile int cellSize = 0;

    private static final Map<ResourceKey<Biome>, Identifier> BIOME_GROUP_CACHE = new ConcurrentHashMap<>();

    /** LRU cache: a LinkedHashMap in access order drops its least recently used entry past the limit. */
    private static final Map<RegionKey, RegionProfile> PROFILE_CACHE = Collections.synchronizedMap(
            new LinkedHashMap<>(256, 0.75f, true) {
                @Override
                protected boolean removeEldestEntry(Map.Entry<RegionKey, RegionProfile> eldest) {
                    return size() > PROFILE_CACHE_SIZE;
                }
            });

    /** Called by the biome group reload listener. */
    public static void setBiomeGroups(Map<Identifier, BiomeGroup> loaded) {
        Comparator<Map.Entry<Identifier, BiomeGroup>> order = Comparator.comparingInt(e -> -e.getValue().priority());
        order = order.thenComparing(e -> e.getKey().toString());
        groups = loaded.entrySet().stream().sorted(order).collect(Collectors.toUnmodifiableList());
        groupsById = Map.copyOf(loaded);
        clearCaches();
    }

    /** Biome tags, group data or element names changed, or the world changed: recompute lazily. */
    public static void clearCaches() {
        BIOME_GROUP_CACHE.clear();
        PROFILE_CACHE.clear();
    }

    /** The biome group of a biome: the matching group with the highest priority, or {@link #OTHER}. */
    public static Identifier groupOf(Holder<Biome> biome) {
        return biome.unwrapKey()
                .map(key -> BIOME_GROUP_CACHE.computeIfAbsent(key, k -> findGroup(biome)))
                .orElseGet(() -> findGroup(biome));
    }

    private static Identifier findGroup(Holder<Biome> biome) {
        for (Map.Entry<Identifier, BiomeGroup> entry : groups) {
            if (entry.getValue().matches(biome)) return entry.getKey();
        }
        return OTHER;
    }

    public static BiomeGroup group(Identifier id) {
        return groupsById.getOrDefault(id, BiomeGroup.FALLBACK);
    }

    /**
     * Server is about to start: read (or create) the world's region layout, and drop caches from the last world.
     * Reading it here keeps SavedData access off the worldgen threads.
     */
    public static void onServerAboutToStart(MinecraftServer server) {
        cellSize = RegionParamsData.get(server).cellSize();
        clearCaches();
    }

    /** The region key at a position, without rolling the profile. */
    public static RegionKey keyAt(ServerLevel level, Holder<Biome> biome, double x, double z) {
        int cellSize = Regions.cellSize > 0 ? Regions.cellSize : RegionParamsData.get(level.getServer()).cellSize();
        long cellSeed = RegionHash.hash(level.getSeed(), level.dimension().identifier().toString().hashCode(), CELL_SALT);
        RegionCells.Cell cell = RegionCells.cellAt(cellSeed, x, z, cellSize);
        return new RegionKey(level.dimension(), cell.x(), cell.z(), groupOf(biome));
    }

    /** The region at a position, with its (cached) profile. */
    public static RegionProfile at(ServerLevel level, Holder<Biome> biome, double x, double z) {
        RegionKey key = keyAt(level, biome, x, z);
        long worldSeed = level.getSeed();
        return PROFILE_CACHE.computeIfAbsent(key, k -> roll(k, worldSeed));
    }

    private static RegionProfile roll(RegionKey key, long worldSeed) {
        BiomeGroup group = group(key.group());
        RegionRoller.Rolled rolled = RegionRoller.roll(key.seed(worldSeed), group.spec());
        Identifier dominant = rolled.dominantElement() == null ? null : Identifier.parse(rolled.dominantElement());
        Component groupName = group.displayName(key.group());
        return new RegionProfile(key, rolled.levelMult(), rolled.offsetMin(), rolled.offsetMax(),
                identifierKeys(rolled.elementWeights()), dominant, identifierKeys(rolled.archetypeWeights()),
                regionName(group, groupName, dominant, rolled.nameRoll()), groupName);
    }

    /**
     * "Adjective Group": the adjective comes from the dominant element (the region's main affix type), so the name
     * hints at what the region's mobs do. Falls back to the group's own adjectives, then to the bare group name.
     */
    private static Component regionName(BiomeGroup group, Component groupName, Identifier dominant, long nameRoll) {
        ElementDefinition element = dominant == null ? null : Elements.get(dominant);
        List<Component> adjectives = element != null && !element.nameAdjectives().isEmpty()
                ? element.nameAdjectives()
                : group.nameAdjectives();
        if (adjectives.isEmpty()) return groupName;
        Component adjective = adjectives.get((int) Math.floorMod(nameRoll, (long) adjectives.size()));
        return Component.translatable("ringsofdoom.region.name", adjective, groupName);
    }

    private static Map<Identifier, Double> identifierKeys(Map<String, Double> map) {
        // LinkedHashMap keeps the sorted order from the roller, for stable display.
        Map<Identifier, Double> out = new LinkedHashMap<>();
        map.forEach((k, v) -> out.put(Identifier.parse(k), v));
        return Collections.unmodifiableMap(out);
    }
}
