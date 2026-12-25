// Drops enchantments disabled for the loot or trade channel from random enchantment rolls.

package com.huziyang520.merlinlib.mixin;

import com.huziyang520.merlinlib.api.AcquisitionChannel;
import com.huziyang520.merlinlib.impl.AcquisitionSupport;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Util;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.EnchantRandomlyFunction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EnchantRandomlyFunction.class)
public abstract class MixinEnchantRandomlyFunction {
    @Shadow
    private Optional<HolderSet<Enchantment>> options;

    @Shadow
    private boolean onlyCompatible;

    @Shadow
    private ItemStack enchantItem(ItemStack itemStack, Holder<Enchantment> enchantment, LootContext context) {
        throw new AssertionError();
    }

    @Inject(method = "run", at = @At("HEAD"), cancellable = true, require = 1)
    private void merlinlib$filterDisabled(ItemStack itemStack, LootContext context, CallbackInfoReturnable<ItemStack> cir) {
        RandomSource random = context.getRandom();
        boolean shouldCheckCompatibility = !itemStack.is(Items.BOOK) && this.onlyCompatible;
        AcquisitionChannel channel = AcquisitionSupport.lootChannel(context);
        List<Holder<Enchantment>> candidates = this.options
                .map(HolderSet::stream)
                .orElseGet(() -> context.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
                        .listElements().map(h -> (Holder<Enchantment>) h))
                .filter(candidate -> !shouldCheckCompatibility || candidate.value().canEnchant(itemStack))
                .filter(candidate -> !AcquisitionSupport.blocked(channel, candidate))
                .toList();
        Optional<Holder<Enchantment>> picked = Util.getRandomSafe(candidates, random);
        if (picked.isEmpty()) {
            cir.setReturnValue(itemStack);
            return;
        }
        cir.setReturnValue(this.enchantItem(itemStack, picked.get(), context));
    }
}
