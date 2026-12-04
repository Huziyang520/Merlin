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
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import org.apache.commons.lang3.mutable.MutableFloat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

@Mixin(LivingEntity.class)
public class MixinLivingEntityHurt {
    // NeoForge 的 actuallyHurt 不再读入参，只认 damageContainers 顶层的 newDamage；
    // 只改传入参数会被静默丢弃，所以还要把改后的值写回容器（纯反射，原版/Mixin 不存在时跳过）。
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

    /** The damage NeoForge will actually apply; null on vanilla, which uses the passed argument. */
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
    // 已经死掉的实体再吃伤害会让 NeoForge 在 LivingDamageEvent.Pre 后断言失败，直接挡掉。
    @Inject(method = "hurtServer", at = @At("HEAD"), cancellable = true)
    private void merlinlib$skipDying(ServerLevel level, DamageSource source, float amount,
                                     CallbackInfoReturnable<Boolean> cir) {
        if (((LivingEntity) (Object) this).isDeadOrDying()) {
            cir.setReturnValue(false);
        }
    }

    @ModifyArgs(method = "hurtServer", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;actuallyHurt(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/damagesource/DamageSource;F)V"))
    private void merlinlib$modifyDamage(Args args) {
        if (!EnchantmentEventDispatcher.hasCallbacks(BuiltInEvents.MODIFY_DAMAGE)) {
            return;
        }
        ServerLevel level = args.get(0);
        DamageSource source = args.get(1);
        LivingEntity victim = (LivingEntity) (Object) this;
        // NeoForge applies the container's amount, not this argument; use it as the true base.
        Float containerAmount = readNeoContainer(victim);
        float amount = containerAmount != null ? containerAmount : args.get(2);
        if (!(source.getEntity() instanceof LivingEntity attacker)) {
            return;
        }
        MutableFloat changed = new MutableFloat(amount);
        BuiltInEvents.ModifyDamageEvent event = new BuiltInEvents.ModifyDamageEvent(level, attacker,
                victim, source, amount, changed);
        EnchantmentEventDispatcher.dispatch(BuiltInEvents.MODIFY_DAMAGE, event, attacker);
        float result = event.isCanceled() ? 0.0F : changed.floatValue();
        args.set(2, result);
        writeNeoContainer(victim, result);
    }

    @Inject(method = "actuallyHurt", at = @At("RETURN"))
    private void merlinlib$postHurt(ServerLevel level, DamageSource source, float amount, CallbackInfo info) {
        LivingEntity victim = (LivingEntity) (Object) this;
        LivingEntity attacker = source.getEntity() instanceof LivingEntity living ? living : null;
        CombatApi.INSTANCE.recordDamage(new DamageSnapshot(attacker, victim, source,
                attacker == null ? ItemStack.EMPTY : attacker.getMainHandItem(),
                amount, source.getDirectEntity() instanceof Projectile));
        if (!EnchantmentEventDispatcher.hasCallbacks(BuiltInEvents.POST_HURT)) {
            return;
        }
        EnchantmentEventDispatcher.dispatch(BuiltInEvents.POST_HURT,
                new BuiltInEvents.PostHurtEvent(level, victim, attacker, source, amount, 0.0F, false), victim);
    }
}
