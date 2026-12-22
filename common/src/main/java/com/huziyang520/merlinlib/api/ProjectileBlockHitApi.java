// Generic hook for projectiles that hit a block, plus the vanilla placement call a handler can reuse.

package com.huziyang520.merlinlib.api;

import com.huziyang520.merlinlib.Constants;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.phys.BlockHitResult;

public final class ProjectileBlockHitApi {
    public static final ProjectileBlockHitApi INSTANCE = new ProjectileBlockHitApi();

    @FunctionalInterface
    public interface Handler {
        void onProjectileHitBlock(ProjectileBlockHitEvent event);
    }

    public record ProjectileBlockHitEvent(ServerLevel level, Projectile projectile, BlockHitResult hitResult,
                                          ItemStack weapon) {
        public Entity owner() {
            return this.projectile.getOwner();
        }
    }

    private final List<Handler> handlers = new CopyOnWriteArrayList<>();

    private ProjectileBlockHitApi() {
    }

    public void onBlockHit(Handler handler) {
        if (handler != null && !this.handlers.contains(handler)) {
            this.handlers.add(handler);
        }
    }

    public void handleBlockHit(ServerLevel level, Projectile projectile, BlockHitResult hitResult) {
        if (this.handlers.isEmpty()) {
            return;
        }
        ItemStack weapon = projectile instanceof AbstractArrow arrow && arrow.getWeaponItem() != null
                ? arrow.getWeaponItem() : ItemStack.EMPTY;
        ProjectileBlockHitEvent event = new ProjectileBlockHitEvent(level, projectile, hitResult, weapon);
        for (Handler handler : this.handlers) {
            try {
                handler.onProjectileHitBlock(event);
            } catch (RuntimeException | LinkageError error) {
                Constants.LOG.error("[MerlinLib] a projectile block-hit handler failed; the others still run", error);
            }
        }
    }

    /** Places the given block item through vanilla placement rules; the stack is consumed by BlockItem#place. */
    public boolean placeBlock(ServerLevel level, Projectile projectile, BlockHitResult hitResult,
                              InteractionHand hand, ItemStack stack) {
        if (level == null || projectile == null || hitResult == null || stack == null || stack.isEmpty()) {
            return false;
        }
        if (!(stack.getItem() instanceof BlockItem blockItem) || !(projectile.getOwner() instanceof Player player)
                || player.level() != level) {
            return false;
        }
        BlockPlaceContext context = new BlockPlaceContext(player, hand, stack, hitResult);
        net.minecraft.core.BlockPos target = context.getClickedPos();
        if (player.isSpectator() || level.isOutsideBuildHeight(target) || !level.mayInteract(player, target)
                || !player.mayUseItemAt(target, hitResult.getDirection(), stack)) {
            return false;
        }
        int before = stack.getCount();
        InteractionResult result = blockItem.place(context);
        if (result == InteractionResult.SUCCESS) {
            if (stack.getCount() == before) {
                stack.shrink(1);
            }
            return true;
        }
        return false;
    }
}
