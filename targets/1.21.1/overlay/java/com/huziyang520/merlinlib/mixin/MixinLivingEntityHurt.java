// Fires BuiltInEvents#MODIFY_DAMAGE before and BuiltInEvents#POST_HURT after damage is applied.

package com.huziyang520.merlinlib.mixin;

import com.huziyang520.merlinlib.api.CombatApi;
import com.huziyang520.merlinlib.api.DamageSnapshot;
import com.huziyang520.merlinlib.event.BuiltInEvents;
import com.huziyang520.merlinlib.event.EnchantmentEventDispatcher;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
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
    // NeoForge 的 actuallyHurt 不再读入参，只认 damageContainers 顶层的 newDamage；
    // 只改传入参数会被静默丢弃，所以还要把改后的值写回容器（纯反射，原版不存在时跳过）。
    private static final Field NEO_CONTAINERS = findNeoField();
    private static final Method NEO_GET_NEW_DAMAGE = findNeoMethod("getNewDamage");
    private static final Method NEO_SET_NEW_DAMAGE = findNeoMethod("setNewDamage", float.class);

    private static Field findNeoField() {
        try {
            Field field = LivingEntity.class.getDeclaredField("damageContainers");
            field.setAccessible(true);
            return field;
        } catch (NoSuchFieldException | RuntimeException absent) {
            return null;
        }
    }

    private static Method findNeoMethod(String name, Class<?>... params) {
        try {
            Method method = Class.forName("net.neoforged.neoforge.common.damagesource.DamageContainer")
                    .getMethod(name, params);
            method.setAccessible(true);
            return method;
        } catch (ClassNotFoundException | NoSuchMethodException | RuntimeException absent) {
            return null;
        }
    }

    private static Object neoTop(LivingEntity entity) {
        if (NEO_CONTAINERS == null) {
            return null;
        }
        try {
            Object stack = NEO_CONTAINERS.get(entity);
            if (stack instanceof java.util.Stack<?> containers && !containers.isEmpty()) {
                return containers.peek();
            }
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            // A changed API only costs the sync, never the event itself.
        }
        return null;
    }

    private static Float readNeoContainer(LivingEntity entity) {
        Object container = neoTop(entity);
        if (container == null || NEO_GET_NEW_DAMAGE == null) {
            return null;
        }
        try {
            return (Float) NEO_GET_NEW_DAMAGE.invoke(container);
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            return null;
        }
    }

    private static void writeNeoContainer(LivingEntity entity, float value) {
        Object container = neoTop(entity);
        if (container == null || NEO_SET_NEW_DAMAGE == null) {
            return;
        }
        try {
            NEO_SET_NEW_DAMAGE.invoke(container, value);
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            // A changed API only costs the sync, never the event itself.
        }
    }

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
        LivingEntity victim = (LivingEntity) (Object) this;
        if (!(victim.level() instanceof ServerLevel level)) {
            return;
        }
        // NeoForge applies the container's amount, not this argument; use it as the true base.
        Float containerAmount = readNeoContainer(victim);
        float amount = containerAmount != null ? containerAmount : args.get(1);
        if (!(source.getEntity() instanceof LivingEntity attacker)) {
            return;
        }
        MutableFloat changed = new MutableFloat(amount);
        BuiltInEvents.ModifyDamageEvent event =
                new BuiltInEvents.ModifyDamageEvent(level, attacker, victim, source, amount, changed);
        EnchantmentEventDispatcher.dispatch(BuiltInEvents.MODIFY_DAMAGE, event, attacker);
        float result = event.isCanceled() ? 0.0F : changed.floatValue();
        args.set(1, result);
        writeNeoContainer(victim, result);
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
