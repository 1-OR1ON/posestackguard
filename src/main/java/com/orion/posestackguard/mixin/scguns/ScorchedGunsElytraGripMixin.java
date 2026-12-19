package com.orion.posestackguard.mixin.scguns;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.orion.posestackguard.compat.ScorchedGunsEmf3Bridge;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = PlayerModel.class, priority = 1200)
public abstract class ScorchedGunsElytraGripMixin {
    @WrapOperation(
            method = "handler$bam000$scguns$setupAnimTail",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/player/Player;isFallFlying()Z"
            ),
            require = 0
    )
    private boolean posestackguard$useWeaponGripWhileGliding(Player player, Operation<Boolean> original) {
        boolean fallFlying = original.call(player);
        return fallFlying && ScorchedGunsEmf3Bridge.isMainHandGun(player) ? false : fallFlying;
    }

    @WrapOperation(
            method = "handler$bam000$scguns$setupAnimTail",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/player/Player;isVisuallySwimming()Z"
            ),
            require = 0
    )
    private boolean posestackguard$ignoreGlidingVisualSwimPose(Player player, Operation<Boolean> original) {
        boolean visuallySwimming = original.call(player);
        return visuallySwimming
                && !(player.isFallFlying() && ScorchedGunsEmf3Bridge.isMainHandGun(player));
    }
}
