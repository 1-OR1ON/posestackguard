package com.orion.posestackguard.mixin;

import com.orion.posestackguard.BclElytraCompat;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;

/**
 * A chest-slot Lytra is drawn by the vanilla elytra layer instead (see ElytraLayerMixin),
 * so skip Better End's own layer to avoid drawing the wings twice. Other slots are untouched.
 */
@Mixin(targets = "org.betterx.betterend.client.render.ArmoredElytraLayer")
public abstract class ArmoredElytraLayerMixin {

    @WrapMethod(method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/LivingEntity;FFFFFF)V")
    private void posestackguard$skipWhenVanillaLayerDraws(PoseStack poseStack, MultiBufferSource buffer, int light,
                                                          LivingEntity entity,
                                                          float limbSwing, float limbSwingAmount, float partialTicks,
                                                          float ageInTicks, float netHeadYaw, float headPitch,
                                                          Operation<Void> original) {
        if (BclElytraCompat.isBclElytra(entity.getItemBySlot(EquipmentSlot.CHEST))) {
            return;
        }
        original.call(poseStack, buffer, light, entity,
                limbSwing, limbSwingAmount, partialTicks, ageInTicks, netHeadYaw, headPitch);
    }
}
