package dev.counterdark.ringsofdoom.client;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Client config: {@code config/ringsofdoom-client.toml} (DESIGN §10). Only affects what this player sees. */
public final class ClientConfig {
    private ClientConfig() {}

    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    static {
        BUILDER.comment("Title shown at the top of the screen when you enter a new region or ring.").push("regionTitle");
    }

    public static final ModConfigSpec.BooleanValue REGION_TITLE_ENABLED = BUILDER
            .comment("Show the region title.")
            .define("enabled", true);
    public static final ModConfigSpec.DoubleValue REGION_TITLE_SECONDS = BUILDER
            .comment("Seconds the title stays fully visible (plus a short fade in and out).")
            .defineInRange("seconds", 3.0, 0.5, 30.0);

    static {
        BUILDER.pop();
    }

    public static final ModConfigSpec SPEC = BUILDER.build();
}
