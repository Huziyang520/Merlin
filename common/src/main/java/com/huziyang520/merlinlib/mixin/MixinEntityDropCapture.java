// Captures every item entity a living entity spawns while its death loot is resolved.

package com.huziyang520.merlinlib.mixin;

import com.huziyang520.merlinlib.impl.DeathDropCapture;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public abstract class MixinEntityDropCapture {
    @Inject(
            method = "spawnAtLocation(Lnet/minecraft/server/level/ServerLevel;"
                    + "Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/phys/Vec3;)"
                    + "Lnet/minecraft/world/entity/item/ItemEntity;",
            at = @At("RETURN"),
            require = 1)
    private void merlinlib$captureDeathDrop(ServerLevel level, ItemStack stack, Vec3 offset,
                                            CallbackInfoReturnable<ItemEntity> info) {
        DeathDropCapture.capture(info.getReturnValue());
    }
}
