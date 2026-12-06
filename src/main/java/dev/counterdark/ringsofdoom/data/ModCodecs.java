package dev.counterdark.ringsofdoom.data;

import java.util.List;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;

import dev.counterdark.ringsofdoom.RingsOfDoom;
import net.minecraft.resources.Identifier;

/** Small shared codecs for our datapack JSON. */
public final class ModCodecs {
    private ModCodecs() {}

    /**
     * An id where a missing namespace means ours: {@code "fire"} reads as {@code ringsofdoom:fire}.
     * Used for elements and archetypes, which are our own ids.
     */
    public static final Codec<Identifier> MOD_ID = Codec.STRING.comapFlatMap(
            s -> {
                Identifier id = s.indexOf(':') >= 0 ? Identifier.tryParse(s) : Identifier.tryBuild(RingsOfDoom.MODID, s);
                return id != null ? DataResult.success(id) : DataResult.error(() -> "Invalid id: " + s);
            },
            id -> id.getNamespace().equals(RingsOfDoom.MODID) ? id.getPath() : id.toString());

    /** An inclusive integer range written as {@code [low, high]} or a single number. */
    public record IntBounds(int low, int high) {
        public static final Codec<IntBounds> CODEC = Codec.withAlternative(
                Codec.INT.listOf().comapFlatMap(
                        list -> list.size() == 2
                                ? DataResult.success(new IntBounds(Math.min(list.get(0), list.get(1)), Math.max(list.get(0), list.get(1))))
                                : DataResult.error(() -> "Expected [low, high], got " + list),
                        b -> List.of(b.low(), b.high())),
                Codec.INT.xmap(v -> new IntBounds(v, v), IntBounds::low));
    }
}
