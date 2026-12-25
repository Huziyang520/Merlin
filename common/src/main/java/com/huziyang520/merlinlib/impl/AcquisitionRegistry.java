// Default AcquisitionApi: the four blocked lists live in the server config and are read live.

package com.huziyang520.merlinlib.impl;

import com.huziyang520.merlinlib.api.AcquisitionApi;
import com.huziyang520.merlinlib.api.AcquisitionChannel;
import com.huziyang520.merlinlib.config.ConfigManager;
import java.util.Collection;
import java.util.EnumMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.resources.Identifier;

public final class AcquisitionRegistry implements AcquisitionApi {
    public static final AcquisitionRegistry INSTANCE = new AcquisitionRegistry();
    private static final Map<AcquisitionChannel, Set<Identifier>> OVERRIDES = new EnumMap<>(AcquisitionChannel.class);

    private AcquisitionRegistry() {
    }

    @Override
    public boolean isDisabled(AcquisitionChannel channel, Identifier enchantment) {
        if (enchantment == null) {
            return false;
        }
        Set<Identifier> overrides = OVERRIDES.get(channel);
        if (overrides != null && overrides.contains(enchantment)) {
            return true;
        }
        for (String raw : ConfigManager.serverList("acquisition." + channel.key())) {
            if (raw != null && enchantment.equals(Identifier.tryParse(raw.trim()))) {
                return true;
            }
        }
        return false;
    }

    @Override
    public Set<Identifier> disabled(AcquisitionChannel channel) {
        Set<Identifier> result = new LinkedHashSet<>();
        for (String raw : ConfigManager.serverList("acquisition." + channel.key())) {
            Identifier id = raw == null ? null : Identifier.tryParse(raw.trim());
            if (id != null) {
                result.add(id);
            }
        }
        Set<Identifier> overrides = OVERRIDES.get(channel);
        if (overrides != null) {
            result.addAll(overrides);
        }
        return result;
    }

    @Override
    public void setDisabled(AcquisitionChannel channel, Collection<Identifier> enchantments) {
        Set<Identifier> next = new LinkedHashSet<>();
        if (enchantments != null) {
            for (Identifier id : enchantments) {
                if (id != null) {
                    next.add(id);
                }
            }
        }
        OVERRIDES.put(channel, Set.copyOf(next));
    }

    @Override
    public void reload() {
        // The lists are read from the server config on every query, so there is nothing to refresh.
    }
}
