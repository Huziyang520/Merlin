// Declares MerlinLib's switches as two NeoForge configurations - the client half and the shared half - and hands them to ...

package com.huziyang520.merlinlib.config;

import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;
import java.util.List;

public final class NeoConfigs {
    private static final ModConfig.Type SHARED_TYPE = resolveSharedType();
    private static final NeoSpecBackend CLIENT = NeoSpecBackend.declare("neoforge client", NeoConfigs::client);
    private static final NeoSpecBackend COMMON = NeoSpecBackend.declare("neoforge common", NeoConfigs::common);

    private NeoConfigs() {
    }

    private static ModConfig.Type resolveSharedType() {
        try {
            return ModConfig.Type.valueOf("COMMON");
        } catch (IllegalArgumentException removedOnThisLoader) {
            return ModConfig.Type.valueOf("LOCAL");
        }
    }

    public static ModConfig.Type sharedType() {
        return SHARED_TYPE;
    }

    public static void register(ModContainer container) {
        container.registerConfig(ModConfig.Type.CLIENT, CLIENT.spec());
        container.registerConfig(SHARED_TYPE, COMMON.spec());
    }

    public static ConfigBackend clientBackend() {
        return CLIENT;
    }

    public static ConfigBackend commonBackend() {
        return COMMON;
    }

    private static void client(NeoSpecBackend spec) {
        
        
        spec.push("particles")
                .bool("limit_enabled", true,
                        "Cap how many particles this client draws, so a single huge hit cannot freeze it.")
                .number("limit", 512, 1, 1000000, "How many particles may be drawn per 1/20 second.")
                .pop();

        spec.push("enchantment_text")
                .bool("gradient_enabled", true,
                        "Apply an animated colour gradient to enchantment names styled through MerlinApi.visual().")
                .text("gradient_colors", "FF4D6D,FFB03B,FFE74C,4ADE80,38BDF8,A78BFA",
                        "Comma separated colours the name gradient cycles through.")
                .number("cycle_ms", 5000, 500, 60000,
                        "Milliseconds for one full trip through the name gradient palette.")
                .decimal("char_step", 0.12, 0.0, 1.0,
                        "How far the palette advances from one character to the next.")
                .number("saturation_percent", 100, 0, 100, "Colour saturation of the name gradient.")
                .number("brightness_percent", 100, 10, 100, "Overall brightness of the name gradient.")
                .pop();

        spec.push("enchantment_glint")
                .bool("animated_enabled", true,
                        "Show the animated coloured glint on items chosen by a registered glint selector.")
                .text("animated_colors", "FF4D6D,FFB03B,FFE74C,4ADE80,38BDF8,A78BFA",
                        "Comma separated colours for the animated glint.")
                .number("animated_cycle_ms", 5000, 500, 60000,
                        "Milliseconds for one full trip through the animated glint palette.")
                .number("animated_strength_percent", 100, 10, 200, "Brightness of the animated glint.")
                .bool("vanilla_tint_enabled", false,
                        "Recolour the vanilla enchantment glint on every foiled item.")
                .text("vanilla_tint_color", "B36BFF", "Colour used by the vanilla glint tint.")
                .number("vanilla_tint_strength_percent", 100, 10, 200,
                        "Brightness of the vanilla glint tint.")
                .pop();

            }

    private static void common(NeoSpecBackend spec) {
        
        
        spec.push("content")
                .bool("disable_generated_enchantments", false,
                        "Generate none of the enchantments defined in config/MerlinLib/*.json.")
                .pop();

        spec.push("notices")
                .bool("enabled", true, "Show the join notices business mods registered through MerlinLib.")
                .pop();

        spec.push("acquisition")
                .list("loot", List.of(),
                        "Full enchantment ids that loot chests and fishing may not give, for example minecraft:sharpness or practical_enchantments:freyr.")
                .list("trade", List.of(),
                        "Full enchantment ids that villager and wandering trader offers may not give, for example minecraft:sharpness or practical_enchantments:freyr.")
                .list("enchanting_table", List.of(),
                        "Full enchantment ids the enchanting table may not give, for example minecraft:sharpness or practical_enchantments:freyr.")
                .list("evolution", List.of(),
                        "Full enchantment ids the evolution table may not produce, for example practical_enchantments:freyr.")
                .pop();
    }
}
