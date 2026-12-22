// Registry of lazily generated tinted glint textures keyed by colour and strength.

package com.huziyang520.merlinlib.client.glint;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

public final class GlintTint {
    public static final Identifier ITEM_SOURCE =
            Identifier.withDefaultNamespace("textures/misc/enchanted_glint_item.png");
    public static final Identifier ARMOR_SOURCE =
            Identifier.withDefaultNamespace("textures/misc/enchanted_glint_armor.png");
    private static final Map<Key, Identifier> TEXTURES = new ConcurrentHashMap<>();

    private GlintTint() {
    }

    public static Identifier texture(boolean armor, int rgb, int strengthPercent) {
        Key key = new Key(armor, rgb & 0xFFFFFF, strengthPercent);
        return TEXTURES.computeIfAbsent(key, resolved -> {
            String kind = armor ? "armor" : "item";
            Identifier id = Identifier.fromNamespaceAndPath("merlinlib",
                    "glint/" + kind + "/" + String.format("%06x", resolved.rgb()) + "_" + resolved.strength());
            Minecraft.getInstance().getTextureManager().registerProvider(id,
                    new TintedGlintProvider(armor ? ARMOR_SOURCE : ITEM_SOURCE, resolved.rgb(), resolved.strength()));
            return id;
        });
    }

    private record Key(boolean armor, int rgb, int strength) {
    }
}
