package com.example.posestackguard.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.CapeLayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/**
 * Better End already cancels CapeLayer.render when the chest item is its
 * ArmoredElytra, but Touch'n Motion has already run its "begin" step (a pose
 * push plus a yBodyRot change) at the top of that method, and its matching
 * "end" step is skipped by the cancel. @WrapMethod wraps the whole method,
 * including other mods' injections, so skipping here means neither mod's
 * code runs and nothing is left unbalanced.
 */
@Mixin(CapeLayer.class)
public abstract class CapeLayerMixin {

    @Unique
    private static final String POSESTACKGUARD_ARMORED_ELYTRA = "org.betterx.betterend.item.ArmoredElytra";

    @WrapMethod(method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/client/player/AbstractClientPlayer;FFFFFF)V")
    private void posestackguard$skipForArmoredElytra(PoseStack poseStack, MultiBufferSource buffer, int light,
                                                     AbstractClientPlayer player,
                                                     float limbSwing, float limbSwingAmount, float partialTicks,
                                                     float ageInTicks, float netHeadYaw, float headPitch,
                                                     Operation<Void> original) {
        if (posestackguard$isArmoredElytra(player.getItemBySlot(EquipmentSlot.CHEST).getItem())) {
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
}
