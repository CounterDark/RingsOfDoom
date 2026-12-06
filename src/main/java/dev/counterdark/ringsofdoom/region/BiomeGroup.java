package dev.counterdark.ringsofdoom.region;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import dev.counterdark.ringsofdoom.data.ModCodecs;
import dev.counterdark.ringsofdoom.data.ModCodecs.IntBounds;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.Util;
import net.minecraft.world.level.biome.Biome;

/**
 * A biome group from {@code data/<ns>/ringsofdoom/biome_groups/<id>.json} (DESIGN §3.1, §3.2): which biomes
 * belong to it, and the base values every region of this group rolls its profile from.
 *
 * @param biomes         biome ids and {@code #tags}; a biome goes to the matching group with the highest priority
 * @param priority       higher wins when a biome matches several groups
 * @param name           display name; defaults to the lang key {@code biome_group.<ns>.<path>}
 * @param levelMult      base level multiplier and its ± variance
 * @param levelOffset    ranges for the region's lowest ({@code min}) and highest ({@code max}) level offset
 * @param elements       element id → base weight; the rolled dominant element names the region
 * @param archetypes     archetype id → base weight (used from M4)
 * @param weightVariance ± variance applied to every element/archetype weight
 * @param elementBoost   weight multiplier for the region's dominant element
 * @param nameAdjectives fallback adjectives when the dominant element has none
 */
public record BiomeGroup(List<ExtraCodecs.TagOrElementLocation> biomes, int priority, Optional<Component> name,
                         Varied levelMult, OffsetRange levelOffset,
                         Map<Identifier, Double> elements, Map<Identifier, Double> archetypes,
                         double weightVariance, double elementBoost, List<Component> nameAdjectives) {

    /** A base value with a ± fractional variance. */
    public record Varied(double base, double variance) {
        public static final Varied ONE = new Varied(1.0, 0.0);
        public static final Codec<Varied> CODEC = RecordCodecBuilder.create(i -> i.group(
                        Codec.DOUBLE.fieldOf("base").forGetter(Varied::base),
                        Codec.doubleRange(0, 1).optionalFieldOf("variance", 0.0).forGetter(Varied::variance))
                .apply(i, Varied::new));
    }

    /** min: range the region's lowest offset is rolled from; max: range for its highest offset. */
    public record OffsetRange(IntBounds min, IntBounds max) {
        public static final OffsetRange ZERO = new OffsetRange(new IntBounds(0, 0), new IntBounds(0, 0));
        public static final Codec<OffsetRange> CODEC = RecordCodecBuilder.create(i -> i.group(
                        IntBounds.CODEC.fieldOf("min").forGetter(OffsetRange::min),
                        IntBounds.CODEC.fieldOf("max").forGetter(OffsetRange::max))
                .apply(i, OffsetRange::new));
    }

    private static final Codec<Map<Identifier, Double>> WEIGHTS = Codec.unboundedMap(ModCodecs.MOD_ID, Codec.doubleRange(0, Double.MAX_VALUE));

    public static final Codec<BiomeGroup> CODEC = RecordCodecBuilder.create(i -> i.group(
                    ExtraCodecs.TAG_OR_ELEMENT_ID.listOf().optionalFieldOf("biomes", List.of()).forGetter(BiomeGroup::biomes),
                    Codec.INT.optionalFieldOf("priority", 0).forGetter(BiomeGroup::priority),
                    ComponentSerialization.CODEC.optionalFieldOf("name").forGetter(BiomeGroup::name),
                    Varied.CODEC.optionalFieldOf("level_mult", Varied.ONE).forGetter(BiomeGroup::levelMult),
                    OffsetRange.CODEC.optionalFieldOf("level_offset", OffsetRange.ZERO).forGetter(BiomeGroup::levelOffset),
                    WEIGHTS.optionalFieldOf("elements", Map.of()).forGetter(BiomeGroup::elements),
                    WEIGHTS.optionalFieldOf("archetypes", Map.of()).forGetter(BiomeGroup::archetypes),
                    Codec.doubleRange(0, 1).optionalFieldOf("weight_variance", 0.5).forGetter(BiomeGroup::weightVariance),
                    Codec.doubleRange(0, 100).optionalFieldOf("element_boost", 2.0).forGetter(BiomeGroup::elementBoost),
                    ComponentSerialization.CODEC.listOf().optionalFieldOf("name_adjectives", List.of()).forGetter(BiomeGroup::nameAdjectives))
            .apply(i, BiomeGroup::new));

    /** Used for biomes no group matches, when the datapack has no {@code ringsofdoom:other} group either. */
    public static final BiomeGroup FALLBACK = new BiomeGroup(List.of(), Integer.MIN_VALUE, Optional.empty(),
            Varied.ONE, OffsetRange.ZERO, Map.of(), Map.of(), 0.5, 2.0, List.of());

    public boolean matches(Holder<Biome> biome) {
        for (ExtraCodecs.TagOrElementLocation entry : biomes) {
            boolean hit = entry.tag() ? biome.is(TagKey.create(Registries.BIOME, entry.id())) : biome.is(entry.id());
            if (hit) return true;
        }
        return false;
    }

    public Component displayName(Identifier id) {
        return name.orElseGet(() -> Component.translatable(Util.makeDescriptionId("biome_group", id)));
    }

    /** The pure-Java view used by {@link RegionRoller}. */
    public RegionRoller.Spec spec() {
        return new RegionRoller.Spec(levelMult.base(), levelMult.variance(),
                levelOffset.min().low(), levelOffset.min().high(), levelOffset.max().low(), levelOffset.max().high(),
                stringKeys(elements), stringKeys(archetypes), weightVariance, elementBoost);
    }

    private static Map<String, Double> stringKeys(Map<Identifier, Double> map) {
        return map.entrySet().stream().collect(Collectors.toMap(e -> e.getKey().toString(), Map.Entry::getValue));
    }
}
