package com.example.posestackguard.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.logging.LogUtils;
import com.example.posestackguard.BclElytraCompat;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.slf4j.Logger;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

import java.lang.reflect.Method;
import java.util.UUID;

/**
 * Better End's ArmoredElytraLayer extends RenderLayer, not vanilla's
 * ElytraLayer, so Touch'n Motion's ElytraFollowMixin (which targets ElytraLayer)
 * never touches it. This wraps the layer's render() with the same
 * CapeAndElytra.beginLayer / endLayer pair Touch'n Motion uses for the vanilla
 * elytra. Touch'n Motion is called by reflection, so this project does not
 * need it (or Better End) on its compile classpath.
 */
@Mixin(targets = "org.betterx.betterend.client.render.ArmoredElytraLayer")
public abstract class ArmoredElytraLayerMixin {

    @Unique
    private static final Logger POSESTACKGUARD_ELYTRA_LOGGER = LogUtils.getLogger();

    @Unique
    private static boolean posestackguard$resolved;
    @Unique
    private static Method posestackguard$begin;
    @Unique
    private static Method posestackguard$end;

    @WrapMethod(method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/LivingEntity;FFFFFF)V")
    private void posestackguard$followTouchNMotion(PoseStack poseStack, MultiBufferSource buffer, int light,
                                                   LivingEntity entity,
                                                   float limbSwing, float limbSwingAmount, float partialTicks,
                                                   float ageInTicks, float netHeadYaw, float headPitch,
                                                   Operation<Void> original) {
        // Chest-slot Lytra is drawn by the vanilla elytra layer instead (see ElytraLayerMixin),
        // so skip Better End's own layer to avoid drawing the wings twice.
        if (BclElytraCompat.isBclElytra(entity.getItemBySlot(EquipmentSlot.CHEST))) {
            return;
        }
        boolean carried = false;
        if (entity instanceof Player player) {
            carried = posestackguard$begin(poseStack, player.getUUID());
        }
        try {
            original.call(poseStack, buffer, light, entity,
                    limbSwing, limbSwingAmount, partialTicks, ageInTicks, netHeadYaw, headPitch);
        } finally {
            posestackguard$end(poseStack, carried);
        }
    }

    @Unique
    private static void posestackguard$resolve() {
        if (posestackguard$resolved) {
            return;
        }
        posestackguard$resolved = true;
        try {
            Class<?> c = Class.forName("strm.touchnmotion.cape.CapeAndElytra", false,
                    PoseStack.class.getClassLoader());
            posestackguard$begin = c.getMethod("beginLayer", PoseStack.class, UUID.class);
            posestackguard$end = c.getMethod("endLayer", PoseStack.class, boolean.class);
            POSESTACKGUARD_ELYTRA_LOGGER.info("[PoseStackGuard] Hooked Touch'n Motion into Better End's armored elytra layer.");
        } catch (Throwable t) {
            POSESTACKGUARD_ELYTRA_LOGGER.warn("[PoseStackGuard] Could not hook Touch'n Motion for the armored elytra: {}", t.toString());
        }
    }

    @Unique
    private static boolean posestackguard$begin(PoseStack poseStack, UUID uuid) {
        posestackguard$resolve();
        if (posestackguard$begin == null) {
            return false;
        }
        try {
            return Boolean.TRUE.equals(posestackguard$begin.invoke(null, poseStack, uuid));
        } catch (Throwable t) {
            return false;
        }
    }

    @Unique
    private static void posestackguard$end(PoseStack poseStack, boolean carried) {
        if (posestackguard$end == null) {
            return;
        }
        try {
            posestackguard$end.invoke(null, poseStack, carried);
        } catch (Throwable ignored) {
        }
    }
}
