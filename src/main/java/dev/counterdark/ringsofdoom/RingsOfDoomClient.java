package dev.counterdark.ringsofdoom;

import dev.counterdark.ringsofdoom.client.ClientConfig;
import dev.counterdark.ringsofdoom.client.RegionTitleOverlay;
import dev.counterdark.ringsofdoom.network.RegionTitlePayload;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;
import net.neoforged.neoforge.common.NeoForge;

/** Client-only entry point. Never loaded on a dedicated server, so client classes are safe to reference here. */
@Mod(value = RingsOfDoom.MODID, dist = Dist.CLIENT)
public class RingsOfDoomClient {
    public RingsOfDoomClient(IEventBus modEventBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.CLIENT, ClientConfig.SPEC);
        // Adds a "Config" button for this mod in the Mods screen.
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);

        modEventBus.addListener(RegionTitleOverlay::onRegisterGuiLayers);
        modEventBus.addListener((RegisterClientPayloadHandlersEvent event) ->
                event.register(RegionTitlePayload.TYPE, RegionTitleOverlay::handle));

        NeoForge.EVENT_BUS.addListener(RegionTitleOverlay::onBossBar);
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> RegionTitleOverlay.clear());
    }
}
