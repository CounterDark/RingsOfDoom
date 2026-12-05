package dev.counterdark.ringsofdoom;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;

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
        modContainer.registerConfig(ModConfig.Type.COMMON, Config.SPEC);
    }
}
