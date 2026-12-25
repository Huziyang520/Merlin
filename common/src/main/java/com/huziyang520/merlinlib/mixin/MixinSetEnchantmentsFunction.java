// Drops enchantments disabled for the loot or trade channel from fixed set_enchantments rolls.

package com.huziyang520.merlinlib.mixin;

import com.huziyang520.merlinlib.api.AcquisitionChannel;
import com.huziyang520.merlinlib.impl.AcquisitionSupport;
import java.util.Map;
import net.minecraft.core.Holder;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.SetEnchantmentsFunction;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProvider;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(SetEnchantmentsFunction.class)
public abstract class MixinSetEnchantmentsFunction {
    @Shadow
    private Map<Holder<Enchantment>, Holder<ContextIntProvider>> enchantments;

    @Shadow
    private boolean add;

    @Inject(method = "run", at = @At("HEAD"), cancellable = true, require = 1)
    private void merlinlib$filterDisabled(ItemStack itemStack, LootContext context, CallbackInfoReturnable<ItemStack> cir) {
        AcquisitionChannel channel = AcquisitionSupport.lootChannel(context);
        ItemStack result = itemStack.is(Items.BOOK) ? itemStack.transmuteCopy(Items.ENCHANTED_BOOK) : itemStack;
        EnchantmentHelper.updateEnchantments(result, mutable -> {
            for (Map.Entry<Holder<Enchantment>, Holder<ContextIntProvider>> entry : this.enchantments.entrySet()) {
                if (AcquisitionSupport.blocked(channel, entry.getKey())) {
                    continue;
                }
                int level = entry.getValue().value().getInt(context);
                if (this.add) {
                    level += mutable.getLevel(entry.getKey());
                }
                mutable.set(entry.getKey(), Math.clamp(level, 0, 255));
            }
        });
        cir.setReturnValue(result);
    }
}