package com.example.posestackguard.mixin;

import com.example.posestackguard.BclElytraCompat;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.layers.ElytraLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Makes the VANILLA elytra layer draw BCLib/Better End elytra items too, using
 * the item's own wing texture. That way the wings go through the same render
 * path Touch'n Motion, EMF and ETF already hook for the vanilla elytra.
 */
@Mixin(ElytraLayer.class)
public abstract class ElytraLayerMixin {

    // NeoForge's overridable "should this layer draw?" hook.
    @Inject(method = "shouldRender", at = @At("HEAD"), cancellable = true)
    private void posestackguard$acceptBclElytra(ItemStack stack, LivingEntity entity,
                                                CallbackInfoReturnable<Boolean> cir) {
        if (BclElytraCompat.isBclElytra(stack)) {
            cir.setReturnValue(true);
        }
    }

    // Vanilla picks the player's elytra/cape skin texture before asking for the item's
    // texture, so swap the final texture at the point it is used.
    @WrapOperation(
            method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/LivingEntity;FFFFFF)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/RenderType;armorCutoutNoCull(Lnet/minecraft/resources/ResourceLocation;)Lnet/minecraft/client/renderer/RenderType;"
            )
    )
    private RenderType posestackguard$useBclTexture(ResourceLocation texture, Operation<RenderType> original,
                                                    @Local(argsOnly = true) LivingEntity entity) {
        ItemStack stack = entity.getItemBySlot(EquipmentSlot.CHEST);
        if (BclElytraCompat.isBclElytra(stack)) {
            texture = BclElytraCompat.texture(stack, texture);
        }
        return original.call(texture);
    }
}
