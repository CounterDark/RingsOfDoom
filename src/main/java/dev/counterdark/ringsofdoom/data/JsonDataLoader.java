package dev.counterdark.ringsofdoom.data;

import java.util.Map;
import java.util.function.Consumer;

import com.mojang.serialization.Codec;

import dev.counterdark.ringsofdoom.RingsOfDoom;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;

/**
 * Loads every {@code data/<ns>/<directory>/**.json} file with a codec and hands the result to a consumer.
 * Runs on server start and on {@code /reload}. Files that fail to parse are logged by vanilla and skipped.
 * See https://docs.neoforged.net/docs/resources/#data
 *
 * <p>{@code prepare} (vanilla) reads and parses the files off-thread; {@code apply} runs on the server thread.
 */
public final class JsonDataLoader<T> extends SimpleJsonResourceReloadListener<T> {
    private final String directory;
    private final Consumer<Map<Identifier, T>> consumer;

    public JsonDataLoader(Codec<T> codec, String directory, Consumer<Map<Identifier, T>> consumer) {
        super(codec, FileToIdConverter.json(directory));
        this.directory = directory;
        this.consumer = consumer;
    }

    @Override
    protected void apply(Map<Identifier, T> entries, ResourceManager manager, ProfilerFiller profiler) {
        consumer.accept(Map.copyOf(entries));
        RingsOfDoom.LOGGER.info("Loaded {} entries from {}", entries.size(), directory);
    }
}
