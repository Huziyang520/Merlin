// Configurable enchantment visuals: gradient names and coloured glint, shared with every dependent mod.

package com.huziyang520.merlinlib.api;

import com.huziyang520.merlinlib.config.ClientConfig;
import com.huziyang520.merlinlib.config.ConfigManager;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Predicate;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

public final class VisualApi {
    public static final VisualApi INSTANCE = new VisualApi();
    private static final int ANIMATED_STEPS = 24;

    private final List<Predicate<ItemStack>> animatedGlintSelectors = new CopyOnWriteArrayList<>();

    private VisualApi() {
    }

    public record Glint(int rgb, int strengthPercent) {
    }

    /** Selects items that receive the animated glint instead of the plain vanilla one. */
    public void registerAnimatedGlint(Predicate<ItemStack> selector) {
        if (selector != null && !this.animatedGlintSelectors.contains(selector)) {
            this.animatedGlintSelectors.add(selector);
        }
    }

    public boolean usesAnimatedGlint(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return false;
        }
        for (Predicate<ItemStack> selector : this.animatedGlintSelectors) {
            try {
                if (selector.test(stack)) {
                    return true;
                }
            } catch (RuntimeException ignored) {
            }
        }
        return false;
    }

    /** Current glint tint for a stack, or null when the vanilla glint should stay untouched. */
    public Glint glintFor(ItemStack stack) {
        if (stack == null || stack.isEmpty() || !stack.hasFoil()) {
            return null;
        }
        ClientConfig config = ConfigManager.client();
        if (config == null) {
            return null;
        }
        if (this.usesAnimatedGlint(stack) && config.animatedGlintEnabled()) {
            long period = Math.max(1L, config.animatedGlintCycleMs());
            long slot = Math.max(1L, period / ANIMATED_STEPS);
            float phase = (System.currentTimeMillis() / slot % ANIMATED_STEPS) / (float) ANIMATED_STEPS;
            int rgb = TextApi.paletteColor(config.animatedGlintColors(), phase);
            return new Glint(rgb & 0xFFFFFF, Math.round(config.animatedGlintStrength() * 100.0F));
        }
        if (!config.vanillaGlintTintEnabled()) {
            return null;
        }
        return new Glint(config.vanillaGlintColor() & 0xFFFFFF,
                Math.round(config.vanillaGlintStrength() * 100.0F));
    }

    /** Applies the configured animated gradient; returns the input unchanged when disabled. */
    public Component styledName(Component source) {
        ClientConfig config = ConfigManager.client();
        if (source == null || config == null || !config.nameGradientEnabled()) {
            return source;
        }
        return TextApi.instance().animatedGradient(source, config.nameGradientColors(), config.nameCycleMs(),
                config.nameCharStep(), config.nameSaturation(), config.nameBrightness());
    }
}
