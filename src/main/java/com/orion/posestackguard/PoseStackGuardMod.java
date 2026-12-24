package com.orion.posestackguard;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.event.AddPackFindersEvent;

@Mod(value = "posestackguard", dist = Dist.CLIENT)
public class PoseStackGuardMod {

    public PoseStackGuardMod(IEventBus modEventBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.CLIENT, PoseStackGuardConfig.SPEC);
        modEventBus.addListener(this::registerLassoPack);
    }

    public static boolean isLassoPunchyCompatEnabled() {
        return ModList.get().isLoaded("punchy")
                && ModList.get().isLoaded("knotanaveragelasso");
    }

    private void registerLassoPack(AddPackFindersEvent event) {
        if (event.getPackType() != PackType.CLIENT_RESOURCES) {
            return;
        }

        if (!isLassoPunchyCompatEnabled()) {
            return;
        }

        event.addPackFinders(
                ResourceLocation.fromNamespaceAndPath(
                        "posestackguard",
                        "resourcepacks/lasso_fix"
                ),
                PackType.CLIENT_RESOURCES,
                Component.literal("PSG - Lasso Compat"),
                PackSource.BUILT_IN,
                true,
                Pack.Position.TOP
        );
    }
}