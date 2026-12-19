package com.orion.posestackguard.mixin.scguns;

import com.orion.posestackguard.compat.ScorchedGunsEmf3PoseState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(
        targets = "traben.entity_model_features.models.parts.EMFModelPartRoot",
        remap = false,
        priority = 1100
)
public abstract class ScorchedGunsEmf3PivotMixin {
    // Restore EMF's shoulder pivots after Scorched Guns has produced its weapon pose.
    @Inject(method = "animate()V", at = @At("TAIL"), require = 0, remap = false)
    private void posestackguard$restoreArmPivots(CallbackInfo ci) {
        ScorchedGunsEmf3PoseState.apply((Object) this);
    }
}
