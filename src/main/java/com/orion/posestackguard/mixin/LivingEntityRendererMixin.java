package com.orion.posestackguard.mixin;

import com.orion.posestackguard.PoseStackGuardConfig;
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
 * DIAGNOSTIC ONLY, enabled with debugLogging in the config (off by default).
 * Wraps each render layer call and logs the layer class that leaves an extra pose
 * on the stack. It never pops anything; EntityRenderDispatcherMixin does the cleanup.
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
        if (!PoseStackGuardConfig.debugLogging()) {
            original.call(layer, poseStack, buffer, light, entity,
                    limbSwing, limbSwingAmount, partialTicks, ageInTicks, netHeadYaw, headPitch);
            return;
        }
        int before = ((PoseStackAccessor) (Object) poseStack).posestackguard$getStack().size();
        original.call(layer, poseStack, buffer, light, entity,
                limbSwing, limbSwingAmount, partialTicks, ageInTicks, netHeadYaw, headPitch);
        int after = ((PoseStackAccessor) (Object) poseStack).posestackguard$getStack().size();
        if (after > before && POSESTACKGUARD_LAYERS_REPORTED.add(layer.getClass().getName())) {
            POSESTACKGUARD_LAYER_LOGGER.warn(
                    "[PoseStackGuard] Render LAYER {} left {} extra pose(s) while rendering {}.",
                    layer.getClass().getName(), after - before, entity.getClass().getName());
        }
    }
}
