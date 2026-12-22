// Render types that mirror vanilla item and armour glint but bind a generated tinted glint texture.

package com.huziyang520.merlinlib.client.glint;

import java.lang.reflect.Method;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.client.renderer.pipeline.variant.EntityRenderPipelineVariant;
import net.minecraft.client.renderer.pipeline.variant.ItemRenderPipelineVariant;
import net.minecraft.client.renderer.rendertype.LayeringTransform;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.rendertype.TextureTransform;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.resources.Identifier;

public final class GlintRenderTypes {
    private static final Method CREATE;
    private static final Map<ItemKey, RenderType> ITEM_TYPES = new ConcurrentHashMap<>();
    private static final Map<ArmorKey, RenderType> ARMOR_TYPES = new ConcurrentHashMap<>();

    static {
        try {
            CREATE = RenderType.class.getDeclaredMethod("create", String.class, RenderSetup.class);
            CREATE.setAccessible(true);
        } catch (ReflectiveOperationException error) {
            throw new ExceptionInInitializerError(error);
        }
    }

    private GlintRenderTypes() {
    }

    public static BakedQuad recolor(BakedQuad quad, int rgb, int strengthPercent) {
        BakedQuad.MaterialInfo material = quad.materialInfo();
        BakedQuad.MaterialInfo replaced = new BakedQuad.MaterialInfo(material.sprite(), material.layer(),
                material.itemRenderType(), itemType(material, false, rgb, strengthPercent),
                itemType(material, true, rgb, strengthPercent), material.tintIndex(),
                material.shadeDirectionOverride(), material.lightEmission());
        return new BakedQuad(quad.position0(), quad.position1(), quad.position2(), quad.position3(),
                quad.packedUV0(), quad.packedUV1(), quad.packedUV2(), quad.packedUV3(), quad.direction(), replaced);
    }

    private static RenderType itemType(BakedQuad.MaterialInfo material, boolean special, int rgb, int strengthPercent) {
        boolean translucent = material.itemRenderType().hasBlending();
        ItemRenderPipelineVariant variant = special
                ? (translucent ? ItemRenderPipelineVariant.TRANSLUCENT_GLINT_SPECIAL
                        : ItemRenderPipelineVariant.CUTOUT_GLINT_SPECIAL)
                : (translucent ? ItemRenderPipelineVariant.TRANSLUCENT_GLINT
                        : ItemRenderPipelineVariant.CUTOUT_GLINT);
        Identifier atlas = material.sprite().atlasLocation();
        ItemKey key = new ItemKey(variant, atlas, rgb & 0xFFFFFF, strengthPercent);
        return ITEM_TYPES.computeIfAbsent(key, resolved -> {
            RenderSetup.RenderSetupBuilder builder = translucent
                    ? RenderSetup.builder(stage -> RenderPipelines.item(
                            new RenderPipelines.ItemParameters(resolved.variant(), stage)))
                    : RenderSetup.nonOitBuilder(RenderPipelines.item(
                            new RenderPipelines.ItemParameters(resolved.variant(), null)));
            builder.withTexture("Sampler0", atlas)
                    .withTexture("GlintSampler", GlintTint.texture(false, resolved.rgb(), resolved.strength()))
                    .setTextureTransform(TextureTransform.GLINT_TEXTURING)
                    .useLightmap()
                    .useOverlay()
                    .affectsCrumbling()
                    .setOutline(RenderSetup.OutlineProperty.AFFECTS_OUTLINE);
            if (translucent) {
                builder.sortOnUpload();
            }
            return create("merlinlib_item_glint_tint", builder.createRenderSetup());
        });
    }

    public static RenderType armor(Identifier armorTexture, int rgb, int strengthPercent) {
        ArmorKey key = new ArmorKey(armorTexture, rgb & 0xFFFFFF, strengthPercent);
        return ARMOR_TYPES.computeIfAbsent(key, resolved -> {
            RenderSetup setup = RenderSetup.nonOitBuilder(RenderPipelines.entity(
                            new RenderPipelines.EntityParameters(
                                    EntityRenderPipelineVariant.ARMOR_CUTOUT_NO_CULL_GLINT, null)))
                    .withTexture("Sampler0", resolved.texture())
                    .withTexture("GlintSampler", GlintTint.texture(true, resolved.rgb(), resolved.strength()))
                    .setTextureTransform(TextureTransform.ARMOR_ENTITY_GLINT_TEXTURING)
                    .useLightmap()
                    .useOverlay()
                    .setLayeringTransform(LayeringTransform.VIEW_OFFSET_Z_LAYERING)
                    .affectsCrumbling()
                    .setOutline(RenderSetup.OutlineProperty.AFFECTS_OUTLINE)
                    .createRenderSetup();
            return create("merlinlib_armor_glint_tint", setup);
        });
    }

    private static RenderType create(String name, RenderSetup setup) {
        try {
            return (RenderType) CREATE.invoke(null, name, setup);
        } catch (ReflectiveOperationException error) {
            throw new IllegalStateException("MerlinLib could not create a tinted glint render type", error);
        }
    }

    private record ItemKey(ItemRenderPipelineVariant variant, Identifier atlas, int rgb, int strength) {
    }

    private record ArmorKey(Identifier texture, int rgb, int strength) {
    }
}
