// The Forge Config API Port store for MerlinLib's switches: same spec shape as the NeoForge half.

package com.huziyang520.merlinlib.config;

import com.huziyang520.merlinlib.Constants;
import com.huziyang520.merlinlib.content.ContentError;
import com.huziyang520.merlinlib.util.MerlinColor;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.neoforged.neoforge.common.ModConfigSpec;

final class FcapSpecBackend implements ConfigBackend {
    private final String name;
    private final ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
    private final java.util.Deque<String> path = new java.util.ArrayDeque<>();
    private final Map<String, ModConfigSpec.BooleanValue> booleans = new LinkedHashMap<>();
    private final Map<String, ModConfigSpec.IntValue> integers = new LinkedHashMap<>();
    private final Map<String, ModConfigSpec.DoubleValue> doubles = new LinkedHashMap<>();
    private final Map<String, ModConfigSpec.ConfigValue<String>> strings = new LinkedHashMap<>();
    private final Map<String, ModConfigSpec.ConfigValue<List<? extends String>>> lists = new LinkedHashMap<>();
    private ModConfigSpec spec;

    private FcapSpecBackend(String name) {
        this.name = name;
    }

    static FcapSpecBackend declare(String name, Consumer<FcapSpecBackend> definitions) {
        FcapSpecBackend backend = new FcapSpecBackend(name);
        definitions.accept(backend);
        backend.spec = backend.builder.build();
        return backend;
    }

    ModConfigSpec spec() {
        return this.spec;
    }

    FcapSpecBackend push(String path) {
        this.builder.push(path);
        this.path.addLast(path);
        return this;
    }

    FcapSpecBackend pop() {
        this.builder.pop();
        this.path.removeLast();
        return this;
    }

    private String fullKey(String option) {
        return this.path.isEmpty() ? option : String.join(".", this.path) + "." + option;
    }

    private String label(String option) {
        return this.path.isEmpty()
                ? ConfigOption.KEY_PREFIX + option
                : ConfigOption.KEY_PREFIX + String.join(".", this.path) + "." + option;
    }

    FcapSpecBackend bool(String path, boolean defaultValue, String comment) {
        this.builder.comment(comment);
        this.builder.translation(label(path));
        this.booleans.put(fullKey(path), this.builder.define(path, defaultValue));
        return this;
    }

    FcapSpecBackend number(String path, int defaultValue, int min, int max, String comment) {
        this.builder.comment(comment);
        this.builder.translation(label(path));
        this.integers.put(fullKey(path), this.builder.defineInRange(path, defaultValue, min, max));
        return this;
    }

    FcapSpecBackend decimal(String path, double defaultValue, double min, double max, String comment) {
        this.builder.comment(comment);
        this.builder.translation(label(path));
        this.doubles.put(fullKey(path), this.builder.defineInRange(path, defaultValue, min, max));
        return this;
    }

    FcapSpecBackend text(String path, String defaultValue, String comment) {
        this.builder.comment(comment);
        this.builder.translation(label(path));
        this.strings.put(fullKey(path), this.builder.define(path, defaultValue));
        return this;
    }

    FcapSpecBackend list(String path, List<String> defaultValue, String comment) {
        this.builder.comment(comment);
        this.builder.translation(label(path));
        this.lists.put(fullKey(path),
                this.builder.defineListAllowEmpty(path, defaultValue, () -> "", element -> element instanceof String));
        return this;
    }

    @Override
    public ConfigReader view() {
        return new View(this);
    }

    @Override
    public void write(String key, String value) {
        if (!this.spec.isLoaded()) {
            return;
        }
        try {
            if (this.booleans.containsKey(key)) {
                this.booleans.get(key).set(Boolean.parseBoolean(value));
            } else if (this.integers.containsKey(key)) {
                this.integers.get(key).set(Integer.decode(value));
            } else if (this.doubles.containsKey(key)) {
                this.doubles.get(key).set(Double.parseDouble(value));
            } else if (this.strings.containsKey(key)) {
                this.strings.get(key).set(value);
            }
        } catch (RuntimeException exception) {
            Constants.LOG.warn(
                    "[MerlinLib] {} rejected {}={}: {}", this.name, key, value, exception.getMessage());
        }
    }

    @Override
    public void save() {
        if (this.spec.isLoaded()) {
            this.spec.save();
        }
    }

    @Override
    public String name() {
        return this.name;
    }

    private record View(FcapSpecBackend backend) implements ConfigReader {
        @Override
        public boolean getBoolean(String key, boolean fallback) {
            ModConfigSpec.BooleanValue value = this.backend.booleans.get(key);
            return value == null || !this.backend.spec.isLoaded() ? fallback : value.get();
        }

        @Override
        public int getInt(String key, int fallback, int min, int max) {
            ModConfigSpec.IntValue value = this.backend.integers.get(key);
            if (value == null || !this.backend.spec.isLoaded()) {
                return fallback;
            }
            int read = value.get();
            return read < min || read > max ? fallback : read;
        }

        @Override
        public double getDouble(String key, double fallback, double min, double max) {
            ModConfigSpec.DoubleValue value = this.backend.doubles.get(key);
            if (value == null || !this.backend.spec.isLoaded()) {
                return fallback;
            }
            double read = value.get();
            return read < min || read > max ? fallback : read;
        }

        @Override
        public int getColor(String key, int fallback) {
            ModConfigSpec.ConfigValue<String> value = this.backend.strings.get(key);
            if (value == null || !this.backend.spec.isLoaded()) {
                return fallback;
            }
            return MerlinColor.parse(value.get()).orElse(fallback);
        }

        @Override
        public String getString(String key, String fallback) {
            ModConfigSpec.ConfigValue<String> value = this.backend.strings.get(key);
            return value == null || !this.backend.spec.isLoaded() ? fallback : value.get();
        }

        @Override
        public List<String> getList(String key, List<String> fallback) {
            ModConfigSpec.ConfigValue<List<? extends String>> value = this.backend.lists.get(key);
            if (value == null || !this.backend.spec.isLoaded()) {
                return fallback;
            }
            List<? extends String> read = value.get();
            List<String> copy = new ArrayList<>();
            if (read != null) {
                for (String item : read) {
                    if (item != null) {
                        copy.add(item);
                    }
                }
            }
            return copy;
        }

        @Override
        public List<ContentError> errors() {
            return List.of();
        }
    }
}
