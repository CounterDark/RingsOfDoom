package dev.counterdark.ringsofdoom;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Common config (config/ringsofdoom-common.toml). Values are added per milestone; see docs/DESIGN.md "Configuration". */
public class Config {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.BooleanValue DEBUG_LOGGING = BUILDER
            .comment("Log extra information about ring/region/difficulty calculations.")
            .define("debugLogging", false);

    static final ModConfigSpec SPEC = BUILDER.build();
}
