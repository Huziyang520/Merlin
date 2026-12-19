// Lets the afterimage renderer reuse a living entity renderer's own pose transforms.

package com.huziyang520.merlinlib.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.List;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(LivingEntityRenderer.class)
public interface LivingEntityRendererInvoker {
    @Invoker("setupRotations")
    void merlinlib$setupRotations(LivingEntityRenderState state, PoseStack poseStack, float bodyRot, float scale);

    @Invoker("scale")
    void merlinlib$scale(LivingEntityRenderState state, PoseStack poseStack);

    @Invoker("shouldRenderLayers")
    boolean merlinlib$shouldRenderLayers(LivingEntityRenderState state);

    @Accessor("layers")
    List<RenderLayer> merlinlib$layers();
}
