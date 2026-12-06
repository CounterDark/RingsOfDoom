package dev.counterdark.ringsofdoom.element;

import java.util.Map;

import org.jspecify.annotations.Nullable;

import net.minecraft.resources.Identifier;

/** The loaded element definitions (datapack {@code ringsofdoom/elements}). Replaced as a whole on reload. */
public final class Elements {
    private Elements() {}

    private static volatile Map<Identifier, ElementDefinition> definitions = Map.of();

    public static void set(Map<Identifier, ElementDefinition> loaded) {
        definitions = loaded;
    }

    public static @Nullable ElementDefinition get(Identifier id) {
        return definitions.get(id);
    }
}
