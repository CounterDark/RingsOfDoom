package dev.counterdark.ringsofdoom;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import dev.counterdark.ringsofdoom.command.RingsOfDoomCommand;
import dev.counterdark.ringsofdoom.data.JsonDataLoader;
import dev.counterdark.ringsofdoom.difficulty.MobLevels;
import dev.counterdark.ringsofdoom.element.ElementDefinition;
import dev.counterdark.ringsofdoom.element.Elements;
import dev.counterdark.ringsofdoom.network.ModNetwork;
import dev.counterdark.ringsofdoom.region.BiomeGroup;
import dev.counterdark.ringsofdoom.region.RegionTracker;
import dev.counterdark.ringsofdoom.region.Regions;
import dev.counterdark.ringsofdoom.registry.ModAttachments;
import dev.counterdark.ringsofdoom.ring.RingParamsData;
import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddServerReloadListenersEvent;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

/**
 * Mod entry point. FML constructs this class once at startup (the value of @Mod must match modId in neoforge.mods.toml).
 * Design: see docs/DESIGN.md.
 */
@Mod(RingsOfDoom.MODID)
public class RingsOfDoom {
    public static final String MODID = "ringsofdoom";
    public static final Logger LOGGER = LogUtils.getLogger();

    // FML injects the mod event bus and our ModContainer into the constructor.
    public RingsOfDoom(IEventBus modEventBus, ModContainer modContainer) {
        modContainer.registerConfig(ModConfig.Type.SERVER, Config.SPEC);

        // Registries and network payloads are set up through the mod bus.
        ModAttachments.register(modEventBus);
        modEventBus.addListener(ModNetwork::onRegisterPayloads);

        // Game events (NeoForge.EVENT_BUS), like subscribing to a C# event: bus += handler.
        NeoForge.EVENT_BUS.addListener(RingsOfDoomCommand::onRegisterCommands);
        NeoForge.EVENT_BUS.addListener(RingsOfDoom::onServerAboutToStart);
        NeoForge.EVENT_BUS.addListener(RingsOfDoom::onServerStopped);
        NeoForge.EVENT_BUS.addListener(RingsOfDoom::onAddReloadListeners);
        MobLevels.register(NeoForge.EVENT_BUS);
        RegionTracker.register(NeoForge.EVENT_BUS);
    }

    /** Server config is loaded and no level exists yet: take the layout snapshots before any chunk or mob needs them. */
    private static void onServerAboutToStart(ServerAboutToStartEvent event) {
        RingParamsData.get(event.getServer());
        Regions.onServerAboutToStart(event.getServer());
    }

    /** Singleplayer can open another world next: forget this world's cached regions. */
    private static void onServerStopped(ServerStoppedEvent event) {
        Regions.clearCaches();
    }

    /** Our datapack folders, loaded on server start and on /reload. */
    private static void onAddReloadListeners(AddServerReloadListenersEvent event) {
        event.addListener(id("elements"), new JsonDataLoader<>(ElementDefinition.CODEC, "ringsofdoom/elements", loaded -> {
            Elements.set(loaded);
            Regions.clearCaches(); // region names use element adjectives
        }));
        event.addListener(id("biome_groups"), new JsonDataLoader<>(BiomeGroup.CODEC, "ringsofdoom/biome_groups", Regions::setBiomeGroups));
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MODID, path);
    }
}
