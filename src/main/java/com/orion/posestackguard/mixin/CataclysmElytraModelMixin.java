package com.orion.posestackguard.mixin;

import com.orion.posestackguard.PoseStackGuardConfig;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(
        targets = "com.github.L_Ender.cataclysm.client.model.armor.Ignitium_Elytra_chestplate_Model",
        remap = false
)
public abstract class CataclysmElytraModelMixin {
    @Shadow(remap = false)
    @Final
    private ModelPart rightWing;

    @Shadow(remap = false)
    @Final
    private ModelPart leftWing;

    @Inject(
            method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V",
            at = @At("TAIL"),
            remap = false
    )
    private void posestackguard$selectCataclysmWings(LivingEntity entity, float limbSwing,
                                                      float limbSwingAmount, float ageInTicks,
                                                      float netHeadYaw, float headPitch, CallbackInfo ci) {
        boolean showCataclysmWings = PoseStackGuardConfig.cataclysmElytraMode()
                == PoseStackGuardConfig.CataclysmElytraMode.CATACLYSM;
        rightWing.visible = showCataclysmWings;
        leftWing.visible = showCataclysmWings;
        float scale = PoseStackGuardConfig.cataclysmElytraScale();
        rightWing.xScale = scale;
        rightWing.yScale = scale;
        rightWing.zScale = scale;
        leftWing.xScale = scale;
        leftWing.yScale = scale;
        leftWing.zScale = scale;
    }
}
