package com.orion.posestackguard.mixin.scguns;

import com.orion.posestackguard.compat.ScorchedGunsEmf3Bridge;
import com.orion.posestackguard.compat.ScorchedGunsEmf3PoseState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "top.ribs.scguns.client.compat.OptionalClientCompat", remap = false)
public abstract class ScorchedGunsEmf3CompatMixin {
    @Inject(method = "isEntityModelFeaturesLoaded()Z", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private static void posestackguard$recognizeEmf3(CallbackInfoReturnable<Boolean> cir) {
        if (ScorchedGunsEmf3Bridge.isAvailable()) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "shouldSkipEmfPlayerAnimation()Z", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private static void posestackguard$allowEmfAnimation(CallbackInfoReturnable<Boolean> cir) {
        cir.setReturnValue(false);
    }

    @Inject(method = "isEntityModelFeaturesFirstPersonHand()Z", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private static void posestackguard$readEmf3FirstPersonHand(CallbackInfoReturnable<Boolean> cir) {
        Boolean firstPersonHand = ScorchedGunsEmf3Bridge.isFirstPersonHand();
        if (firstPersonHand != null) {
            cir.setReturnValue(ScorchedGunsEmf3PoseState.shouldSkipGunPoseReapply(firstPersonHand));
        }
    }

    @Inject(method = "getEntityModelFeaturesContextEntity()Ljava/lang/Object;", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private static void posestackguard$readEmf3ContextEntity(CallbackInfoReturnable<Object> cir) {
        if (ScorchedGunsEmf3Bridge.isAvailable()) {
            cir.setReturnValue(ScorchedGunsEmf3Bridge.currentEntity());
        }
    }

    @Inject(method = "isScorchedGunHeldByEntityModelFeaturesContext()Z", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private static void posestackguard$readEmf3GunContext(CallbackInfoReturnable<Boolean> cir) {
        if (ScorchedGunsEmf3Bridge.isAvailable()) {
            cir.setReturnValue(ScorchedGunsEmf3Bridge.isGunHeldByContext());
        }
    }
}
