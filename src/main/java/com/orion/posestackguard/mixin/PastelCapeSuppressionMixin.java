package com.orion.posestackguard.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.orion.posestackguard.PastelCapeRenderContext;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

@Pseudo
@Mixin(targets = "earth.terrarium.pastel.compat.vanityslots.VanitySlotsCompat", remap = false)
public abstract class PastelCapeSuppressionMixin {

    @WrapMethod(method = "getEquippedStack")
    private static ItemStack posestackguard$allowVanillaCape(
            LivingEntity entity, EquipmentSlot slot, Operation<ItemStack> original) {
        ItemStack equipped = original.call(entity, slot);
        if (PastelCapeRenderContext.isActive()
                && slot == EquipmentSlot.CHEST
                && posestackguard$isPastelBedrock(equipped)) {
            return ItemStack.EMPTY;
        }
        return equipped;
    }

    private static boolean posestackguard$isPastelBedrock(ItemStack stack) {
        for (Class<?> type = stack.getItem().getClass(); type != null; type = type.getSuperclass()) {
            if (type.getName().startsWith("earth.terrarium.pastel.")
                    && type.getSimpleName().equals("BedrockArmorItem")) {
                return true;
            }
        }
        return false;
    }
}
