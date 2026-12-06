package dev.counterdark.ringsofdoom.element;

import java.util.List;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.util.ExtraCodecs;

/**
 * An element from {@code data/<ns>/ringsofdoom/elements/<id>.json} (DESIGN §5.1). For now it only names
 * regions (M3); damage, resistance and the {@code opposes} pair arrive in M5.
 *
 * @param color          RGB colour, written as {@code "#RRGGBB"}
 * @param nameAdjectives adjectives for regions whose dominant element is this one ("Ashen", "Frozen", ...)
 */
public record ElementDefinition(int color, List<Component> nameAdjectives) {
    public static final Codec<ElementDefinition> CODEC = RecordCodecBuilder.create(i -> i.group(
                    ExtraCodecs.STRING_RGB_COLOR.optionalFieldOf("color", 0xFFFFFFFF).forGetter(ElementDefinition::color),
                    ComponentSerialization.CODEC.listOf().optionalFieldOf("name_adjectives", List.of()).forGetter(ElementDefinition::nameAdjectives))
            .apply(i, ElementDefinition::new));
}
