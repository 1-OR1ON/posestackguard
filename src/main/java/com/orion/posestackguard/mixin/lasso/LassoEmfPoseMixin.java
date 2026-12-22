package com.orion.posestackguard.mixin.lasso;

import com.orion.posestackguard.compat.LassoPoseState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Re-applies Knot An Average Lasso's third-person arm pose after EMF's animate pass.
 * Priority 1200 runs this after Scorched Guns' pivot restore (1100) on the same method.
 */
@Pseudo
@Mixin(
        targets = "traben.entity_model_features.models.parts.EMFModelPartRoot",
        remap = false,
        priority = 1200
)
public abstract class LassoEmfPoseMixin {
    @Inject(method = "animate()V", at = @At("TAIL"), require = 0, remap = false)
    private void posestackguard$reapplyLassoPose(CallbackInfo ci) {
        LassoPoseState.reapplyAfterEmf(this);
    }

    @Inject(method = "animateNoPause()V", at = @At("TAIL"), require = 0, remap = false)
    private void posestackguard$reapplyLassoPoseNoPause(CallbackInfo ci) {
        LassoPoseState.reapplyAfterEmf(this);
    }
}
