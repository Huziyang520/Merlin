// Records a living entity's current render state and replays it as a fading translucent ghost.

package com.huziyang520.merlinlib.afterimage;

import com.huziyang520.merlinlib.mixin.LivingEntityRendererInvoker;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class AfterimageStore {
    private static final int MAX_GHOSTS = 64;
    private static final long NANOS_PER_TICK = 50_000_000L;
    private static final List<Ghost> GHOSTS = new ArrayList<>();

    private AfterimageStore() {
    }

    public static void emit(Entity entity, int lifetimeTicks, float startAlpha, int tint) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft == null || minecraft.level == null || entity == null || entity.level() != minecraft.level) {
            return;
        }
        EntityRenderer<?, ?> renderer = minecraft.getEntityRenderDispatcher().getRenderer(entity);
        if (!(renderer instanceof LivingEntityRenderer<?, ?, ?>)) {
            return;
        }
        EntityRenderState extracted = minecraft.getEntityRenderDispatcher().extractEntity(entity, 1.0F);
        if (!(extracted instanceof LivingEntityRenderState state)) {
            return;
        }
        if (GHOSTS.size() >= MAX_GHOSTS) {
            GHOSTS.remove(0);
        }
        float alpha = Math.max(0.0F, Math.min(1.0F, startAlpha));
        GHOSTS.add(new Ghost(state, minecraft.level, entity.getId(), System.nanoTime(),
                Math.max(1, lifetimeTicks) * NANOS_PER_TICK, alpha, tint));
    }

    public static void clear() {
        GHOSTS.clear();
    }

    public static int count() {
        return GHOSTS.size();
    }

    public static void submitAll(PoseStack poseStack, LevelRenderState levelRenderState,
                                 SubmitNodeCollector collector) {
        if (GHOSTS.isEmpty()) {
            return;
        }
        CameraRenderState camera = levelRenderState.cameraRenderState;
        if (camera == null) {
            return;
        }
        Vec3 cameraPos = camera.pos;
        long now = System.nanoTime();
        Minecraft minecraft = Minecraft.getInstance();
        boolean firstPerson = minecraft.options.getCameraType().isFirstPerson();
        int selfId = minecraft.player == null ? -1 : minecraft.player.getId();
        Iterator<Ghost> iterator = GHOSTS.iterator();
        while (iterator.hasNext()) {
            Ghost ghost = iterator.next();
            float progress = (now - ghost.bornNanos) / (float) ghost.lifeNanos;
            if (progress >= 1.0F || ghost.level != minecraft.level) {
                iterator.remove();
                continue;
            }
            if (firstPerson && ghost.entityId == selfId) {
                continue;
            }
            submit(ghost, progress, poseStack, cameraPos, collector);
        }
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static void submit(Ghost ghost, float progress, PoseStack poseStack, Vec3 cameraPos,
                               SubmitNodeCollector collector) {
        LivingEntityRenderState state = ghost.state;
        EntityRenderer renderer = Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(state);
        if (!(renderer instanceof LivingEntityRenderer living)) {
            return;
        }
        float fade = 1.0F - progress;
        int alpha = Math.round(ghost.startAlpha * fade * fade * 255.0F);
        if (alpha <= 0) {
            return;
        }
        int color = ARGB.color(alpha, (ghost.tint >> 16) & 0xFF, (ghost.tint >> 8) & 0xFF, ghost.tint & 0xFF);
        color = ARGB.scaleRGB(color, 1.0F - 0.45F * progress);
        RenderType renderType = RenderTypes.entityTranslucentEmissive(living.getTextureLocation(state));
        LivingEntityRendererInvoker invoker = (LivingEntityRendererInvoker) (Object) living;
        poseStack.pushPose();
        try {
            poseStack.translate(state.x - cameraPos.x, state.y - cameraPos.y, state.z - cameraPos.z);
            float scale = state.scale;
            poseStack.scale(scale, scale, scale);
            invoker.merlinlib$setupRotations(state, poseStack, state.bodyRot, scale);
            poseStack.scale(-1.0F, -1.0F, 1.0F);
            invoker.merlinlib$scale(state, poseStack);
            poseStack.translate(0.0F, -1.501F, 0.0F);
            int light = state.lightCoords;
            int overlay = LivingEntityRenderer.getOverlayCoords(state, 0.0F);
            collector.submitModel(living.getModel(), state, poseStack, renderType, light, overlay, color, null, 0);
            // Replay the renderer's own layers so armour, held items and modded attachments
            // (trinkets, backpacks, ...) are part of the ghost.
            if (invoker.merlinlib$shouldRenderLayers(state)) {
                List<RenderLayer> layers = invoker.merlinlib$layers();
                if (!layers.isEmpty()) {
                    EntityModel model = living.getModel();
                    model.setupAnim(state);
                    for (RenderLayer layer : layers) {
                        layer.submit(poseStack, collector, light, state, state.yRot, state.xRot);
                    }
                }
            }
        } finally {
            poseStack.popPose();
        }
    }

    private static final class Ghost {
        private final LivingEntityRenderState state;
        private final Level level;
        private final int entityId;
        private final long bornNanos;
        private final long lifeNanos;
        private final float startAlpha;
        private final int tint;

        private Ghost(LivingEntityRenderState state, Level level, int entityId,
                      long bornNanos, long lifeNanos, float startAlpha, int tint) {
            this.state = state;
            this.level = level;
            this.entityId = entityId;
            this.bornNanos = bornNanos;
            this.lifeNanos = lifeNanos;
            this.startAlpha = startAlpha;
            this.tint = tint;
        }
    }
}
