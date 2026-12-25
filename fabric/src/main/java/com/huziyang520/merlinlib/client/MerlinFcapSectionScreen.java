// The Forge Config API Port configuration pages on Fabric: an extra top-level row opens MerlinLib's
// enchantment acquisition blacklist page.

package com.huziyang520.merlinlib.client;

import com.huziyang520.merlinlib.config.ConfigOption;
import com.huziyang520.merlinlib.tools.ui.MerlinScreens;
import fuzs.forgeconfigapiport.fabric.fml.config.ModConfig;
import fuzs.forgeconfigapiport.fabric.neoforge.client.gui.ConfigurationScreen;
import java.util.Collection;
import java.util.List;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class MerlinFcapSectionScreen extends ConfigurationScreen.ConfigurationSectionScreen {
    private static final String ACQUISITION = "acquisition";

    public MerlinFcapSectionScreen(Screen parent, ModConfig.Type type, ModConfig config, Component title) {
        super(parent, type, config, title);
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