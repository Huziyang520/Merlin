// Loads a vanilla glint texture and re-tints its brightness mask for one configured colour.

package com.huziyang520.merlinlib.client.glint;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import net.minecraft.client.renderer.texture.TextureContents;
import net.minecraft.client.renderer.texture.TextureProvider2d;
import net.minecraft.client.renderer.texture.MipmapStrategy;
import net.minecraft.client.resources.metadata.texture.TextureMetadataSection;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;

final class TintedGlintProvider extends TextureProvider2d {
    private final Identifier source;
    private final int rgb;
    private final int strengthPercent;

    TintedGlintProvider(Identifier source, int rgb, int strengthPercent) {
        this.source = source;
        this.rgb = rgb;
        this.strengthPercent = strengthPercent;
    }

    @Override
    public TextureContents prepareState(ResourceManager resourceManager, Identifier identifier) throws IOException {
        TextureContents base = TextureContents.load(resourceManager, this.source);
        try {
            NativeImage input = base.image();
            NativeImage output = new NativeImage(input.getWidth(), input.getHeight(), true);
            float strength = (float) Math.sqrt(Math.clamp(this.strengthPercent / 100.0F, 0.01F, 4.0F));
            float red = (float) Math.sqrt(((this.rgb >> 16) & 0xFF) / 255.0F);
            float green = (float) Math.sqrt(((this.rgb >> 8) & 0xFF) / 255.0F);
            float blue = (float) Math.sqrt((this.rgb & 0xFF) / 255.0F);
            for (int y = 0; y < input.getHeight(); y++) {
                for (int x = 0; x < input.getWidth(); x++) {
                    int argb = input.getPixel(x, y);
                    int r = (argb >> 16) & 0xFF;
                    int g = (argb >> 8) & 0xFF;
                    int b = argb & 0xFF;
                    float luma = (0.299F * r + 0.587F * g + 0.114F * b) / 255.0F;
                    float pattern = (float) Math.sqrt(Math.clamp(luma, 0.0F, 1.0F)) * strength;
                    int outR = clamp(Math.round(pattern * red * 255.0F));
                    int outG = clamp(Math.round(pattern * green * 255.0F));
                    int outB = clamp(Math.round(pattern * blue * 255.0F));
                    output.setPixel(x, y, 0xFF000000 | (outR << 16) | (outG << 8) | outB);
                }
            }
            return new TextureContents(output,
                    new TextureMetadataSection(true, false, MipmapStrategy.AUTO, 0.0F));
        } finally {
            base.close();
        }
    }

    private static int clamp(int value) {
        return Math.max(0, Math.min(255, value));
    }
}
