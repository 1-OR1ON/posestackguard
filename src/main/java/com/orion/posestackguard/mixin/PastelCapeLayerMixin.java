package com.orion.posestackguard.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.orion.posestackguard.PoseStackGuardConfig;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.PlayerModelPart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(targets = "earth.terrarium.pastel.render.armor.BedrockCapeRenderer$BedrockCapeLayer")
public abstract class PastelCapeLayerMixin {

    private static final String RENDER =
            "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/LivingEntity;FFFFFF)V";

    // Draw the cloth relative to the animated body part instead of the entity's fixed origin.
    @WrapMethod(method = RENDER)
    private void posestackguard$followBody(PoseStack poseStack, MultiBufferSource buffer, int light,
                                           LivingEntity entity,
                                           float limbSwing, float limbSwingAmount, float partialTicks,
                                           float ageInTicks, float netHeadYaw, float headPitch,
                                           Operation<Void> original) {
        RenderLayer<?, ?> self = (RenderLayer<?, ?>) (Object) this;
        if (!(self.getParentModel() instanceof HumanoidModel<?> model)) {
            original.call(poseStack, buffer, light, entity,
                    limbSwing, limbSwingAmount, partialTicks, ageInTicks, netHeadYaw, headPitch);
            return;
        }
        poseStack.pushPose();
        model.body.translateAndRotate(poseStack);
        try {
            original.call(poseStack, buffer, light, entity,
                    limbSwing, limbSwingAmount, partialTicks, ageInTicks, netHeadYaw, headPitch);
        } finally {
            poseStack.popPose();
        }
    }

    // Spectrum adds its own crouch offsets by hand; the body part already carries the crouch tilt.
    @WrapOperation(method = RENDER,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;isCrouching()Z"))
    private boolean posestackguard$noDoubleCrouch(LivingEntity entity, Operation<Boolean> original) {
        return false;
    }

    // ModelPart.render #0 is the front cloth, #1 is the back cape.
    // When the regular cape is in use, skip Spectrum's own cape, unless this player has no regular cape.
    @WrapOperation(method = RENDER,
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/model/geom/ModelPart;render(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;II)V",
                    ordinal = 1))
    private void posestackguard$swapForRegularCape(ModelPart part, PoseStack poseStack, VertexConsumer consumer,
                                                   int light, int overlay, Operation<Void> original,
                                                   @Local(argsOnly = true) LivingEntity entity) {
        if (PoseStackGuardConfig.spectrumUseRegularCape()
                && entity instanceof AbstractClientPlayer player
                && player.getSkin().capeTexture() != null
                && player.isModelPartShown(PlayerModelPart.CAPE)) {
            return;
        }
        original.call(part, poseStack, consumer, light, overlay);
    }
}