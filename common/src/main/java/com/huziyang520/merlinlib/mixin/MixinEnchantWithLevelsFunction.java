// Drops enchantments disabled for the loot or trade channel from enchant_with_levels rolls.

package com.huziyang520.merlinlib.mixin;

import com.huziyang520.merlinlib.api.AcquisitionChannel;
import com.huziyang520.merlinlib.impl.AcquisitionSupport;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.HolderSet;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.EnchantWithLevelsFunction;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProvider;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EnchantWithLevelsFunction.class)
public abstract class MixinEnchantWithLevelsFunction {
    @Shadow
    private Holder<ContextIntProvider> levels;

    @Shadow
    private Optional<HolderSet<Enchantment>> options;

    @Shadow
    private boolean includeAdditionalCostComponent;

    @Inject(method = "run", at = @At("HEAD"), cancellable = true, require = 1)
    private void merlinlib$filterDisabled(ItemStack itemStack, LootContext context, CallbackInfoReturnable<ItemStack> cir) {
        RandomSource random = context.getRandom();
        HolderLookup.Provider registryAccess = context.getLevel().registryAccess();
        int enchantmentCost = this.levels.value().getInt(context);
        AcquisitionChannel channel = AcquisitionSupport.lootChannel(context);
        java.util.stream.Stream<Holder<Enchantment>> stream = this.options
                .map(HolderSet::stream)
                .orElseGet(() -> registryAccess.lookupOrThrow(Registries.ENCHANTMENT).listElements().map(h -> (Holder<Enchantment>) h));
        ItemStack result = EnchantmentHelper.enchantItem(random, itemStack, enchantmentCost,
                stream.filter(candidate -> !AcquisitionSupport.blocked(channel, candidate)));
        if (this.includeAdditionalCostComponent && context.hasParameter(LootContextParams.ADDITIONAL_COST_COMPONENT_ALLOWED)
                && !result.isEmpty() && enchantmentCost > 0) {
            result.set(DataComponents.ADDITIONAL_TRADE_COST, enchantmentCost);
        }
        cir.setReturnValue(result);
    }
}
