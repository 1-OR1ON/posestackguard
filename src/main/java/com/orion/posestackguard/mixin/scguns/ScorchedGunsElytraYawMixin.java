package com.orion.posestackguard.mixin.scguns;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "top.ribs.scguns.client.render.pose.WeaponPose", remap = false)
public abstract class ScorchedGunsElytraYawMixin {
    @Inject(
            method = "applyPlayerPreRender(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/InteractionHand;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;)V",
            at = @At("HEAD"),
            cancellable = true,
            require = 0,
            remap = false
    )
    private void posestackguard$keepVanillaBodyYawWhileGliding(
            Player player,
            InteractionHand hand,
            float aimProgress,
            PoseStack poseStack,
            MultiBufferSource buffer,
            CallbackInfo ci
    ) {
        if (player.isFallFlying()) {
            ci.cancel();
        }
    }
}
