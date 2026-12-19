package com.orion.posestackguard.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.orion.posestackguard.BedrockCapeCompat;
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
                && BedrockCapeCompat.isPastelBedrock(equipped.getItem())) {
            return ItemStack.EMPTY;
        }
        return equipped;
    }
}
