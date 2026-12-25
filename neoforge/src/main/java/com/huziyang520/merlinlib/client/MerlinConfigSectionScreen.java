// NeoForge's own configuration pages: the notices section opens MerlinLib's notice page, and the top
// level carries an extra row that opens the enchantment acquisition blacklists.

package com.huziyang520.merlinlib.client;

import com.electronwill.nightconfig.core.UnmodifiableConfig;
import com.huziyang520.merlinlib.config.ConfigOption;
import com.huziyang520.merlinlib.tools.ui.MerlinScreens;
import java.util.Collection;
import java.util.List;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;

final class MerlinConfigSectionScreen extends ConfigurationScreen.ConfigurationSectionScreen {
    private static final String NOTICES = "notices";
    private static final String ACQUISITION = "acquisition";

    MerlinConfigSectionScreen(Screen parent, ModConfig.Type type, ModConfig config, Component title) {
        super(parent, type, config, title);
    }

    @Override
    protected Element createSection(String key, UnmodifiableConfig subconfig, UnmodifiableConfig subsection) {
        if (!NOTICES.equals(key)) {
            return super.createSection(key, subconfig, subsection);
        }
        Component name = Component.translatable(ConfigOption.KEY_PREFIX + NOTICES);
        Component tooltip = Component.translatable(ConfigOption.KEY_PREFIX + NOTICES + ".open.tooltip");
        Button button = Button.builder(Component.translatable(ConfigOption.KEY_PREFIX + "notices.open"),
                        pressed -> MerlinScreens.openNoticesScreen(this))
                .tooltip(Tooltip.create(tooltip))
                .width(Button.DEFAULT_WIDTH)
                .build();
        return new Element(name, tooltip, button, false);
    }

    @Override
    protected Collection<? extends Element> createSyntheticValues() {
        if (!this.context.keylist().isEmpty()) {
            return List.of();
        }
        Component name = Component.translatable(ConfigOption.KEY_PREFIX + ACQUISITION);
        Component tooltip = Component.translatable(ConfigOption.KEY_PREFIX + ACQUISITION + ".open.tooltip");
        Button button = Button.builder(Component.translatable(ConfigOption.KEY_PREFIX + ACQUISITION + ".open"),
                        pressed -> MerlinScreens.openAcquisitionScreen(this))
                .tooltip(Tooltip.create(tooltip))
                .width(Button.DEFAULT_WIDTH)
                .build();
        return List.of(new Element(name, tooltip, button, false));
    }
}