// Exposes the most recently added layer of a render state to the glint mixin.

package com.huziyang520.merlinlib.mixin;

import net.minecraft.client.renderer.item.ItemStackRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ItemStackRenderState.class)
public interface ItemStackRenderStateAccessor {
    @Accessor("layers")
    ItemStackRenderState.LayerRenderState[] merlinlib$layers();

    @Accessor("activeLayerCount")
    int merlinlib$activeLayerCount();
}
