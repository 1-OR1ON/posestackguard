package com.orion.posestackguard.mixin.lasso;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import com.orion.posestackguard.PoseStackGuardMod;


@Pseudo
@Mixin(targets = "com.knotanaveragelasso.client.HandAnimation", remap = false)
public abstract class LassoHandSuppressMixin {

    private static final String RENDER_GRIP =
            "renderGrip(Lnet/neoforged/neoforge/client/event/RenderHandEvent;"
                    + "Lcom/mojang/blaze3d/vertex/PoseStack;"
                    + "Lnet/minecraft/client/renderer/entity/player/PlayerRenderer;"
                    + "Lnet/minecraft/client/player/AbstractClientPlayer;ZFZ)"
                    + "Lnet/minecraft/world/phys/Vec3;";

    @Redirect(
            method = RENDER_GRIP,
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/entity/player/PlayerRenderer;"
                            + "renderRightHand(Lcom/mojang/blaze3d/vertex/PoseStack;"
                            + "Lnet/minecraft/client/renderer/MultiBufferSource;"
                            + "ILnet/minecraft/client/player/AbstractClientPlayer;)V"
            ),
            remap = false,
            require = 1
    )
    private static void posestackguard$skipRightHand(
            PlayerRenderer renderer,
            PoseStack pose,
            MultiBufferSource buffer,
            int light,
            AbstractClientPlayer player
    ) {
    }

    @Redirect(
            method = RENDER_GRIP,
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/entity/player/PlayerRenderer;"
                            + "renderLeftHand(Lcom/mojang/blaze3d/vertex/PoseStack;"
                            + "Lnet/minecraft/client/renderer/MultiBufferSource;"
                            + "ILnet/minecraft/client/player/AbstractClientPlayer;)V"
            ),
            remap = false,
            require = 1
    )
    private static void posestackguard$skipLeftHand(
            PlayerRenderer renderer,
            PoseStack pose,
            MultiBufferSource buffer,
            int light,
            AbstractClientPlayer player
    ) {
    }

    @Inject(
            method = "gripTransform(Lcom/mojang/blaze3d/vertex/PoseStack;F)V",
            at = @At("TAIL"),
            remap = false,
            require = 1
    )
    private static void posestackguard$tiltGrip(
            PoseStack pose,
            float side,
            CallbackInfo ci
    ) {
        pose.mulPose(Axis.XP.rotationDegrees(12.0F));
    }
}
