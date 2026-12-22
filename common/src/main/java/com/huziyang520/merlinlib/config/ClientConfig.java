// Client only switches: the particle cap and enchantment visuals, read at the moment they are used.

package com.huziyang520.merlinlib.config;

import com.huziyang520.merlinlib.Constants;
import com.huziyang520.merlinlib.content.ContentError;
import com.huziyang520.merlinlib.util.MerlinColor;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class ClientConfig {
    private static final String DEFAULTS = """
            # MerlinLib client configuration.
            # Everything here only affects this client and takes effect right after the game reads the file.
            # Content definitions (enchantments, effects, potions) live in the .json files next to this one
            # and are applied on the server side with /reload.

            [general]
            # File layout version. Written by the mod, read only to bring a file from an older build up to the
            # current layout. Client only: the server half carries no layout marker.
            config_version = 4

            [particles]
            # Cap how many particles this client draws. Some paths of the game ask for one particle per point
            # of damage, so a single hit with a very large number can freeze the client while it builds them
            # all - the frame never finishes because it is still making particles. When enabled, at most
            # `limit` particles are drawn per 1/20 second; the rest are dropped before they exist. On by
            # default.
            limit_enabled = true
            # How many particles may be drawn per 1/20 second. 512 is far above what normal play produces
            # (rain, explosions, a busy farm) and still keeps a damage number in the thousands from freezing
            # the client. Lower it if a very large hit still stutters.
            limit = 512

            [enchantment_text]
            # Animated colour gradient for enchantment names styled through MerlinApi.visual().
            gradient_enabled = true
            # Comma separated 0xRRGGBB / #RRGGBB colours; the gradient cycles through them in order.
            gradient_colors = "FF4D6D,FFB03B,FFE74C,4ADE80,38BDF8,A78BFA"
            # Milliseconds for one full trip through the palette (also the flash frequency).
            cycle_ms = 5000
            # How far the palette advances from one character to the next (0.12 = 12% of the palette).
            char_step = 0.12
            # Colour saturation of the gradient, in percent.
            saturation_percent = 100
            # Overall brightness of the gradient, in percent.
            brightness_percent = 100

            [enchantment_glint]
            # Animated coloured glint for items selected by a registered glint selector.
            animated_enabled = true
            # Comma separated 0xRRGGBB / #RRGGBB colours for the animated glint.
            animated_colors = "FF4D6D,FFB03B,FFE74C,4ADE80,38BDF8,A78BFA"
            # Milliseconds for one full trip through the animated glint palette.
            animated_cycle_ms = 5000
            # Brightness of the animated glint, in percent.
            animated_strength_percent = 100
            # Colours the vanilla enchantment glint on every foiled item. Off by default.
            vanilla_tint_enabled = false
            # Glint colour used when vanilla_tint_enabled is on.
            vanilla_tint_color = "B36BFF"
            # Brightness of the vanilla glint tint, in percent.
            vanilla_tint_strength_percent = 100
            """;

    private static final int CONFIG_VERSION = 4;
    public static final String DEFAULT_COLORS = "FF4D6D,FFB03B,FFE74C,4ADE80,38BDF8,A78BFA";
    public static final String DEFAULT_VANILLA_COLOR = "B36BFF";
    private static final int[] FALLBACK_PALETTE = {0xFF4D6D, 0xFFB03B, 0xFFE74C, 0x4ADE80, 0x38BDF8, 0xA78BFA};
    private boolean particleLimitEnabled = true;
    private int particleLimit = 512;
    private boolean nameGradientEnabled = true;
    private int[] nameGradientColors = FALLBACK_PALETTE;
    private int nameCycleMs = 5000;
    private float nameCharStep = 0.12F;
    private float nameSaturation = 1.0F;
    private float nameBrightness = 1.0F;
    private boolean animatedGlintEnabled = true;
    private int[] animatedGlintColors = FALLBACK_PALETTE;
    private int animatedGlintCycleMs = 5000;
    private float animatedGlintStrength = 1.0F;
    private boolean vanillaGlintTintEnabled;
    private int vanillaGlintColor = 0xB36BFF;
    private float vanillaGlintStrength = 1.0F;
    private List<ContentError> errors = List.of();

    public static ClientConfig load() {
        return load(ConfigManager.clientView());
    }

    static ClientConfig load(ConfigReader file) {
        ClientConfig config = new ClientConfig();
        if (file instanceof TomlFile toml && migrate(toml)) {
            file = TomlFile.read(path(), DEFAULTS);
        }

        config.particleLimitEnabled = file.getBoolean("particles.limit_enabled", true);
        config.particleLimit = file.getInt("particles.limit", 512, 1, 1000000);
        config.nameGradientEnabled = file.getBoolean("enchantment_text.gradient_enabled", true);
        config.nameGradientColors = parsePalette(file.getString("enchantment_text.gradient_colors", DEFAULT_COLORS), DEFAULT_COLORS);
        config.nameCycleMs = file.getInt("enchantment_text.cycle_ms", 5000, 500, 60000);
        config.nameCharStep = (float) file.getDouble("enchantment_text.char_step", 0.12D, 0.0D, 1.0D);
        config.nameSaturation = file.getInt("enchantment_text.saturation_percent", 100, 0, 100) / 100.0F;
        config.nameBrightness = file.getInt("enchantment_text.brightness_percent", 100, 10, 100) / 100.0F;
        config.animatedGlintEnabled = file.getBoolean("enchantment_glint.animated_enabled", true);
        config.animatedGlintColors = parsePalette(file.getString("enchantment_glint.animated_colors", DEFAULT_COLORS), DEFAULT_COLORS);
        config.animatedGlintCycleMs = file.getInt("enchantment_glint.animated_cycle_ms", 5000, 500, 60000);
        config.animatedGlintStrength = file.getInt("enchantment_glint.animated_strength_percent", 100, 10, 200) / 100.0F;
        config.vanillaGlintTintEnabled = file.getBoolean("enchantment_glint.vanilla_tint_enabled", false);
        config.vanillaGlintColor = parseColor(file.getString("enchantment_glint.vanilla_tint_color", DEFAULT_VANILLA_COLOR), 0xB36BFF);
        config.vanillaGlintStrength = file.getInt("enchantment_glint.vanilla_tint_strength_percent", 100, 10, 200) / 100.0F;
        config.errors = file.errors();
        return config;
    }

    private static int[] parsePalette(String value, String fallback) {
        String[] parts = value == null ? new String[0] : value.split(",");
        java.util.List<Integer> colors = new java.util.ArrayList<>();
        for (String part : parts) {
            Integer parsed = MerlinColor.parse(part.trim()).orElse(null);
            if (parsed != null && colors.size() < 32) {
                colors.add(parsed & 0xFFFFFF);
            }
        }
        if (colors.isEmpty()) {
            colors.clear();
            for (String part : fallback.split(",")) {
                colors.add(parseColor(part.trim(), 0xFFFFFF));
            }
        }
        int[] result = new int[colors.size()];
        for (int index = 0; index < result.length; index++) {
            result[index] = colors.get(index);
        }
        return result;
    }

    private static int parseColor(String value, int fallback) {
        Integer parsed = MerlinColor.parse(value == null ? null : value.trim()).orElse(null);
        return parsed == null ? fallback : parsed & 0xFFFFFF;
    }

    private static boolean migrate(TomlFile file) {
        int version = file.getInt("general.config_version",
                file.getInt("gui.config_version", 0, 0, Integer.MAX_VALUE), 0, Integer.MAX_VALUE);
        if (version >= CONFIG_VERSION) {
            return false;
        }

        Set<String> known = TomlFile.keysOf(DEFAULTS);
        Map<String, String> carried = new LinkedHashMap<>();
        for (Map.Entry<String, String> entry : file.values().entrySet()) {
            if (known.contains(entry.getKey()) && !"general.config_version".equals(entry.getKey())) {
                carried.put(entry.getKey(), entry.getValue());
            }
        }
        carried.put("general.config_version", Integer.toString(CONFIG_VERSION));
        TomlFile.rebuild(path(), DEFAULTS, carried);
        Constants.LOG.info("[MerlinLib] client.toml migrated to layout {}", CONFIG_VERSION);
        return true;
    }

    static Path path() {
        return Path.of("config", Constants.CONFIG_DIRECTORY, "client.toml");
    }

    static String defaults() {
        return DEFAULTS;
    }

    public static void write(String key, String value) {
        TomlFile.rewrite(path(), DEFAULTS, Map.of(key, value));
    }

    public boolean particleLimitEnabled() {
        return this.particleLimitEnabled;
    }

    public int particleLimit() {
        return this.particleLimit;
    }

    public boolean nameGradientEnabled() {
        return this.nameGradientEnabled;
    }

    public int[] nameGradientColors() {
        return this.nameGradientColors.clone();
    }

    public int nameCycleMs() {
        return this.nameCycleMs;
    }

    public float nameCharStep() {
        return this.nameCharStep;
    }

    public float nameSaturation() {
        return this.nameSaturation;
    }

    public float nameBrightness() {
        return this.nameBrightness;
    }

    public boolean animatedGlintEnabled() {
        return this.animatedGlintEnabled;
    }

    public int[] animatedGlintColors() {
        return this.animatedGlintColors.clone();
    }

    public int animatedGlintCycleMs() {
        return this.animatedGlintCycleMs;
    }

    public float animatedGlintStrength() {
        return this.animatedGlintStrength;
    }

    public boolean vanillaGlintTintEnabled() {
        return this.vanillaGlintTintEnabled;
    }

    public int vanillaGlintColor() {
        return this.vanillaGlintColor;
    }

    public float vanillaGlintStrength() {
        return this.vanillaGlintStrength;
    }

    public List<ContentError> errors() {
        return this.errors;
    }
}
