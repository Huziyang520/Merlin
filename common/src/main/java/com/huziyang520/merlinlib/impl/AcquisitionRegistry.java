// Default AcquisitionApi: four blocked sets stored in config/MerlinLib/acquisition.toml.

package com.huziyang520.merlinlib.impl;

import com.huziyang520.merlinlib.Constants;
import com.huziyang520.merlinlib.api.AcquisitionApi;
import com.huziyang520.merlinlib.api.AcquisitionChannel;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collection;
import java.util.EnumMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.resources.Identifier;

public final class AcquisitionRegistry implements AcquisitionApi {
    public static final AcquisitionRegistry INSTANCE = new AcquisitionRegistry();
    private static final Path FILE = Path.of("config", Constants.CONFIG_DIRECTORY, "acquisition.toml");
    private static final Map<AcquisitionChannel, Set<Identifier>> DISABLED = new EnumMap<>(AcquisitionChannel.class);

    static {
        for (AcquisitionChannel channel : AcquisitionChannel.values()) {
            DISABLED.put(channel, Set.of());
        }
        INSTANCE.reload();
    }

    private AcquisitionRegistry() {
    }

    public static Path path() {
        return FILE;
    }

    @Override
    public boolean isDisabled(AcquisitionChannel channel, Identifier enchantment) {
        return enchantment != null && DISABLED.get(channel).contains(enchantment);
    }

    @Override
    public Set<Identifier> disabled(AcquisitionChannel channel) {
        return DISABLED.get(channel);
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
        DISABLED.put(channel, Set.copyOf(next));
    }

    @Override
    public synchronized void reload() {
        Map<AcquisitionChannel, Set<Identifier>> parsed = new EnumMap<>(AcquisitionChannel.class);
        for (AcquisitionChannel channel : AcquisitionChannel.values()) {
            parsed.put(channel, new LinkedHashSet<>());
        }
        if (Files.isRegularFile(FILE)) {
            String section = "";
            try {
                for (String raw : Files.readAllLines(FILE, StandardCharsets.UTF_8)) {
                    String line = raw.trim();
                    if (line.isEmpty() || line.startsWith("#")) {
                        continue;
                    }
                    if (line.startsWith("[") && line.endsWith("]")) {
                        section = line.substring(1, line.length() - 1).trim();
                        continue;
                    }
                    int equals = line.indexOf('=');
                    if (equals <= 0) {
                        continue;
                    }
                    AcquisitionChannel channel = byKey(section);
                    if (channel == null) {
                        continue;
                    }
                    String value = line.substring(equals + 1).trim();
                    if (value.startsWith("\"") && value.endsWith("\"") && value.length() >= 2) {
                        value = value.substring(1, value.length() - 1);
                    }
                    for (String part : value.split(",")) {
                        Identifier id = Identifier.tryParse(part.trim());
                        if (id != null) {
                            parsed.get(channel).add(id);
                        }
                    }
                }
            } catch (IOException exception) {
                Constants.LOG.warn("[MerlinLib] could not read {}: {}", FILE, exception.getMessage());
                return;
            }
        }
        for (AcquisitionChannel channel : AcquisitionChannel.values()) {
            DISABLED.put(channel, Set.copyOf(parsed.get(channel)));
        }
    }

    public static synchronized void save(Map<AcquisitionChannel, Set<Identifier>> values) {
        StringBuilder text = new StringBuilder();
        text.append("# MerlinLib enchantment acquisition blacklists.\n");
        text.append("# Each channel lists enchantment ids separated by commas; empty disables nothing.\n");
        for (AcquisitionChannel channel : AcquisitionChannel.values()) {
            text.append('\n').append('[').append(channel.key()).append(']').append('\n');
            text.append("disabled = \"");
            Set<Identifier> ids = values.get(channel);
            if (ids != null) {
                boolean first = true;
                for (Identifier id : ids) {
                    if (!first) {
                        text.append(',');
                    }
                    text.append(id);
                    first = false;
                }
            }
            text.append("\"\n");
        }
        try {
            Files.createDirectories(FILE.getParent());
            Files.writeString(FILE, text.toString(), StandardCharsets.UTF_8);
        } catch (IOException exception) {
            Constants.LOG.error("[MerlinLib] could not write {}: {}", FILE, exception.getMessage());
        }
        INSTANCE.reload();
    }

    private static AcquisitionChannel byKey(String key) {
        for (AcquisitionChannel channel : AcquisitionChannel.values()) {
            if (channel.key().equals(key)) {
                return channel;
            }
        }
        return null;
    }
}