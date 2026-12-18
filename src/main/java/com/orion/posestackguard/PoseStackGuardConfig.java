package com.orion.posestackguard;

import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.ModConfigSpec;

/** Written to config/posestackguard-client.toml. Values are read live, no restart needed. */
public final class PoseStackGuardConfig {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();
    private static final ModConfigSpec.Builder SCALING = BUILDER.push("scaling");

    private static final ModConfigSpec.DoubleValue LYTRA_WING_SCALE = SCALING
            .comment("Scale of BCLib elytra wings drawn through the vanilla elytra layer.",
                    "1.0 = vanilla size; applied after the attachment-point translation.")
            .defineInRange("lytraWingScale", 1.0D, 0.5D, 1.5D);

    private static final ModConfigSpec.DoubleValue CATACLYSM_ELYTRA_SCALE = SCALING
            .comment("Scale of Cataclysm's Ignitium Elytra Chestplate wings.",
                    "Applies to both Cataclysm's model and the vanilla-rigged modes.")
            .defineInRange("cataclysmElytraScale", 1.0D, 0.5D, 1.5D);

    static {
        BUILDER.pop();
    }

    public enum CataclysmElytraMode {
        VANILLA,
        CATACLYSM,
        CUSTOM
    }

    private static final ModConfigSpec.EnumValue<CataclysmElytraMode> CATACLYSM_ELYTRA_MODE = BUILDER
            .comment("Wing appearance for Cataclysm's Ignitium Elytra Chestplate.",
                    "VANILLA uses the vanilla elytra texture and model.",
                    "CATACLYSM keeps Cataclysm's original wings and texture.",
                    "CUSTOM uses catastrophicelytra.png on the vanilla elytra model.")
            .defineEnum("cataclysmElytraMode", CataclysmElytraMode.CUSTOM);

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

    public static float cataclysmElytraScale() {
        try {
            return CATACLYSM_ELYTRA_SCALE.get().floatValue();
        } catch (IllegalStateException notLoadedYet) {
            return 1.0F;
        }
    }

    public static CataclysmElytraMode cataclysmElytraMode() {
        try {
            return CATACLYSM_ELYTRA_MODE.get();
        } catch (IllegalStateException notLoadedYet) {
            return CataclysmElytraMode.CUSTOM;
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
