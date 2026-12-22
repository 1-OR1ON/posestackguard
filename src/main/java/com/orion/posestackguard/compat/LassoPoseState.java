package com.orion.posestackguard.compat;

import com.mojang.logging.LogUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.neoforged.fml.ModList;
import org.slf4j.Logger;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Support for Knot An Average Lasso's arm pose.
 *
 * Third person: only while the lasso is charging (spinning up for a toss). Lasso sets the arm pose
 * in the vanilla setupAnim tail, and EMF's animate() pass overwrites it later during render. After
 * EMF finishes, we run Lasso's charging pose again. Lasso only writes xRot/yRot/zRot there, so
 * shoulder pivots (x/y/z) are never touched.
 *
 * Idle and swinging are not touched here, so EMF's own arm pose stays in charge for them.
 *
 * First person: Lasso's arm pose is switched off for the local player's first-person view, so the
 * first-person arms are left to the other renderer.
 *
 * Nothing is cached between frames. The gate is recomputed from the player each time, so the pose
 * cannot go stale after the lasso is put away.
 */
public final class LassoPoseState {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Object LOCK = new Object();
    private static final AtomicBoolean REPORTED_FAILURE = new AtomicBoolean();

    private static final String LASSO_MOD_ID = "knotanaveragelasso";
    private static final String LASSO_FLIGHT = "com.knotanaveragelasso.LassoFlight";
    private static final String LASSO_ARM_POSE = "com.knotanaveragelasso.client.LassoArmPose";
    private static final String EMF_API = "traben.entity_model_features.EMFAnimationApi";

    private static volatile Lasso lasso;
    private static volatile boolean lassoResolved;
    private static volatile Emf emf;
    private static volatile boolean emfResolved;
    private static volatile Field allVanillaPartsField;

    private LassoPoseState() {
    }

    /** Called from the TAIL of EMFModelPartRoot.animate() and animateNoPause(). */
    public static void reapplyAfterEmf(Object modelRoot) {
        if (!ModList.get().isLoaded(LASSO_MOD_ID)) {
            return;
        }
        Lasso l = lasso();
        Emf e = emf();
        if (l == null || e == null) {
            return;
        }
        try {
            Object entity = e.currentEntity().invoke(null);
            if (!(entity instanceof Player player)) {
                return;
            }
            // Only while charging (spinning up for a toss). Idle and swinging are left to EMF.
            if (!l.charging(player)) {
                return;
            }
            // First person: the other renderer owns the arms.
            if (suppressLassoArmPose(player)) {
                return;
            }
            // Mounted players get Lasso's mounted pose instead. That pose isn't covered here.
            if (player.isPassenger()) {
                return;
            }
            Map<?, ?> parts = vanillaParts(modelRoot);
            if (parts == null) {
                return;
            }
            ModelPart right = part(parts, "right_arm");
            ModelPart left = part(parts, "left_arm");
            if (right == null || left == null) {
                return;
            }
            l.applyCharging(player, right, left);

            ModelPart rightSleeve = part(parts, "right_sleeve");
            if (rightSleeve != null) {
                rightSleeve.xRot = right.xRot;
                rightSleeve.yRot = right.yRot;
                rightSleeve.zRot = right.zRot;
            }

            ModelPart leftSleeve = part(parts, "left_sleeve");
            if (leftSleeve != null) {
                leftSleeve.xRot = left.xRot;
                leftSleeve.yRot = left.yRot;
                leftSleeve.zRot = left.zRot;
            }
        } catch (ReflectiveOperationException | RuntimeException | LinkageError error) {
            reportFailure(error);

        }
    }

    /**
     * True when the local player is drawn in first person. Lasso's arm pose is then cancelled,
     * so the first-person arms come from the other renderer.
     */
    public static boolean suppressLassoArmPose(Player player) {
        if (!ModList.get().isLoaded(LASSO_MOD_ID)) {
            return false;
        }
        Minecraft mc = Minecraft.getInstance();
        return player != null && player == mc.player && mc.options.getCameraType().isFirstPerson();
    }

