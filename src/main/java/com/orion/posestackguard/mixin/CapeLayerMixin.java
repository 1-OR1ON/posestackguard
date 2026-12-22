package com.orion.posestackguard.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.vertex.PoseStack;
import com.orion.posestackguard.BedrockCapeCompat;
import com.orion.posestackguard.CataclysmElytraCompat;
import com.orion.posestackguard.PastelCapeRenderContext;
import com.orion.posestackguard.PoseStackGuardConfig;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.CapeLayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Skips vanilla's CapeLayer.render for items that draw their own cape or wings: Better End's
 * ArmoredElytra (also what stops the Touch'n Motion pose-stack crash), Cataclysm's Ignitium Elytra
 * Chestplate and, optionally, Spectrum's bedrock armor. Vanilla only hides the cape for minecraft:elytra.
 * @WrapMethod wraps the whole method, including other mods' injections, so none of their code runs.
 */
@Mixin(CapeLayer.class)
public abstract class CapeLayerMixin {

    @WrapMethod(method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/client/player/AbstractClientPlayer;FFFFFF)V")
    private void posestackguard$skipForCustomCapes(PoseStack poseStack, MultiBufferSource buffer, int light,
                                                   AbstractClientPlayer player,
                                                   float limbSwing, float limbSwingAmount, float partialTicks,
                                                   float ageInTicks, float netHeadYaw, float headPitch,
                                                   Operation<Void> original) {
        Item chest = player.getItemBySlot(EquipmentSlot.CHEST).getItem();
        if (BedrockCapeCompat.isArmoredElytra(chest) || CataclysmElytraCompat.isCataclysmElytra(chest)) {
            return;
        }

        boolean usePlayerCape = PoseStackGuardConfig.bedrockArmorCape();
        boolean pastelBedrock;
        if (usePlayerCape) {
            pastelBedrock = BedrockCapeCompat.isPastelBedrock(chest);
        } else {
            if (BedrockCapeCompat.isSpectrumBedrock(chest) || BedrockCapeCompat.isPastelBedrock(chest)) {
                return;
            }
            pastelBedrock = false;
        }

        if (pastelBedrock && BedrockCapeCompat.hasPlayerCape(player)) {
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
}