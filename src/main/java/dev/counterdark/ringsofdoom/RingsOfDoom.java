package dev.counterdark.ringsofdoom;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import dev.counterdark.ringsofdoom.command.RingsOfDoomCommand;
import dev.counterdark.ringsofdoom.difficulty.MobLevels;
import dev.counterdark.ringsofdoom.registry.ModAttachments;
import dev.counterdark.ringsofdoom.ring.RingParamsData;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;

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

        // Registries are filled through the mod bus.
        ModAttachments.register(modEventBus);

        // Game events (NeoForge.EVENT_BUS), like subscribing to a C# event: bus += handler.
        NeoForge.EVENT_BUS.addListener(RingsOfDoomCommand::onRegisterCommands);
        NeoForge.EVENT_BUS.addListener(RingsOfDoom::onServerAboutToStart);
        MobLevels.register(NeoForge.EVENT_BUS);
    }

    /** Server config is loaded and no level exists yet: take the ring layout snapshot before any chunk or mob needs it. */
    private static void onServerAboutToStart(ServerAboutToStartEvent event) {
        RingParamsData.get(event.getServer());
    }
}
