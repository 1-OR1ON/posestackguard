package com.orion.posestackguard.compat;

import com.mojang.logging.LogUtils;
import net.minecraft.client.model.geom.ModelPart;
import net.neoforged.fml.ModList;
import org.slf4j.Logger;

import java.lang.reflect.Field;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

public final class ScorchedGunsEmf3PoseState {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final AtomicBoolean REPORTED_PARTS_ACCESS_FAILURE = new AtomicBoolean();
    private static final ThreadLocal<Snapshot> CAPTURED_POSE = new ThreadLocal<>();
    private static final ThreadLocal<PreAnimationArms> PORT_GUN_POSE = new ThreadLocal<>();
    private static final boolean SCORCHED_GUNS_LOADED = ModList.get().isLoaded("scguns");

    private static volatile Field allVanillaPartsField;

    private ScorchedGunsEmf3PoseState() {
    }

    public static void capturePortGunPoseBeforeEmf(Object modelRoot) {
        PORT_GUN_POSE.remove();
        if (!SCORCHED_GUNS_LOADED || !ScorchedGunsEmf3Bridge.appliesGunPoseBeforeEmf()
                || !isThirdPersonMainHandGun()) {
            return;
        }

        Map<?, ?> parts = vanillaParts(modelRoot);
        if (parts == null) {
            return;
        }
        ModelPart rightArm = part(parts, "right_arm");
        ModelPart leftArm = part(parts, "left_arm");
        if (rightArm != null && leftArm != null) {
            PORT_GUN_POSE.set(new PreAnimationArms(
                    modelRoot,
                    ArmRotation.capture(rightArm),
                    ArmRotation.capture(leftArm)
            ));
        }
    }

    public static void capture(Object modelRoot) {
        CAPTURED_POSE.remove();
        PreAnimationArms portGunPose = PORT_GUN_POSE.get();
        PORT_GUN_POSE.remove();
        if (!SCORCHED_GUNS_LOADED) {
            return;
        }
        if (!isThirdPersonMainHandGun()) {
            return;
        }

        Map<?, ?> parts = vanillaParts(modelRoot);
        if (parts == null) {
            return;
        }

        ModelPart rightArm = part(parts, "right_arm");
        ModelPart leftArm = part(parts, "left_arm");
        ModelPart head = part(parts, "head");
        ModelPart rightSleeve = part(parts, "right_sleeve");
        ModelPart leftSleeve = part(parts, "left_sleeve");
        if (rightArm == null || leftArm == null || head == null) {
            return;
        }

        CAPTURED_POSE.set(new Snapshot(
                modelRoot,
                rightArm,
                leftArm,
                head,
                rightSleeve,
                leftSleeve,
                part(parts, "hat"),
                part(parts, "headwear"),
                Pivot.capture(rightArm),
                Pivot.capture(leftArm),
                Transform.capture(head),
                portGunPose != null && portGunPose.modelRoot == modelRoot ? portGunPose : null
        ));
    }

    public static Boolean shouldSkipGunPoseReapply(Boolean firstPersonHand) {
        if (firstPersonHand == null || firstPersonHand) {
            return firstPersonHand;
        }
        return ScorchedGunsEmf3Bridge.isMainHandGunByContext() && CAPTURED_POSE.get() == null;
    }

    public static void apply(Object modelRoot) {
        Snapshot snapshot = CAPTURED_POSE.get();
        CAPTURED_POSE.remove();
        if (snapshot == null || snapshot.modelRoot != modelRoot) {
            return;
        }

        Boolean firstPersonHand = ScorchedGunsEmf3Bridge.isFirstPersonHand();
        if (firstPersonHand == null || firstPersonHand
                || !ScorchedGunsEmf3Bridge.isMainHandGunByContext()) {
            return;
        }

        if (snapshot.portGunPose != null) {
            snapshot.portGunPose.rightArm.applyRotation(snapshot.rightArm);
            snapshot.portGunPose.leftArm.applyRotation(snapshot.leftArm);
        }
        snapshot.rightArmPivot.apply(snapshot.rightArm);
        snapshot.leftArmPivot.apply(snapshot.leftArm);
        snapshot.headPose.apply(snapshot.head);

        copyPose(snapshot.rightArm, snapshot.rightSleeve);
        copyPose(snapshot.leftArm, snapshot.leftSleeve);
        copyPose(snapshot.head, snapshot.hat);
        copyPose(snapshot.head, snapshot.headwear);
    }

    private static boolean isThirdPersonMainHandGun() {
        Boolean firstPersonHand = ScorchedGunsEmf3Bridge.isFirstPersonHand();
        return firstPersonHand != null && !firstPersonHand
                && ScorchedGunsEmf3Bridge.isMainHandGunByContext();
    }

    private static Map<?, ?> vanillaParts(Object modelRoot) {
        try {
            Field field = allVanillaPartsField;
            if (field == null) {
                synchronized (ScorchedGunsEmf3PoseState.class) {
                    field = allVanillaPartsField;
                    if (field == null) {
                        field = modelRoot.getClass().getDeclaredField("allVanillaParts");
                        field.setAccessible(true);
                        allVanillaPartsField = field;
                    }
                }
            }
            Object value = field.get(modelRoot);
            return value instanceof Map<?, ?> parts ? parts : null;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            if (REPORTED_PARTS_ACCESS_FAILURE.compareAndSet(false, true)) {
                LOGGER.warn(
                        "[PoseStackGuard] Couldn't access Scorched Guns' EMF arm parts; retaining the animated arm pose.",
                        e
                );
            }
            return null;
        }
    }

    private static ModelPart part(Map<?, ?> parts, String name) {
        Object value = parts.get(name);
        return value instanceof ModelPart modelPart ? modelPart : null;
    }

    private static void copyPose(ModelPart source, ModelPart target) {
        if (target != null) {
            target.copyFrom(source);
        }
    }

    private record Pivot(float x, float y, float z) {
        private static Pivot capture(ModelPart part) {
            return new Pivot(part.x, part.y, part.z);
        }

        private void apply(ModelPart part) {
            part.x = x;
            part.y = y;
            part.z = z;
        }
    }

    private record PreAnimationArms(Object modelRoot, ArmRotation rightArm, ArmRotation leftArm) {
    }

    private record ArmRotation(float xRot, float yRot, float zRot) {
        private static ArmRotation capture(ModelPart part) {
            return new ArmRotation(part.xRot, part.yRot, part.zRot);
        }

        private void applyRotation(ModelPart part) {
            part.setRotation(xRot, yRot, zRot);
        }
    }

    private record Snapshot(Object modelRoot, ModelPart rightArm, ModelPart leftArm, ModelPart head,
                            ModelPart rightSleeve, ModelPart leftSleeve, ModelPart hat, ModelPart headwear,
                            Pivot rightArmPivot, Pivot leftArmPivot, Transform headPose,
                            PreAnimationArms portGunPose) {
    }

    private record Transform(float x, float y, float z, float xRot, float yRot, float zRot,
                             float xScale, float yScale, float zScale, boolean visible, boolean skipDraw) {
        private static Transform capture(ModelPart part) {
            return new Transform(part.x, part.y, part.z, part.xRot, part.yRot, part.zRot,
                    part.xScale, part.yScale, part.zScale, part.visible, part.skipDraw);
        }

        private void apply(ModelPart part) {
            part.x = x;
            part.y = y;
            part.z = z;
            part.setRotation(xRot, yRot, zRot);
            part.xScale = xScale;
            part.yScale = yScale;
            part.zScale = zScale;
            part.visible = visible;
            part.skipDraw = skipDraw;
        }
    }
}
