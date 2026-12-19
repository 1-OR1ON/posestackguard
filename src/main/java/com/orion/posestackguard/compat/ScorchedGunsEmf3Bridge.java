package com.orion.posestackguard.compat;

import com.mojang.logging.LogUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import org.slf4j.Logger;

import java.lang.reflect.Method;
import java.util.concurrent.atomic.AtomicBoolean;

public final class ScorchedGunsEmf3Bridge {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Object LOCK = new Object();
    private static final AtomicBoolean REPORTED_FAILURE = new AtomicBoolean();

    private static final String EMF_API = "traben.entity_model_features.EMFAnimationApi";
    private static final String EMF_LEGACY_CONTEXT =
            "traben.entity_model_features.models.animation.EMFAnimationEntityContext";
    private static final String EMF_STATE =
            "traben.entity_model_features.models.animation.state.EMFState";
    private static final String EMF_RENDER_STATE =
            "traben.entity_model_features.models.animation.state.EMFEntityRenderState";
    private static final String SCORCHED_GUN_ITEM = "top.ribs.scguns.item.GunItem";

    private static volatile Bridge bridge;
    private static volatile boolean resolved;
    private static volatile Boolean appliesGunPoseBeforeEmf;

    private ScorchedGunsEmf3Bridge() {
    }

    public static boolean isAvailable() {
        return resolve() != null;
    }

    public static boolean appliesGunPoseBeforeEmf() {
        Boolean cached = appliesGunPoseBeforeEmf;
        if (cached != null) {
            return cached;
        }

        synchronized (LOCK) {
            cached = appliesGunPoseBeforeEmf;
            if (cached == null) {
                try {
                    Class<?> compat = Class.forName(
                            "top.ribs.scguns.client.compat.OptionalClientCompat",
                            false,
                            ScorchedGunsEmf3Bridge.class.getClassLoader()
                    );
                    compat.getMethod("shouldSkipEmfPlayerAnimation");
                    cached = true;
                } catch (ReflectiveOperationException | LinkageError e) {
                    cached = false;
                }
                appliesGunPoseBeforeEmf = cached;
            }
        }
        return cached;
    }

    public static Boolean isFirstPersonHand() {
        Bridge current = resolve();
        if (current == null) {
            return null;
        }
        try {
            Object state = current.state.invoke(null);
            return state != null && (boolean) current.isFirstPersonHand.invoke(state);
        } catch (ReflectiveOperationException | LinkageError e) {
            disable(e);
            return null;
        }
    }

    public static Object currentEntity() {
        Bridge current = resolve();
        if (current == null) {
            return null;
        }
        try {
            return current.currentEntity.invoke(null);
        } catch (ReflectiveOperationException | LinkageError e) {
            disable(e);
            return null;
        }
    }

    public static boolean isGunHeldByContext() {
        Bridge current = resolve();
        if (current == null) {
            return false;
        }
        Player player = contextPlayer(current);
        return player != null
                && (current.gunItem.isInstance(player.getMainHandItem().getItem())
                || current.gunItem.isInstance(player.getOffhandItem().getItem()));
    }

    public static boolean isMainHandGun(Player player) {
        Bridge current = resolve();
        return current != null && player != null
                && current.gunItem.isInstance(player.getMainHandItem().getItem());
    }

    public static boolean isMainHandGunByContext() {
        Bridge current = resolve();
        if (current == null) {
            return false;
        }
        try {
            Object entity = current.currentEntity.invoke(null);
            return entity instanceof Player player
                    && current.gunItem.isInstance(player.getMainHandItem().getItem());
        } catch (ReflectiveOperationException | LinkageError e) {
            disable(e);
            return false;
        }
    }

    private static Player contextPlayer(Bridge current) {
        Player player;
        try {
            Object entity = current.currentEntity.invoke(null);
            player = entity instanceof Player renderedPlayer
                    ? renderedPlayer
                    : Minecraft.getInstance().player;
        } catch (ReflectiveOperationException | LinkageError e) {
            disable(e);
            player = Minecraft.getInstance().player;
        }
        return player;
    }

    private static Bridge resolve() {
        Bridge current = bridge;
        if (current != null || resolved) {
            return current;
        }
        synchronized (LOCK) {
            if (resolved) {
                return bridge;
            }

            ClassLoader loader = ScorchedGunsEmf3Bridge.class.getClassLoader();
            if (!classPresent(EMF_API, loader) || classPresent(EMF_LEGACY_CONTEXT, loader)) {
                resolved = true;
                return null;
            }

            try {
                Class<?> api = Class.forName(EMF_API, false, loader);
                Class<?> state = Class.forName(EMF_STATE, false, loader);
                Class<?> renderState = Class.forName(EMF_RENDER_STATE, false, loader);
                Class<?> gunItem = Class.forName(SCORCHED_GUN_ITEM, false, loader);
                bridge = new Bridge(
                        gunItem,
                        state.getMethod("state"),
                        renderState.getMethod("isFirstPersonHand"),
                        api.getMethod("getCurrentEntity")
                );
            } catch (ReflectiveOperationException | LinkageError e) {
                resolved = true;
                reportFailure(e);
                return null;
            }
            resolved = true;
            return bridge;
        }
    }

    private static boolean classPresent(String name, ClassLoader loader) {
        try {
            Class.forName(name, false, loader);
            return true;
        } catch (ClassNotFoundException | LinkageError e) {
            return false;
        }
    }

    private static void disable(Throwable error) {
        synchronized (LOCK) {
            bridge = null;
            resolved = true;
        }
        reportFailure(error);
    }

    private static void reportFailure(Throwable error) {
        if (REPORTED_FAILURE.compareAndSet(false, true)) {
            LOGGER.warn("[PoseStackGuard] Scorched Guns' EMF 3 compatibility bridge is unavailable.", error);
        }
    }

    private record Bridge(Class<?> gunItem, Method state, Method isFirstPersonHand, Method currentEntity) {
    }
}
