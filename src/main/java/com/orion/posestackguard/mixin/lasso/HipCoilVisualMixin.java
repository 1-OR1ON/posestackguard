package com.orion.posestackguard.mixin.lasso;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;


@Pseudo
@Mixin(targets = "com.knotanaveragelasso.client.HipCoilVisual", remap = false)
public abstract class HipCoilVisualMixin {

    @WrapOperation(
            method = "draw(Lnet/minecraft/world/entity/player/Player;"
                    + "Lnet/minecraft/world/InteractionHand;"
                    + "Lnet/minecraft/world/item/ItemStack;"
                    + "Lcom/mojang/blaze3d/vertex/PoseStack;"
                    + "Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At(value = "INVOKE",
                    target = "Lcom/mojang/blaze3d/vertex/PoseStack;translate(DDD)V"),
            remap = false)
    private static void compat$followTorso(PoseStack stack, double x, double y, double z,
                                           Operation<Void> original, Player player) {
        ModelPart body = compat$body(player);
        if (body != null) {
            body.translateAndRotate(stack);   // torso pivot + rotation (+ scale)
        }
        original.call(stack, x, y, z);        // existing hip offset, now torso-local
    }

    @Unique
    private static ModelPart compat$body(Player player) {
        if (!(player instanceof AbstractClientPlayer clientPlayer)) {
            return null;
        }
        EntityRenderer<?> renderer = Minecraft.getInstance()
                .getEntityRenderDispatcher()
                .getRenderer(clientPlayer);
        return renderer instanceof PlayerRenderer pr ? pr.getModel().body : null;
    }
}
