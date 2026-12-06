package dev.counterdark.ringsofdoom.registry;

import java.util.function.Supplier;

import dev.counterdark.ringsofdoom.RingsOfDoom;
import dev.counterdark.ringsofdoom.difficulty.MobData;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * Data attachments: extra data NeoForge stores on entities, chunks, levels, etc.
 * See https://docs.neoforged.net/docs/datastorage/attachments
 *
 * <p>A DeferredRegister collects entries and registers them when the game's registry event fires
 * (like adding services to a DI container that is built later). The returned Supplier is a handle
 * to the entry, valid once registration has happened.
 */
public final class ModAttachments {
    private ModAttachments() {}

    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, RingsOfDoom.MODID);

    /** {@code ringsofdoom:mob_data}: level, ring and tier of a scaled mob. Saved to disk and synced to clients. */
    public static final Supplier<AttachmentType<MobData>> MOB_DATA = ATTACHMENTS.register("mob_data",
            () -> AttachmentType.builder(() -> MobData.NONE)
                    .serialize(MobData.CODEC)
                    .sync(MobData.STREAM_CODEC)
                    .build());

    public static void register(IEventBus modEventBus) {
        ATTACHMENTS.register(modEventBus);
    }
}
