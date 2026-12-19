package com.orion.posestackguard;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraft.world.item.Item;

import java.util.function.Predicate;

public final class BedrockCapeCompat {
    private static final String ARMORED_ELYTRA_CLASS = "org.betterx.betterend.item.ArmoredElytra";
    private static final ClassValue<Boolean> SPECTRUM_BEDROCK =
            matchingSuperclass(type -> type.getName().startsWith("de.dafuqs.spectrum.")
                    && type.getSimpleName().equals("BedrockArmorItem"));
    private static final ClassValue<Boolean> PASTEL_BEDROCK =
            matchingSuperclass(type -> type.getName().startsWith("earth.terrarium.pastel.")
                    && type.getSimpleName().equals("BedrockArmorItem"));
    private static final ClassValue<Boolean> ARMORED_ELYTRA =
            matchingSuperclass(type -> ARMORED_ELYTRA_CLASS.equals(type.getName()));

    private BedrockCapeCompat() {
    }

    public static boolean isSpectrumBedrock(Item item) {
        return SPECTRUM_BEDROCK.get(item.getClass());
    }

    public static boolean isPastelBedrock(Item item) {
        return PASTEL_BEDROCK.get(item.getClass());
    }

    public static boolean isArmoredElytra(Item item) {
        return ARMORED_ELYTRA.get(item.getClass());
    }

    public static boolean shouldUsePlayerCape(LivingEntity entity) {
        return PoseStackGuardConfig.bedrockArmorCape()
                && hasPlayerCape(entity);
    }

    public static boolean hasPlayerCape(LivingEntity entity) {
        return entity instanceof AbstractClientPlayer player
                && player.getSkin().capeTexture() != null
                && player.isModelPartShown(PlayerModelPart.CAPE);
    }

    public static void renderAttachedToBody(RenderLayer<?, ?> layer, PoseStack poseStack,
                                            MultiBufferSource buffer, int light, LivingEntity entity,
                                            float limbSwing, float limbSwingAmount, float partialTicks,
                                            float ageInTicks, float netHeadYaw, float headPitch,
                                            Operation<Void> original) {
        if (!(layer.getParentModel() instanceof HumanoidModel<?> model)) {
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

    private static ClassValue<Boolean> matchingSuperclass(Predicate<Class<?>> predicate) {
        return new ClassValue<>() {
            @Override
            protected Boolean computeValue(Class<?> type) {
                for (Class<?> candidate = type; candidate != null; candidate = candidate.getSuperclass()) {
                    if (predicate.test(candidate)) {
                        return true;
                    }
                }
                return false;
            }
        };
    }
}
