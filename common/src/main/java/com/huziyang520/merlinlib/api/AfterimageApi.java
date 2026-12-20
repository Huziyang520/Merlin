// Records an entity's current look and keeps it on screen as a fading translucent afterimage.

package com.huziyang520.merlinlib.api;

import com.huziyang520.merlinlib.afterimage.AfterimageStore;
import net.minecraft.world.entity.Entity;

public final class AfterimageApi {
    public static final AfterimageApi INSTANCE = new AfterimageApi();
    public static final int DEFAULT_LIFETIME_TICKS = 12;
    public static final float DEFAULT_START_ALPHA = 0.8F;

    private AfterimageApi() {
    }

    /** Client only: snapshots the entity's current look and pose as one afterimage that fades out. */
    public void emit(Entity entity, int lifetimeTicks, float startAlpha) {
        AfterimageStore.emit(entity, lifetimeTicks, startAlpha, 0xFFFFFF);
    }

    /** Client only: same as {@link #emit(Entity, int, float)} with a 0xRRGGBB tint kept for the ghost's whole life. */
    public void emit(Entity entity, int lifetimeTicks, float startAlpha, int rgb) {
        AfterimageStore.emit(entity, lifetimeTicks, startAlpha, rgb & 0xFFFFFF);
    }

    /** Client only: same as {@link #emit(Entity, int, float)} with the default starting opacity. */
    public void emit(Entity entity, int lifetimeTicks) {
        AfterimageStore.emit(entity, lifetimeTicks, DEFAULT_START_ALPHA, 0xFFFFFF);
    }

    /** Client only: same as {@link #emit(Entity, int)} with the default lifetime. */
    public void emit(Entity entity) {
        AfterimageStore.emit(entity, DEFAULT_LIFETIME_TICKS, DEFAULT_START_ALPHA, 0xFFFFFF);
    }

    /** Client only: emits an afterimage that keeps its opacity for its whole lifetime, then vanishes. */
    public void emitSteady(Entity entity, int lifetimeTicks, float startAlpha) {
        AfterimageStore.emitSteady(entity, lifetimeTicks, startAlpha, 0xFFFFFF);
    }

    /** Client only: steady version of {@link #emit(Entity, int, float, int)} with a fixed 0xRRGGBB tint. */
    public void emitSteady(Entity entity, int lifetimeTicks, float startAlpha, int rgb) {
        AfterimageStore.emitSteady(entity, lifetimeTicks, startAlpha, rgb & 0xFFFFFF);
    }

    /**
     * Client only: dismisses this entity's afterimages, oldest first, so the most recent ghost is the
     * last one to go. They stay for {@code delayTicks}, then vanish one every {@code intervalTicks}.
     */
    public void dissolve(Entity entity, int delayTicks, int intervalTicks) {
        AfterimageStore.dissolve(entity, delayTicks, intervalTicks);
    }

    /** Client only: removes every afterimage that is still fading. */
    public void clear() {
        AfterimageStore.clear();
    }

    /** Client only: how many afterimages are currently alive. */
    public int count() {
        return AfterimageStore.count();
    }
}
