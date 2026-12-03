package com.orion.posestackguard;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Written to config/posestackguard-client.toml. Values are read live, no restart needed. */
public final class PoseStackGuardConfig {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    private static final ModConfigSpec.DoubleValue LYTRA_WING_SCALE = BUILDER
            .comment("Size of BetterEnd/BCLib elytra wings drawn through the vanilla elytra layer.",
                    "1.0 = vanilla elytra size. Better End's own wing model is a bit smaller I recommend 0.95")
            .defineInRange("lytraWingScale", 1.0D, 0.5D, 1.5D);

    private static final ModConfigSpec.BooleanValue WINGS_USE_CAPE_TEXTURE = BUILDER
            .comment("If true, a player's cape texture is shown instead of the BetterEnd's one.",
                    "Players without a cape still get Better End's wing texture.",
                    "If false, the wings always use Better End's texture.")
            .define("wingsUseCapeTexture", false);

    private static final ModConfigSpec.BooleanValue DEBUG_LOGGING = BUILDER
            .comment("Detailed diagnostics: log (once per layer class) any render layer that leaves an extra pose on the stack while drawing an entity.",
                    "Useful when hunting new render conflicts. Does not change behavior, only logs.",
                    " Off by default!")
            .define("debugLogging", false);

    private static final ModConfigSpec.BooleanValue SPECTRUM_USE_REGULAR_CAPE = BUILDER
            .comment("Spectrum bedrock armor: if true, hide Spectrum's own back cape and show the player's regular",
                    "cape instead (vanilla physics and every mod hook on it). Players without a regular cape",
                    "still get Spectrum's. If false, Spectrum's cape is shown and the regular one is hidden.")
            .define("spectrumUseRegularCape", false);

    public static final ModConfigSpec SPEC = BUILDER.build();

    private PoseStackGuardConfig() {
    }

    public static float lytraWingScale() {
        try {
            return LYTRA_WING_SCALE.get().floatValue();
        } catch (IllegalStateException notLoadedYet) {
            return 1.0F;
        }
    }

    public static boolean debugLogging() {
        try {
            return DEBUG_LOGGING.get();
        } catch (IllegalStateException notLoadedYet) {
            return false;
        }
    }

    public static boolean wingsUseCapeTexture() {
        try {
            return WINGS_USE_CAPE_TEXTURE.get();
        } catch (IllegalStateException notLoadedYet) {
            return false;
        }
    }

    public static boolean spectrumUseRegularCape() {
        try {
            return SPECTRUM_USE_REGULAR_CAPE.get();
        } catch (IllegalStateException notLoadedYet) {
            return false;
        }
    }
}
