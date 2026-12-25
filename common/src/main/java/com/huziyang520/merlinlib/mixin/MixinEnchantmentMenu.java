// Removes enchantments disabled for the enchanting table from its rolled results.

package com.huziyang520.merlinlib.mixin;

import com.huziyang520.merlinlib.api.AcquisitionChannel;
import com.huziyang520.merlinlib.impl.AcquisitionRegistry;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.HolderGetter;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.inventory.EnchantmentMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EnchantmentMenu.class)
public abstract class MixinEnchantmentMenu {
    @Inject(method = "getEnchantmentList", at = @At("RETURN"), require = 1)
    private void merlinlib$filterDisabled(HolderGetter.Provider access, ItemStack stack, int slot, int cost,
                                          CallbackInfoReturnable<List<EnchantmentInstance>> cir) {
        List<EnchantmentInstance> list = cir.getReturnValue();
        if (list == null || list.isEmpty()) {
            return;
        }
        boolean changed = list.stream().anyMatch(instance -> instance.enchantment().unwrapKey()
                .map(ResourceKey::identifier)
                .map(id -> AcquisitionRegistry.INSTANCE.isDisabled(AcquisitionChannel.ENCHANTING_TABLE, id))
                .orElse(false));
        if (!changed) {
            return;
        }
        List<EnchantmentInstance> kept = new ArrayList<>();
        for (EnchantmentInstance instance : list) {
            boolean blocked = instance.enchantment().unwrapKey()
                    .map(ResourceKey::identifier)
                    .map(id -> AcquisitionRegistry.INSTANCE.isDisabled(AcquisitionChannel.ENCHANTING_TABLE, id))
                    .orElse(false);
            if (!blocked) {
                kept.add(instance);
            }
        }
        cir.setReturnValue(kept);
    }
}
