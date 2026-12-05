package dev.counterdark.ringsofdoom;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

/** Client-only entry point. Never loaded on a dedicated server, so client classes are safe to reference here. */
@Mod(value = RingsOfDoom.MODID, dist = Dist.CLIENT)
public class RingsOfDoomClient {
    public RingsOfDoomClient(ModContainer container) {
        // Adds a "Config" button for this mod in the Mods screen.
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
    }
}
