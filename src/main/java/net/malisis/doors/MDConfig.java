package net.malisis.doors;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * The mod's settings (1.12.2: MalisisDoorsSettings), in config/malisisdoors-startup.toml. They are read at startup, before blocks
 * are registered, so a change takes a restart. The server and its players should use the same values.
 */
public final class MDConfig {
    public static final ModConfigSpec SPEC;
    /** Whether Minecraft's doors, trapdoors and fence gates animate (1.12.2: modifyVanillaDoors). */
    public static final ModConfigSpec.BooleanValue ANIMATE_VANILLA_DOORS;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        ANIMATE_VANILLA_DOORS = builder
            .comment("Animate Minecraft's doors, trapdoors and fence gates like the mod's (they get a door block entity, and the door",
                "factory can change them). Takes a restart; the server and its players should match: a client with it on, joining a",
                "server with it off, doesn't see vanilla doors.")
            .define("animateVanillaDoors", true);
        SPEC = builder.build();
    }

    private MDConfig() {}

    /**
     * Whether vanilla doors animate; true until the config is read.
     */
    public static boolean animateVanillaDoors() {
        return !SPEC.isLoaded() || ANIMATE_VANILLA_DOORS.get();
    }
}
