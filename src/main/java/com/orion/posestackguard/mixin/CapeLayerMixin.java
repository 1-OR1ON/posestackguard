package com.orion.posestackguard.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.vertex.PoseStack;
import com.orion.posestackguard.PastelCapeRenderContext;
import com.orion.posestackguard.PoseStackGuardConfig;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.CapeLayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraft.world.item.Item;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/**
 * Skips vanilla's CapeLayer.render for items that draw their own cape: Better End's ArmoredElytra
 * (also what stops the Touch'n Motion pose-stack crash) and, optionally, Spectrum's bedrock armor.
 * @WrapMethod wraps the whole method, including other mods' injections, so neither mod's code runs.
 */
@Mixin(CapeLayer.class)
public abstract class CapeLayerMixin {

    @Unique
    private static final String POSESTACKGUARD_ARMORED_ELYTRA = "org.betterx.betterend.item.ArmoredElytra";

    @WrapMethod(method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/client/player/AbstractClientPlayer;FFFFFF)V")
    private void posestackguard$skipForCustomCapes(PoseStack poseStack, MultiBufferSource buffer, int light,
                                                   AbstractClientPlayer player,
                                                   float limbSwing, float limbSwingAmount, float partialTicks,
                                                   float ageInTicks, float netHeadYaw, float headPitch,
                                                   Operation<Void> original) {
        Item chest = player.getItemBySlot(EquipmentSlot.CHEST).getItem();
        if (posestackguard$isArmoredElytra(chest)
                || (!PoseStackGuardConfig.spectrumUseRegularCape() && posestackguard$isSpectrumBedrock(chest))
                || (!PoseStackGuardConfig.spectrumUseRegularCape() && posestackguard$isPastelBedrock(chest))) {
            return;
        }
        if (PoseStackGuardConfig.spectrumUseRegularCape()
                && posestackguard$isPastelBedrock(chest)
                && player.getSkin().capeTexture() != null
                && player.isModelPartShown(PlayerModelPart.CAPE)) {
            boolean previous = PastelCapeRenderContext.enter();
            try {
                original.call(poseStack, buffer, light, player,
                        limbSwing, limbSwingAmount, partialTicks, ageInTicks, netHeadYaw, headPitch);
            } finally {
                PastelCapeRenderContext.exit(previous);
            }
            return;
        }
        original.call(poseStack, buffer, light, player,
                limbSwing, limbSwingAmount, partialTicks, ageInTicks, netHeadYaw, headPitch);
    }

    @Unique
    private static boolean posestackguard$isArmoredElytra(Item item) {
        for (Class<?> c = item.getClass(); c != null; c = c.getSuperclass()) {
            if (POSESTACKGUARD_ARMORED_ELYTRA.equals(c.getName())) {
                return true;
            }
        }
        return false;
    }

    @Unique
    private static boolean posestackguard$isSpectrumBedrock(Item item) {
        for (Class<?> c = item.getClass(); c != null; c = c.getSuperclass()) {
            if (c.getName().startsWith("de.dafuqs.spectrum.") && c.getSimpleName().equals("BedrockArmorItem")) {
                return true;
            }
        }
        return false;
    }

    @Unique
    private static boolean posestackguard$isPastelBedrock(Item item) {
        for (Class<?> c = item.getClass(); c != null; c = c.getSuperclass()) {
            if (c.getName().startsWith("earth.terrarium.pastel.") && c.getSimpleName().equals("BedrockArmorItem")) {
                return true;
            }
        }
        return false;
    }
}