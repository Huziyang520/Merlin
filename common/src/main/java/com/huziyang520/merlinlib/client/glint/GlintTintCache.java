// Caches recoloured item quads per model and colour so animated glint does not rebuild geometry every frame.

package com.huziyang520.merlinlib.client.glint;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.geometry.ItemQuads;

public final class GlintTintCache {
    private static final Map<ItemQuads, Map<Integer, ItemQuads>> CACHE =
            Collections.synchronizedMap(new IdentityHashMap<>());

    private GlintTintCache() {
    }

    public static ItemQuads transform(ItemQuads quads, int rgb, int strengthPercent) {
        if (quads == null || quads.isEmpty()) {
            return quads;
        }
        int key = ((strengthPercent & 0xFF) << 24) | (rgb & 0xFFFFFF);
        synchronized (CACHE) {
            Map<Integer, ItemQuads> byColour = CACHE.computeIfAbsent(quads, ignored -> new java.util.HashMap<>());
            return byColour.computeIfAbsent(key, ignored -> recolor(quads, rgb, strengthPercent));
        }
    }

    private static ItemQuads recolor(ItemQuads source, int rgb, int strengthPercent) {
        List<BakedQuad> all = new ArrayList<>(source.all().size());
        for (BakedQuad quad : source.all()) {
            all.add(GlintRenderTypes.recolor(quad, rgb, strengthPercent));
        }
        return ItemQuads.split(all);
    }
}
