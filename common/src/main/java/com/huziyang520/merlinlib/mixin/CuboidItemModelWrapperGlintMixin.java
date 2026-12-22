// Swaps the glint render types on an item's quads when the item is selected for coloured glint.

package com.huziyang520.merlinlib.mixin;

import com.huziyang520.merlinlib.api.VisualApi;
import com.huziyang520.merlinlib.client.glint.GlintTintCache;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.CuboidItemModelWrapper;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.resources.model.geometry.ItemQuads;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(CuboidItemModelWrapper.class)
public class CuboidItemModelWrapperGlintMixin {
    @Shadow
    @Final
    private ItemQuads itemQuads;

    @Inject(method = "update", at = @At("TAIL"), require = 1)
    private void merlinlib$tintGlint(ItemStackRenderState output, ItemStack item, ItemModelResolver resolver,
                                     ItemDisplayContext displayContext, ClientLevel level, ItemOwner owner, int seed,
                                     CallbackInfo info) {
        VisualApi.Glint glint = VisualApi.INSTANCE.glintFor(item);
        if (glint == null) {
            return;
        }
        ItemStackRenderStateAccessor accessor = (ItemStackRenderStateAccessor) (Object) output;
        int count = accessor.merlinlib$activeLayerCount();
        if (count <= 0) {
            return;
        }
        ItemStackRenderState.LayerRenderState layer = accessor.merlinlib$layers()[count - 1];
        layer.setQuads(GlintTintCache.transform(this.itemQuads, glint.rgb(), glint.strengthPercent()));
    }
}
