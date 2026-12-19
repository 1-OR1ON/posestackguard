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
        priority = 900
)
public abstract class ScorchedGunsEmf3PoseCaptureMixin {
    @Inject(method = "animate()V", at = @At("HEAD"), require = 0, remap = false)
    private void posestackguard$capturePortGunPose(CallbackInfo ci) {
        ScorchedGunsEmf3PoseState.capturePortGunPoseBeforeEmf((Object) this);
    }

    // Capture before Scorched Guns' default-priority TAIL hook resets the arm parts.
    @Inject(method = "animate()V", at = @At("TAIL"), require = 0, remap = false)
    private void posestackguard$captureAnimatedPose(CallbackInfo ci) {
        ScorchedGunsEmf3PoseState.capture((Object) this);
    }
}
