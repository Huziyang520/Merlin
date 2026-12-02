// Fires BuiltInEvents#MODIFY_DAMAGE before and BuiltInEvents#POST_HURT after damage is applied.

package com.huziyang520.merlinlib.mixin;

import com.huziyang520.merlinlib.api.CombatApi;
import com.huziyang520.merlinlib.api.DamageSnapshot;
import com.huziyang520.merlinlib.event.BuiltInEvents;
import com.huziyang520.merlinlib.event.EnchantmentEventDispatcher;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import org.apache.commons.lang3.mutable.MutableFloat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

@Mixin(LivingEntity.class)
public class MixinLivingEntityHurt {
    // 1.21.1 has no hurtServer: hurt() applies the reductions and then calls actuallyHurt, so the
    // event has to hook that call to see the same post-reduction amount the baseline event carries.
    @ModifyArgs(method = "hurt(Lnet/minecraft/world/damagesource/DamageSource;F)Z",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/LivingEntity;actuallyHurt(Lnet/minecraft/world/damagesource/DamageSource;F)V"),
            require = 1)
    private void merlinlib$modifyDamage(Args args) {
        if (!EnchantmentEventDispatcher.hasCallbacks(BuiltInEvents.MODIFY_DAMAGE)) {
            return;
        }
        DamageSource source = args.get(0);
        float amount = args.get(1);
        if (!(source.getEntity() instanceof LivingEntity attacker)) {
            return;
        }
        LivingEntity victim = (LivingEntity) (Object) this;
        if (!(victim.level() instanceof ServerLevel level)) {
            return;
        }
        MutableFloat changed = new MutableFloat(amount);
        BuiltInEvents.ModifyDamageEvent event =
                new BuiltInEvents.ModifyDamageEvent(level, attacker, victim, source, amount, changed);
        EnchantmentEventDispatcher.dispatch(BuiltInEvents.MODIFY_DAMAGE, event, attacker);
        args.set(1, event.isCanceled() ? 0.0F : changed.floatValue());
    }

    @Inject(method = "actuallyHurt(Lnet/minecraft/world/damagesource/DamageSource;F)V",
            at = @At("RETURN"), require = 1)
    private void merlinlib$postHurt(DamageSource source, float amount, CallbackInfo info) {
        LivingEntity victim = (LivingEntity) (Object) this;
        LivingEntity attacker = source.getEntity() instanceof LivingEntity living ? living : null;
        CombatApi.INSTANCE.recordDamage(new DamageSnapshot(attacker, victim, source,
                attacker == null ? ItemStack.EMPTY : attacker.getMainHandItem(),
                amount, source.getDirectEntity() instanceof Projectile));
        if (!EnchantmentEventDispatcher.hasCallbacks(BuiltInEvents.POST_HURT)) {
            return;
        }
        if (!(victim.level() instanceof ServerLevel level)) {
            return;
        }
        EnchantmentEventDispatcher.dispatch(BuiltInEvents.POST_HURT,
                new BuiltInEvents.PostHurtEvent(level, victim, attacker, source, amount, 0.0F, false),
                victim);
    }
}
