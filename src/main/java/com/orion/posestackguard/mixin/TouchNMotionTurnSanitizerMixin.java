package com.orion.posestackguard.mixin;

import com.mojang.logging.LogUtils;
import org.slf4j.Logger;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;

@Pseudo
@Mixin(targets = "strm.touchnmotion.cape.CapeAndElytra", remap = false)
public abstract class TouchNMotionTurnSanitizerMixin {
    @Unique
    private static final Logger POSESTACKGUARD_LOGGER = LogUtils.getLogger();

    @Unique
    private static final AtomicBoolean POSESTACKGUARD_REPORTED_INVALID_TURN = new AtomicBoolean();

    @ModifyVariable(
            method = "turned(Ljava/util/UUID;F)V",
            at = @At("HEAD"),
            argsOnly = true,
            ordinal = 0,
            remap = false
    )
    private static float posestackguard$resetInvalidTurn(float turn) {
        if (Float.isFinite(turn)) {
            return turn;
        }
        posestackguard$reportInvalidTurn();
        return 0.0F;
    }

    @Inject(
            method = "turned(Ljava/util/UUID;)F",
            at = @At("RETURN"),
            cancellable = true,
            remap = false
    )
    private static void posestackguard$resetStoredInvalidTurn(UUID playerId,
                                                              CallbackInfoReturnable<Float> cir) {
        if (!Float.isFinite(cir.getReturnValue())) {
            posestackguard$reportInvalidTurn();
            cir.setReturnValue(0.0F);
        }
    }

    @Unique
    private static void posestackguard$reportInvalidTurn() {
        if (POSESTACKGUARD_REPORTED_INVALID_TURN.compareAndSet(false, true)) {
            POSESTACKGUARD_LOGGER.warn(
                    "[PoseStackGuard] Touch'n Motion produced a non-finite elytra turn offset; resetting it to zero.");
        }
    }
}
