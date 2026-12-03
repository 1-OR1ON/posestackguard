package com.orion.posestackguard;

import net.neoforged.fml.ModList;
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

    private static final String BEDROCK_ARMOR_NAME = bedrockArmorName();

    private static final ModConfigSpec.BooleanValue BEDROCK_ARMOR_CAPE = BUILDER
            .comment(BEDROCK_ARMOR_NAME + " bedrock armor: if true, hide " + BEDROCK_ARMOR_NAME
                            + "'s own back cape and show the player's regular cape instead. Players without a regular cape",
                    "still get " + BEDROCK_ARMOR_NAME + "'s.")
            .define("bedrockArmorCape", false);

    public static final ModConfigSpec SPEC = BUILDER.build();

    private PoseStackGuardConfig() {
    }

    private static String bedrockArmorName() {
        boolean hasSpectrum = ModList.get().isLoaded("spectrum");
        boolean hasPastel = ModList.get().isLoaded("pastel");
        if (hasSpectrum && hasPastel) {
            return "Spectrum/Pastel";
        }
        if (hasPastel) {
            return "Pastel";
        }
        if (hasSpectrum) {
            return "Spectrum";
        }
        return "Spectrum/Pastel";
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

    public static boolean bedrockArmorCape() {
        try {
            return BEDROCK_ARMOR_CAPE.get();
        } catch (IllegalStateException notLoadedYet) {
            return false;
        }
    }
}
