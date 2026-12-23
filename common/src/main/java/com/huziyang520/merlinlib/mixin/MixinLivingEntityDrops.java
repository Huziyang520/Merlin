// Fires BuiltInEvents#MODIFY_ENTITY_DROPS once the vanilla death drops are finished.

package com.huziyang520.merlinlib.mixin;

import com.huziyang520.merlinlib.event.BuiltInEvents;
import com.huziyang520.merlinlib.event.EnchantmentEventDispatcher;
import com.huziyang520.merlinlib.impl.DeathDropCapture;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public abstract class MixinLivingEntityDrops {
    @Inject(method = "dropAllDeathLoot", at = @At("HEAD"))
    private void merlinlib$openDropCapture(ServerLevel level, DamageSource source, CallbackInfo info) {
        DeathDropCapture.open();
    }

    @Inject(method = "dropAllDeathLoot", at = @At("RETURN"))
    private void merlinlib$dispatchEntityDrops(ServerLevel level, DamageSource source, CallbackInfo info) {
        List<ItemEntity> captured = DeathDropCapture.close();
        if (captured.isEmpty() || !EnchantmentEventDispatcher.hasCallbacks(BuiltInEvents.MODIFY_ENTITY_DROPS)) {
            return;
        }
        LivingEntity victim = (LivingEntity) (Object) this;
        LivingEntity killer = victim.getKillCredit();
        if (killer == null) {
            return;
        }
        List<ItemStack> drops = new ArrayList<>(captured.size());
        for (ItemEntity item : captured) {
            drops.add(item == null ? ItemStack.EMPTY : item.getItem());
        }
        EnchantmentEventDispatcher.dispatch(BuiltInEvents.MODIFY_ENTITY_DROPS,
                new BuiltInEvents.ModifyEntityDropsEvent(level, killer, victim, source, drops), killer);
        for (int index = 0; index < captured.size() && index < drops.size(); index++) {
            ItemEntity item = captured.get(index);
            if (item == null) {
                continue;
            }
            ItemStack replacement = drops.get(index);
            if (replacement.isEmpty()) {
                item.discard();
            } else {
                item.setItem(replacement);
            }
        }
    }
}
