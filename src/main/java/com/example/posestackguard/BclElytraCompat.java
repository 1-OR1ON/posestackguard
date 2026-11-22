package com.example.posestackguard;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.lang.reflect.Method;

/**
 * Looks up BCLib's BCLElytraItem (the base class of Better End's Lytra) by
 * reflection so this project needs neither BCLib nor Better End to compile.
 * Lives outside the mixin package on purpose: mixin classes can't be loaded
 * directly, but ordinary helper classes can.
 */
public final class BclElytraCompat {
    private static boolean resolved;
    private static Class<?> elytraClass;
    private static Method textureMethod;

    private BclElytraCompat() {
    }

    private static void resolve() {
        if (resolved) {
            return;
        }
        resolved = true;
        try {
            elytraClass = Class.forName("org.betterx.bclib.items.elytra.BCLElytraItem", false,
                    ItemStack.class.getClassLoader());
            textureMethod = elytraClass.getMethod("getModelTexture");
        } catch (Throwable t) {
            elytraClass = null;
            textureMethod = null;
        }
    }

    public static boolean isBclElytra(ItemStack stack) {
        resolve();
        return elytraClass != null && !stack.isEmpty() && elytraClass.isInstance(stack.getItem());
    }

    public static ResourceLocation texture(ItemStack stack, ResourceLocation fallback) {
        resolve();
        if (textureMethod == null) {
            return fallback;
        }
        try {
            Object result = textureMethod.invoke(stack.getItem());
            if (result instanceof ResourceLocation location) {
                return location;
            }
        } catch (Throwable ignored) {
        }
        return fallback;
    }
}
