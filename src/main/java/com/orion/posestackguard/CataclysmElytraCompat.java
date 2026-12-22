package com.orion.posestackguard;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Single check for Cataclysm's Ignitium Elytra Chestplate. Lives outside the mixin package because
 * mixin classes can't be called from other code, and both ElytraLayerMixin and CapeLayerMixin need it.
 */
public final class CataclysmElytraCompat {
    private static final ResourceLocation IGNITIUM_ELYTRA_CHESTPLATE =
            ResourceLocation.fromNamespaceAndPath("cataclysm", "ignitium_elytra_chestplate");

    private CataclysmElytraCompat() {
    }

    public static boolean isCataclysmElytra(Item item) {
        return IGNITIUM_ELYTRA_CHESTPLATE.equals(BuiltInRegistries.ITEM.getKey(item));
    }

    public static boolean isCataclysmElytra(ItemStack stack) {
        return !stack.isEmpty() && isCataclysmElytra(stack.getItem());
    }
}
