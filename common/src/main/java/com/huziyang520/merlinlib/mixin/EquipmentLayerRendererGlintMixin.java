// Applies the configured glint tint to worn armour rendered through the vanilla equipment layer.

package com.huziyang520.merlinlib.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.huziyang520.merlinlib.api.VisualApi;
import com.huziyang520.merlinlib.client.glint.GlintRenderTypes;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.EquipmentLayerRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.resources.model.EquipmentClientInfo;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.EquipmentAsset;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EquipmentLayerRenderer.class)
public class EquipmentLayerRendererGlintMixin {
    @Unique
    private static final ThreadLocal<VisualApi.Glint> merlinlib$armorGlint = new ThreadLocal<>();

    @Inject(method = "renderLayers(Lnet/minecraft/client/resources/model/EquipmentClientInfo$LayerType;Lnet/minecraft/resources/ResourceKey;Lnet/minecraft/client/model/Model;Ljava/lang/Object;Lnet/minecraft/world/item/ItemStack;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/resources/Identifier;II)I",
            at = @At("HEAD"), require = 1)
    private void merlinlib$beginArmorGlint(EquipmentClientInfo.LayerType layerType,
                                           ResourceKey<EquipmentAsset> equipmentAssetId, Model<?> model, Object state,
                                           ItemStack itemStack, PoseStack poseStack,
                                           SubmitNodeCollector submitNodeCollector, int lightCoords,
                                           Identifier playerTextureOverride, int outlineColor, int order,
                                           CallbackInfoReturnable<Integer> info) {
        merlinlib$armorGlint.set(VisualApi.INSTANCE.glintFor(itemStack));
    }

    @Redirect(method = "renderLayers(Lnet/minecraft/client/resources/model/EquipmentClientInfo$LayerType;Lnet/minecraft/resources/ResourceKey;Lnet/minecraft/client/model/Model;Ljava/lang/Object;Lnet/minecraft/world/item/ItemStack;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/resources/Identifier;II)I",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/rendertype/RenderTypes;armorCutoutNoCullGlint(Lnet/minecraft/resources/Identifier;)Lnet/minecraft/client/renderer/rendertype/RenderType;"),
            require = 1)
    private RenderType merlinlib$tintArmorGlint(Identifier texture) {
        VisualApi.Glint glint = merlinlib$armorGlint.get();
        return glint == null ? RenderTypes.armorCutoutNoCullGlint(texture)
                : GlintRenderTypes.armor(texture, glint.rgb(), glint.strengthPercent());
    }

    @Inject(method = "renderLayers(Lnet/minecraft/client/resources/model/EquipmentClientInfo$LayerType;Lnet/minecraft/resources/ResourceKey;Lnet/minecraft/client/model/Model;Ljava/lang/Object;Lnet/minecraft/world/item/ItemStack;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/resources/Identifier;II)I",
            at = @At("RETURN"), require = 1)
    private void merlinlib$endArmorGlint(EquipmentClientInfo.LayerType layerType,
                                         ResourceKey<EquipmentAsset> equipmentAssetId, Model<?> model, Object state,
                                         ItemStack itemStack, PoseStack poseStack,
                                         SubmitNodeCollector submitNodeCollector, int lightCoords,
                                         Identifier playerTextureOverride, int outlineColor, int order,
                                         CallbackInfoReturnable<Integer> info) {
        merlinlib$armorGlint.remove();
    }
}
