package com.orion.posestackguard;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;

/**
 * Client-only: with dist = Dist.CLIENT this class never loads on a dedicated server.
 * The real work is in the mixins. The id MUST match modId in neoforge.mods.toml.
 */
@Mod(value = "posestackguard", dist = Dist.CLIENT)
public class PoseStackGuardMod {
    public PoseStackGuardMod(ModContainer container) {
        container.registerConfig(ModConfig.Type.CLIENT, PoseStackGuardConfig.SPEC);
    }
}
