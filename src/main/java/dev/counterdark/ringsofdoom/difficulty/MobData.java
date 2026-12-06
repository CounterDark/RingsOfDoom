package dev.counterdark.ringsofdoom.difficulty;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import dev.shadowsoffire.apotheosis.tiers.WorldTier;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * What Rings of Doom decided about a mob when it spawned (DESIGN §4.1). Stored on the entity as the
 * {@code ringsofdoom:mob_data} attachment, saved with the entity and synced to clients (for Jade).
 * Immutable: replace it with setData, never mutate it.
 *
 * @param level the mob's level
 * @param ring  the ring it spawned in
 * @param tier  the World Tier of the nearest player at spawn (HAVEN if there was none)
 */
public record MobData(int level, int ring, WorldTier tier) {

    /** Disk format (NBT), like a [JsonPropertyName]-annotated C# record. */
    public static final MapCodec<MobData> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                    Codec.INT.fieldOf("level").forGetter(MobData::level),
                    Codec.INT.fieldOf("ring").forGetter(MobData::ring),
                    WorldTier.CODEC.optionalFieldOf("tier", WorldTier.HAVEN).forGetter(MobData::tier))
            .apply(i, MobData::new));

    /** Network format: a compact binary encoding, written field by field. */
    public static final StreamCodec<ByteBuf, MobData> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, MobData::level,
            ByteBufCodecs.VAR_INT, MobData::ring,
            WorldTier.STREAM_CODEC, MobData::tier,
            MobData::new);

    /** Placeholder default required by the attachment API. We only read with getExistingDataOrNull, so it is never stored. */
    public static final MobData NONE = new MobData(0, 0, WorldTier.HAVEN);
}
