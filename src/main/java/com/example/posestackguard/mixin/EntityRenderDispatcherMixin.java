package com.example.posestackguard.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.logging.LogUtils;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Entity;
import org.slf4j.Logger;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayDeque;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Remembers how deep the PoseStack is before each entity renders. If it is
 * deeper afterwards, some mod pushed without popping: log it (once per entity
 * type) and pop the extras so vanilla's end-of-frame check doesn't crash.
 */
@Mixin(EntityRenderDispatcher.class)
public abstract class EntityRenderDispatcherMixin {

    @Unique
    private static final Logger POSESTACKGUARD_LOGGER = LogUtils.getLogger();

    // A stack of depths, so nested render calls (if any) are handled correctly.
    @Unique
    private static final ThreadLocal<ArrayDeque<Integer>> POSESTACKGUARD_DEPTHS =
            ThreadLocal.withInitial(ArrayDeque::new);

    @Unique
    private static final Set<String> POSESTACKGUARD_REPORTED = ConcurrentHashMap.newKeySet();

    @Inject(method = "render", at = @At("HEAD"))
    private void posestackguard$before(Entity entity, double x, double y, double z,
                                       float yaw, float partialTicks, PoseStack poseStack,
                                       MultiBufferSource buffer, int light, CallbackInfo ci) {
        int depth = ((PoseStackAccessor) (Object) poseStack).posestackguard$getStack().size();
        POSESTACKGUARD_DEPTHS.get().push(depth);
    }

    @Inject(method = "render", at = @At("RETURN"))
    private void posestackguard$after(Entity entity, double x, double y, double z,
                                      float yaw, float partialTicks, PoseStack poseStack,
                                      MultiBufferSource buffer, int light, CallbackInfo ci) {
        ArrayDeque<Integer> depths = POSESTACKGUARD_DEPTHS.get();
        if (depths.isEmpty()) {
            return;
        }
        int expected = depths.pop();
        int actual = ((PoseStackAccessor) (Object) poseStack).posestackguard$getStack().size();
        if (actual <= expected) {
            return;
        }

        String type = String.valueOf(BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()));
        if (POSESTACKGUARD_REPORTED.add(type)) {
            POSESTACKGUARD_LOGGER.warn(
                    "[PoseStackGuard] Render of entity '{}' (class {}) left {} extra pose(s) on the stack. "
                            + "Popping them. Look for mods that render layers/armor/animations on this entity.",
                    type, entity.getClass().getName(), actual - expected);
        }
        for (int i = actual; i > expected; i--) {
            poseStack.popPose();
        }
    }
}
