// Records a living entity's current render state and replays it as a fading translucent ghost.
// The whole entity (body, armour, held items, modded layers) is submitted in one pass through the
// renderer's own submit path, with every submission tinted and faded by the same colour.

package com.huziyang520.merlinlib.afterimage;

import com.mojang.blaze3d.vertex.PoseStack;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import net.minecraft.client.renderer.texture.UvMapping;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.geometry.ItemQuads;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class AfterimageStore {
    private static final int MAX_GHOSTS = 160;
    /** In first person, own ghosts closer than this (horizontally) would sit on the camera and are skipped. */
    private static final double FIRST_PERSON_CLEAR_SQR = 1.0D;
    private static final List<Ghost> GHOSTS = new ArrayList<>();
    private static final Method SUBMIT_MODEL_NINE = submitModelNine();

    private AfterimageStore() {
    }

    public static void emit(Entity entity, int lifetimeTicks, float startAlpha, int tint) {
        emit(entity, lifetimeTicks, startAlpha, tint, true);
    }

    /** Like emit, but the ghost keeps its opacity for its whole lifetime instead of fading. */
    public static void emitSteady(Entity entity, int lifetimeTicks, float startAlpha, int tint) {
        emit(entity, lifetimeTicks, startAlpha, tint, false);
    }

    private static void emit(Entity entity, int lifetimeTicks, float startAlpha, int tint, boolean fading) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft == null || minecraft.level == null || entity == null || entity.level() != minecraft.level) {
            return;
        }
        EntityRenderer<?, ?> renderer = minecraft.getEntityRenderDispatcher().getRenderer(entity);
        if (!(renderer instanceof LivingEntityRenderer<?, ?, ?>)) {
            return;
        }
        if (minecraft.getEntityRenderDispatcher().extractEntity(entity, 1.0F) instanceof LivingEntityRenderState state) {
            if (GHOSTS.size() >= MAX_GHOSTS) {
                GHOSTS.remove(0);
            }
            // A ghost is only the body: no name tag, no leash, no hurt tint.
            state.nameTag = null;
            state.scoreText = null;
            state.leashStates = null;
            state.hasRedOverlay = false;
            // Armour layers read the worn stacks out of the state; copy them so the ghost keeps the
            // gear it had at that moment and still renders it after the player changes equipment.
            if (state instanceof HumanoidRenderState humanoid && entity instanceof LivingEntity living) {
                humanoid.headEquipment = living.getItemBySlot(EquipmentSlot.HEAD).copy();
                humanoid.chestEquipment = living.getItemBySlot(EquipmentSlot.CHEST).copy();
                humanoid.legsEquipment = living.getItemBySlot(EquipmentSlot.LEGS).copy();
                humanoid.feetEquipment = living.getItemBySlot(EquipmentSlot.FEET).copy();
            }
            float alpha = Math.max(0.0F, Math.min(1.0F, startAlpha));
            GHOSTS.add(new Ghost(state, minecraft.level, entity.getId(), minecraft.level.getGameTime(),
                    Math.max(1, lifetimeTicks), alpha, tint, fading));
        }
    }

    /**
     * Dismisses the given entity's ghosts oldest first: the later a ghost appeared, the later it goes.
     * Nothing happens for {@code delayTicks}; then one ghost goes every {@code intervalTicks}.
     */
    public static void dissolve(Entity entity, int delayTicks, int intervalTicks) {
        if (entity == null || GHOSTS.isEmpty()) {
            return;
        }
        int count = 0;
        for (Ghost ghost : GHOSTS) {
            if (ghost.entityId == entity.getId()) {
                count++;
            }
        }
        if (count == 0) {
            return;
        }
        long now = entity.level().getGameTime();
        long delay = Math.max(0, delayTicks);
        long interval = Math.max(0, intervalTicks);
        int seen = 0;
        for (Ghost ghost : GHOSTS) {
            if (ghost.entityId != entity.getId()) {
                continue;
            }
            ghost.dissolveAt = Math.min(ghost.dissolveAt, now + delay + interval * seen);
            seen++;
        }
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
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            return;
        }
        long now = minecraft.level.getGameTime();
        boolean firstPerson = minecraft.options.getCameraType().isFirstPerson();
        int selfId = minecraft.player == null ? -1 : minecraft.player.getId();
        Iterator<Ghost> iterator = GHOSTS.iterator();
        while (iterator.hasNext()) {
            Ghost ghost = iterator.next();
            float progress = (now - ghost.bornTicks) / (float) ghost.lifeTicks;
            if (progress >= 1.0F || ghost.level != minecraft.level || now >= ghost.dissolveAt) {
                iterator.remove();
                continue;
            }
            // First person: own ghosts are still drawn, only the ones sitting on the camera are skipped
            // so the view stays clear while the trail behind can still be seen when turning around.
            if (firstPerson && ghost.entityId == selfId && coversCamera(ghost.state, cameraPos)) {
                continue;
            }
            submit(ghost, progress, poseStack, cameraPos, collector, camera);
        }
    }

    private static boolean coversCamera(LivingEntityRenderState state, Vec3 cameraPos) {
        double dx = state.x - cameraPos.x;
        double dz = state.z - cameraPos.z;
        return dx * dx + dz * dz < FIRST_PERSON_CLEAR_SQR;
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static void submit(Ghost ghost, float progress, PoseStack poseStack, Vec3 cameraPos,
                               SubmitNodeCollector collector, CameraRenderState camera) {
        LivingEntityRenderState state = ghost.state;
        EntityRenderer renderer = Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(state);
        if (!(renderer instanceof LivingEntityRenderer living)) {
            return;
        }
        float fade = 1.0F - progress;
        int alpha = ghost.fading
                ? Math.round(ghost.startAlpha * fade * fade * 255.0F)
                : Math.round(ghost.startAlpha * 255.0F);
        if (alpha <= 0) {
            return;
        }
        int color = ARGB.color(alpha, (ghost.tint >> 16) & 0xFF, (ghost.tint >> 8) & 0xFF, ghost.tint & 0xFF);
        if (ghost.fading) {
            color = ARGB.scaleRGB(color, 1.0F - 0.45F * progress);
        }
        SubmitNodeCollector tinted = tinted(collector, color);
        poseStack.pushPose();
        try {
            poseStack.translate(state.x - cameraPos.x, state.y - cameraPos.y, state.z - cameraPos.z);
            living.submit(state, poseStack, tinted, camera);
        } finally {
            poseStack.popPose();
        }
    }

    private static SubmitNodeCollector tinted(SubmitNodeCollector delegate, int argb) {
        return (SubmitNodeCollector) Proxy.newProxyInstance(
                SubmitNodeCollector.class.getClassLoader(),
                new Class<?>[] {SubmitNodeCollector.class},
                new TintHandler(delegate, argb));
    }

    private static Method submitModelNine() {
        try {
            return OrderedSubmitNodeCollector.class.getMethod("submitModel", Model.class, Object.class,
                    PoseStack.class, RenderType.class, int.class, int.class, int.class, UvMapping.class, int.class);
        } catch (NoSuchMethodException error) {
            throw new IllegalStateException(error);
        }
    }

    /** Forwards every submission to the real collector, recolouring model and item submissions on the way. */
    private static final class TintHandler implements InvocationHandler {
        private final Object delegate;
        private final int argb;

        private TintHandler(Object delegate, int argb) {
            this.delegate = delegate;
            this.argb = argb;
        }

        @Override
        public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
            String name = method.getName();
            if ("order".equals(name) && args != null && args.length == 1) {
                Object ordered = method.invoke(this.delegate, args);
                return Proxy.newProxyInstance(
                        OrderedSubmitNodeCollector.class.getClassLoader(),
                        new Class<?>[] {OrderedSubmitNodeCollector.class},
                        new TintHandler(ordered, this.argb));
            }
            if ("submitModel".equals(name) && args != null) {
                if (args.length == 9 && args[3] instanceof RenderType renderType) {
                    if (isGlintOrTrim(renderType)) {
                        return null;
                    }
                    RenderType translucent = translucentModelType(renderType);
                    if (translucent != null) {
                        args[3] = translucent;
                    }
                    if (args[6] instanceof Integer color) {
                        args[6] = ARGB.multiply(color, this.argb);
                    }
                } else if (args.length == 7 && args[3] instanceof RenderType renderType) {
                    return submitModelWithColor(args, renderType);
                } else if (args.length == 7 && args[3] instanceof Identifier identifier && args[0] instanceof Model model) {
                    return submitModelWithColor(args, model.renderType(identifier));
                }
            } else if ("submitItem".equals(name) && args != null && args.length == 8
                    && args[6] instanceof ItemQuads quads) {
                ItemQuads retinted = retintQuads(quads);
                if (retinted != null) {
                    args[6] = retinted;
                    args[5] = new int[] {this.argb};
                }
                // The body uses the emissive entity shader (no lightmap), while item sheets are lit.
                // Match the body's unlit look and drop the enchantment glint pass the body also skips.
                args[2] = LightCoordsUtil.FULL_BRIGHT;
                args[3] = 0;
                args[7] = ItemStackRenderState.FoilType.NONE;
            }
            return method.invoke(this.delegate, args);
        }

        /** The 7-argument overload ends at outlineColor and has no colour: route it to the 9-argument form. */
        private Object submitModelWithColor(Object[] args, RenderType renderType) throws Throwable {
            if (isGlintOrTrim(renderType)) {
                return null;
            }
            RenderType translucent = translucentModelType(renderType);
            Object[] nine = {args[0], args[1], args[2], translucent != null ? translucent : renderType,
                    args[4], args[5], this.argb, null, args[6]};
            return SUBMIT_MODEL_NINE.invoke(this.delegate, nine);
        }
    }

    /**
     * Trim passes are separate decals and would only double up the ghost silhouette, so they are left out.
     * An enchanted armour piece is drawn by a single pass that also carries the glint, so that pass has to
     * be kept (its texture is re-mapped below, which drops the glint on its own).
     */
    private static boolean isGlintOrTrim(RenderType type) {
        String text = type.toString();
        if (text.contains("armor_trim") || text.contains("trimmed_armor")) {
            return true;
        }
        return text.contains("_glint") && !text.contains("armor_cutout_no_cull");
    }

    /** Picks the blending, glowing counterpart of a model render type, keeping its texture. */
    private static RenderType translucentModelType(RenderType type) {
        Identifier texture = textureOf(type);
        return texture == null ? null : RenderTypes.entityTranslucentEmissive(texture);
    }

    /** Rebuilds item quads so every quad uses the translucent item sheet and the ghost colour. */
    private static ItemQuads retintQuads(ItemQuads quads) {
        List<BakedQuad> all = quads.all();
        if (all == null || all.isEmpty()) {
            return null;
        }
        List<BakedQuad> rebuilt = new ArrayList<>(all.size());
        for (BakedQuad quad : all) {
            BakedQuad.MaterialInfo info = quad.materialInfo();
            BakedQuad.MaterialInfo recoloured = new BakedQuad.MaterialInfo(
                    info.sprite(), info.layer(), translucentItemType(info.itemRenderType()),
                    null, null,
                    0, info.shadeDirectionOverride(), info.lightEmission());
            rebuilt.add(new BakedQuad(quad.position0(), quad.position1(), quad.position2(), quad.position3(),
                    quad.packedUV0(), quad.packedUV1(), quad.packedUV2(), quad.packedUV3(),
                    quad.direction(), recoloured));
        }
        return ItemQuads.split(rebuilt);
    }

    private static RenderType translucentItemType(RenderType type) {
        if (type == Sheets.cutoutItemSheet()) {
            return Sheets.translucentItemSheet();
        }
        if (type == Sheets.cutoutBlockItemSheet()) {
            return Sheets.translucentBlockItemSheet();
        }
        return type;
    }

    /** Reads the texture identifier out of a render type. */
    private static Identifier textureOf(RenderType type) {
        try {
            Field stateField = RenderType.class.getDeclaredField("state");
            stateField.setAccessible(true);
            Object setup = stateField.get(type);
            Field texturesField = setup.getClass().getDeclaredField("textures");
            texturesField.setAccessible(true);
            Map<?, ?> textures = (Map<?, ?>) texturesField.get(setup);
            if (textures.isEmpty()) {
                return null;
            }
            Object binding = textures.values().iterator().next();
            Method location = binding.getClass().getMethod("location");
            location.setAccessible(true);
            return (Identifier) location.invoke(binding);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static final class Ghost {
        private final LivingEntityRenderState state;
        private final Level level;
        private final int entityId;
        private final long bornTicks;
        private final int lifeTicks;
        private final float startAlpha;
        private final int tint;
        private final boolean fading;
        private long dissolveAt = Long.MAX_VALUE;

        private Ghost(LivingEntityRenderState state, Level level, int entityId,
                      long bornTicks, int lifeTicks, float startAlpha, int tint, boolean fading) {
            this.state = state;
            this.level = level;
            this.entityId = entityId;
            this.bornTicks = bornTicks;
            this.lifeTicks = lifeTicks;
            this.startAlpha = startAlpha;
            this.tint = tint;
            this.fading = fading;
        }
    }
}
