// Reads one directory of data pack JSON files and hands the parsed map to a consumer.

package com.huziyang520.merlinlib.reload;

import com.mojang.serialization.Codec;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;

public final class DataReloadListener<T> extends SimpleJsonResourceReloadListener<T> {
    private final String directory;
    private final Consumer<Map<Identifier, T>> consumer;

    public DataReloadListener(String directory, Codec<T> codec, Consumer<Map<Identifier, T>> consumer) {
        super(codec, FileToIdConverter.json(directory));
        this.directory = directory;
        this.consumer = consumer;
    }

    @Override
    protected void apply(Map<Identifier, T> objects, ResourceManager manager, ProfilerFiller profiler) {
        this.consumer.accept(Map.copyOf(objects));
    }

    @Override
    public String getName() {
        return "MerlinLib data/" + this.directory;
    }
}
