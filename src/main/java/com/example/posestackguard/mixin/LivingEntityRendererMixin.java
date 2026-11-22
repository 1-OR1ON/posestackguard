package com.example.posestackguard.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.logging.LogUtils;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.entity.Entity;
import org.slf4j.Logger;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Wraps each render layer call. If a layer leaves an extra pose on the stack,
 * log the layer class (once) and pop the extras immediately, so the layers drawn
 * after it don't inherit its leftover transform. The entity-level guard in
 * EntityRenderDispatcherMixin remains as a second safety net.
 */
@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererMixin {

    @Unique
    private static final Logger POSESTACKGUARD_LAYER_LOGGER = LogUtils.getLogger();

    @Unique
    private static final Set<String> POSESTACKGUARD_LAYERS_REPORTED = ConcurrentHashMap.newKeySet();

    @WrapOperation(
            method = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/entity/layers/RenderLayer;render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/Entity;FFFFFF)V"
            )
    )
    private void posestackguard$wrapLayer(RenderLayer<?, ?> layer, PoseStack poseStack,
                                          MultiBufferSource buffer, int light, Entity entity,
                                          float limbSwing, float limbSwingAmount, float partialTicks,
                                          float ageInTicks, float netHeadYaw, float headPitch,
                                          Operation<Void> original) {
        int before = ((PoseStackAccessor) (Object) poseStack).posestackguard$getStack().size();
        original.call(layer, poseStack, buffer, light, entity,
                limbSwing, limbSwingAmount, partialTicks, ageInTicks, netHeadYaw, headPitch);
        int after = ((PoseStackAccessor) (Object) poseStack).posestackguard$getStack().size();
        if (after > before) {
            for (int i = after; i > before; i--) {
                poseStack.popPose();
            }
            String name = layer.getClass().getName();
            if (POSESTACKGUARD_LAYERS_REPORTED.add(name)) {
                POSESTACKGUARD_LAYER_LOGGER.warn(
                        "[PoseStackGuard] Render LAYER {} left {} extra pose(s) while rendering {}.",
                        name, after - before, entity.getClass().getName());
            }
        }
    }
}