    private static Map<?, ?> vanillaParts(Object modelRoot) {
        try {
            Field field = allVanillaPartsField;
            if (field == null) {
                synchronized (LOCK) {
                    field = allVanillaPartsField;
                    if (field == null) {
                        field = modelRoot.getClass().getDeclaredField("allVanillaParts");
                        field.setAccessible(true);
                        allVanillaPartsField = field;
                    }
                }
            }
            return field.get(modelRoot) instanceof Map<?, ?> parts ? parts : null;
        } catch (ReflectiveOperationException | RuntimeException e) {
            reportFailure(e);
            return null;
        }
    }

    private static ModelPart part(Map<?, ?> parts, String name) {
        return parts.get(name) instanceof ModelPart modelPart ? modelPart : null;
    }

    private static Lasso lasso() {
        if (!lassoResolved) {
            synchronized (LOCK) {
                if (!lassoResolved) {
                    try {
                        ClassLoader cl = LassoPoseState.class.getClassLoader();
                        lasso = new Lasso(
                                method(Class.forName(LASSO_FLIGHT, false, cl), "charging", Player.class),
                                method(Class.forName(LASSO_ARM_POSE, false, cl), "apply",
                                        Player.class, ModelPart.class, ModelPart.class)
                        );
                    } catch (ReflectiveOperationException | LinkageError error) {
                        reportFailure(error);
                    }
                    lassoResolved = true;
                }
            }
        }
        return lasso;
    }

    private static Emf emf() {
        if (!emfResolved) {
            synchronized (LOCK) {
                if (!emfResolved) {
                    try {
                        ClassLoader cl = LassoPoseState.class.getClassLoader();
                        emf = new Emf(
                                method(Class.forName(EMF_API, false, cl), "getCurrentEntity")
                        );
                    } catch (ReflectiveOperationException | LinkageError error) {
                        reportFailure(error);
                    }
                    emfResolved = true;
                }
            }
        }
        return emf;
    }

    private static Method method(Class<?> owner, String name, Class<?>... types)
            throws NoSuchMethodException {
        Method m = owner.getDeclaredMethod(name, types);
        m.setAccessible(true);
        return m;
    }

    private static void reportFailure(Throwable error) {
        if (REPORTED_FAILURE.compareAndSet(false, true)) {
            LOGGER.warn("[PoseStackGuard] Couldn't re-apply Knot An Average Lasso's arm pose after EMF. "
                    + "EMF's arm pose is kept instead.", error);
        }
    }

    /** True when Lasso reports the local player is charging. Reflection only, safe without Lasso. */
    public static boolean isLassoCharging(Player player) {
        if (!ModList.get().isLoaded(LASSO_MOD_ID)) {
            return false;
        }
        Lasso l = lasso();
        if (l == null) {
            return false;
        }
        try {
            return l.charging(player);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError error) {
            reportFailure(error);
            return false;
        }
    }

    /**
     * True when the arm is the empty support hand during a Lasso charge. Lasso's support pose is
     * skipped for this hand too, so only the hand drawn by vanilla is hidden.
     */
    public static boolean shouldHideSupportArm(Player player, HumanoidArm arm) {
        if (player == null || arm == null || !isLassoCharging(player)) {
            return false;
        }
        InteractionHand usedHand = player.getUsedItemHand();
        InteractionHand supportHand = usedHand == InteractionHand.MAIN_HAND
                ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
        if (!player.getItemInHand(supportHand).isEmpty()) {
            return false;
        }
        HumanoidArm supportArm = supportHand == InteractionHand.MAIN_HAND
                ? player.getMainArm() : player.getMainArm().getOpposite();
        return arm == supportArm;
    }

    private record Lasso(Method chargingMethod, Method applyMethod) {
        boolean charging(Player player) throws ReflectiveOperationException {
            return (boolean) chargingMethod.invoke(null, player);
        }

        void applyCharging(Player player, ModelPart right, ModelPart left) throws ReflectiveOperationException {
            applyMethod.invoke(null, player, right, left);
        }
    }

    private record Emf(Method currentEntity) {
    }
}